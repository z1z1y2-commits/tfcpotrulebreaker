package com.tfcpotrulebreaker.rule;

import com.eerussianguy.firmalife.common.blockentities.VatBlockEntity.VatInventory;
import com.eerussianguy.firmalife.common.recipes.VatRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tfcpotrulebreaker.mixin.PotRecipeAccessor;
import com.tfcpotrulebreaker.mixin.SimplePotRecipeAccessor;
import com.tfcpotrulebreaker.mixin.SizedFluidIngredientAccessor;
import com.tfcpotrulebreaker.mixin.SizedIngredientAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.dries007.tfc.common.blockentities.IPotInventory;
import net.dries007.tfc.common.recipes.PotRecipe;
import net.dries007.tfc.common.recipes.SimplePotRecipe;
import net.dries007.tfc.common.recipes.outputs.ItemStackProvider;
import net.dries007.tfc.common.recipes.outputs.PotOutput;
import net.dries007.tfc.network.StreamCodecs;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.world.Codecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

public final class RecipeRuleBreakerSupport
{
    private static final SizedIngredient MISSING_ITEM_INPUT = createMissingItemInput();
    private static final SizedFluidIngredient MISSING_FLUID_INPUT = createMissingFluidInput();

    private RecipeRuleBreakerSupport()
    {
    }

    public static void normalizeMissingItem(SizedIngredient ingredient)
    {
        if (ingredient.ingredient().isEmpty() && ingredient.count() != 0)
        {
            ((SizedIngredientAccessor) (Object) ingredient).tfcpotrulebreaker$setCount(0);
        }
    }

    public static void normalizeMissingFluid(SizedFluidIngredient ingredient)
    {
        if (ingredient.ingredient().isEmpty() && ingredient.amount() != 0)
        {
            ((SizedFluidIngredientAccessor) (Object) ingredient).tfcpotrulebreaker$setAmount(0);
        }
    }

    public static boolean hasItemInput(SizedIngredient ingredient)
    {
        return ingredient.count() > 0 && !ingredient.ingredient().isEmpty();
    }

    public static boolean hasFluidInput(SizedFluidIngredient ingredient)
    {
        return ingredient.amount() > 0 && !ingredient.ingredient().isEmpty();
    }

    public static MapCodec<PotRecipe> createPotCodec()
    {
        return RecordCodecBuilder.<PotRecipe>mapCodec(instance -> instance.group(
            Ingredient.CODEC.listOf(0, 5).fieldOf("ingredients").forGetter(PotRecipe::getItemIngredients),
            SizedFluidIngredient.FLAT_CODEC.optionalFieldOf("fluid_ingredient", MISSING_FLUID_INPUT).forGetter(PotRecipe::getFluidIngredient),
            Codecs.POSITIVE_INT.fieldOf("duration").forGetter(PotRecipe::getDuration),
            Codec.FLOAT.fieldOf("temperature").forGetter(RecipeRuleBreakerSupport::getPotTemperature)
        ).apply(instance, (ingredients, fluidIngredient, duration, temperature) -> new PotRecipe(ingredients, fluidIngredient, duration, temperature)))
            .validate(recipe -> validatePotRecipe(recipe));
    }

