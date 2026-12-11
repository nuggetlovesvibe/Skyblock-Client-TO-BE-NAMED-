package com.vibeaddons.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

/** License key gate for the whole mod. Keys are made on the Vibe dashboard and locked to the first account that uses them. */
public final class License {
   public enum State { NO_KEY, CHECKING, VALID, INVALID, OFFLINE }

   private static final URI CHECK = URI.create("https://api.vibeaddons.workers.dev/v1/license/check");
   private static final long RECHECK_MS = 30L * 60000L;
   private static final long GRACE_S = 72L * 3600L;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

   private static volatile State state = State.NO_KEY;
   private static volatile String reason = "";
   private static String key = "";
   private static long lastValid;
   private static UUID checkedFor;
   private static long nextCheck;
   private static boolean told;

   private License() {
   }

   private static Path file() {
      return FeatureConfig.dir().resolve("license.json");
   }

   public static boolean allowed() {
      State s = state;
      if (s == State.VALID) {
         return true;
      }
      // Keep working through short API outages if the key was valid recently.
      return (s == State.OFFLINE || s == State.CHECKING) && !key.isEmpty() && System.currentTimeMillis() / 1000L - lastValid < GRACE_S;
   }

   /** The saved key ("" if none). Used by modules that prove account ownership to the Vibe API. */
   public static String key() {
      return key;
   }

   public static State state() {
      return state;
   }

   public static String reason() {
      return reason;
   }

   public static void register() {
      try {
         if (Files.exists(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            key = o.has("key") ? o.get("key").getAsString() : "";
            lastValid = o.has("lastValid") ? o.get("lastValid").getAsLong() : 0L;
         }
      } catch (Exception ignored) {
      }
      state = key.isEmpty() ? State.NO_KEY : State.CHECKING;
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (mc.player == null) {
            return;
         }
         UUID id = mc.player.getUUID();
         long now = System.currentTimeMillis();
         if (!key.isEmpty() && (!id.equals(checkedFor) || now >= nextCheck)) {
            checkedFor = id;
            nextCheck = now + RECHECK_MS;
            check(id, false);
         }
         if (!told && state == State.NO_KEY) {
            told = true;
            say("§dVibe Addons §7needs a license key. Type §f/vibe key <your key>");
         }
      });
   }

   /** Saves a new key and checks it now. */
   public static void setKey(String newKey) {
      key = newKey.trim().toUpperCase();
      lastValid = 0L;
      save();
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         state = State.CHECKING;
         return;
      }
      checkedFor = mc.player.getUUID();
      nextCheck = System.currentTimeMillis() + RECHECK_MS;
      check(checkedFor, true);
   }

   private static void check(UUID id, boolean report) {
      state = State.CHECKING;
      String body = "{\"key\":\"" + key.replaceAll("[^A-Z0-9-]", "") + "\",\"uuid\":\"" + id + "\"}";
      HttpRequest req = HttpRequest.newBuilder(CHECK).timeout(Duration.ofSeconds(10))
         .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
      HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
         if (err != null || res.statusCode() != 200) {
            state = State.OFFLINE;
            reason = "can't reach the license server";
            LoggerFactory.getLogger("vibeaddons").warn("License check failed: {}", err != null ? err.toString() : res.statusCode());
            if (report) {
               say("§cCouldn't reach the license server. Try again in a minute.");
            }
            return;
         }
         try {
            JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
            if (o.has("valid") && o.get("valid").getAsBoolean()) {
               state = State.VALID;
               reason = "";
               lastValid = System.currentTimeMillis() / 1000L;
               save();
               if (report) {
                  say("§aLicense key accepted. Vibe Addons is unlocked.");
               }
            } else {
               state = State.INVALID;
               reason = o.has("reason") ? o.get("reason").getAsString().replace('_', ' ') : "invalid key";
               lastValid = 0L;
               save();
               say("§cLicense key rejected: " + reason + ". §7Type §f/vibe key <your key>");
            }
         } catch (Exception e) {
            state = State.OFFLINE;
         }
      });
   }

   private static void save() {
      try {
         Files.createDirectories(FeatureConfig.dir());
         JsonObject o = new JsonObject();
         o.addProperty("key", key);
         o.addProperty("lastValid", lastValid);
         Files.writeString(file(), o.toString());
      } catch (Exception ignored) {
      }
   }

   private static void say(String msg) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (mc.player != null) {
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal(msg));
         }
      });
   }
}
