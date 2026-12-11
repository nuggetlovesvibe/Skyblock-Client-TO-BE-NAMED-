package com.vibeaddons.features.tunnelmaps;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class Area {
   public static final Set<String> TUNNEL_AREAS = Set.of("Glacite Tunnels", "Dwarven Base Camp", "Great Glacite Lake", "Fossil Research Center");
   private static String cached = "";
   private static long cachedAt;

   private Area() {
   }

   public static String current() {
      long now = System.currentTimeMillis();
      if (now - cachedAt < 500L) {
         return cached;
      } else {
         cachedAt = now;
         cached = read();
         return cached;
      }
   }

   private static String read() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return "";
      } else {
         Scoreboard sb = mc.level.getScoreboard();
         Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
         if (obj == null) {
            return "";
         } else {
            for (PlayerScoreEntry e : sb.listPlayerScores(obj)) {
               PlayerTeam team = sb.getPlayersTeam(e.owner());
               String line = Graph.clean(PlayerTeam.formatNameForTeam(team, Component.literal(e.owner())).getString()).trim();
               int i = line.indexOf(9187);
               if (i < 0) {
                  i = line.indexOf(1092);
               }

               if (i >= 0) {
                  return line.substring(i + 1).trim();
               }
            }

            return "";
         }
      }
   }

   public static boolean inTunnels() {
      return TUNNEL_AREAS.contains(current());
   }
}
