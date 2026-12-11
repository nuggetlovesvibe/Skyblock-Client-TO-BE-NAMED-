package com.vibeaddons.core.ui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Base for every Vibe Addons screen: keeps the shared animated background running while one is open. */
public abstract class VibeBaseScreen extends Screen {
   private final Screen opener;
   private boolean bgAcquired;

   protected VibeBaseScreen(Component title, Screen opener) {
      super(title);
      this.opener = opener;
   }

   @Override
   public void added() {
      super.added();
      // New random look when the menu is opened fresh, not when moving between Vibe screens.
      if (!(this.opener instanceof VibeBaseScreen)) {
         AnimatedBackground.reroll();
      }
      if (!this.bgAcquired) {
         this.bgAcquired = true;
         AnimatedBackground.acquire();
      }
   }

   @Override
   public void removed() {
      if (this.bgAcquired) {
         this.bgAcquired = false;
         AnimatedBackground.release();
      }
      super.removed();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
