package com.vibeaddons.core.hud;

import com.vibeaddons.core.ui.Draw;
import com.vibeaddons.core.ui.VibeScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Edit GUI: every registered on-screen element at once, over the game.
 * Drag to move, scroll to scale, right click to reset one. Esc saves.
 */
public class HudEditorScreen extends Screen {
   private final Screen parent;
   private Movable dragging;
   private double grabX;
   private double grabY;

   public HudEditorScreen(Screen parent) {
      super(Component.literal("Edit GUI"));
      this.parent = parent;
   }

   private int[] box(Movable m) {
      int x = m.x(this.width, this.height);
      int y = m.y(this.width, this.height);
      int w = Math.round(m.baseWidth() * m.scale());
      int h = Math.round(m.baseHeight() * m.scale());
      return new int[]{x, y, w, h};
   }

   private Movable at(double mx, double my) {
      Movable hit = null;
      for (Movable m : HudLayout.all()) {
         int[] b = this.box(m);
         if (mx >= b[0] - 3 && mx < b[0] + b[2] + 3 && my >= b[1] - 3 && my < b[1] + b[3] + 3) {
            hit = m; // last drawn wins
         }
      }
      return hit;
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      g.fill(0, 0, this.width, this.height, 0x70000000);
      // Faint grid to line things up against.
      for (int x = 0; x < this.width; x += 20) {
         g.fill(x, 0, x + 1, this.height, 0x10FFFFFF);
      }
      for (int y = 0; y < this.height; y += 20) {
         g.fill(0, y, this.width, y + 1, 0x10FFFFFF);
      }
      g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x20F6D6FA);
      g.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x20F6D6FA);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      super.extractRenderState(g, mx, my, partialTick);
      Movable hover = this.dragging != null ? this.dragging : this.at(mx, my);
      for (Movable m : HudLayout.all()) {
         int[] b = this.box(m);
         boolean h = m == hover;
         if (com.vibeaddons.core.ui.Theme.style() != com.vibeaddons.core.ui.Theme.BUBBLE) {
            Draw.roundFill(g, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6, com.vibeaddons.core.ui.Theme.radius(), h ? VibeScreen.HOVER : 0x30FFFFFF);
            Draw.roundOutline(g, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6, com.vibeaddons.core.ui.Theme.radius(), h ? com.vibeaddons.core.ui.Theme.accent() : 0x80FFFFFF);
         } else {
         // Bubble: dark translucent box, soft light outline, faint glow (accent when hovered).
         Draw.roundFill(g, b[0] - 4, b[1] - 4, b[2] + 8, b[3] + 8, 5, 0x90101014);
         Draw.roundOutline(g, b[0] - 5, b[1] - 5, b[2] + 10, b[3] + 10, 6, h ? com.vibeaddons.core.ui.Theme.accent(0.25F) : 0x14FFFFFF);
         Draw.roundOutline(g, b[0] - 4, b[1] - 4, b[2] + 8, b[3] + 8, 5, h ? com.vibeaddons.core.ui.Theme.accent() : 0x60FFFFFF);
         }
         g.pose().pushMatrix();
         g.pose().translate(b[0], b[1]);
         g.pose().scale(m.scale(), m.scale());
         m.drawPreview(g);
         g.pose().popMatrix();
         String label = Draw.title(m.name()) + " §7" + Math.round(m.scale() * 100) + "%";
         int ly = b[1] - 14 < 0 ? b[1] + b[3] + 5 : b[1] - 14;
         g.text(this.font, label, b[0] - 2, ly, h ? VibeScreen.ACCENT : VibeScreen.TEXT_DIM, true);
      }
      String[] help = {
         Draw.title("§d✎ Edit GUI"),
         Draw.title("§dDrag §fto move   §dScroll §fto scale   §dRight Click §fto reset   §7Esc to save")
      };
      for (int i = 0; i < help.length; i++) {
         g.text(this.font, help[i], (this.width - this.font.width(help[i])) / 2, 8 + i * 11, -1, true);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
      Movable m = this.at(e.x(), e.y());
      if (m != null) {
         if (e.button() == 1) {
            m.reset();
         } else {
            this.dragging = m;
            this.grabX = e.x() - m.x(this.width, this.height);
            this.grabY = e.y() - m.y(this.width, this.height);
         }
         return true;
      }
      return super.mouseClicked(e, doubleClick);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      if (this.dragging != null) {
         Movable m = this.dragging;
         int[] b = this.box(m);
         int x = (int)Math.round(Math.max(0, Math.min(this.width - b[2], e.x() - this.grabX)));
         int y = (int)Math.round(Math.max(0, Math.min(this.height - b[3], e.y() - this.grabY)));
         m.set(x, y, m.scale(), this.width, this.height);
         return true;
      }
      return super.mouseDragged(e, dx, dy);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent e) {
      this.dragging = null;
      return super.mouseReleased(e);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      Movable m = this.dragging != null ? this.dragging : this.at(mx, my);
      if (m != null) {
         // Scale around the mouse so the point under the cursor stays put.
         float old = m.scale();
         float next = Math.max(0.5F, Math.min(3.0F, Math.round((old + (float)sy * 0.1F) * 10.0F) / 10.0F));
         int x = m.x(this.width, this.height);
         int y = m.y(this.width, this.height);
         double lx = (mx - x) / old;
         double ly = (my - y) / old;
         m.set((int)Math.round(mx - lx * next), (int)Math.round(my - ly * next), next, this.width, this.height);
         return true;
      }
      return super.mouseScrolled(mx, my, sx, sy);
   }

   @Override
   public void onClose() {
      for (Movable m : HudLayout.all()) {
         m.save();
      }
      this.minecraft.gui.setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
