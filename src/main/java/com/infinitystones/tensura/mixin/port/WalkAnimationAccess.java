package com.infinitystones.tensura.mixin.port;

import net.minecraft.world.entity.WalkAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the flight pose hold the walk swing still while a flyer is drawn (restored right after). */
@Mixin(WalkAnimationState.class)
public interface WalkAnimationAccess {
    @Accessor("speedOld") float infinity$speedOld();
    @Accessor("speedOld") void infinity$setSpeedOld(float v);
    @Accessor("speed") float infinity$speed();
    @Accessor("speed") void infinity$setSpeed(float v);
}
