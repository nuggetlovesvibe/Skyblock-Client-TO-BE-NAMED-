// Ported from quoi! 1.6.0 (Item Animations by Kyleen; quoi by jcnlk, https://github.com/jcnlk/quoi), GPL-3.0.
package com.vibeaddons.mixin.itemanimations;

import com.vibeaddons.features.itemanimations.ItemAnimations;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("RETURN"))
   private void vibe$thirdPersonSwing(Avatar avatar, AvatarRenderState state, float pt, CallbackInfo ci) {
      InteractionHand hand = avatar.swingingArm != null ? avatar.swingingArm : InteractionHand.MAIN_HAND;
      if (!ItemAnimations.isMap(avatar.getItemInHand(hand))) {
         state.attackTime = ItemAnimations.thirdPersonSwing(state.attackTime, state.id);
      }
   }
}
