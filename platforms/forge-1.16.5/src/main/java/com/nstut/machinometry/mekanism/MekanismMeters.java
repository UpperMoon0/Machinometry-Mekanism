package com.nstut.machinometry.mekanism;

import net.minecraft.block.Block;
import net.minecraft.item.*;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(MekanismMeters.ID)
public final class MekanismMeters {
    public static final String ID = "machinometry_mekanism";
    static boolean generators;

    public MekanismMeters() {
        generators = ModList.get().isLoaded("mekanismgenerators");
        DeferredRegister<Block> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
        DeferredRegister<Item> items = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
        for (Dial dial : Dial.values()) {
            net.minecraftforge.fml.RegistryObject<Block> block = blocks.register(dial.path, dial::create);
            items.register(dial.path, () -> new BlockItem(block.get(), new Item.Properties().tab(ItemGroup.TAB_REDSTONE)));
        }
        blocks.register(FMLJavaModLoadingContext.get().getModEventBus());
        items.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
