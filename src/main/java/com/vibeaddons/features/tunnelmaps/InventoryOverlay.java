package com.vibeaddons.features.tunnelmaps;

import com.vibeaddons.core.ui.Draw;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterTick;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.Remove;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseClick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public final class InventoryOverlay {
   private static List<InventoryOverlay.Entry> entries = List.of();

   private InventoryOverlay() {
   }

   public static void register() {
      ScreenEvents.AFTER_INIT.register((AfterInit)(mc, screen, w, h) -> {
         if (screen instanceof InventoryScreen) {
            ScreenEvents.afterExtract(screen).register(InventoryOverlay::draw);
            ScreenMouseEvents.allowMouseClick(screen).register((AllowMouseClick)(s, e) -> {
               if (!TunnelMaps.isEnabled()) {
                  return true;
               } else {
                  for (InventoryOverlay.Entry en : entries) {
                     if (e.x() >= en.x && e.x() < en.x + en.w && e.y() >= en.y && e.y() < en.y + en.h) {
                        Runnable r = e.button() == 1 && en.right != null ? en.right : en.left;
                        if (r != null) {
                           r.run();
                           return false;
                        }
                     }
                  }

                  return true;
               }
            });
         }

         if (screen instanceof AbstractContainerScreen<?> cs && isCommissions(screen)) {
            TunnelMaps.clickTranslate = new HashMap<>();
            int[] lastHash = new int[]{0};
            ScreenEvents.afterTick(screen).register((AfterTick)s -> {
               if (TunnelMaps.isEnabled() || Area.inTunnels() || TunnelMapsFeature.INSTANCE.isEnabled()) {
                  Map<Integer, List<String>> lore = readContainerLore(cs);
                  int hash = lore.hashCode();
                  if (!lore.isEmpty() && hash != lastHash[0]) {
                     lastHash[0] = hash;
                     TunnelMaps.onCommissionsOpened(lore);
                  }
               }
            });
            ScreenMouseEvents.allowMouseClick(screen).register((AllowMouseClick)(s, e) -> {
               if (e.button() == 1 && TunnelMapsFeature.INSTANCE.isEnabled()) {
                  Slot slot = cs.hoveredSlot;
                  if (slot != null && slot.container != Minecraft.getInstance().player.getInventory()) {
                     TunnelMaps.onCommissionRightClick(slot.getContainerSlot());
                  }

                  return true;
               } else {
                  return true;
               }
            });
            ScreenEvents.remove(screen).register((Remove)s -> TunnelMaps.clickTranslate = new HashMap<>());
         }
      });
   }

   static boolean isCommissions(Screen screen) {
      return Graph.clean(screen.getTitle().getString()).trim().equals("Commissions");
   }

   static List<String> lore(ItemStack stack) {
      ItemLore l = (ItemLore)stack.get(DataComponents.LORE);
      if (l == null) {
         return List.of();
      } else {
         List<String> out = new ArrayList<>();

         for (Component c : l.lines()) {
            out.add(Graph.clean(c.getString()));
         }

         return out;
      }
   }

   private static Map<Integer, List<String>> readContainerLore(AbstractContainerScreen<?> cs) {
      Map<Integer, List<String>> map = new TreeMap<>();
      Inventory inv = Minecraft.getInstance().player.getInventory();

      for (Slot slot : cs.getMenu().slots) {
         if (slot.container != inv && slot.hasItem()) {
            map.put(slot.getContainerSlot(), lore(slot.getItem()));
         }
      }

      return map;
   }

   public static void addTooltip(ItemStack stack, List<Component> lines) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.gui.screen() instanceof AbstractContainerScreen<?> cs && isCommissions(cs)) {
         Slot slot = cs.hoveredSlot;
         if (slot != null && slot.getItem() == stack) {
            if (TunnelMaps.clickTranslate.containsKey(slot.getContainerSlot())) {
               lines.add(Component.literal("§e§lRight Click §r§efor Tunnel Maps."));
            }
         }
      }
   }

   private static void draw(Screen screen, GuiGraphicsExtractor g, int mx, int my, float pt) {
      if (!TunnelMaps.isEnabled()) {
         entries = List.of();
      } else {
         Font font = Minecraft.getInstance().font;
         TunnelMapsConfig c = TunnelMapsConfig.get();
         List<InventoryOverlay.Entry> list = new ArrayList<>();
         int x = c.listX;
         int y = c.listY;
         int lh = 11;
         if (TunnelMaps.active.isEmpty()) {
            y += 20;
         } else if (TunnelMaps.goal != null
            && TunnelMaps.goal == TunnelMaps.campfire
            && TunnelMaps.campfire != null
            && !TunnelMaps.active.equals(TunnelMaps.campfire.name)) {
            list.add(text(font, x, y, "§6Override for " + TunnelMaps.campfire.name, null, null, null));
            y += lh;
            list.add(text(font, x, y, "§eMake §f" + TunnelMaps.active + " §eactive", TunnelMaps::setNextGoal, null, null));
            y += lh;
         } else {
            list.add(text(font, x, y, "§6Active: §f" + TunnelMaps.active, TunnelMaps::clearPath, null, "§eClick to disable current Waypoint"));
            y += lh;
            if (TunnelMaps.hasNext()) {
               list.add(text(font, x, y, "§eNext Spot", TunnelMaps::setNextGoal, null, null));
            }

            y += lh;
         }

         list.add(text(font, x, y, "§6Locations:", null, null, null));
         y += lh;
         if (TunnelMaps.campfire != null) {
            String name = TunnelMaps.campfire.name;
            list.add(
               text(
                  font, x, y, name, () -> TunnelMaps.guiSetActive(name), TunnelMaps::campfireOverride, "§eLeft Click to set active\n§eRight Click for override"
               )
            );
            y += lh;
         }

         if (!c.excludeFairy && !TunnelMaps.fairySouls.isEmpty()) {
            InventoryOverlay.Entry head = text(font, x, y, "§dFairy Souls ", null, null, null);
            list.add(head);
            int var22 = x + head.w;

            for (String key : TunnelMaps.fairySouls.keySet()) {
               String label = "§d[" + key.replace("§dFairy Soul ", "") + "]";
               InventoryOverlay.Entry e = text(font, var22, y, label, () -> TunnelMaps.guiSetActive(key), null, null);
               list.add(e);
               var22 += e.w + 2;
            }

            y += lh;
         }

         if (c.compactGemstone) {
            int gx = x;

            for (String key : TunnelMaps.gemstones.keySet()) {
               char code = Graph.firstColorCode(key);
               String shortName = (code != 0 ? "§" + code : "") + Graph.clean(key).replace(" Gemstone", "").replace("stone", "");
               InventoryOverlay.Entry e = text(font, gx, y, shortName, () -> TunnelMaps.guiSetActive(key), null, key);
               list.add(e);
               gx += e.w + 6;
            }

            y += lh;
         } else {
            for (String key : TunnelMaps.gemstones.keySet()) {
               list.add(text(font, x, y, key, () -> TunnelMaps.guiSetActive(key), null, null));
               y += lh;
            }
         }

         for (String key : TunnelMaps.normalLocations.keySet()) {
            list.add(text(font, x, y, key, () -> TunnelMaps.guiSetActive(key), null, null));
            y += lh;
         }

         entries = list;
         InventoryOverlay.Entry hovered = null;

         for (InventoryOverlay.Entry e : list) {
            boolean hover = (e.left != null || e.right != null) && mx >= e.x && mx < e.x + e.w && my >= e.y && my < e.y + e.h;
            if (hover) {
               hovered = e;
               g.fill(e.x - 1, e.y - 1, e.x + e.w + 1, e.y + e.h - 1, 1090519039);
            }

            g.text(font, e.text, e.x, e.y, -1, true);
         }

         if (hovered != null && hovered.tip != null) {
            String[] tl = hovered.tip.split("\n");
            int tw = 0;

            for (String s : tl) {
               tw = Math.max(tw, font.width(s));
            }

            int tx = mx + 10;
            int ty = my - 4;
            Draw.roundFill(g, tx - 4, ty - 4, tw + 8, tl.length * 10 + 6, 3, -267386864);

            for (int i = 0; i < tl.length; i++) {
               g.text(font, tl[i], tx, ty + i * 10, -1, true);
            }
         }
      }
   }

   private static InventoryOverlay.Entry text(Font font, int x, int y, String s, Runnable left, Runnable right, String tip) {
      return new InventoryOverlay.Entry(x, y, font.width(s), 10, s, left, right, tip);
   }

   private record Entry(int x, int y, int w, int h, String text, Runnable left, Runnable right, String tip) {
   }
}
