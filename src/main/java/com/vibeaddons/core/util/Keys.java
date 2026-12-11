package com.vibeaddons.core.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** Matches a key mapping's bound key against raw key or mouse button codes (works inside screens). */
public final class Keys {
   private Keys() {
   }

   public static boolean matches(KeyMapping m, int code, boolean mouse) {
      InputConstants.Key k = m.key;
      if (k == null || k.getValue() == InputConstants.UNKNOWN.getValue()) {
         return false;
      }
      return k.getType() == (mouse ? InputConstants.Type.MOUSE : InputConstants.Type.KEYSYM) && k.getValue() == code;
   }
}
