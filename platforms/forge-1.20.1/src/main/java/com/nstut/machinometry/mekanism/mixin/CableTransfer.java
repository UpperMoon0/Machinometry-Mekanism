package com.nstut.machinometry.mekanism.mixin;

import mekanism.api.math.FloatingLong;
import mekanism.common.content.network.EnergyNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// The public getFlowInfo() returns translated, rounded text. Read the committed
// tickEmit result directly so we never count offers, retries or buffer deltas.
@Mixin(value = EnergyNetwork.class, remap = false)
public interface CableTransfer {
    @Accessor("prevTransferAmount")
    FloatingLong machinometry$sent();
}
