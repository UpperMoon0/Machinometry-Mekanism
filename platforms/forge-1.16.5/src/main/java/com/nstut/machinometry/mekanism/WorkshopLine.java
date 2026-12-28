package com.nstut.machinometry.mekanism;

import mekanism.client.model.data.TransmitterModelData;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.data.ModelDataMap;

/** Ponder has no server to send Mekanism's transmitter connection updates. */
@EventBusSubscriber(modid = MekanismMeters.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class WorkshopLine {
    @SubscribeEvent
    public static void bake(ModelBakeEvent event) {
        if (!ModList.get().isLoaded("create")) return;
        wrap(event, MekanismBlocks.BASIC_PRESSURIZED_TUBE.getBlock(), MekanismBlocks.BASIC_CHEMICAL_TANK.getBlock());
        wrap(event, MekanismBlocks.BASIC_UNIVERSAL_CABLE.getBlock(), MekanismBlocks.BASIC_ENERGY_CUBE.getBlock());
    }

    private static void wrap(ModelBakeEvent event, Block line, Block endpoint) {
        for (BlockState state : line.getStateDefinition().getPossibleStates()) {
            event.getModelRegistry().computeIfPresent(BlockModelShapes.stateToModelLocation(state),
                    (key, model) -> new LineModel(model, endpoint));
        }
    }

    private static final class LineModel extends BakedModelWrapper<IBakedModel> {
        private final Block endpoint;

        LineModel(IBakedModel model, Block endpoint) {
            super(model);
            this.endpoint = endpoint;
        }

        @Override
        public IModelData getModelData(IBlockDisplayReader level, BlockPos pos, BlockState state, IModelData input) {
            IModelData base = super.getModelData(level, pos, state, input);
            // Only the five-block demonstration line. Never change real networks
            // or rely on Ponder classes being present when loading this model.
            if (pos.getY() != 1 || pos.getZ() != 3 || pos.getX() < 1 || pos.getX() > 3
                    || !level.getClass().getName().equals("com.simibubi.create.foundation.ponder.PonderWorld")) return base;
            for (int x = 0; x <= 4; x++) {
                Block expected = x == 0 || x == 4 ? endpoint : state.getBlock();
                if (!level.getBlockState(new BlockPos(x, 1, 3)).is(expected)) return base;
            }
            TransmitterModelData connections = new TransmitterModelData();
            for (Direction side : Direction.values()) {
                connections.setConnectionData(side, side.getAxis() == Direction.Axis.X
                        ? ConnectionType.NORMAL : ConnectionType.NONE);
            }
            return new ModelDataMap.Builder().withInitial(TileEntityTransmitter.TRANSMITTER_PROPERTY, connections).build();
        }
    }
}
