package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.History;
import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Provider;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.TileEntityDigitalMiner;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.util.EnumFacing;

/** Keep dedicated service sockets clear. Configurable machine sides remain a player choice. */
class MachineMount extends ProbeBlock {
    private final Dial dial;

    public boolean acceptsTarget(net.minecraft.world.WorldServer server, BlockPos pos, EnumFacing face) {
        return Measurements.accepts(dial, server.getTileEntity(pos));
    }

    @Override public Reading sampleTracked(net.minecraft.world.WorldServer server, BlockPos pos,
                                            EnumFacing face, History history) {
        return Measurements.read(dial, server.getTileEntity(pos), history);
    }

    MachineMount(Dial dial, Instrument instrument, Provider provider, int interval) {
        super(instrument, provider, interval);
        this.dial = dial;
    }

    @Override public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return !reserved(world, pos.offset(side.getOpposite()), side) && super.canPlaceBlockOnSide(world, pos, side);
    }

    static boolean reserved(World level, BlockPos target, EnumFacing side) {
        if (!level.isBlockLoaded(target)) return true;
        Object tile = level.getTileEntity(target);
        if (tile instanceof TileEntityBoundingBlock) {
            TileEntityBoundingBlock shell = (TileEntityBoundingBlock) tile;
            if (!level.isBlockLoaded(shell.getMainPos())) return true;
            tile = shell.getMainTile();
        }
        if (tile instanceof TileEntityDigitalMiner) {
            mekanism.common.tile.prefab.TileEntityBasicBlock miner = (mekanism.common.tile.prefab.TileEntityBasicBlock) tile;
            BlockPos center = miner.getPos();
            EnumFacing back = miner.facing.getOpposite();
            if (side == EnumFacing.UP) return target.equals(center.up());
            if (side == EnumFacing.DOWN) return target.equals(center);
            if (side == back) return target.equals(center.up().offset(back));
            return side.getAxis() != back.getAxis() && target.equals(center.offset(side));
        }
        return net.minecraftforge.fml.common.Loader.isModLoaded("mekanismgenerators") && Generators.reserved(tile, side);
    }
}
