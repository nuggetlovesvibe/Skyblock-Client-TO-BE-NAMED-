package com.vibeaddons.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.vibeaddons.VibeAddons;
import com.vibeaddons.core.ui.Draw;
import com.vibeaddons.core.update.Updater;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

/** /vibe opens the menu, /vibe list lists features, /vibe toggle &lt;id&gt; flips one, /vibe update checks for / installs updates. Stand-in until the main menu exists. */
public final class VibeCommand {
   private VibeCommand() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
         ClientCommands.literal("vibe")
            .executes(ctx -> {
               VibeAddons.requestOpenMenu();
               return 1;
            })
            .then(ClientCommands.literal("list").executes(ctx -> list(ctx.getSource())))
            .then(ClientCommands.literal("update").executes(ctx -> update(ctx.getSource())))
            .then(ClientCommands.literal("toggle")
               .then(ClientCommands.argument("feature", StringArgumentType.word())
                  .suggests((ctx, b) -> {
                     FeatureManager.all().forEach(f -> b.suggest(f.id));
                     return b.buildFuture();
                  })
                  .executes(ctx -> toggle(ctx.getSource(), StringArgumentType.getString(ctx, "feature")))))));
   }

   private static int list(FabricClientCommandSource src) {
      src.sendFeedback(t("§d" + VibeAddons.NAME + " §7V" + VibeAddons.version()));
      for (Category c : Category.values()) {
         var features = FeatureManager.in(c);
         if (features.isEmpty()) {
            continue;
         }
         src.sendFeedback(t("§5" + c.displayName));
         for (Feature f : features) {
            src.sendFeedback(t((f.isEnabled() ? " §a● " : " §c○ ") + "§f" + f.name + " §8(" + f.id + ") §7" + f.description));
         }
      }
      return 1;
   }

   /** Chat text in Title Case. */
   private static Component t(String s) {
      return Component.literal(Draw.title(s));
   }

   private static int update(FabricClientCommandSource src) {
      switch (Updater.state()) {
         case AVAILABLE -> {
            Updater.downloadAndInstallAsync();
            src.sendFeedback(t("§dDownloading V" + Updater.latestVersion() + "..."));
         }
         case READY -> Updater.restartNow();
         case CHECKING, DOWNLOADING -> src.sendFeedback(t("§7Busy, try again in a moment"));
         default -> {
            Updater.checkAsync();
            src.sendFeedback(t("§7Checking for updates... run /vibe update again to install"));
         }
      }
      return 1;
   }

   private static int toggle(FabricClientCommandSource src, String id) {
      var feature = FeatureManager.byId(id);
      if (feature.isEmpty()) {
         src.sendError(t("Unknown feature: " + id));
         return 0;
      }
      Feature f = feature.get();
      f.setEnabled(!f.isEnabled());
      src.sendFeedback(t("§d" + f.name + (f.isEnabled() ? " §aenabled" : " §cdisabled")));
      return 1;
   }
}
