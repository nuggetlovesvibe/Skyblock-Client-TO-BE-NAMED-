package com.vibeaddons.mixin.customnames;

import com.vibeaddons.features.customnames.NameReplacer;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Name tags above players' heads. */
@Mixin(SubmitNodeCollection.class)
public class NameTagNamesMixin {
   @ModifyVariable(method = "submitNameTag", at = @At("HEAD"), argsOnly = true)
   private Component vibe$customNames(Component name) {
      return NameReplacer.replace(name);
   }
}
