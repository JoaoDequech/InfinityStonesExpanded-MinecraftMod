package com.infinitystones.tensura.compat.create.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveRenderer;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;

/**
 * Custom renderer for the Aether valve that replaces Create's copper pointer
 * with our own graphite/carmine textured pointer model.
 */
public class AetherValveRenderer extends FluidValveRenderer {

    private static final Field POINTER_FIELD;

    static {
        try {
            POINTER_FIELD = FluidValveBlockEntity.class.getDeclaredField("pointer");
            POINTER_FIELD.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new RuntimeException("Failed to find FluidValveBlockEntity.pointer field", e);
        }
    }

    public AetherValveRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(FluidValveBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (be.getLevel() != null && dev.engine_room.flywheel.api.visualization.VisualizationManager.supportsVisualization(be.getLevel()))
            return;

        // Render the kinetic shaft via parent
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);

        BlockState state = be.getBlockState();
        SuperByteBuffer pointerBuf = CachedBuffers.partial(SpacePartials.AETHER_VALVE_POINTER, state);
        if (pointerBuf == null) return;

        Direction facing = state.getValue(FluidValveBlock.FACING);

        LerpedFloat pointer;
        try {
            pointer = (LerpedFloat) POINTER_FIELD.get(be);
        } catch (IllegalAccessException e) {
            return;
        }

        float angle = Mth.lerp(pointer.getValue(partialTicks), 0f, -90f);
        Direction.Axis pipeAxis = FluidValveBlock.getPipeAxis(state);
        Direction.Axis rotationAxis = getRotationAxisOf(be);

        float extraRot = 0f;
        if (pipeAxis.isHorizontal() || (pipeAxis.isVertical() && rotationAxis == Direction.Axis.X)) {
            extraRot = 90f;
        }

        VertexConsumer vc = buffer.getBuffer(RenderType.solid());
        pointerBuf
                .center()
                .rotateYDegrees(AngleHelper.horizontalAngle(facing))
                .rotateXDegrees(facing == Direction.UP ? 0f : (facing == Direction.DOWN ? 180f : 90f))
                .rotateYDegrees(extraRot + angle)
                .uncenter()
                .light(light)
                .renderInto(ms, vc);
    }
}