package com.nstut.machinometry.mekanism;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

final class MeterItem extends BlockItem {
    private final Dial dial;

    MeterItem(Block block, Dial dial) {
        super(block, new Item.Properties());
        this.dial = dial;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) MeterHelp.append(dial, lines);
    }
}
