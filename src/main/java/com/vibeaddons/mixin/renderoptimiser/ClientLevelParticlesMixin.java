// Ported from quoi! 1.6.0 by jcnlk (https://github.com/jcnlk/quoi), GPL-3.0.
package com.vibeaddons.mixin.renderoptimiser;

import com.vibeaddons.features.renderoptimiser.RenderOptimiser;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelParticlesMixin {
   private static boolean vibe$hide(ParticleOptions p) {
      return RenderOptimiser.hideParticle(p.getType() == ParticleTypes.ENTITY_EFFECT);
   }

   @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", at = @At("HEAD"), cancellable = true)
   private void vibe$p1(ParticleOptions p, double x, double y, double z, double vx, double vy, double vz, CallbackInfo ci) {
      if (vibe$hide(p)) ci.cancel();
   }

   @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V", at = @At("HEAD"), cancellable = true)
   private void vibe$p2(ParticleOptions p, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, double vx, double vy, double vz, CallbackInfo ci) {
      if (vibe$hide(p)) ci.cancel();
   }

   @Inject(method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", at = @At("HEAD"), cancellable = true)
   private void vibe$p3(ParticleOptions p, double x, double y, double z, double vx, double vy, double vz, CallbackInfo ci) {
      if (vibe$hide(p)) ci.cancel();
   }

   @Inject(method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V", at = @At("HEAD"), cancellable = true)
   private void vibe$p4(ParticleOptions p, boolean overrideLimiter, double x, double y, double z, double vx, double vy, double vz, CallbackInfo ci) {
      if (vibe$hide(p)) ci.cancel();
   }
}
