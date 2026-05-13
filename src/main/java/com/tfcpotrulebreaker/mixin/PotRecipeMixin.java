package com.tfcpotrulebreaker.mixin;

import com.mojang.serialization.MapCodec;
import com.tfcpotrulebreaker.rule.RecipeRuleBreakerSupport;
import java.util.List;
import net.dries007.tfc.common.blockentities.IPotInventory;
import net.dries007.tfc.common.recipes.PotRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PotRecipe.class, remap = false)
public abstract class PotRecipeMixin
{
    @Shadow
    @Final
    protected List<Ingredient> itemIngredients;

    @Shadow
    @Final
    protected SizedFluidIngredient fluidIngredient;

    @Mutable
    @Shadow
    @Final
    public static MapCodec<PotRecipe> CODEC;

    @Mutable
    @Shadow
    @Final
    public static StreamCodec<RegistryFriendlyByteBuf, PotRecipe> STREAM_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void tfcpotrulebreaker$patchCodecs(CallbackInfo ci)
    {
        CODEC = RecipeRuleBreakerSupport.createPotCodec();
        STREAM_CODEC = RecipeRuleBreakerSupport.createPotStreamCodec();
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void tfcpotrulebreaker$normalizeOptionalFluid(CallbackInfo ci)
    {
        RecipeRuleBreakerSupport.normalizeMissingFluid(fluidIngredient);
        RecipeRuleBreakerSupport.validatePotRecipe((PotRecipe) (Object) this)
            .error()
            .ifPresent(error -> {
                throw new IllegalArgumentException(error.message());
            });
    }

    @Inject(method = "matches(Lnet/dries007/tfc/common/blockentities/IPotInventory;Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
    private void tfcpotrulebreaker$allowOptionalFluidInput(IPotInventory inventory, Level level, CallbackInfoReturnable<Boolean> cir)
    {
        cir.setReturnValue(RecipeRuleBreakerSupport.matchesPot((PotRecipe) (Object) this, inventory));
    }
}
