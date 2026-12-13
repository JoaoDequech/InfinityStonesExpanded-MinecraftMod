package com.infinitystones.tensura.compat.create.time;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

/** Scroll divider options for the Temporal Chime pulse interval. */
public enum ChimeDivider implements INamedIconOptions {
    X1(AllIcons.I_REFRESH, 1),
    X2(AllIcons.I_ROTATE_CCW, 2),
    X4(AllIcons.I_CONFIG_LOCKED, 4),
    X8(AllIcons.I_TARGET, 8);

    final AllIcons icon;
    public final int multiplier;

    ChimeDivider(AllIcons icon, int multiplier) {
        this.icon = icon;
        this.multiplier = multiplier;
    }

    @Override public AllIcons getIcon() { return icon; }
    @Override public String getTranslationKey() { return "infinity.chime.divider." + name().toLowerCase(java.util.Locale.ROOT); }
}