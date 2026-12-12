package com.vibeaddons.mixin.breaksounds;

import com.vibeaddons.features.breaksounds.BreakSounds;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public class SoundManagerMixin {
   @Inject(method = "play", at = @At("HEAD"), cancellable = true)
   private void vibe$breakSound(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
      if (BreakSounds.intercept(sound)) {
         cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
      }
   }
}
