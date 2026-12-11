package com.vibeaddons.mixin.zoom;

import com.vibeaddons.features.zoom.Zoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: narrows the world FOV (the hand keeps its own FOV). */
@Mixin(Camera.class)
public class CameraFovMixin {
   @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
   private void vibe$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
      float fov = cir.getReturnValueF();
      float zoomed = Zoom.fov(fov);
      if (zoomed != fov) {
         cir.setReturnValue(zoomed);
      }
   }
}
