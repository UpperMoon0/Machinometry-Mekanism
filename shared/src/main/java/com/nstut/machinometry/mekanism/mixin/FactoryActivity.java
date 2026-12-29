package com.nstut.machinometry.mekanism.mixin;

import mekanism.common.tile.factory.TileEntityFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = TileEntityFactory.class, remap = false)
public interface FactoryActivity {
    @Accessor("activeStates")
    boolean[] machinometry$activeLanes();
}
