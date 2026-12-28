package com.nstut.machinometry.mekanism;

import mekanism.api.gas.GasStack;

public interface FusionCounts {
    int machinometry$mixed();
    int machinometry$burned();

    static int amount(GasStack stack) {
        return stack == null ? 0 : stack.amount;
    }
}
