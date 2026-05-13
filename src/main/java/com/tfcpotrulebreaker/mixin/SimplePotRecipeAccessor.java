package com.tfcpotrulebreaker.mixin;

import net.dries007.tfc.common.recipes.SimplePotRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.dries007.tfc.common.recipes.SimplePotRecipe", remap = false)
public interface SimplePotRecipeAccessor
{
    @Accessor("usesAllFluid")
    boolean tfcpotrulebreaker$usesAllFluid();
}
