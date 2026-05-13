package com.tfcpotrulebreaker.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient", remap = false)
public interface SizedFluidIngredientAccessor
{
    @Accessor("amount")
    @Mutable
    void tfcpotrulebreaker$setAmount(int amount);
}
