package com.afosiio.depths.hud;

import com.afosiio.depths.Companion;
import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

// The minimap: the rooms found so far around you, north up.
public final class MapPart extends Part {
   private static final int SIZE = 92;
   private static final Map<String, Integer> TINT = Map.of("crypt", 0xFF8A8276, "hollows", 0xFF6F9A63, "temple", 0xFF5C97A6, "forge", 0xFFB06A42, "throne", 0xFF8468A8);

   public MapPart() {
      super("map", "Minimap", new Config.Place(1, 0, -6, 6));
   }

   @Override
   public int width() {
      return SIZE;
   }

   @Override
   public int height() {
      return SIZE + 11;
   }

   @Override
   public void draw(GuiGraphicsExtractor g, float delta, boolean sample) {
      Depths.FloorMap m = Depths.map;
      Minecraft mc = Minecraft.getInstance();
      if (m == null || mc.player == null) {
         if (sample) {
            frame(g, 0, 0, SIZE, SIZE);
            g.centeredText(mc.font, "Minimap", SIZE / 2, SIZE / 2 - 4, 0xFFB9AD93);
         }

         return;
      }

      frame(g, 0, 0, SIZE, SIZE);
      Vec3 at = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
      double px = at.x - m.ox();
      double pz = at.z - m.oz();
      float zoom = Config.get().mapZoom;
      g.enableScissor(2, 2, SIZE - 2, SIZE - 2);
      paint(g, m, SIZE / 2F, SIZE / 2F, px, pz, zoom, mc.font, false);
      arrow(g, SIZE / 2F, SIZE / 2F, mc.player.getYRot(), 0xFFFFFFFF);
      g.disableScissor();
      // the way down, the Warden and a fallen friend stay on the edge while they're out of sight
      for (Depths.Mark k : Depths.marks) {
         if (k.kind().equals("down") || k.kind().equals("warden") || k.kind().equals("fallen")) {
            float x = (float)((k.x() - px) * zoom);
            float y = (float)((k.z() - pz) * zoom);
            float far = Math.max(Math.abs(x), Math.abs(y)) / (SIZE / 2F - 6);
            if (far > 1) {
               dot(g, SIZE / 2F + x / far, SIZE / 2F + y / far, 2, colour(k.kind()));
            }
         }
      }

      g.text(mc.font, m.title(), 1, SIZE + 2, 0xFFE8DCC0, true);
      String n = m.seen() + "/" + m.total();
      g.text(mc.font, n, SIZE - mc.font.width(n) - 1, SIZE + 2, 0xFFA99F8A, true);
   }

