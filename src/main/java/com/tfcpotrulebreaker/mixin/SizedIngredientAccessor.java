package com.tfcpotrulebreaker.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.neoforged.neoforge.common.crafting.SizedIngredient", remap = false)
public interface SizedIngredientAccessor
{
    @Accessor("count")
    @Mutable
    void tfcpotrulebreaker$setCount(int count);
}
