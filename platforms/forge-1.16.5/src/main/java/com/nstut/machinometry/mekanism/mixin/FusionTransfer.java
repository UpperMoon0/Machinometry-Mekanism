package com.nstut.machinometry.mekanism.mixin;

import com.nstut.machinometry.mekanism.ChemicalTotals;
import mekanism.api.Action;
import mekanism.api.inventory.AutomationType;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.gas.IGasTank;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "mekanism.generators.common.content.fusion.FusionReactorMultiblockData", remap = false)
abstract class FusionTransfer implements ChemicalTotals.Source {
    @Unique private final ChemicalTotals machinometry$totals = new ChemicalTotals();

    @Override
    public ChemicalTotals machinometry$totals() {
        return machinometry$totals;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void machinometry$reset(CallbackInfoReturnable<Boolean> callback) {
        machinometry$totals.beginTick();
    }

    // Observe only the reactor's D-T burn, including fuel supplied premixed.
    @Redirect(method = "burnFuel", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lmekanism/api/chemical/gas/IGasTank;shrinkStack(JLmekanism/api/Action;)J"))
    private long machinometry$burn(IGasTank tank, long amount, Action action) {
        long removed = tank.shrinkStack(amount, action);
        if (action.execute()) machinometry$totals.removed(removed);
        return removed;
    }

    // Count only internal D + T synthesis. Capsules and premixed inputs bypass injectFuel.
    @Redirect(method = "injectFuel", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lmekanism/api/chemical/gas/IGasTank;insert(Lmekanism/api/chemical/ChemicalStack;"
                    + "Lmekanism/api/Action;Lmekanism/api/inventory/AutomationType;)Lmekanism/api/chemical/ChemicalStack;"))
    private ChemicalStack machinometry$insert(IGasTank tank, ChemicalStack offered, Action action, AutomationType type) {
        long amount = offered.getAmount();
        mekanism.api.chemical.gas.GasStack remaining = tank.insert((mekanism.api.chemical.gas.GasStack) offered, action, type);
        machinometry$totals.inserted(action.execute(), amount, remaining.getAmount());
        return remaining;
    }
}
