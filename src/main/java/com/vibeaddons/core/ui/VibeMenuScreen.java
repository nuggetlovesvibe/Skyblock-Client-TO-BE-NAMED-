package com.vibeaddons.core.ui;

import com.vibeaddons.VibeAddons;
import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.FeatureManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Main menu: every module grouped by category. Click a module for its settings, click the box to turn it on or off. */
public class VibeMenuScreen extends VibeScreen {
   public VibeMenuScreen(Screen parent) {
      super(VibeAddons.NAME, parent);
   }

   @Override
   protected void buildRows() {
      for (Category c : Category.values()) {
         var features = FeatureManager.in(c);
         if (features.isEmpty()) {
            continue;
         }
         this.rows.add(new Header(c.displayName));
         for (Feature f : features) {
            this.rows.add(new ModuleRow(f));
         }
      }
   }

   private class ModuleRow extends Toggle {
      private static final int BOX_HIT = 24;
      private final Feature feature;

      ModuleRow(Feature f) {
         super(f.name, f::isEnabled, f::setEnabled);
         this.feature = f;
      }

      private boolean hasSettings() {
         return this.feature.createSettingsScreen(null) != null;
      }

      @Override
      protected String value() {
         return this.hoverAnim > 0.5F && this.hasSettings() ? "Settings  ›" : "";
      }

      @Override
      protected void click(double mx, double my) {
         if (mx >= this.x + this.w - BOX_HIT || !this.hasSettings()) {
            super.click(mx, my);
         } else {
            VibeMenuScreen.this.minecraft.gui.setScreen(this.feature.createSettingsScreen(VibeMenuScreen.this));
         }
      }

      @Override
      protected void draw(GuiGraphicsExtractor g) {
         Draw.roundFill(g, this.x, this.y, this.w, this.h, 4, ROW);
         if (this.enabled()) {
            Draw.roundFill(g, this.x, this.y, this.w, this.h, 4, ENABLED);
         }
         if (this.hoverAnim > 0.01F) {
            Draw.roundFill(g, this.x, this.y, this.w, this.h, 4, alpha(HOVER, this.hoverAnim));
         }
         int ty = this.y + (this.h - 8) / 2;
         var font = VibeMenuScreen.this.font;
         g.text(font, Draw.title(this.label), this.x + 7, ty, TEXT, false);
         String v = this.value();
         int boxX = this.x + this.w - 7 - 10;
         if (!v.isEmpty()) {
            g.text(font, v, boxX - 6 - font.width(v), ty, TEXT_DIM, false);
         }
         this.drawBox(g, boxX);
      }
   }
}
