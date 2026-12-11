package com.vibeaddons.mixin.darkmode;

import com.vibeaddons.features.darkmode.DarkMode;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudDarkModeMixin {
   @Inject(method = "extractRenderState", at = @At("HEAD"))
   private void vibe$darkPre(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
      DarkMode.draw(g, false);
   }

   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void vibe$darkPost(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
      DarkMode.draw(g, true);
   }
}
