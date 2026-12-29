package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.Provider;
import mekanism.api.transmitters.TransmissionType;
import mekanism.common.tile.transmitter.TileEntitySidedPipe;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Keep six legacy metadata values and derive the split collar at render time. */
final class NetworkMount extends MachineMount {
    enum Clamp implements IStringSerializable {
        NONE, X, Y, Z;
        @Override public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final PropertyEnum<Clamp> CLAMP = PropertyEnum.create("clamp", Clamp.class);
    private final boolean tube;

    NetworkMount(Dial dial, Instrument instrument, Provider provider, boolean tube, int interval) {
        super(dial, instrument, provider, interval);
        this.tube = tube;
        setDefaultState(getDefaultState().withProperty(CLAMP, Clamp.NONE));
    }

    @Override protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, CLAMP);
    }

    @Override public IBlockState getActualState(IBlockState state, IBlockAccess level, BlockPos pos) {
        if (OffsetCheck.bound(level.getTileEntity(pos))) return state;
        EnumFacing face = state.getValue(FACING);
        BlockPos target = pos.offset(face.getOpposite());
        if (level instanceof World && !((World) level).isBlockLoaded(target)) return state;
        Object tile = level.getTileEntity(target);
        if (!(tile instanceof TileEntitySidedPipe)) return state;
        TileEntitySidedPipe pipe = (TileEntitySidedPipe) tile;
        if (pipe.getTransmissionType() != (tube ? TransmissionType.GAS : TransmissionType.ENERGY)) return state;
        int connections = pipe.getAllCurrentConnections();
        Clamp axis = connections == 3 ? Clamp.Y : connections == 12 ? Clamp.Z : connections == 48 ? Clamp.X : Clamp.NONE;
        if (axis == Clamp.NONE || face.getAxis().name().equals(axis.name())) return state;
        for (EnumFacing side : EnumFacing.values()) {
            if (side == face) break;
            if (side.getAxis().name().equals(axis.name())) continue;
            BlockPos other = target.offset(side);
            if (level instanceof World && !((World) level).isBlockLoaded(other)) continue;
            IBlockState peer = level.getBlockState(other);
            if (peer.getBlock() instanceof NetworkMount && ((NetworkMount) peer.getBlock()).tube == tube
                    && peer.getValue(FACING) == side && !OffsetCheck.bound(level.getTileEntity(other))) return state;
        }
        return state.withProperty(CLAMP, axis);
    }
}
