package com.vibeaddons.mixin.core;

import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class AuditCanaryMixin {
   @Inject(method = "thisMethodDoesNotExist", at = @At("HEAD"))
   private void vibe$canary(CallbackInfo ci) {
   }
}
