package com.infinitystones.tensura.compat;

import net.neoforged.fml.ModList;

/** Gate for the optional Tensura integration: nothing outside compat.tensura may import Tensura or ManasCore. */
public final class TensuraCompat {
    private static Boolean loaded;
    public static boolean isLoaded() {
        if (loaded == null) loaded = ModList.get().isLoaded("tensura") && ModList.get().isLoaded("manascore_skill");
        return loaded;
    }
    private TensuraCompat() {}
}
