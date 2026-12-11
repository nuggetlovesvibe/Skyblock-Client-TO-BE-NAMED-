package com.vibeaddons.core.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Sending commands and chat, and printing client-only messages. */
public final class Chat {
   public static final String PREFIX = "§dVibe Addons §8» §r";

   private Chat() {
   }

   public static void command(String command) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (mc.player != null) {
            mc.player.connection.sendCommand(command.startsWith("/") ? command.substring(1) : command);
         }
      });
   }

   public static void say(String message) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (mc.player != null) {
            mc.player.connection.sendChat(message);
         }
      });
   }

   public static void mod(String message) {
      mod(Component.literal(message));
   }

   public static void mod(Component message) {
      Minecraft mc = Minecraft.getInstance();
      Component text = Component.literal(PREFIX).append(message);
      mc.execute(() -> mc.gui.hud.getChat().addClientSystemMessage(text));
   }
}
