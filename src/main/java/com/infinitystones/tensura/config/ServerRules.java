package com.infinitystones.tensura.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Server-side switches for the machines an admin may want to limit (infinity-server.toml in each world's serverconfig). */
public final class ServerRules {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue LAW_PYLON;
    public static final ModConfigSpec.IntValue LAW_MAX_RADIUS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LAW_DISABLED;
    public static final ModConfigSpec.BooleanValue TRANSMUTER;
    public static final ModConfigSpec.BooleanValue BIOME_PAINTER;
    public static final ModConfigSpec.IntValue BIOME_MAX_RADIUS;
    public static final ModConfigSpec.BooleanValue MATTER_PRINTER;
    public static final ModConfigSpec.BooleanValue BULWARK_ENABLED;
    public static final ModConfigSpec.IntValue BULWARK_MAX_RADIUS;
    public static final ModConfigSpec.BooleanValue BULWARK_ALLOW_TIER3;
    public static final ModConfigSpec.BooleanValue BULWARK_RESPECT_CLAIMS;

    static {
        var b = new ModConfigSpec.Builder();
        b.push("law_pylon");
        LAW_PYLON = b.comment("Law Pylons work at all").define("enabled", true);
        LAW_MAX_RADIUS = b.comment("Largest radius a Law Pylon may cover").defineInRange("max_radius", 64, 4, 128);
        LAW_DISABLED = b.comment("Laws nobody may pick, by id (flight, sanctuary, no_pvp, blindness...)")
                .defineListAllowEmpty("disabled_laws", List.of(), () -> "", o -> o instanceof String);
        b.pop();
        b.push("transmuter");
        TRANSMUTER = b.comment("Transmuters run their recipes").define("enabled", true);
        b.pop();
        b.push("biome_painter");
        BIOME_PAINTER = b.comment("Biome Painters paint at all").define("enabled", true);
        BIOME_MAX_RADIUS = b.comment("Largest radius a Biome Painter may paint").defineInRange("max_radius", 16, 4, 48);
        b.pop();
        b.push("matter_printer");
        MATTER_PRINTER = b.comment("Matter Printers print at all (the blocks they refuse: tag infinity:printer_blacklist)").define("enabled", true);
        b.pop();
        b.push("bulwark");
        BULWARK_ENABLED = b.comment("Fold Bulwark shields work at all").define("enabled", true);
        BULWARK_MAX_RADIUS = b.comment("Largest radius a Fold Bulwark may cover (blocks)").defineInRange("max_radius", 24, 8, 64);
        BULWARK_ALLOW_TIER3 = b.comment("Allow Tier 3 (unbreakable zone) on servers").define("allow_tier3", true);
        BULWARK_RESPECT_CLAIMS = b.comment("Bulwark only protects inside the owner's claims or unclaimed land").define("respect_claims", true);
        b.pop();
        SPEC = b.build();
    }

    /** Safe before the config is loaded (client screens, early ticks). */
    public static boolean lawAllowed(String id) {
        try { return LAW_PYLON.get() && !LAW_DISABLED.get().contains(id); } catch (IllegalStateException e) { return true; }
    }
    public static int maxRadius() {
        try { return LAW_MAX_RADIUS.get(); } catch (IllegalStateException e) { return 64; }
    }
    public static boolean transmuter() {
        try { return TRANSMUTER.get(); } catch (IllegalStateException e) { return true; }
    }

    public static boolean biomePainter() {
        try { return BIOME_PAINTER.get(); } catch (IllegalStateException e) { return true; }
    }
    public static int biomeMaxRadius() {
        try { return BIOME_MAX_RADIUS.get(); } catch (IllegalStateException e) { return 16; }
    }
    public static boolean matterPrinter() {
        try { return MATTER_PRINTER.get(); } catch (IllegalStateException e) { return true; }
    }

    public static boolean bulwarkEnabled() {
        try { return BULWARK_ENABLED.get(); } catch (IllegalStateException e) { return true; }
    }
    public static int bulwarkMaxRadius() {
        try { return BULWARK_MAX_RADIUS.get(); } catch (IllegalStateException e) { return 24; }
    }
    public static boolean bulwarkAllowTier3() {
        try { return BULWARK_ALLOW_TIER3.get(); } catch (IllegalStateException e) { return true; }
    }
    public static boolean bulwarkRespectClaims() {
        try { return BULWARK_RESPECT_CLAIMS.get(); } catch (IllegalStateException e) { return true; }
    }

    private ServerRules() {}
}
