package com.nstut.machinometry.mekanism;

import java.util.List;
import mekanism.client.MekKeyHandler;
import mekanism.client.MekanismKeyHandler;
import net.minecraft.block.Block;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

final class MeterItem extends ItemBlock {
    private static final String PREFIX = "tooltip.machinometry_mekanism.";
    private final Dial dial;

    MeterItem(Block block, Dial dial) {
        super(block);
        this.dial = dial;
    }

    @SideOnly(Side.CLIENT)
    @Override public void addInformation(ItemStack stack, World world, List<String> lines, ITooltipFlag flag) {
        super.addInformation(stack, world, lines, flag);
        if (!Loader.isModLoaded("mekanismgenerators")) {
            switch (dial) {
                case GENERATOR_OUTPUT:
                case FUSION_PLASMA:
                case FUSION_INJECTION:
                case CHEMICAL_PRODUCTION:
                case CHEMICAL_CONSUMPTION:
                case TURBINE_ROTATION:
                case TURBINE_PRODUCTION:
                    lines.add(TextFormatting.GOLD + I18n.format(PREFIX + "missing"));
                    break;
                default:
                    break;
            }
        }
        // Mekanism 9 uses Sneak + Mode Switch instead of a separate description binding.
        if (!MekKeyHandler.getIsKeyPressed(MekanismKeyHandler.sneakKey)) {
            String sneak = GameSettings.getKeyDisplayString(MekanismKeyHandler.sneakKey.getKeyCode());
            String mode = GameSettings.getKeyDisplayString(MekanismKeyHandler.modeSwitchKey.getKeyCode());
            lines.add(TextFormatting.GRAY + I18n.format(PREFIX + "details", TextFormatting.BLUE + sneak + TextFormatting.GRAY));
            lines.add(TextFormatting.GRAY + I18n.format(PREFIX + "description",
                    TextFormatting.AQUA + sneak + TextFormatting.GRAY, TextFormatting.AQUA + mode + TextFormatting.GRAY));
        } else if (MekKeyHandler.getIsKeyPressed(MekanismKeyHandler.modeSwitchKey)) {
            lines.add(I18n.format(PREFIX + dial.path + ".description"));
        } else {
            lines.add(TextFormatting.AQUA + I18n.format(PREFIX + dial.path + ".mount"));
            lines.add(I18n.format(PREFIX + "unit", dial.unit));
            lines.add(TextFormatting.GRAY + I18n.format(PREFIX + "alarm"));
        }
    }
}
