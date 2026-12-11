package com.vibeaddons.features.kippyhat;

import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

public final class KippyHatFeature extends Feature {
   public static final KippyHatFeature INSTANCE = new KippyHatFeature();

   private KippyHatFeature() {
      super("kippy_hat", "Kippy Hat", "Puts a woven straw hat on your head (F5 only, only you see it).", Category.VISUAL, true);
   }

   public void init() {
      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(var0, var1, var2, var3) -> {
         if (var1 instanceof AvatarRenderer var4) {
            var2.register(new KippyHatLayer(var4));
         }
      });
   }

   public String icon() {
      return "▲";
   }

   public int iconColor() {
      return -2576286;
   }
}
