package com.skyblockclient.mixin.galaxyhand;

import com.skyblockclient.features.galaxyhand.GalaxyHandFeature;
import com.skyblockclient.features.galaxyhand.GalaxyTag;
import com.skyblockclient.features.galaxyhand.GalaxyWhitelist;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({ItemInHandLayer.class})
public class ItemInHandLayerMixin {
   @ModifyVariable(
      method = {"submitArmWithItem"},
      at = {@At("HEAD")},
      argsOnly = true
   )
   private int galaxyhand$tagOwnHeldItem(int packedLight, @Local(argsOnly = true) ArmedEntityRenderState state, @Local(argsOnly = true) ItemStack stack) {
      if (!GalaxyHandFeature.INSTANCE.isEnabled() || GalaxyWhitelist.isWhitelisted(stack)) {
         return packedLight;
      } else {
         LocalPlayer player = Minecraft.getInstance().player;
         return player != null && state instanceof AvatarRenderState avatar && avatar.id == player.getId() ? GalaxyTag.tag(packedLight) : packedLight;
      }
   }
}
