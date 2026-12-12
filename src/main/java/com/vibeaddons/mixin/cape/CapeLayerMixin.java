package com.vibeaddons.mixin.cape;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vibeaddons.features.cape.CapeFeature;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the vanilla/Minecraft cape on players wearing a Vibe cape. */
@Mixin(CapeLayer.class)
public class CapeLayerMixin {
   @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"), cancellable = true)
   private void vibe$hideVanillaCape(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state, float yRot, float xRot, CallbackInfo ci) {
      if (!com.vibeaddons.features.cape.WaveyCapesCompat.active() && CapeFeature.INSTANCE.hasCape(state)) {
         ci.cancel();
      }
   }

   /** Keeps the Galaxy whole-body effect off vanilla capes unless "Galaxy on cape" is on. */
   @ModifyVariable(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"), argsOnly = true)
   private int vibe$noGalaxyCape(int light) {
      return com.vibeaddons.features.galaxyhand.GalaxyTag.cape(light);
   }
}
