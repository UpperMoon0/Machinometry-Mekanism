package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.Provider;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The collar is decorative. Keep the transmitter and all of its capabilities in its own cell. */
final class NetworkMount extends MachineMount {
    enum Clamp implements StringRepresentable {
        NONE, X, Y, Z;
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final EnumProperty<Clamp> CLAMP = EnumProperty.create("clamp", Clamp.class);
    private static final Direction[] SIDES = Direction.values();
    private final boolean tube;

    NetworkMount(Dial dial, Instrument instrument, Provider provider, boolean tube, int interval) {
        super(dial, instrument, provider, interval);
        this.tube = tube;
        registerDefaultState(defaultBlockState().setValue(CLAMP, Clamp.NONE));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CLAMP);
    }

    @Override public void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && old.getBlock() != this) level.scheduleTick(pos, this, 1);
    }

    // A transmitter can change connections without changing its blockstate. Check the
    // six local connection bits only, without walking the network or loading chunks.
    public void onFirstSample(ServerLevel level, BlockPos pos) {
        level.scheduleTick(pos, this, 1 + Math.floorMod(pos.hashCode(), 10));
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Clamp next = fit(level, pos, state.getValue(FACING));
        if (next != state.getValue(CLAMP)) level.setBlock(pos, state.setValue(CLAMP, next), 2);
        level.scheduleTick(pos, this, 10);
    }

    private Clamp fit(ServerLevel level, BlockPos pos, Direction face) {
        if (OffsetCheck.bound(level.getBlockEntity(pos))) return Clamp.NONE;
        BlockPos target = pos.relative(face.getOpposite());
        if (!level.hasChunkAt(target)) return Clamp.NONE;
        Object tile = level.getBlockEntity(target);
        int connections;
        if (tube && tile instanceof TileEntityPressurizedTube) {
            connections = ((TileEntityPressurizedTube) tile).getTransmitter().getAllCurrentConnections();
        } else if (!tube && tile instanceof TileEntityUniversalCable) {
            connections = ((TileEntityUniversalCable) tile).getTransmitter().getAllCurrentConnections();
        } else return Clamp.NONE;
        // Only straight opposite pairs fit through the opening. Bends and branches
        // retain the flat pickup. Two radial probes share a single physical collar.
        Clamp axis = connections == 3 ? Clamp.Y : connections == 12 ? Clamp.Z : connections == 48 ? Clamp.X : Clamp.NONE;
        if (axis == Clamp.NONE || face.getAxis().name().equals(axis.name())) return Clamp.NONE;
        for (Direction side : SIDES) {
            if (side == face) break;
            if (side.getAxis().name().equals(axis.name())) continue;
            BlockPos other = target.relative(side);
            if (!level.hasChunkAt(other)) continue;
            BlockState peer = level.getBlockState(other);
            if (peer.getBlock() instanceof NetworkMount && ((NetworkMount) peer.getBlock()).tube == tube
                    && peer.getValue(FACING) == side && !OffsetCheck.bound(level.getBlockEntity(other))) return Clamp.NONE;
        }
        return axis;
    }
}
