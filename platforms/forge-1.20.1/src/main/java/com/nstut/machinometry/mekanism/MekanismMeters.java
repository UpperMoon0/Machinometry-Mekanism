package com.nstut.machinometry.mekanism;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;

@Mod(MekanismMeters.ID)
public final class MekanismMeters {
    public static final String ID = "machinometry_mekanism";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);
    static boolean generators;

    public MekanismMeters() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        generators = ModList.get().isLoaded("mekanismgenerators");
        for (Dial dial : Dial.values()) {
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
