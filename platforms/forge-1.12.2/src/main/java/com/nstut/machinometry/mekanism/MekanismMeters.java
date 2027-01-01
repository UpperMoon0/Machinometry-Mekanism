package com.nstut.machinometry.mekanism;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod(modid = MekanismMeters.ID, name = "Machinometry: Mekanism", version = "0.0.3",
        dependencies = "required-after:machinometry@[0.1.2,);required-after:mekanism@[1.12.2-9.8.3.390,)",
        acceptedMinecraftVersions = "[1.12.2]")
@Mod.EventBusSubscriber(modid = MekanismMeters.ID)
public final class MekanismMeters {
    static final String ID = "machinometry_mekanism";
    static final List<Block> BLOCKS = new ArrayList<>();

    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
        for (Dial dial : Dial.values()) {
            Block meter = dial.create().setRegistryName(ID, dial.path)
                    .setTranslationKey(ID + "." + dial.path);
            if (((com.nstut.machinometry.api.ProbeBlock) meter).primaryMode()) meter.setCreativeTab(CreativeTabs.REDSTONE);
            event.getRegistry().register(meter);
            BLOCKS.add(meter);
        }
    }
    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        for (Dial dial : Dial.values()) {
            Block block = BLOCKS.get(dial.ordinal());
            event.getRegistry().register(new MeterItem(block, dial).setRegistryName(block.getRegistryName()));
        }
    }
}
