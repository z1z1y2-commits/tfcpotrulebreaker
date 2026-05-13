package com.tfcpotrulebreaker.mixin;

import com.mojang.serialization.MapCodec;
import com.tfcpotrulebreaker.rule.RecipeRuleBreakerSupport;
import net.dries007.tfc.common.blockentities.IPotInventory;
import net.dries007.tfc.common.recipes.PotRecipe;
import net.dries007.tfc.common.recipes.SimplePotRecipe;
import net.dries007.tfc.common.recipes.outputs.PotOutput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SimplePotRecipe.class, remap = false)
public abstract class SimplePotRecipeMixin
{
    @Shadow
    @Final
    protected static MapCodec<SimplePotRecipe> CODEC;

    @Shadow
    @Final
    protected static StreamCodec<RegistryFriendlyByteBuf, SimplePotRecipe> STREAM_CODEC;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void tfcpotrulebreaker$validateStaticItemOutputs(CallbackInfo ci)
    {
        RecipeRuleBreakerSupport.validateSimplePotRecipe((SimplePotRecipe) (Object) this)
            .error()
            .ifPresent(error -> {
                throw new IllegalArgumentException(error.message());
            });
    }

    @Inject(method = "getOutput", at = @At("HEAD"), cancellable = true)
    private void tfcpotrulebreaker$allowFluidOnlyStaticItemOutputs(IPotInventory inventory, CallbackInfoReturnable<PotOutput> cir)
    {
        final SimplePotRecipe recipe = (SimplePotRecipe) (Object) this;
        if (!recipe.getItemIngredients().isEmpty() || recipe.getOutputItems().isEmpty())
        {
            return;
        }

        cir.setReturnValue(RecipeRuleBreakerSupport.createEphemeralSimplePotOutput(recipe, inventory));
    }
}
