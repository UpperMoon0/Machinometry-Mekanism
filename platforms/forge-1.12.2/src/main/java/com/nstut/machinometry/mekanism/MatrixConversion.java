package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import java.math.BigDecimal;

final class MatrixConversion {
    private MatrixConversion() {}

    // Use ForgeEnergyIntegration's configured ratio without the int limit of a single port call.
    static Reading toForge(double joules, double limit, double ratio) {
        if (!Double.isFinite(joules) || !Double.isFinite(limit) || !Double.isFinite(ratio)
                || joules < 0 || limit < 0 || ratio <= 0) return Reading.unavailable();
        BigDecimal factor = BigDecimal.valueOf(ratio);
        return Reading.of(BigDecimal.valueOf(joules).multiply(factor), BigDecimal.valueOf(limit).multiply(factor));
    }
}
