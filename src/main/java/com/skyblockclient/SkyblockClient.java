package com.skyblockclient;

import com.skyblockclient.core.FeatureManager;
import com.skyblockclient.core.SbcCommand;
import com.skyblockclient.features.galaxyhand.GalaxyHandFeature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class SkyblockClient implements ClientModInitializer {
   public static final String MOD_ID = "skyblockclient";
   public static final String NAME = "Skyblock Client";

   /** Shared Controls category for every feature's key bindings. */
   public static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(id("main"));

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath(MOD_ID, path);
   }

   public static String version() {
      return FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
   }

   @Override
   public void onInitializeClient() {
      // Register every feature here. Each one lives in its own package under features/.
      FeatureManager.register(GalaxyHandFeature.INSTANCE);

      FeatureManager.init();
      SbcCommand.register();
   }
}
