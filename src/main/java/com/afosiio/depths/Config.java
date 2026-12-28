package com.afosiio.depths;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

// config/kingdom-depths.json
public final class Config {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kingdom-depths.json");
   private static Config now = new Config();

   public Map<String, Place> parts = new LinkedHashMap<>();
   public boolean slotBorders = true;
   public boolean upgradeArrows = true;
   public float mapZoom = 0.8F;
   public int effects = 3;                  // off, low, medium, crazy
   public boolean shake = true;

   // where a piece of the HUD sits: a point of the screen (0, 0.5 or 1 each way) and the distance from it
   public static final class Place {
      public float ax, ay;
      public int dx, dy;
      public float scale = 1;
      public boolean shown = true;

      public Place() {
      }

      public Place(float ax, float ay, int dx, int dy) {
         this.ax = ax;
         this.ay = ay;
         this.dx = dx;
         this.dy = dy;
      }
   }

   public static Config get() {
      return now;
   }

   static void load() {
      try {
         if (Files.exists(FILE)) {
            Config c = GSON.fromJson(Files.readString(FILE), Config.class);
            if (c != null) {
               c.parts = c.parts == null ? new LinkedHashMap<>() : c.parts;
               c.parts.values().removeIf(java.util.Objects::isNull);
               c.mapZoom = Math.max(0.3F, Math.min(2.5F, c.mapZoom));
               c.effects = Math.max(0, Math.min(3, c.effects));
               now = c;
            }
         }
      } catch (IOException | RuntimeException e) {
         LoggerFactory.getLogger("Kingdom Depths").warn("Couldn't read {}, using the defaults", FILE, e);
      }
   }

   public static void save() {
      try {
         Files.writeString(FILE, GSON.toJson(now));
      } catch (IOException e) {
         LoggerFactory.getLogger("Kingdom Depths").warn("Couldn't save {}", FILE, e);
      }
   }
}
