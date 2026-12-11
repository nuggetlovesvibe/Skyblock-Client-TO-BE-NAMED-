package com.vibeaddons.features.cape;

import com.vibeaddons.core.ui.VibeScreen;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

public class CapeScreen extends VibeScreen {
   private static final String[] FITS = {"Crop to fit", "Stretch"};

   public CapeScreen(Screen parent) {
      super("Cape", parent);
   }

   @Override
   protected void buildRows() {
      CapeConfig c = CapeConfig.get();
      this.rows.add(new Toggle("Enabled", CapeFeature.INSTANCE::isEnabled, CapeFeature.INSTANCE::setEnabled));
      this.rows.add(new Action("Paste link from clipboard", () -> "Click", () -> {
         String clip = GLFW.glfwGetClipboardString(0L);
         CapeFeature.INSTANCE.setCape(clip == null ? "" : clip.trim());
      }));
      this.rows.add(new Action("Remove cape", () -> c.url.isEmpty() ? "None set" : "Click", () -> {
         if (!c.url.isEmpty()) {
            CapeFeature.INSTANCE.setCape("");
         }
      }));
      this.rows.add(new Action("Cape", CapeScreen::status, () -> {
         if (!c.url.isEmpty()) {
            CapeFeature.INSTANCE.retry(c.url);
         }
      }));
      this.rows.add(new Action("Sharing", () -> CapeFeature.INSTANCE.syncStatus.isEmpty() ? "-" : CapeFeature.INSTANCE.syncStatus, () -> {
      }));
      this.rows.add(new Header("Display"));
      this.rows.add(new Toggle("Show other players' capes", () -> c.showOthers, v -> c.showOthers = v));
      this.rows.add(new Toggle("Animate GIFs", () -> c.animate, v -> c.animate = v));
      this.rows.add(new Slider("GIF speed", 0.25, 3.0, 0.25, () -> c.speed, v -> c.speed = (float)v, v -> String.format("%.2fx", v)));
      this.rows.add(new Dropdown("Image fit", FITS, () -> c.fit, v -> c.fit = v));
   }

   private static String status() {
      CapeImage img = CapeFeature.INSTANCE.own();
      return img == null ? "None" : img.describe();
   }

   @Override
   protected String headerHint() {
      return "Copy a link, then Paste";
   }

   @Override
   protected void save() {
      CapeConfig.get().save();
   }

   /** Row that runs something when clicked. */
   private class Action extends Row {
      private final java.util.function.Supplier<String> value;
      private final Runnable run;

      Action(String label, java.util.function.Supplier<String> value, Runnable run) {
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
