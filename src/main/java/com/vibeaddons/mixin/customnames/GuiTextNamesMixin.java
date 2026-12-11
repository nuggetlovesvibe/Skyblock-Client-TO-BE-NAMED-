package com.vibeaddons.mixin.customnames;

import com.vibeaddons.features.customnames.NameReplacer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Chat, tab list, scoreboard and menus all draw through this method. */
@Mixin(GuiGraphicsExtractor.class)
public class GuiTextNamesMixin {
   @ModifyVariable(
      method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
      at = @At("HEAD"),
      argsOnly = true
   )
   private FormattedCharSequence vibe$customNames(FormattedCharSequence text) {
      return NameReplacer.replace(text);
   }
}