    public static StreamCodec<RegistryFriendlyByteBuf, PotRecipe> createPotStreamCodec()
    {
        return StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(5)),
            PotRecipe::getItemIngredients,
            ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC),
            RecipeRuleBreakerSupport::encodeOptionalPotFluidInput,
            ByteBufCodecs.VAR_INT,
            PotRecipe::getDuration,
            ByteBufCodecs.FLOAT,
            RecipeRuleBreakerSupport::getPotTemperature,
            (ingredients, fluidIngredient, duration, temperature) -> new PotRecipe(
                ingredients,
                fluidIngredient.orElse(MISSING_FLUID_INPUT),
                duration,
                temperature
            )
        );
    }

    public static boolean matchesPot(PotRecipe recipe, IPotInventory inventory)
    {
        final boolean requiresFluid = hasFluidInput(recipe.getFluidIngredient());
        final List<Ingredient> itemIngredients = recipe.getItemIngredients();
        final FluidStack tankFluid = inventory.getFluidInTank(0);

        if (requiresFluid)
        {
            if (!recipe.getFluidIngredient().test(tankFluid))
            {
                return false;
            }
        }
        else if (!tankFluid.isEmpty())
        {
            return false;
        }

        if (!requiresFluid && itemIngredients.isEmpty())
        {
            return false;
        }

        final List<ItemStack> presentItems = new ArrayList<>();
        for (int slot = inventory.inputStart(); slot <= inventory.inputEnd(); slot++)
        {
            final ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty())
            {
                presentItems.add(stack);
            }
        }

        if (presentItems.isEmpty() && itemIngredients.isEmpty())
        {
            return true;
        }
        return Helpers.perfectMatchExists(presentItems, itemIngredients);
    }

    public static DataResult<PotRecipe> validatePotRecipe(PotRecipe recipe)
    {
        return !recipe.getItemIngredients().isEmpty() || hasFluidInput(recipe.getFluidIngredient())
            ? DataResult.success(recipe)
            : DataResult.error(() -> "TFC pot recipes patched by tfcpotrulebreaker must define at least one input side");
    }

    public static DataResult<SimplePotRecipe> validateSimplePotRecipe(SimplePotRecipe recipe)
    {
        if (recipe.getItemIngredients().isEmpty() && recipe.getOutputItems().stream().anyMatch(ItemStackProvider::dependsOnInput))
        {
            return DataResult.error(() -> "TFC simple pot recipes patched by tfcpotrulebreaker must not use input-dependent item outputs without item inputs");
        }
        return DataResult.success(recipe);
    }

    public static PotOutput createEphemeralSimplePotOutput(SimplePotRecipe recipe, IPotInventory inventory)
    {
        final List<ItemStack> itemOutputs = recipe.getOutputItems()
            .stream()
            .map(ItemStackProvider::getEmptyStack)
            .toList();
        final FluidStack fluidOutput = ((SimplePotRecipeAccessor) (Object) recipe).tfcpotrulebreaker$usesAllFluid()
            ? recipe.getDisplayFluid().copy()
            : recipe.favorNewFluidStack(inventory.getFluidInTank(0), recipe.getDisplayFluid());
        return new EphemeralSimplePotOutput(fluidOutput, itemOutputs);
    }

    public static MapCodec<VatRecipe> createVatCodec()
    {
        return RecordCodecBuilder.<VatRecipe>mapCodec(instance -> instance.group(
            SizedIngredient.FLAT_CODEC.optionalFieldOf("input_item", MISSING_ITEM_INPUT).forGetter(VatRecipe::getInputItem),
            SizedFluidIngredient.FLAT_CODEC.optionalFieldOf("input_fluid", MISSING_FLUID_INPUT).forGetter(VatRecipe::getInputFluid),
            ItemStackProvider.CODEC.optionalFieldOf("output_item").forGetter(VatRecipe::getOutputItem),
            FluidStack.OPTIONAL_CODEC.optionalFieldOf("output_fluid").forGetter(VatRecipe::getOutputFluid),
            Codecs.POSITIVE_INT.fieldOf("length").forGetter(VatRecipe::getDuration),
            Codec.FLOAT.fieldOf("temperature").forGetter(VatRecipe::getTemperature),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("jar_output").forGetter(VatRecipe::getJarOutput),
            ResourceLocation.CODEC.optionalFieldOf("output_texture").forGetter(VatRecipe::getOutputTexture)
        ).apply(instance, (inputItem, inputFluid, outputItem, outputFluid, length, temperature, jarOutput, outputTexture) ->
            new VatRecipe(inputItem, inputFluid, outputItem, outputFluid, length, temperature, jarOutput, outputTexture)))
            .validate(recipe -> validateVatRecipe(recipe));
    }

    public static StreamCodec<RegistryFriendlyByteBuf, VatRecipe> createVatStreamCodec()
    {
        return StreamCodecs.composite(
            ByteBufCodecs.optional(SizedIngredient.STREAM_CODEC),
            RecipeRuleBreakerSupport::encodeOptionalVatItemInput,
            ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC),
            RecipeRuleBreakerSupport::encodeOptionalVatFluidInput,
            ByteBufCodecs.optional(ItemStackProvider.STREAM_CODEC),
            VatRecipe::getOutputItem,
            ByteBufCodecs.optional(FluidStack.OPTIONAL_STREAM_CODEC),
            VatRecipe::getOutputFluid,
            ByteBufCodecs.INT,
            VatRecipe::getDuration,
            ByteBufCodecs.FLOAT,
            VatRecipe::getTemperature,
            ByteBufCodecs.optional(ItemStack.OPTIONAL_STREAM_CODEC),
            VatRecipe::getJarOutput,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
            VatRecipe::getOutputTexture,
            (inputItem, inputFluid, outputItem, outputFluid, length, temperature, jarOutput, outputTexture) -> new VatRecipe(
                inputItem.orElse(MISSING_ITEM_INPUT),
                inputFluid.orElse(MISSING_FLUID_INPUT),
                outputItem,
                outputFluid,
                length,
                temperature,
                jarOutput,
                outputTexture
            )
        );
    }

    public static boolean matchesVat(VatRecipe recipe, VatInventory inventory)
    {
        final SizedIngredient inputItem = recipe.getInputItem();
        final SizedFluidIngredient inputFluid = recipe.getInputFluid();
        final boolean requiresItem = hasItemInput(inputItem);
        final boolean requiresFluid = hasFluidInput(inputFluid);

        if (!requiresItem && !requiresFluid)
        {
            return false;
        }

        final ItemStack stack = inventory.getStackInSlot(0);
        final FluidStack fluid = inventory.getFluidInTank(0);

        if (requiresItem)
        {
            if (!inputItem.test(stack))
            {
                return false;
            }
        }
        else if (!stack.isEmpty())
        {
            return false;
        }

        if (requiresFluid)
        {
            if (!inputFluid.test(fluid))
            {
                return false;
            }
        }
        else if (!fluid.isEmpty())
        {
            return false;
        }

        if (requiresItem && requiresFluid)
        {
            final int fluidBatches = fluid.getAmount() / inputFluid.amount();
            final int itemBatches = stack.getCount() / inputItem.count();
            return fluidBatches <= itemBatches;
        }
        return true;
    }

    public static DataResult<VatRecipe> validateVatRecipe(VatRecipe recipe)
    {
        return hasItemInput(recipe.getInputItem()) || hasFluidInput(recipe.getInputFluid())
            ? DataResult.success(recipe)
            : DataResult.error(() -> "Firmalife vat recipes patched by tfcpotrulebreaker must define at least one input side");
    }

    public static float getPotTemperature(PotRecipe recipe)
    {
        return ((PotRecipeAccessor) (Object) recipe).tfcpotrulebreaker$getTemperature();
    }

    private static Optional<SizedFluidIngredient> encodeOptionalPotFluidInput(PotRecipe recipe)
    {
        return hasFluidInput(recipe.getFluidIngredient()) ? Optional.of(recipe.getFluidIngredient()) : Optional.empty();
    }

    private static Optional<SizedIngredient> encodeOptionalVatItemInput(VatRecipe recipe)
    {
        return hasItemInput(recipe.getInputItem()) ? Optional.of(recipe.getInputItem()) : Optional.empty();
    }

    private static Optional<SizedFluidIngredient> encodeOptionalVatFluidInput(VatRecipe recipe)
    {
        return hasFluidInput(recipe.getInputFluid()) ? Optional.of(recipe.getInputFluid()) : Optional.empty();
    }

    private static SizedIngredient createMissingItemInput()
    {
        final SizedIngredient ingredient = new SizedIngredient(Ingredient.EMPTY, 1);
        ((SizedIngredientAccessor) (Object) ingredient).tfcpotrulebreaker$setCount(0);
        return ingredient;
    }

    private static SizedFluidIngredient createMissingFluidInput()
    {
        final SizedFluidIngredient ingredient = new SizedFluidIngredient(FluidIngredient.empty(), 1);
        ((SizedFluidIngredientAccessor) (Object) ingredient).tfcpotrulebreaker$setAmount(0);
        return ingredient;
    }

    private record EphemeralSimplePotOutput(FluidStack fluidOutput, List<ItemStack> itemOutputs) implements PotOutput
    {
        @Override
        public void onFinish(IPotInventory inventory)
        {
            for (int index = 0; index < itemOutputs.size(); index++)
            {
                inventory.setStackInSlot(inventory.inputStart() + index, itemOutputs.get(index));
            }
            inventory.clearFluid();
            inventory.fill(fluidOutput, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        }
    }
}
