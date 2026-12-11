package com.skyblockclient.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Stores which features are on, in config/skyblockclient/features.json. */
public final class FeatureConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static FeatureConfig instance;
   private final Map<String, Boolean> enabled = new LinkedHashMap<>();

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("skyblockclient");
   }

   private static Path file() {
      return dir().resolve("features.json");
   }

   public static FeatureConfig get() {
      if (instance == null) {
         instance = new FeatureConfig();
         try {
            if (Files.exists(file())) {
               Map<String, Boolean> m = GSON.fromJson(Files.readString(file()), new TypeToken<Map<String, Boolean>>() {}.getType());
               if (m != null) {
                  instance.enabled.putAll(m);
               }
            }
         } catch (Exception ignored) {
         }
      }
      return instance;
   }

   public boolean isEnabled(String id, boolean def) {
      return this.enabled.getOrDefault(id, def);
   }

   public void setEnabled(String id, boolean value) {
      this.enabled.put(id, value);
      this.save();
   }

   public void save() {
      try {
         Files.createDirectories(dir());
         Files.writeString(file(), GSON.toJson(this.enabled));
      } catch (Exception ignored) {
      }
   }
}
