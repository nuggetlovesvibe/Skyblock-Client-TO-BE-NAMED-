package com.vibeaddons.features.playeresp;

import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.ui.VibeScreen;
import net.minecraft.client.gui.screens.Screen;

public class PlayerEspScreen extends VibeScreen {
   public PlayerEspScreen(Screen parent) {
      super("Player ESP", parent);
   }

   @Override
   protected void buildRows() {
      PlayerEspConfig c = PlayerEspConfig.get();
      this.rows.add(new Toggle("Enabled", PlayerEspFeature.INSTANCE::isEnabled, PlayerEspFeature.INSTANCE::setEnabled));
      this.rows.add(new Header("Targets"));
      this.rows.add(new TextInput("Player name", "All players", 64, () -> c.names, v -> c.names = v));
      this.rows.add(new Toggle("Party ESP", () -> c.partyEsp, v -> {
         c.partyEsp = v;
         // Refresh the party list so members show up straight away.
         if (v && this.minecraft != null && this.minecraft.getConnection() != null) {
            this.minecraft.getConnection().sendCommand("party list");
         }
      }));
   }

   @Override
   protected boolean canReset() {
      return true;
   }

   @Override
   protected boolean reset() {
      JsonConfig.assign(PlayerEspConfig.get(), new PlayerEspConfig());
      this.rebuild();
      return true;
   }

   @Override
   protected void save() {
      PlayerEspConfig.get().save();
   }
}
