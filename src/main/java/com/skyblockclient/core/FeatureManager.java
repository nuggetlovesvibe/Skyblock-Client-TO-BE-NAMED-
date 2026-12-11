package com.skyblockclient.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class FeatureManager {
   private static final List<Feature> FEATURES = new ArrayList<>();

   private FeatureManager() {
   }

   public static void register(Feature feature) {
      if (byId(feature.id).isPresent()) {
         throw new IllegalStateException("Duplicate feature id: " + feature.id);
      }
      FEATURES.add(feature);
   }

   public static void init() {
      for (Feature f : FEATURES) {
         f.init();
      }
   }

   public static List<Feature> all() {
      return Collections.unmodifiableList(FEATURES);
   }

   public static List<Feature> in(Category category) {
      return FEATURES.stream().filter(f -> f.category == category).toList();
   }

   public static Optional<Feature> byId(String id) {
      return FEATURES.stream().filter(f -> f.id.equals(id)).findFirst();
   }
}
