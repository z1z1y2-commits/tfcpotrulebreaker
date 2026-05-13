package com.tfcpotrulebreaker.mixin;

import com.eerussianguy.firmalife.common.blockentities.VatBlockEntity.VatInventory;
import com.eerussianguy.firmalife.common.recipes.VatRecipe;
import com.mojang.serialization.MapCodec;
import com.tfcpotrulebreaker.rule.RecipeRuleBreakerSupport;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = VatRecipe.class, remap = false)
public abstract class VatRecipeMixin
{
    @Shadow
    @Final
    private SizedIngredient inputItem;

    @Shadow
    @Final
    private SizedFluidIngredient inputFluid;

    @Mutable
    @Shadow
    @Final
    public static MapCodec<VatRecipe> CODEC;

    @Mutable
    @Shadow
    @Final
    public static StreamCodec<RegistryFriendlyByteBuf, VatRecipe> STREAM_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void tfcpotrulebreaker$patchCodecs(CallbackInfo ci)
    {
        CODEC = RecipeRuleBreakerSupport.createVatCodec();
        STREAM_CODEC = RecipeRuleBreakerSupport.createVatStreamCodec();
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void tfcpotrulebreaker$normalizeOptionalInputs(CallbackInfo ci)
    {
        RecipeRuleBreakerSupport.normalizeMissingItem(inputItem);
        RecipeRuleBreakerSupport.normalizeMissingFluid(inputFluid);
        RecipeRuleBreakerSupport.validateVatRecipe((VatRecipe) (Object) this)
            .error()
            .ifPresent(error -> {
                throw new IllegalArgumentException(error.message());
            });
    }

    @Inject(method = "matches(Lcom/eerussianguy/firmalife/common/blockentities/VatBlockEntity$VatInventory;Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
    private void tfcpotrulebreaker$allowOptionalInputs(VatInventory inventory, Level level, CallbackInfoReturnable<Boolean> cir)
    {
        cir.setReturnValue(RecipeRuleBreakerSupport.matchesVat((VatRecipe) (Object) this, inventory));
    }
}
