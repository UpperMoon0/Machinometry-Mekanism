package com.nstut.machinometry.mekanism;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

final class MeterItem extends BlockItem {
    private final Dial dial;

    MeterItem(Block block, Dial dial) {
        super(block, ((com.nstut.machinometry.api.ProbeBlock) block).primaryMode() ? new Item.Properties().tab(ItemGroup.TAB_REDSTONE) : new Item.Properties());
        this.dial = dial;
    }

    @OnlyIn(Dist.CLIENT)
    @Override public void appendHoverText(ItemStack stack, World world, List<ITextComponent> lines, ITooltipFlag flag) {
        super.appendHoverText(stack, world, lines, flag);
        MeterHelp.append(dial, lines);
    }
}
