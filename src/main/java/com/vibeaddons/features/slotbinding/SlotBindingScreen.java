package com.vibeaddons.features.slotbinding;

import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.ui.Colors;
import com.vibeaddons.core.ui.VibeScreen;
import java.util.HashMap;
import net.minecraft.client.gui.screens.Screen;

public class SlotBindingScreen extends VibeScreen {
   public SlotBindingScreen(Screen parent) {
      super("Slot Binding", parent);
   }

   private static String color(double v) {
      int i = (int)Math.round(v);
      return "§" + Integer.toHexString(i) + Colors.NAMES[i];
   }

   @Override
   protected void buildRows() {
      SlotBindingConfig c = SlotBindingConfig.get();
      this.rows.add(new Toggle("Enabled", SlotBinding.INSTANCE::isEnabled, SlotBinding.INSTANCE::setEnabled));
      this.rows.add(new Header("Keybind"));
      this.rows.add(new Keybind("Binding key", SlotBinding.bindKey));
      this.rows.add(new Header("Rendering"));
      this.rows.add(new Toggle("Show bound slots", () -> c.showBound, v -> c.showBound = v));
      this.rows.add(new Toggle("Hover only", () -> c.hoverOnly, v -> c.hoverOnly = v));
      this.rows.add(new Toggle("Draw border", () -> c.drawBorder, v -> c.drawBorder = v));
      this.rows.add(new Toggle("Draw line", () -> c.drawLine, v -> c.drawLine = v));
      this.rows.add(new Slider("Border color", 0.0, 15.0, 1.0, () -> c.borderColor, v -> c.borderColor = (int)Math.round(v), SlotBindingScreen::color));
      this.rows.add(new Slider("Line color", 0.0, 15.0, 1.0, () -> c.lineColor, v -> c.lineColor = (int)Math.round(v), SlotBindingScreen::color));
      this.rows.add(new Header("Binds"));
      this.rows.add(new Link("Clear all binds", () -> c.binds.size() + " bound", () -> {
         SlotBinding.clearBinds();
         return null;
      }));
   }

   @Override
   protected boolean canReset() {
      return true;
   }

   @Override
   protected boolean reset() {
      SlotBindingConfig c = SlotBindingConfig.get();
      var binds = c.binds;
      JsonConfig.assign(c, new SlotBindingConfig());
      c.binds = binds == null ? new HashMap<>() : binds;
      return true;
   }

   @Override
   protected void save() {
      SlotBindingConfig.get().save();
   }
}
