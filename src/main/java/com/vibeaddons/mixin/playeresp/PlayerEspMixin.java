package com.vibeaddons.mixin.playeresp;

import com.vibeaddons.features.playeresp.PlayerEspFeature;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public class PlayerEspMixin {
   @Inject(
      method = {"isCurrentlyGlowing"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vibe$espGlow(CallbackInfoReturnable<Boolean> var1) {
      if (PlayerEspFeature.shouldOutline((Entity)(Object)this)) {
         var1.setReturnValue(true);
      }
   }

   @Inject(
      method = {"getTeamColor"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void vibe$espColour(CallbackInfoReturnable<Integer> var1) {
      if (PlayerEspFeature.shouldOutline((Entity)(Object)this)) {
         var1.setReturnValue(PlayerEspFeature.colour());
      }
   }
}
