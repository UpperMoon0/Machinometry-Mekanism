package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Reading;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class NetworkFixtures {
    private NetworkFixtures() {}

    static abstract class Branches extends BranchSmoke<BlockPos> {
        private final GameTestHelper helper;
        private final Block pipe;
        private final Block sensor;

        Branches(GameTestHelper helper, Block pipe, Block sensor) {
            this.helper = helper;
            this.pipe = pipe;
            this.sensor = sensor;
        }

        final void run() {
            for (int tick = 1; tick <= END; tick++) {
                int step = tick;
                helper.runAfterDelay(step, () -> tick(step));
            }
            helper.runAfterDelay(END + 1, helper::succeed);
        }

        @Override BlockPos at(int x, int y, int z) { return new BlockPos(4 + x, 3 + y, 4 + z); }
        @Override void transmitter(BlockPos pos) { helper.setBlock(pos, pipe); }
        @Override void meter(BlockPos pos) { helper.setBlock(pos, sensor); }
        @Override void remove(BlockPos pos) { helper.setBlock(pos, Blocks.AIR); }
        @Override Reading reading(BlockPos pos) { return ((ProbeBlockEntity) helper.getBlockEntity(pos)).reading(); }
        @Override NetworkMount.Clamp clamp(BlockPos pos) { return helper.getBlockState(pos).getValue(NetworkMount.CLAMP); }
        @Override Object network(BlockPos pos) {
            return ((TileEntityTransmitter) helper.getBlockEntity(pos)).getTransmitter().getTransmitterNetwork();
        }
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.tryParse(id)).orElseThrow();
    }

    static void cable(GameTestHelper helper) {
        new Branches(helper, block("mekanism:basic_universal_cable"), block("machinometry_mekanism:cable_flow")) {
            @Override void receiver(BlockPos pos) {
                helper.setBlock(pos, block("mekanism:basic_energy_cube"));
                var receiver = (TileEntityEnergyCube) helper.getBlockEntity(pos);
                var side = pos.getX() < at(0, 0, 0).getX() ? Direction.EAST : Direction.WEST;
                var input = RelativeSide.fromDirections(receiver.getDirection(), side);
                receiver.getConfig().getConfig(TransmissionType.ENERGY).setDataType(DataType.INPUT, input);
                receiver.getConfig().sideChanged(TransmissionType.ENERGY, input);
            }

            @Override long stored(BlockPos pos) {
                var cube = (TileEntityEnergyCube) helper.getBlockEntity(pos);
                return new java.math.BigDecimal(String.valueOf(cube.getEnergyContainer().getEnergy())).longValueExact();
            }

            @Override void supply(BlockPos pos, int amount) {
                var cable = ((TileEntityUniversalCable) helper.getBlockEntity(pos)).getTransmitter();
                ChemicalTest.supplyCable(cable.getTransmitterNetwork(), amount);
            }
        }.run();
    }

    static void check(GameTestHelper helper, Block transmitter, Block sensor) {
        BlockPos target = new BlockPos(3, 3, 3);
        BlockPos first = target.north();
        BlockPos second = target.south();
        helper.setBlock(target.west(), transmitter);
        helper.setBlock(target, transmitter);
        helper.setBlock(target.east(), transmitter);
        helper.setBlock(first, sensor);
        helper.setBlock(second, sensor.defaultBlockState().setValue(ProbeBlock.FACING, Direction.SOUTH));
        var tile = (TileEntityTransmitter) helper.getBlockEntity(target);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(tile.getTransmitter().getAllCurrentConnections() == 48, "Probes changed native ports");
            helper.assertTrue(helper.getBlockState(first).getValue(NetworkMount.CLAMP) == NetworkMount.Clamp.X,
                    "Expected one east-west collar");
            helper.assertTrue(helper.getBlockState(second).getValue(NetworkMount.CLAMP) == NetworkMount.Clamp.NONE,
                    "Duplicate collar");
            helper.setBlock(target.above(), transmitter);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(helper.getBlockState(first).getValue(NetworkMount.CLAMP) == NetworkMount.Clamp.NONE,
                    "Collar intersects branch");
            helper.assertTrue(tile.getTransmitter().getAllCurrentConnections() == 50, "Branch did not join");
            helper.setBlock(first, Blocks.AIR);
            helper.setBlock(target.above(), Blocks.AIR);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(helper.getBlockState(second).getValue(NetworkMount.CLAMP) == NetworkMount.Clamp.X,
                    "Remaining probe failed to reclaim collar");
            helper.assertTrue(helper.getBlockEntity(target) == tile, "Transmitter replaced");
            helper.setBlock(target, Blocks.AIR);
        });
        helper.runAfterDelay(80, () -> {
            var probe = (ProbeBlockEntity) helper.getBlockEntity(second);
            helper.assertTrue(!probe.reading().available(), "Removed emitter retained reading");
            helper.assertTrue(helper.getBlockState(second).getValue(NetworkMount.CLAMP) == NetworkMount.Clamp.NONE,
                    "Collar suspended over missing transmitter");
            helper.setBlock(target, transmitter);
        });
        helper.runAfterDelay(105, () -> {
            var probe = (ProbeBlockEntity) helper.getBlockEntity(second);
            helper.assertTrue(probe.reading().available() && probe.reading().value().signum() == 0,
                    "Replacement should be connected and idle");
            helper.assertTrue(helper.getBlockState(second).getValue(NetworkMount.CLAMP) == NetworkMount.Clamp.X,
                    "Replacement failed to receive collar");
            helper.succeed();
        });
    }
}
