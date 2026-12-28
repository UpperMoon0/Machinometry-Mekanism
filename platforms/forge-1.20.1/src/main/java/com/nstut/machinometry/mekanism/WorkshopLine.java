package com.nstut.machinometry.mekanism;

import mekanism.client.model.data.TransmitterModelData;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;

/** Ponder has no server to send Mekanism's transmitter connection updates. */
@EventBusSubscriber(modid = MekanismMeters.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class WorkshopLine {
    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        if (!ModList.get().isLoaded("ponder")) return;
        WorkshopMultiblocks.register(data -> data.inputTank.setStackUnchecked(
                new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,
                        Math.max(1, data.getMaxFluid() / 2))));
        wrap(event, MekanismBlocks.BASIC_PRESSURIZED_TUBE.getBlock(), MekanismBlocks.BASIC_CHEMICAL_TANK.getBlock());
        wrap(event, MekanismBlocks.BASIC_UNIVERSAL_CABLE.getBlock(), MekanismBlocks.BASIC_ENERGY_CUBE.getBlock());
    }

    private static void wrap(ModelEvent.ModifyBakingResult event, Block line, Block endpoint) {
        for (BlockState state : line.getStateDefinition().getPossibleStates()) {
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (key, model) -> new LineModel(model, endpoint));
        }
    }

    private static final class LineModel extends BakedModelWrapper<BakedModel> {
        private final Block endpoint;

        LineModel(BakedModel model, Block endpoint) {
            super(model);
            this.endpoint = endpoint;
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData input) {
            ModelData base = super.getModelData(level, pos, state, input);
            // Only the five-block demonstration line. Never change real networks
            // or rely on Ponder classes being present when loading this model.
            if (pos.getY() != 1 || pos.getZ() != 3 || pos.getX() < 1 || pos.getX() > 3
                    || !level.getClass().getName().equals("net.createmod.ponder.api.level.PonderLevel")) return base;
            for (int x = 0; x <= 4; x++) {
                Block expected = x == 0 || x == 4 ? endpoint : state.getBlock();
                if (!level.getBlockState(new BlockPos(x, 1, 3)).is(expected)) return base;
            }
            TransmitterModelData connections = new TransmitterModelData();
            for (Direction side : Direction.values()) {
                connections.setConnectionData(side, side.getAxis() == Direction.Axis.X
                        ? ConnectionType.NORMAL : ConnectionType.NONE);
            }
            return base.derive().with(TileEntityTransmitter.TRANSMITTER_PROPERTY, connections).build();
        }
    }
}
