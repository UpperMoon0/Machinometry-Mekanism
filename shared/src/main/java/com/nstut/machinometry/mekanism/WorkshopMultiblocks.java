package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.ponder.WorkshopPreview;
import java.util.function.Consumer;
import mekanism.common.content.evaporation.EvaporationMultiblockData;
import mekanism.common.lib.math.voxel.VoxelCuboid;
import mekanism.common.tile.multiblock.TileEntityThermalEvaporationController;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Ponder invokes render() directly, bypassing Mekanism's formed/master checks. */
final class WorkshopMultiblocks {
    private WorkshopMultiblocks() {}

    static void register(Consumer<EvaporationMultiblockData> fill) {
        WorkshopPreview.register("mekanism:thermal_evaporation_controller", tile -> {
            if (!(tile instanceof TileEntityThermalEvaporationController controller)) return;
            // The controller sits one block above the floor of the 4x4x4 preview.
            var pos = controller.getBlockPos();
            var data = controller.getMultiblock();
            data.setShape(new VoxelCuboid(pos.offset(-1, -1, 0), pos.offset(2, 2, 3)));
            fill.accept(data);
            data.prevScale = 0.5F;
        });
        if (MekanismMeters.generators) {
            WorkshopPreview.register("mekanismgenerators:turbine_casing", Turbine::prepare);
            WorkshopPreview.register("mekanismgenerators:turbine_vent", Turbine::prepare);
            WorkshopPreview.register("mekanismgenerators:turbine_valve", Turbine::prepare);
        }
    }

    // Keep Generators classes out of the base Mekanism client path.
    private static final class Turbine {
        static void prepare(BlockEntity tile) {
            if (tile instanceof mekanism.generators.common.tile.turbine.TileEntityTurbineCasing shell) {
                // Each virtual shell has its own unformed data. Start its downward
                // rotor search at the shell so only the rotor itself draws blades.
                shell.getMultiblock().complex = shell.getBlockPos();
            }
        }
    }
}
