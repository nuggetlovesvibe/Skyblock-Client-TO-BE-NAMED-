package com.vibeaddons.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class FeatureManager {
   private static final List<Feature> FEATURES = new ArrayList<>();

   private FeatureManager() {
   }

   public static void register(Feature feature) {
      BY_CATEGORY.clear();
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

   private static final java.util.Map<Category, List<Feature>> BY_CATEGORY = new java.util.EnumMap<>(Category.class);

   /** Modules in a category (ALL = every module). Cached; the menu asks for these every frame. */
   public static List<Feature> in(Category category) {
      List<Feature> l = BY_CATEGORY.get(category);
      if (l == null || (category == Category.ALL && l.size() != FEATURES.size())) {
         l = category == Category.ALL ? List.copyOf(FEATURES) : FEATURES.stream().filter(f -> f.category == category).toList();
         BY_CATEGORY.put(category, l);
      }
      return l;
   }

   public static Optional<Feature> byId(String id) {
      return FEATURES.stream().filter(f -> f.id.equals(id)).findFirst();
   }
}
