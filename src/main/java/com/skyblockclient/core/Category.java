package com.skyblockclient.core;

/** Groups features in the menu. Add categories as features land. */
public enum Category {
   VISUAL("Visual"),
   COSMETIC("Cosmetic"),
   DUNGEONS("Dungeons"),
   SLAYER("Slayer"),
   MINING("Mining"),
   FARMING("Farming"),
   UTILITY("Utility"),
   CHAT("Chat");

   public final String displayName;

   Category(String displayName) {
      this.displayName = displayName;
   }
}
