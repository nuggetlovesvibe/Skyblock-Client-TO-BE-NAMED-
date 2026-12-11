package com.vibeaddons.mixin.core;

import com.vibeaddons.core.util.ContainerHooks;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class GameModeContainerMixin {
   @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
   private void vibe$slotInput(int containerId, int slot, int button, ContainerInput input, Player player, CallbackInfo ci) {
      if (ContainerHooks.slotInput(slot, button, input)) {
         ci.cancel();
      }
   }
}
