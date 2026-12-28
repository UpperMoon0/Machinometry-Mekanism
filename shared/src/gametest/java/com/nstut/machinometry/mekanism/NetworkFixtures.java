package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class NetworkFixtures {
    private NetworkFixtures() {}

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
            helper.succeed();
        });
    }
}
