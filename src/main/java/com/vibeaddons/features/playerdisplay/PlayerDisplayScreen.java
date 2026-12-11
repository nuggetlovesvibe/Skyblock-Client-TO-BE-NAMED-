package com.vibeaddons.features.playerdisplay;

import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.hud.HudEditorScreen;
import com.vibeaddons.core.ui.Colors;
import com.vibeaddons.core.ui.VibeScreen;
import net.minecraft.client.gui.screens.Screen;

public class PlayerDisplayScreen extends VibeScreen {
   public PlayerDisplayScreen(Screen parent) {
      super("Player Display", parent);
   }

   private static String color(double v) {
      int i = (int)Math.round(v);
      return "§" + Integer.toHexString(i) + Colors.NAMES[i];
   }

   private void hud(String name, PlayerDisplayConfig.Hud h) {
      this.rows.add(new Toggle("Show " + name, () -> h.show, v -> h.show = v));
      this.rows.add(new Slider(name + " color", 0.0, 15.0, 1.0, () -> h.color, v -> h.color = (int)Math.round(v), PlayerDisplayScreen::color));
   }

   @Override
   protected void buildRows() {
      PlayerDisplayConfig c = PlayerDisplayConfig.get();
      this.rows.add(new Toggle("Enabled", PlayerDisplay.INSTANCE::isEnabled, PlayerDisplay.INSTANCE::setEnabled));
      this.rows.add(new Link("Move / resize HUDs", () -> "Edit GUI", () -> new HudEditorScreen(this)));
      this.rows.add(new Header("Hide vanilla HUD"));
      this.rows.add(new Toggle("Hide armor", () -> c.hideArmor, v -> c.hideArmor = v));
      this.rows.add(new Toggle("Hide food", () -> c.hideFood, v -> c.hideFood = v));
      this.rows.add(new Toggle("Hide hearts", () -> c.hideHearts, v -> c.hideHearts = v));
      this.rows.add(new Toggle("Hide XP level", () -> c.hideXp, v -> c.hideXp = v));
      this.rows.add(new Header("Hide action bar stats"));
      this.rows.add(new Toggle("Hide health", () -> c.hideHealth, v -> c.hideHealth = v));
      this.rows.add(new Toggle("Hide mana", () -> c.hideMana, v -> c.hideMana = v));
      this.rows.add(new Toggle("Hide overflow mana", () -> c.hideOverflow, v -> c.hideOverflow = v));
      this.rows.add(new Toggle("Hide defense", () -> c.hideDefense, v -> c.hideDefense = v));
      this.rows.add(new Toggle("Hide vitality", () -> c.hideVitality, v -> c.hideVitality = v));
      this.rows.add(new Header("HUDs"));
      this.rows.add(new Toggle("Show icons", () -> c.showIcons, v -> c.showIcons = v));
      this.hud("health", c.health);
      this.hud("mana", c.mana);
      this.hud("overflow mana", c.overflow);
      this.rows.add(new Toggle("Separate overflow mana", () -> c.separateOverflow, v -> c.separateOverflow = v));
      this.rows.add(new Toggle("Hide 0 overflow", () -> c.hideZeroOverflow, v -> c.hideZeroOverflow = v));
      this.hud("defense", c.defense);
      this.hud("vitality", c.vitality);
      this.hud("effective health", c.ehp);
      this.hud("speed", c.speed);
   }

   @Override
   protected boolean canReset() {
      return true;
   }

   @Override
   protected boolean reset() {
      JsonConfig.assign(PlayerDisplayConfig.get(), new PlayerDisplayConfig());
      this.rebuild();
      return true;
   }

   @Override
   protected void save() {
      PlayerDisplayConfig.get().save();
   }
}
