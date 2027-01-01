package com.nstut.machinometry.mekanism;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MekanismMeters.ID)
public final class MekanismMeters {
    public static final String ID = "machinometry_mekanism";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);
    static boolean generators;

    public MekanismMeters(IEventBus bus) {
        generators = ModList.get().isLoaded("mekanismgenerators");
        for (Dial dial : Dial.values()) {
            if (dial.splitChemical()) continue;
            var block = BLOCKS.register(dial.path, dial::create);
            ITEMS.register(dial.path, () -> new MeterItem(block.get(), dial));
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(MekanismMeters::tab);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().toString().equals("minecraft:redstone_blocks")) {
            ITEMS.getEntries().forEach(item -> {
                    if (((com.nstut.machinometry.api.ProbeBlock) ((net.minecraft.world.item.BlockItem) item.get()).getBlock()).primaryMode()) event.accept(item.get());
                });
        }
    }
}
