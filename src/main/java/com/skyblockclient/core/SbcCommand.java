package com.skyblockclient.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.skyblockclient.SkyblockClient;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

/** /sbc lists features, /sbc toggle &lt;id&gt; flips one. Stand-in until the main menu exists. */
public final class SbcCommand {
   private SbcCommand() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
         ClientCommands.literal("sbc")
            .executes(ctx -> list(ctx.getSource()))
            .then(ClientCommands.literal("toggle")
               .then(ClientCommands.argument("feature", StringArgumentType.word())
                  .suggests((ctx, b) -> {
                     FeatureManager.all().forEach(f -> b.suggest(f.id));
                     return b.buildFuture();
                  })
                  .executes(ctx -> toggle(ctx.getSource(), StringArgumentType.getString(ctx, "feature")))))));
   }

   private static int list(FabricClientCommandSource src) {
      src.sendFeedback(Component.literal("§d" + SkyblockClient.NAME + " §7V" + SkyblockClient.version()));
      for (Category c : Category.values()) {
         var features = FeatureManager.in(c);
         if (features.isEmpty()) {
            continue;
         }
         src.sendFeedback(Component.literal("§5" + c.displayName));
         for (Feature f : features) {
            src.sendFeedback(Component.literal((f.isEnabled() ? " §a● " : " §c○ ") + "§f" + f.name + " §8(" + f.id + ") §7" + f.description));
         }
      }
      return 1;
   }

   private static int toggle(FabricClientCommandSource src, String id) {
      var feature = FeatureManager.byId(id);
      if (feature.isEmpty()) {
         src.sendError(Component.literal("Unknown feature: " + id));
         return 0;
      }
      Feature f = feature.get();
      f.setEnabled(!f.isEnabled());
      src.sendFeedback(Component.literal("§d" + f.name + (f.isEnabled() ? " §aenabled" : " §cdisabled")));
      return 1;
   }
}
