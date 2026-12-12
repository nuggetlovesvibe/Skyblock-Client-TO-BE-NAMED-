// Ported from quoi! by jcnlk (https://github.com/jcnlk/quoi), GPL-3.0.
package com.vibeaddons.features.abilityalert;

import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.util.ItemData;
import java.util.Locale;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Mining Ability Alert: a big title and a sound when your pickaxe ability is ready again. */
public final class MiningAbilityAlert extends Feature {
   public static final MiningAbilityAlert INSTANCE = new MiningAbilityAlert();

   private MiningAbilityAlert() {
      super("abilityalert", "Mining Ability Alert", "Title and sound when your mining ability is available again", Category.MINING, false);
   }

   @Override
   public String icon() {
      return "⛏";
   }

   @Override
   public int iconColor() {
      return 0xFFFFAA00;
   }

   @Override
   public void init() {
      ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
         if (overlay || !this.isEnabled()) {
            return;
         }
         String formatted = ItemData.formatted(message);
         if (!formatted.startsWith("§6") || !formatted.endsWith("§ais now available!")) {
            return;
         }
         String ability = message.getString().replace(" is now available!", "").trim();
         if (ability.isEmpty()) {
            return;
         }
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> {
            mc.gui.hud.setTimes(0, 50, 10);
            mc.gui.hud.setTitle(Component.literal("§6" + ability.toUpperCase(Locale.ROOT) + "!"));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5F, 1.0F));
         });
      });
   }
}
