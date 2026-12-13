package com.infinitystones.tensura.mixin.port;

import com.infinitystones.tensura.skill.ability.extra.soul.AstralState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Astral Projection: the soul passes through walls (user 13/12). Player#tick resets noPhysics to isSpectator() first. */
@Mixin(Player.class)
public abstract class PlayerAstralMixin {
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;noPhysics:Z", opcode = org.objectweb.asm.Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void infinity$astral(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (AstralState.is(self)) { ((Entity) self).noPhysics = true; self.setOnGround(false); }
    }
}
