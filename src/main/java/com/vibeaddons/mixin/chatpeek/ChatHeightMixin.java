package com.vibeaddons.mixin.chatpeek;

import com.vibeaddons.features.chatpeek.ChatPeek;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chat Peek: while peeking the chat grows to the top of the screen, so you see as far back as fits. */
@Mixin(ChatComponent.class)
public class ChatHeightMixin {
   @Inject(method = "getHeight()I", at = @At("RETURN"), cancellable = true)
   private void vibe$fullHeight(CallbackInfoReturnable<Integer> cir) {
      if (ChatPeek.peeking() && ChatPeek.fullHeight()) {
         Minecraft mc = Minecraft.getInstance();
         double scale = Math.max(0.1, mc.options.chatScale().get());
         int full = (int)Math.floor((mc.getWindow().getGuiScaledHeight() - 52) / scale);
         cir.setReturnValue(Math.max(cir.getReturnValue(), full));
      }
   }
}
