package com.tfcpotrulebreaker.gametest;

import com.eerussianguy.firmalife.common.blockentities.VatBlockEntity;
import com.eerussianguy.firmalife.common.recipes.VatRecipe;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.tfcpotrulebreaker.TFCPotRuleBreaker;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTraits;
import net.dries007.tfc.common.blockentities.PotBlockEntity;
import net.dries007.tfc.common.recipes.PotRecipe;
import net.dries007.tfc.common.recipes.TFCRecipeTypes;
import net.dries007.tfc.common.recipes.SimplePotRecipe;
import net.dries007.tfc.common.recipes.SoupPotRecipe;
import net.dries007.tfc.common.recipes.outputs.ItemStackProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TFCPotRuleBreaker.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RecipeRuleBreakerGameTests
{
    private static final BlockPos MACHINE_POS = new BlockPos(2, 1, 2);
    private static final RegistryAccess REGISTRY_ACCESS = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final Block POT_BLOCK = block("tfc:pot");
    private static final Block VAT_BLOCK = block("firmalife:vat");

    private static final Item SALT = item("tfc:powder/salt");
    private static final Item BOILED_EGG = item("tfc:food/boiled_egg");
    private static final Item SOYBEAN = item("tfc:food/soybean");
    private static final Item SOY_MIXTURE = item("firmalife:food/soy_mixture");
    private static final Item BLUBBER = item("tfc:blubber");
    private static final Item BANANA = item("tfc:food/banana");
    private static final Item COOKED_RICE = item("tfc:food/cooked_rice");
    private static final Item JAR_BANANA = item("tfc:jar/banana");

    private static final Fluid WATER = fluid("minecraft:water");
    private static final Fluid SALT_WATER = fluid("tfc:salt_water");
    private static final Fluid BLACK_DYE = fluid("tfc:black_dye");
    private static final Fluid TALLOW = fluid("tfc:tallow");

    private RecipeRuleBreakerGameTests()
    {
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_rulebreaker", timeoutTicks = 40)
    public static void custom_pot_fluid_only_recipe_produces_item_output(GameTestHelper helper)
    {
        final SimplePotRecipe recipe = potRecipe(helper, "tfcpotrulebreaker:pot/fluid_only_salt_from_brine");
        final PotBlockEntity pot = placePot(helper);

        fill(pot.getInventory(), SALT_WATER, 200);
        helper.assertTrue(recipe.matches(pot.getInventory(), helper.getLevel()), "custom fluid-only pot recipe should match salt water");

        recipe.getOutput(pot.getInventory()).onFinish(pot.getInventory());
        assertStack(helper, pot.getInventory().getStackInSlot(pot.getInventory().inputStart()), SALT, 4,
            "custom fluid-only pot recipe should produce 4 salt");
        helper.assertTrue(pot.getInventory().getFluidInTank(0).isEmpty(), "custom fluid-only pot recipe should consume its input fluid");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_rulebreaker", timeoutTicks = 40)
    public static void custom_pot_item_only_recipe_produces_fluid_output(GameTestHelper helper)
    {
        final SimplePotRecipe recipe = potRecipe(helper, "tfcpotrulebreaker:pot/item_only_black_dye");
        final PotBlockEntity pot = placePot(helper);

        pot.getInventory().setStackInSlot(pot.getInventory().inputStart(), new ItemStack(Items.BLACK_DYE));
        helper.assertTrue(recipe.matches(pot.getInventory(), helper.getLevel()), "custom item-only pot recipe should match black dye without water");

        recipe.getOutput(pot.getInventory()).onFinish(pot.getInventory());
        assertFluid(helper, pot.getInventory().getFluidInTank(0), BLACK_DYE, 1000,
            "custom item-only pot recipe should fill the pot with black dye");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_negative", timeoutTicks = 40)
    public static void pot_optional_input_recipes_reject_invalid_inputs(GameTestHelper helper)
    {
        final SimplePotRecipe fluidOnlyRecipe = potRecipe(helper, "tfcpotrulebreaker:pot/fluid_only_salt_from_brine");
        PotBlockEntity pot = placePot(helper);
        fill(pot.getInventory(), SALT_WATER, 200);
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart(), new ItemStack(Items.DIRT));
        helper.assertTrue(!fluidOnlyRecipe.matches(pot.getInventory(), helper.getLevel()),
            "fluid-only pot recipe must reject extra item inputs");

        pot = placePot(helper);
        fill(pot.getInventory(), WATER, 200);
        helper.assertTrue(!fluidOnlyRecipe.matches(pot.getInventory(), helper.getLevel()),
            "fluid-only pot recipe must reject the wrong fluid");

        final SimplePotRecipe itemOnlyRecipe = potRecipe(helper, "tfcpotrulebreaker:pot/item_only_black_dye");
        pot = placePot(helper);
        fill(pot.getInventory(), WATER, 1000);
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart(), new ItemStack(Items.BLACK_DYE));
        helper.assertTrue(!itemOnlyRecipe.matches(pot.getInventory(), helper.getLevel()),
            "item-only pot recipe must reject extra fluid input");

        final JsonObject malformedRecipe = new JsonObject();
        malformedRecipe.add("ingredients", new JsonArray());
        malformedRecipe.addProperty("duration", 100);
        malformedRecipe.addProperty("temperature", 300.0F);
        assertRecipeRejected(() -> PotRecipe.CODEC.codec().parse(JsonOps.INSTANCE, malformedRecipe).error().isPresent(),
            helper, "pot recipes with neither item nor fluid input must be rejected");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_native", timeoutTicks = 40)
    public static void native_pot_black_dye_recipe_still_matches_and_outputs_fluid(GameTestHelper helper)
    {
        final SimplePotRecipe recipe = potRecipe(helper, "tfc:pot/black_dye");
        final PotBlockEntity pot = placePot(helper);

        fill(pot.getInventory(), WATER, 1000);
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart(), new ItemStack(Items.BLACK_DYE));
        helper.assertTrue(recipe.matches(pot.getInventory(), helper.getLevel()), "native black dye pot recipe should still match");

        recipe.getOutput(pot.getInventory()).onFinish(pot.getInventory());
        assertFluid(helper, pot.getInventory().getFluidInTank(0), BLACK_DYE, 1000,
            "native black dye pot recipe should still output black dye fluid");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_native", timeoutTicks = 40)
    public static void native_pot_boiled_egg_recipe_still_matches_and_outputs_item(GameTestHelper helper)
    {
        final SimplePotRecipe recipe = potRecipe(helper, "tfc:pot/food/boiled_egg_1");
        final PotBlockEntity pot = placePot(helper);

        fill(pot.getInventory(), WATER, 100);
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart(), new ItemStack(Items.EGG));
        helper.assertTrue(recipe.matches(pot.getInventory(), helper.getLevel()), "native boiled egg pot recipe should still match");

        recipe.getOutput(pot.getInventory()).onFinish(pot.getInventory());
        assertStack(helper, pot.getInventory().getStackInSlot(pot.getInventory().inputStart()), BOILED_EGG, 1,
            "native boiled egg pot recipe should still output a boiled egg");
        helper.assertTrue(pot.getInventory().getFluidInTank(0).isEmpty(), "native boiled egg pot recipe should consume its water");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_native", timeoutTicks = 40)
    public static void native_pot_jam_banana_canning_recipe_still_matches_and_applies_canned_trait(GameTestHelper helper)
    {
        final SimplePotRecipe recipe = potRecipe(helper, "tfc:pot/jam_banana_canning_1");
        final PotBlockEntity pot = placePot(helper);

        fill(pot.getInventory(), WATER, 100);
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart(), new ItemStack(JAR_BANANA));
        helper.assertTrue(recipe.matches(pot.getInventory(), helper.getLevel()), "native banana canning pot recipe should still match");

        recipe.getOutput(pot.getInventory()).onFinish(pot.getInventory());
        final ItemStack output = pot.getInventory().getStackInSlot(pot.getInventory().inputStart());
        assertStack(helper, output, JAR_BANANA, 1, "native banana canning pot recipe should still output a banana jar");
        helper.assertTrue(FoodCapability.hasTrait(output, FoodTraits.CANNED), "native banana canning pot recipe should apply the canned trait");
        helper.assertTrue(pot.getInventory().getFluidInTank(0).isEmpty(), "native banana canning pot recipe should consume its water");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_native", timeoutTicks = 40)
    public static void native_pot_soup_recipe_still_matches_and_builds_soup_output(GameTestHelper helper)
    {
        final SoupPotRecipe recipe = recipe(helper, "tfc:pot/soup_3", SoupPotRecipe.class);
        final PotBlockEntity pot = placePot(helper);

        fill(pot.getInventory(), WATER, 100);
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart(), new ItemStack(COOKED_RICE));
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart() + 1, new ItemStack(COOKED_RICE));
        pot.getInventory().setStackInSlot(pot.getInventory().inputStart() + 2, new ItemStack(COOKED_RICE));
        helper.assertTrue(recipe.matches(pot.getInventory(), helper.getLevel()), "native soup pot recipe should still match");

        final var output = recipe.getOutput(pot.getInventory());
        helper.assertTrue(output instanceof SoupPotRecipe.SoupOutput, "native soup pot recipe should produce a soup output");
        final ItemStack soupStack = ((SoupPotRecipe.SoupOutput) output).stack();
        helper.assertTrue(!soupStack.isEmpty(), "native soup pot recipe should produce a non-empty soup stack");
        helper.assertTrue(soupStack.getCount() == 2, "native soup pot recipe should produce two servings for three ingredients");
        helper.assertTrue(FoodCapability.has(soupStack), "native soup pot recipe should produce a food stack");
        helper.assertTrue(!FoodCapability.isRotten(soupStack), "native soup pot recipe should not produce rotten soup");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "vat_rulebreaker", timeoutTicks = 40)
    public static void custom_vat_fluid_only_recipe_produces_item_output(GameTestHelper helper)
    {
        final VatRecipe recipe = vatRecipe(helper, "tfcpotrulebreaker:vat/fluid_only_salt_from_brine");
        final VatBlockEntity vat = placeVat(helper);

        fill(vat.getInventory(), SALT_WATER, 200);
        helper.assertTrue(recipe.matches(vat.getInventory(), helper.getLevel()), "custom fluid-only vat recipe should match salt water");

        recipe.assembleOutputs(vat, vat.getInventory());
        assertStack(helper, vat.getInventory().getStackInSlot(0), SALT, 4, "custom fluid-only vat recipe should output 4 salt");
        helper.assertTrue(!vat.hasOutput(), "custom fluid-only vat recipe should not create a jar output");
        helper.assertTrue(vat.getInventory().getFluidInTank(0).isEmpty(), "custom fluid-only vat recipe should consume its input fluid");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "vat_rulebreaker", timeoutTicks = 40)
    public static void custom_vat_item_only_recipe_produces_fluid_output(GameTestHelper helper)
    {
        final VatRecipe recipe = vatRecipe(helper, "tfcpotrulebreaker:vat/item_only_dirt_to_water");
        final VatBlockEntity vat = placeVat(helper);

        vat.getInventory().setStackInSlot(0, new ItemStack(Items.DIRT));
        helper.assertTrue(recipe.matches(vat.getInventory(), helper.getLevel()), "custom item-only vat recipe should match dirt without any fluid");

        recipe.assembleOutputs(vat, vat.getInventory());
        helper.assertTrue(!vat.hasOutput(), "custom item-only vat recipe should not create a jar output");
        helper.assertTrue(vat.getInventory().getStackInSlot(0).isEmpty(), "custom item-only vat recipe should consume its item input");
        assertFluid(helper, vat.getInventory().getFluidInTank(0), WATER, 250,
            "custom item-only vat recipe should fill the tank with water");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "vat_negative", timeoutTicks = 40)
    public static void vat_optional_input_recipes_reject_invalid_inputs(GameTestHelper helper)
    {
        final VatRecipe fluidOnlyRecipe = vatRecipe(helper, "tfcpotrulebreaker:vat/fluid_only_salt_from_brine");
        VatBlockEntity vat = placeVat(helper);
        fill(vat.getInventory(), SALT_WATER, 200);
        vat.getInventory().setStackInSlot(0, new ItemStack(Items.DIRT));
        helper.assertTrue(!fluidOnlyRecipe.matches(vat.getInventory(), helper.getLevel()),
            "fluid-only vat recipe must reject extra item inputs");

        vat = placeVat(helper);
        fill(vat.getInventory(), WATER, 200);
        helper.assertTrue(!fluidOnlyRecipe.matches(vat.getInventory(), helper.getLevel()),
            "fluid-only vat recipe must reject the wrong fluid");

        final VatRecipe itemOnlyRecipe = vatRecipe(helper, "tfcpotrulebreaker:vat/item_only_dirt_to_water");
        vat = placeVat(helper);
        fill(vat.getInventory(), WATER, 250);
        vat.getInventory().setStackInSlot(0, new ItemStack(Items.DIRT));
        helper.assertTrue(!itemOnlyRecipe.matches(vat.getInventory(), helper.getLevel()),
            "item-only vat recipe must reject extra fluid input");

        final JsonObject malformedRecipe = new JsonObject();
        malformedRecipe.addProperty("length", 100);
        malformedRecipe.addProperty("temperature", 300.0F);
        assertRecipeRejected(() -> VatRecipe.CODEC.codec().parse(JsonOps.INSTANCE, malformedRecipe).error().isPresent(),
            helper, "vat recipes with neither item nor fluid input must be rejected");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "vat_native", timeoutTicks = 40)
    public static void native_vat_soy_mixture_recipe_still_matches_and_outputs_item(GameTestHelper helper)
    {
        final VatRecipe recipe = vatRecipe(helper, "firmalife:vat/food/soy_mixture");
        final VatBlockEntity vat = placeVat(helper);

        fill(vat.getInventory(), SALT_WATER, 1000);
        vat.getInventory().setStackInSlot(0, new ItemStack(SOYBEAN));
        helper.assertTrue(recipe.matches(vat.getInventory(), helper.getLevel()), "native soy mixture vat recipe should still match");

        recipe.assembleOutputs(vat, vat.getInventory());
        assertStack(helper, vat.getInventory().getStackInSlot(0), SOY_MIXTURE, 1, "native soy mixture vat recipe should still output soy mixture");
        helper.assertTrue(!vat.hasOutput(), "native soy mixture vat recipe should not create a jar output");
        helper.assertTrue(vat.getInventory().getFluidInTank(0).isEmpty(), "native soy mixture vat recipe should consume its salt water");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "vat_native", timeoutTicks = 40)
    public static void native_vat_tallow_recipe_still_matches_and_outputs_fluid(GameTestHelper helper)
    {
        final VatRecipe recipe = vatRecipe(helper, "firmalife:vat/tallow");
        final VatBlockEntity vat = placeVat(helper);

        fill(vat.getInventory(), WATER, 200);
        vat.getInventory().setStackInSlot(0, new ItemStack(BLUBBER));
        helper.assertTrue(recipe.matches(vat.getInventory(), helper.getLevel()), "native tallow vat recipe should still match");

        recipe.assembleOutputs(vat, vat.getInventory());
        helper.assertTrue(!vat.hasOutput(), "native tallow vat recipe should not create a jar output");
        helper.assertTrue(vat.getInventory().getStackInSlot(0).isEmpty(), "native tallow vat recipe should consume its blubber");
        assertFluid(helper, vat.getInventory().getFluidInTank(0), TALLOW, 200,
            "native tallow vat recipe should still output tallow");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "vat_native", timeoutTicks = 40)
    public static void native_vat_banana_jar_recipe_still_matches_and_outputs_jar_output(GameTestHelper helper)
    {
        final VatRecipe recipe = vatRecipe(helper, "firmalife:vat/jar/banana");
        final VatBlockEntity vat = placeVat(helper);

        fill(vat.getInventory(), fluid("firmalife:sugar_water"), 500);
        vat.getInventory().setStackInSlot(0, new ItemStack(BANANA));
        helper.assertTrue(recipe.matches(vat.getInventory(), helper.getLevel()), "native banana jar vat recipe should still match");

        recipe.assembleOutputs(vat, vat.getInventory());
        helper.assertTrue(vat.hasOutput(), "native banana jar vat recipe should still create a jar output");
        assertStack(helper, vat.getOutput(), JAR_BANANA, 1, "native banana jar vat recipe should still output a banana jar");
        helper.assertTrue(vat.getInventory().getFluidInTank(0).isEmpty(), "native banana jar vat recipe should consume its sugar water");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "pot_codec", timeoutTicks = 40)
    public static void pot_stream_codec_round_trips_optional_and_native_recipes(GameTestHelper helper)
    {
        final SimplePotRecipe fluidOnly = new SimplePotRecipe(
            new PotRecipe(List.of(), SizedFluidIngredient.of(SALT_WATER, 200), 1200, 300.0F),
            FluidStack.EMPTY,
            List.of(ItemStackProvider.of(SALT, 4)),
            false
        );
        final SimplePotRecipe fluidOnlyDecoded = roundTrip(SimplePotRecipe.STREAM_CODEC, fluidOnly);
        helper.assertTrue(fluidOnlyDecoded.getItemIngredients().isEmpty(), "fluid-only pot stream codec should preserve empty item inputs");
        helper.assertTrue(fluidOnlyDecoded.getFluidIngredient().amount() == 200, "fluid-only pot stream codec should preserve fluid amount");
        helper.assertTrue(fluidOnlyDecoded.getFluidIngredient().test(new FluidStack(SALT_WATER, 200)),
            "fluid-only pot stream codec should preserve the salt water input");
        helper.assertTrue(fluidOnlyDecoded.getOutputItems().size() == 1, "fluid-only pot stream codec should preserve item outputs");
        assertStack(helper, fluidOnlyDecoded.getOutputItems().get(0).getEmptyStack(), SALT, 4,
            "fluid-only pot stream codec should preserve the salt output");
        helper.assertTrue(fluidOnlyDecoded.getDisplayFluid().isEmpty(), "fluid-only pot stream codec should preserve empty fluid output");

        final SimplePotRecipe itemOnly = new SimplePotRecipe(
            new PotRecipe(List.of(Ingredient.of(Items.BLACK_DYE)), new SizedFluidIngredient(FluidIngredient.empty(), 1), 2400, 600.0F),
            new FluidStack(BLACK_DYE, 1000),
            List.of(),
            false
        );
        final SimplePotRecipe itemOnlyDecoded = roundTrip(SimplePotRecipe.STREAM_CODEC, itemOnly);
        helper.assertTrue(itemOnlyDecoded.getItemIngredients().size() == 1, "item-only pot stream codec should preserve item ingredients");
        helper.assertTrue(itemOnlyDecoded.getItemIngredients().get(0).test(new ItemStack(Items.BLACK_DYE)),
            "item-only pot stream codec should preserve the black dye input");
        helper.assertTrue(itemOnlyDecoded.getFluidIngredient().amount() == 0, "item-only pot stream codec should preserve missing fluid input");
        assertFluid(helper, itemOnlyDecoded.getDisplayFluid(), BLACK_DYE, 1000,
            "item-only pot stream codec should preserve the black dye fluid output");

        final SimplePotRecipe nativeRecipe = potRecipe(helper, "tfc:pot/black_dye");
        final SimplePotRecipe nativeDecoded = roundTrip(SimplePotRecipe.STREAM_CODEC, nativeRecipe);
        helper.assertTrue(nativeDecoded.getItemIngredients().size() == 1, "native pot stream codec should preserve item ingredient count");
        helper.assertTrue(nativeDecoded.getItemIngredients().get(0).test(new ItemStack(Items.BLACK_DYE)),
            "native pot stream codec should preserve the black dye ingredient");
        helper.assertTrue(nativeDecoded.getFluidIngredient().test(new FluidStack(WATER, 1000)),
            "native pot stream codec should preserve the water input");
        assertFluid(helper, nativeDecoded.getDisplayFluid(), BLACK_DYE, 1000,
            "native pot stream codec should preserve the black dye output fluid");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "vat_codec", timeoutTicks = 40)
    public static void vat_stream_codec_round_trips_optional_and_native_recipes(GameTestHelper helper)
    {
        final VatRecipe fluidOnly = new VatRecipe(
            new SizedIngredient(Ingredient.EMPTY, 1),
            SizedFluidIngredient.of(SALT_WATER, 200),
            Optional.of(ItemStackProvider.of(SALT, 4)),
            Optional.empty(),
            600,
            300.0F,
            Optional.empty(),
            Optional.empty()
        );
        final VatRecipe fluidOnlyDecoded = roundTrip(VatRecipe.STREAM_CODEC, fluidOnly);
        helper.assertTrue(fluidOnlyDecoded.getInputItem().count() == 0, "fluid-only vat stream codec should preserve missing item input");
        helper.assertTrue(fluidOnlyDecoded.getInputFluid().amount() == 200, "fluid-only vat stream codec should preserve fluid amount");
        helper.assertTrue(fluidOnlyDecoded.getInputFluid().test(new FluidStack(SALT_WATER, 200)),
            "fluid-only vat stream codec should preserve the salt water input");
        helper.assertTrue(fluidOnlyDecoded.getOutputItem().isPresent(), "fluid-only vat stream codec should preserve item output");
        assertStack(helper, fluidOnlyDecoded.getOutputItem().orElseThrow().getEmptyStack(), SALT, 4,
            "fluid-only vat stream codec should preserve the salt output");
        helper.assertTrue(fluidOnlyDecoded.getOutputFluid().isEmpty(), "fluid-only vat stream codec should preserve empty fluid output");

        final VatRecipe itemOnly = new VatRecipe(
            SizedIngredient.of(Items.DIRT, 1),
            new SizedFluidIngredient(FluidIngredient.empty(), 1),
            Optional.empty(),
            Optional.of(new FluidStack(WATER, 250)),
            600,
            300.0F,
            Optional.empty(),
            Optional.empty()
        );
        final VatRecipe itemOnlyDecoded = roundTrip(VatRecipe.STREAM_CODEC, itemOnly);
        helper.assertTrue(itemOnlyDecoded.getInputItem().count() == 1, "item-only vat stream codec should preserve item input count");
        helper.assertTrue(itemOnlyDecoded.getInputItem().test(new ItemStack(Items.DIRT)),
            "item-only vat stream codec should preserve the dirt input");
        helper.assertTrue(itemOnlyDecoded.getInputFluid().amount() == 0, "item-only vat stream codec should preserve missing fluid input");
        helper.assertTrue(itemOnlyDecoded.getOutputItem().isEmpty(), "item-only vat stream codec should preserve empty item output");
        helper.assertTrue(itemOnlyDecoded.getOutputFluid().isPresent(), "item-only vat stream codec should preserve fluid output");
        assertFluid(helper, itemOnlyDecoded.getOutputFluid().orElseThrow(), WATER, 250,
            "item-only vat stream codec should preserve the water output");

        final VatRecipe nativeRecipe = vatRecipe(helper, "firmalife:vat/tallow");
        final VatRecipe nativeDecoded = roundTrip(VatRecipe.STREAM_CODEC, nativeRecipe);
        helper.assertTrue(nativeDecoded.getInputItem().test(new ItemStack(BLUBBER)),
            "native vat stream codec should preserve the blubber input");
        helper.assertTrue(nativeDecoded.getInputFluid().test(new FluidStack(WATER, 200)),
            "native vat stream codec should preserve the water input");
        helper.assertTrue(nativeDecoded.getOutputFluid().isPresent(), "native vat stream codec should preserve fluid output");
        assertFluid(helper, nativeDecoded.getOutputFluid().orElseThrow(), TALLOW, 200,
            "native vat stream codec should preserve the tallow output");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "tfc_all_recipes", timeoutTicks = 2400)
    public static void tfc_all_recipes_round_trip_through_serializer(GameTestHelper helper)
    {
        assertNamespaceRecipeRoundTrips(helper, "tfc");
        helper.succeed();
    }

    @GameTest(templateNamespace = TFCPotRuleBreaker.MOD_ID, template = "recipe_pad", batch = "firmalife_all_recipes", timeoutTicks = 2400)
    public static void firmalife_all_recipes_round_trip_through_serializer(GameTestHelper helper)
    {
        assertNamespaceRecipeRoundTrips(helper, "firmalife");
        helper.succeed();
    }

    private static PotBlockEntity placePot(GameTestHelper helper)
    {
        helper.setBlock(MACHINE_POS, POT_BLOCK);
        final var blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(MACHINE_POS));
        helper.assertTrue(blockEntity instanceof PotBlockEntity, "expected a TFC pot block entity at the test position");
        return (PotBlockEntity) blockEntity;
    }

    private static VatBlockEntity placeVat(GameTestHelper helper)
    {
        helper.setBlock(MACHINE_POS, VAT_BLOCK);
        final var blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(MACHINE_POS));
        helper.assertTrue(blockEntity instanceof VatBlockEntity, "expected a Firmalife vat block entity at the test position");
        return (VatBlockEntity) blockEntity;
    }

    private static SimplePotRecipe potRecipe(GameTestHelper helper, String id)
    {
        return recipe(helper, id, SimplePotRecipe.class);
    }

    private static VatRecipe vatRecipe(GameTestHelper helper, String id)
    {
        return recipe(helper, id, VatRecipe.class);
    }

    private static <T> T recipe(GameTestHelper helper, String id, Class<T> type)
    {
        final ResourceLocation recipeId = ResourceLocation.parse(id);
        final var holder = helper.getLevel().getRecipeManager().byKey(recipeId).orElse(null);
        helper.assertTrue(holder != null, "missing recipe " + recipeId);
        final var value = holder.value();
        helper.assertTrue(type.isInstance(value), "recipe " + recipeId + " was not a " + type.getSimpleName());
        return type.cast(value);
    }

    private static void fill(IFluidHandler handler, Fluid fluid, int amount)
    {
        handler.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
    }

    private static <T> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T value)
    {
        final RegistryFriendlyByteBuf writeBuffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRY_ACCESS);
        codec.encode(writeBuffer, value);
        final RegistryFriendlyByteBuf readBuffer = new RegistryFriendlyByteBuf(writeBuffer.copy(), REGISTRY_ACCESS);
        try
        {
            return codec.decode(readBuffer);
        }
        finally
        {
            writeBuffer.release();
            readBuffer.release();
        }
    }

    private static void assertRecipeRejected(CheckedBooleanSupplier action, GameTestHelper helper, String message)
    {
        boolean rejected;
        try
        {
            rejected = action.getAsBoolean();
        }
        catch (IllegalArgumentException ignored)
        {
            rejected = true;
        }
        helper.assertTrue(rejected, message);
    }

    private static void assertStack(GameTestHelper helper, ItemStack actual, Item expectedItem, int expectedCount, String message)
    {
        helper.assertTrue(actual.is(expectedItem), message + ": expected " + expectedItem + ", got " + actual);
        helper.assertTrue(actual.getCount() == expectedCount, message + ": expected count " + expectedCount + ", got " + actual.getCount());
    }

    private static void assertFluid(GameTestHelper helper, FluidStack actual, Fluid expectedFluid, int expectedAmount, String message)
    {
        helper.assertTrue(!actual.isEmpty(), message + ": fluid stack was empty");
        helper.assertTrue(actual.getFluid() == expectedFluid, message + ": expected " + key(expectedFluid) + ", got " + key(actual.getFluid()));
        helper.assertTrue(actual.getAmount() == expectedAmount, message + ": expected amount " + expectedAmount + ", got " + actual.getAmount());
    }

    private static String key(Fluid fluid)
    {
        return BuiltInRegistries.FLUID.getKey(fluid).toString();
    }

    private static Block block(String id)
    {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    private static Item item(String id)
    {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static Fluid fluid(String id)
    {
        return BuiltInRegistries.FLUID.get(ResourceLocation.parse(id));
    }

    private static void assertNamespaceRecipeRoundTrips(GameTestHelper helper, String namespace)
    {
        for (RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes())
        {
            final ResourceLocation id = holder.id();
            if (!namespace.equals(id.getNamespace()))
            {
                continue;
            }

            final Recipe<?> recipe = holder.value();
            final RecipeSerializer<?> serializer = recipe.getSerializer();
            final JsonElement encodedJson = encodeRecipeJson(recipe, serializer, id);
            final Recipe<?> decodedJsonRecipe = decodeRecipeJson(serializer, encodedJson, id);
            helper.assertTrue(decodedJsonRecipe.getClass() == recipe.getClass(),
                "JSON codec should preserve recipe class for " + id + " (" + recipe.getClass().getSimpleName() + ")");

            final Recipe<?> decodedStreamRecipe = roundTripRecipeStream(recipe, serializer, id);
            helper.assertTrue(decodedStreamRecipe.getClass() == recipe.getClass(),
                "stream codec should preserve recipe class for " + id + " (" + recipe.getClass().getSimpleName() + ")");
        }
    }

    private static JsonElement encodeRecipeJson(Recipe<?> recipe, RecipeSerializer<?> serializer, ResourceLocation id)
    {
        return codec(serializer).codec().encodeStart(JsonOps.INSTANCE, recipe)
            .result()
            .orElseThrow(() -> new IllegalStateException("Failed to encode recipe " + id + " with " + serializer));
    }

    private static Recipe<?> decodeRecipeJson(RecipeSerializer<?> serializer, JsonElement json, ResourceLocation id)
    {
        return codec(serializer).codec().parse(JsonOps.INSTANCE, json)
            .result()
            .orElseThrow(() -> new IllegalStateException("Failed to decode recipe " + id + " with " + serializer));
    }

    private static Recipe<?> roundTripRecipeStream(Recipe<?> recipe, RecipeSerializer<?> serializer, ResourceLocation id)
    {
        return roundTrip(castSerializer(serializer).streamCodec(), recipe);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Recipe<?>> RecipeSerializer<T> castSerializer(RecipeSerializer<?> serializer)
    {
        return (RecipeSerializer<T>) serializer;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Recipe<?>> com.mojang.serialization.MapCodec<T> codec(RecipeSerializer<?> serializer)
    {
        return (com.mojang.serialization.MapCodec<T>) serializer.codec();
    }

    @FunctionalInterface
    private interface CheckedBooleanSupplier
    {
        boolean getAsBoolean();
    }
}
