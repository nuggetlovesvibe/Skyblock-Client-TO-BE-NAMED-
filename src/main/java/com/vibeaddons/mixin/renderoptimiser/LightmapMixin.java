// Ported from quoi! 1.6.0 by jcnlk (https://github.com/jcnlk/quoi), GPL-3.0.
package com.vibeaddons.mixin.renderoptimiser;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vibeaddons.features.renderoptimiser.RenderOptimiser;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(LightmapRenderStateExtractor.class)
public class LightmapMixin {
   @ModifyExpressionValue(
      method = "extract",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;vector3fFromRGB24(I)Lorg/joml/Vector3f;"),
      slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/world/attribute/EnvironmentAttributes;AMBIENT_LIGHT_COLOR:Lnet/minecraft/world/attribute/EnvironmentAttribute;"))
   )
   private Vector3f vibe$fullBright(Vector3f original) {
      return RenderOptimiser.should(RenderOptimiser.c().fullBright) ? new Vector3f(15.0F) : original;
   }
}
