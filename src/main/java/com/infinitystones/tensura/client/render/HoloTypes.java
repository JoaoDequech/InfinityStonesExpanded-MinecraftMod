package com.infinitystones.tensura.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Render types for see-through holograms. DEPTH writes only depth with the vanilla entity shader (shader packs map it
 * like any entity): drawn right before the coloured pass, it leaves only the outermost surface to be coloured, so a
 * model built from many overlapping boxes reads as one clean shell instead of a stack of inner faces.
 */
public final class HoloTypes extends RenderType {
    private HoloTypes(String n, VertexFormat f, VertexFormat.Mode m, int s, boolean a, boolean b, Runnable x, Runnable y) { super(n, f, m, s, a, b, x, y); }

    public static RenderType depth(ResourceLocation tex) {
        return create("infinity_holo_depth", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
                        .setTextureState(new TextureStateShard(tex, false, false))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .setWriteMaskState(DEPTH_WRITE)
                        .createCompositeState(false));
    }
}
