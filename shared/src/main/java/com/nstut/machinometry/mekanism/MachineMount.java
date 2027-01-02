package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.History;
import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Provider;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.machine.TileEntityDigitalMiner;
import mekanism.common.tile.qio.TileEntityQIOExporter;
import mekanism.common.tile.qio.TileEntityQIOImporter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Keep dedicated service sockets clear. Configurable machine sides remain a player choice. */
class MachineMount extends ProbeBlock {
    private final Dial dial;

    public boolean acceptsTarget(net.minecraft.server.level.ServerLevel server, BlockPos pos, Direction face) {
        return Measurements.accepts(dial, server.getBlockEntity(pos));
    }

    @Override public Reading sampleTracked(net.minecraft.server.level.ServerLevel server, BlockPos pos,
                                            Direction face, History history) {
        return Measurements.read(dial, server.getBlockEntity(pos), history);
    }

    MachineMount(Dial dial, Instrument instrument, Provider provider, int interval) {
        super(instrument, provider, interval);
        this.dial = dial;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        BlockPos target = context.getClickedPos().relative(side.getOpposite());
        return reserved(context.getLevel(), target, side) ? null : super.getStateForPlacement(context);
    }

    static boolean reserved(Level level, BlockPos target, Direction side) {
        if (!level.hasChunkAt(target)) return true;
        Object tile = level.getBlockEntity(target);
        if (tile instanceof TileEntityBoundingBlock) {
            TileEntityBoundingBlock shell = (TileEntityBoundingBlock) tile;
            if (!level.hasChunkAt(shell.getMainPos())) return true;
            tile = Platform.controller(shell);
        }
        if (tile instanceof TileEntityDigitalMiner) {
            TileEntityDigitalMiner miner = (TileEntityDigitalMiner) tile;
            BlockPos center = miner.getBlockPos();
            Direction back = miner.getDirection().getOpposite();
            if (side == Direction.UP) return target.equals(center.above());
            if (side == Direction.DOWN) return target.equals(center);
            if (side == back) return target.equals(center.above().relative(back));
            return side.getAxis() != back.getAxis() && target.equals(center.relative(side));
        }
        if (tile instanceof TileEntityQIOImporter) return side == ((TileEntityQIOImporter) tile).getDirection().getOpposite();
        if (tile instanceof TileEntityQIOExporter) return side == ((TileEntityQIOExporter) tile).getDirection().getOpposite();
        return MekanismMeters.generators && Generators.reserved(tile, side);
    }
}
