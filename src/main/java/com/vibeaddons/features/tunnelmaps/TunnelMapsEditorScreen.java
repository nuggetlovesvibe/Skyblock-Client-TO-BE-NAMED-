package com.vibeaddons.features.tunnelmaps;

import com.vibeaddons.core.ui.Draw;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the inventory destination list to move it, scroll over it to scale it, right click to reset. */
public class TunnelMapsEditorScreen extends Screen {
   private final Screen parent;
   private final TunnelMapsConfig c = TunnelMapsConfig.get();
   private boolean dragging;
   private double grabX;
   private double grabY;

   public TunnelMapsEditorScreen(Screen parent) {
      super(Component.literal("Tunnel Maps: Edit List Position"));
      this.parent = parent;
   }

   private List<InventoryOverlay.Entry> list() {
      return InventoryOverlay.buildEntries(this.font);
   }

   private boolean over(double mx, double my) {
      int[] b = InventoryOverlay.bounds(this.list());
      return mx >= b[0] - 3 && mx < b[0] + b[2] + 3 && my >= b[1] - 3 && my < b[1] + b[3] + 3;
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      g.fill(0, 0, this.width, this.height, 0xA0000000);
      // Rough outline of where the inventory sits, for reference.
      int iw = 176;
      int ih = 166;
      int ix = (this.width - iw) / 2;
      int iy = (this.height - ih) / 2;
      Draw.roundOutline(g, ix, iy, iw, ih, 4, 0x40FFFFFF);
      g.text(this.font, "Inventory", ix + (iw - this.font.width("Inventory")) / 2, iy + ih / 2 - 4, 0x60FFFFFF, false);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      super.extractRenderState(g, mx, my, partialTick);
      List<InventoryOverlay.Entry> list = this.list();
      int[] b = InventoryOverlay.bounds(list);
      boolean hover = this.dragging || this.over(mx, my);
      Draw.roundFill(g, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6, 3, hover ? 0x50B04CC0 : 0x30FFFFFF);
      Draw.roundOutline(g, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6, 3, hover ? 0xFFF6D6FA : 0x80FFFFFF);
      InventoryOverlay.drawEntries(g, this.font, list, mx, my, false);

      String[] help = {
         "§dDrag §fthe list to move it   §dScroll §fover it to scale   §dRight Click §fto reset",
         "§7Scale " + Math.round(this.c.listScale * 100) + "%   §7Esc to save"
      };
      for (int i = 0; i < help.length; i++) {
         g.text(this.font, help[i], (this.width - this.font.width(help[i])) / 2, 8 + i * 11, -1, true);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
      if (this.over(e.x(), e.y())) {
         if (e.button() == 1) {
            TunnelMapsConfig d = new TunnelMapsConfig();
            this.c.listX = d.listX;
            this.c.listY = d.listY;
            this.c.listScale = d.listScale;
         } else {
            this.dragging = true;
            this.grabX = e.x() - this.c.listX;
            this.grabY = e.y() - this.c.listY;
         }
         return true;
      }
      return super.mouseClicked(e, doubleClick);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      if (this.dragging) {
         int[] b = InventoryOverlay.bounds(this.list());
         this.c.listX = (int)Math.round(Math.max(0, Math.min(this.width - b[2], e.x() - this.grabX)));
         this.c.listY = (int)Math.round(Math.max(0, Math.min(this.height - b[3], e.y() - this.grabY)));
         return true;
      }
      return super.mouseDragged(e, dx, dy);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent e) {
      this.dragging = false;
      return super.mouseReleased(e);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      if (this.over(mx, my) || this.dragging) {
         // Scale around the mouse so the point under the cursor stays put.
         float old = this.c.listScale;
         float next = Math.max(0.5F, Math.min(3.0F, Math.round((old + (float)sy * 0.1F) * 10.0F) / 10.0F));
         double lx = (mx - this.c.listX) / old;
         double ly = (my - this.c.listY) / old;
         this.c.listScale = next;
         this.c.listX = (int)Math.round(mx - lx * next);
         this.c.listY = (int)Math.round(my - ly * next);
         return true;
      }
      return super.mouseScrolled(mx, my, sx, sy);
   }

   @Override
   public void onClose() {
      this.c.save();
      this.minecraft.gui.setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
