package com.nstut.machinometry.mekanism;

import java.util.List;
import mekanism.api.text.EnumColor;
import mekanism.client.key.MekKeyHandler;
import mekanism.client.key.MekanismKeyHandler;
import mekanism.common.MekanismLang;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/** Loaded only on the physical client. Use Mekanism's bindings, including any modifiers. */
final class MeterHelp {
    private static final String PREFIX = "tooltip.machinometry_mekanism.";

    private MeterHelp() {}

    static void append(Dial dial, List<ITextComponent> lines) {
        if (!MekanismMeters.generators && requiresGenerators(dial)) {
            lines.add(new TranslationTextComponent(PREFIX + "missing").withStyle(TextFormatting.GOLD));
        }
        if (MekKeyHandler.isKeyPressed(MekanismKeyHandler.descriptionKey)) {
            lines.add(new TranslationTextComponent(PREFIX + dial.path + ".description"));
        } else if (MekKeyHandler.isKeyPressed(MekanismKeyHandler.detailsKey)) {
            lines.add(new TranslationTextComponent(PREFIX + dial.path + ".mount").withStyle(TextFormatting.AQUA));
            lines.add(new TranslationTextComponent(PREFIX + "unit", dial.unit));
            lines.add(new TranslationTextComponent(PREFIX + "alarm").withStyle(TextFormatting.GRAY));
        } else {
            lines.add(MekanismLang.HOLD_FOR_DETAILS.translateColored(EnumColor.GRAY, EnumColor.INDIGO,
                    MekanismKeyHandler.detailsKey.getTranslatedKeyMessage()));
            lines.add(MekanismLang.HOLD_FOR_DESCRIPTION.translateColored(EnumColor.GRAY, EnumColor.AQUA,
                    MekanismKeyHandler.descriptionKey.getTranslatedKeyMessage()));
        }
    }

    private static boolean requiresGenerators(Dial dial) {
        switch (dial) {
            case GENERATOR_OUTPUT:
            case FISSION_TEMPERATURE:
            case FISSION_BURN:
            case FISSION_DAMAGE:
            case COOLANT_LEVEL:
            case COOLANT_HEATING:
            case NUCLEAR_WASTE:
            case FUSION_PLASMA:
            case FUSION_INJECTION:
            case TURBINE_ROTATION:
            case TURBINE_PRODUCTION:
                return true;
            default:
                return false;
        }
    }
}
