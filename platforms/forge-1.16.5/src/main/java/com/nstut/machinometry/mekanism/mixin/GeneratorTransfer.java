package com.nstut.machinometry.mekanism.mixin;

import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.mekanism.GeneratedPower;
import mekanism.api.Action;
import mekanism.api.inventory.AutomationType;
import mekanism.api.math.FloatingLong;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "mekanism.generators.common.tile.TileEntityBioGenerator",
        "mekanism.generators.common.tile.TileEntityWindGenerator",
        "mekanism.generators.common.tile.TileEntityGasGenerator"
}, remap = false)
abstract class GeneratorTransfer implements GeneratedPower {
    @Unique private FloatingLong machinometry$output = FloatingLong.ZERO;

    @Override
    public Reading machinometry$generated() {
        return Reading.of(machinometry$output);
    }

    @Inject(method = "onUpdateServer", at = @At("HEAD"), require = 1)
    private void machinometry$reset(CallbackInfo callback) {
        machinometry$output = FloatingLong.ZERO;
    }

    // Bio and gas preflight one insertion. Wind can commit less than offered.
    @Redirect(method = "onUpdateServer", require = 1, allow = 2, at = @At(value = "INVOKE",
            target = "Lmekanism/common/capabilities/energy/BasicEnergyContainer;insert("
                    + "Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/inventory/AutomationType;)Lmekanism/api/math/FloatingLong;"))
    private FloatingLong machinometry$insert(BasicEnergyContainer tank, FloatingLong amount, Action action, AutomationType type) {
        FloatingLong remainder = tank.insert(amount, action, type);
        if (action.execute()) machinometry$output = amount.subtract(remainder);
        return remainder;
    }
}
