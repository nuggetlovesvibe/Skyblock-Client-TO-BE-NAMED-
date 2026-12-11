// Ported from quoi! 1.6.0 by jcnlk (https://github.com/jcnlk/quoi), GPL-3.0.
package com.vibeaddons.mixin.renderoptimiser;

import com.vibeaddons.features.renderoptimiser.RenderOptimiser;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Font.PreparedTextBuilder.class)
public class PreparedTextBuilderMixin {
   @Inject(method = "getShadowColor", at = @At("HEAD"), cancellable = true)
   private void vibe$shadowColor(Style style, int color, CallbackInfoReturnable<Integer> cir) {
      if (!RenderOptimiser.textShadow(true)) {
         cir.setReturnValue(0);
      }
   }
}