   public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, 0xC8100D10);
      g.outline(x, y, w, h, 0xFF120E0C);
      g.outline(x + 1, y + 1, w - 2, h - 2, 0xFF6B5836);
   }

   // Draws the floor with the point px,pz of it at cx,cy.
   public static void paint(GuiGraphicsExtractor g, Depths.FloorMap m, float cx, float cy, double px, double pz, float zoom, Font font, boolean names) {
      int base = TINT.getOrDefault(m.realm(), 0xFF8A8276);
      g.pose().pushMatrix();
      g.pose().translate(cx, cy);
      g.pose().scale(zoom, zoom);
      g.pose().translate((float)-px, (float)-pz);
      for (Depths.Way w : m.ways()) {
         g.fill(w.x1(), w.z1(), w.x2(), w.z2(), w.walked() ? Orb.mix(0xFF000000, base, 0.55F) : 0x50A09880);
      }

      for (Depths.Room r : m.rooms()) {
         boolean here = px >= r.x1() && px < r.x2() && pz >= r.z1() && pz < r.z2();
         if (r.sign().equals("?")) {
            g.outline(r.x1(), r.z1(), r.x2() - r.x1(), r.z2() - r.z1(), 0x90A09880);
            continue;
         }

         int floor = r.sign().equals("hot") ? Orb.mix(base, 0xFFB03028, 0.5F) : r.sign().equals("secret") || r.sign().equals("vault") ? Orb.mix(base, 0xFFB070E0, 0.45F) : base;
         g.fill(r.x1(), r.z1(), r.x2(), r.z2(), Orb.mix(0xFF000000, base, 0.35F));
         g.fill(r.x1() + 1, r.z1() + 1, r.x2() - 1, r.z2() - 1, here ? Orb.mix(floor, 0xFFFFFFFF, 0.25F) : Orb.mix(0xFF000000, floor, 0.8F));
      }

      g.pose().popMatrix();
      way(g, m, cx, cy, px, pz, zoom);
      for (Depths.Room r : m.rooms()) {
         int c = colour(r.sign());
         if (c != 0) {
            dot(g, cx + (float)(((r.x1() + r.x2()) / 2.0 - px) * zoom), cy + (float)(((r.z1() + r.z2()) / 2.0 - pz) * zoom), 2, c);
         }
      }

      for (Depths.Mark k : Depths.marks) {
         float x = cx + (float)((k.x() - px) * zoom);
         float y = cy + (float)((k.z() - pz) * zoom);
         if (k.kind().equals("ally")) {
            arrow(g, x, y, k.yaw(), k.life() <= 0 ? 0xFF808080 : k.life() < 0.35 ? 0xFFFF6A5A : 0xFF6CC4FF);
            if (names) {
               g.centeredText(font, k.name(), Math.round(x), Math.round(y) - 13, 0xFF9AD6FF);
            }
         } else {
            dot(g, x, y, 3, colour(k.kind()));
         }
      }
   }

   // the guiding trail, with a light running along it
   private static void way(GuiGraphicsExtractor g, Depths.FloorMap m, float cx, float cy, double px, double pz, float zoom) {
      Depths.Route r = Depths.route;
      Minecraft mc = Minecraft.getInstance();
      if (r == null || mc.player == null) {
         return;
      }

      int from = 0;
      double most = 1e9;
      for (int i = 0; i < r.points().length; i++) {
         double d = Math.hypot(r.points()[i][0] - mc.player.getX(), r.points()[i][2] - mc.player.getZ());
         if (d < most) {
            most = d;
            from = i;
         }
      }

      int run = (int)(System.currentTimeMillis() / 70 % 14);
      for (int i = from + 2; i < r.points().length; i++) {
         float x = cx + (float)((r.points()[i][0] - m.ox() - px) * zoom), y = cy + (float)((r.points()[i][2] - m.oz() - pz) * zoom);
         boolean lit = (i - run) % 14 == 0;
         g.fill(Math.round(x) - 1, Math.round(y) - 1, Math.round(x) + 1, Math.round(y) + 1, lit ? 0xFFFFFFFF : r.gold() ? 0xFFFFC83D : 0xFF74F0D2);
      }
   }

   public static int colour(String sign) {
      return switch (sign) {
         case "shrine" -> 0xFF6FE0FF;
         case "spent" -> 0xFF5A6A70;
         case "trader" -> 0xFF62D26F;
         case "vault", "cache" -> 0xFFFFC83D;
         case "secret" -> 0xFFC98BFF;
         case "warden", "cursed" -> 0xFFE8402F;
         case "down" -> 0xFFB45CFF;
         case "well" -> 0xFF4F8DFF;
         case "captive" -> 0xFFFFA04A;
         case "fallen" -> 0xFF7FE6F2;
         default -> 0;
      };
   }

   public static void dot(GuiGraphicsExtractor g, float x, float y, int r, int c) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().rotate((float)Math.PI / 4);
      g.fill(-r - 1, -r - 1, r + 1, r + 1, 0xFF120E0C);
      g.fill(-r, -r, r, r, c);
      g.pose().popMatrix();
   }

   // points where the yaw looks (0 = south, which is down on the map)
   public static void arrow(GuiGraphicsExtractor g, float x, float y, float yaw, int c) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().rotate((float)Math.toRadians(yaw + 180));
      for (int row = -5; row <= 3; row++) {
         int h = (row + 6) / 2;
         g.fill(-h - 1, row, h + 1, row + 1, 0xFF120E0C);
      }

      for (int row = -4; row <= 2; row++) {
         int h = (row + 5) / 2;
         g.fill(-h, row, h, row + 1, c);
      }

      g.pose().popMatrix();
   }

   public static String keyName() {
      return Companion.MAP.getTranslatedKeyMessage().getString();
   }
}
