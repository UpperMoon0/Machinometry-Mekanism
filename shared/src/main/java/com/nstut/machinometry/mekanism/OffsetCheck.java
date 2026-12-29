package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlockEntity;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Older foundation releases only support direct mounting. Resolve once, outside the render loop. */
final class OffsetCheck {
    private static final MethodHandle CHECK = find();

    private static MethodHandle find() {
        try {
            return MethodHandles.publicLookup().findVirtual(ProbeBlockEntity.class, "isOffset", MethodType.methodType(boolean.class));
        } catch (NoSuchMethodException absent) {
            return null;
        } catch (IllegalAccessException inaccessible) {
            throw new IllegalStateException(inaccessible);
        }
    }

    static boolean bound(Object tile) {
        if (CHECK == null || !(tile instanceof ProbeBlockEntity)) return false;
        try {
            return (boolean) CHECK.invokeExact((ProbeBlockEntity) tile);
        } catch (Throwable failure) {
            throw new IllegalStateException("Unable to read instrument mounting mode", failure);
        }
    }
}
