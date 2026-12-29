package com.nstut.machinometry.mekanism.mixin;

import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.mekanism.GeneratedPower;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
        "mekanism.generators.common.tile.TileEntityBioGenerator",
        "mekanism.generators.common.tile.TileEntityWindGenerator",
        "mekanism.generators.common.tile.TileEntityGasGenerator"
}, remap = false)
abstract class GeneratorTransfer implements GeneratedPower {
    @Unique private long machinometry$output = 0;

    @Override
    public Reading machinometry$generated() {
        return Reading.of(machinometry$output);
    }

    @Inject(method = "onUpdateServer", at = @At("HEAD"), require = 1)
    private void machinometry$reset(CallbackInfoReturnable<Boolean> callback) {
        machinometry$output = 0;
    }

    // Bio and gas preflight one insertion. Wind can commit less than offered.
    @Redirect(method = "onUpdateServer", require = 1, allow = 2, at = @At(value = "INVOKE",
            target = "Lmekanism/common/capabilities/energy/BasicEnergyContainer;insert("
                    + "JLmekanism/api/Action;Lmekanism/api/AutomationType;)J"))
    private long machinometry$insert(BasicEnergyContainer tank, long amount, Action action, AutomationType type) {
        long remainder = tank.insert(amount, action, type);
        if (action.execute()) machinometry$output = amount - remainder;
        return remainder;
    }
}
