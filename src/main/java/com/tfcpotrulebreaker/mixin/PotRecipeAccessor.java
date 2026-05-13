package com.tfcpotrulebreaker.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.dries007.tfc.common.recipes.PotRecipe", remap = false)
public interface PotRecipeAccessor
{
    @Accessor("temperature")
    float tfcpotrulebreaker$getTemperature();
}
