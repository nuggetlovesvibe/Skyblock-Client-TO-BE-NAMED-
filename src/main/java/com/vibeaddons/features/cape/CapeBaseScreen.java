package com.vibeaddons.features.cape;

import com.vibeaddons.core.ui.VibeScreen;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;

/** Shared bits of the cape screens. */
abstract class CapeBaseScreen extends VibeScreen {
   protected CapeBaseScreen(String title, Screen parent) {
      super(title, parent);
   }

   /** Row that runs something when clicked. */
   protected class Action extends Row {
      private final Supplier<String> value;
      private final Runnable run;

      Action(String label, Supplier<String> value, Runnable run) {
         super(label);
         this.value = value;
         this.run = run;
      }

      @Override
      protected String value() {
         String v = this.value.get();
         return v.length() > 34 ? v.substring(0, 33) + "…" : v;
      }

      @Override
      protected void click(double mx, double my) {
         this.run.run();
      }
   }
}
