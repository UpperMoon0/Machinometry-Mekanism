package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanismMeters.ID)
@PrefixGameTestTemplate(false)
public final class FactoryBenchmark {
    // One growing layout keeps previously placed machines ticking between stages.
    @GameTest(template = "factory", timeoutTicks = 650)
    public static void tankFarm(GameTestHelper helper) {
        load(helper, 0, 10);
        helper.runAfterDelay(160, () -> load(helper, 10, 100));
        helper.runAfterDelay(320, () -> load(helper, 100, 1000));
        helper.runAfterDelay(480, helper::succeed);
    }

    private static BlockPos target(int i) {
        return new BlockPos(1 + i % 32, 1, 1 + i / 32);
    }

    private static void load(GameTestHelper helper, int previous, int count) {
        var tank = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_chemical_tank"));
        var gauge = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("machinometry_mekanism:chemical_tank"))
                .defaultBlockState().setValue(ProbeBlock.FACING, Direction.UP);
        for (int i = previous; i < count; i++) {
            helper.setBlock(target(i), tank);
            helper.setBlock(target(i).above(), gauge);
        }
        helper.runAfterDelay(150, () -> {
            var server = helper.getLevel().getServer();
            var samples = server.getTickTimesNanos().clone();
            Arrays.sort(samples);
            long heap = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
            for (int i = 0; i < count; i++) {
                var probe = (ProbeBlockEntity) helper.getBlockEntity(target(i).above());
                helper.assertTrue(probe.reading().available(), "Unloaded or inactive instrument " + i);
            }
            System.out.printf(java.util.Locale.ROOT,
                    "Machinometry tanks=%d server_mean_ms=%.4f server_p95_ms=%.4f heap_bytes=%d%n",
                    count, Arrays.stream(samples).average().orElseThrow() / 1e6,
                    samples[(samples.length * 95 - 1) / 100] / 1e6, heap);
        });
    }
}
