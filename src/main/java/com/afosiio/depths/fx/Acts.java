package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

// Which ability of the Warrior, the Ranger and the Necromancer looks like what. True when that's all there is to draw.
final class Acts {
   private static final Map<String, double[]> LAST = new HashMap<>();       // when and where each ability last broke the ground

   private Acts() {
   }

   static void clear() {
      LAST.clear();
      Whirl.clear();
   }

   static boolean hear(String kind, JsonObject o, Hue e, double[] p, double[] q, double r, double t, int who) {
      String by = o.has("a") ? o.get("a").getAsString() : "";
      return switch (kind) {
         case "cast" -> p != null && cast(o.get("id").getAsString(), e, p, q, r, t, who, o.has("y") ? o.get("y").getAsDouble() : 0);
         case "burst" -> burst(by, e, p, Math.max(0.4, Math.min(14, r)));
         case "storm", "zone" -> lasting(by, e, p, r, t, who);
         case "spin" -> {
            Whirl.keep(-1 - who, e.or(Hue.STEEL), who, null, r);
            yield true;
         }
         case "eddy" -> {
            Whirl.keep(o.get("n").getAsInt(), e.or(Hue.STEEL), -1, p, 0.85);
            yield true;
         }
         case "line" -> {
            line(by, e, p, q, who);
            yield true;
         }
         case "rise" -> {
            rise(o.get("id").getAsString(), e, p);
            yield true;
         }
         default -> false;
      };
   }

   private static boolean cast(String id, Hue e, double[] p, double[] q, double r, double t, int who, double yaw) {
      Hue iron = e.or(Hue.STEEL), valor = e.or(Hue.VALOR), hunt = e.or(Hue.HUNT), soul = e == Hue.SHADOW ? Hue.SOUL : e.or(Hue.SOUL);
      switch (id) {
         case "kd_warrior_sundering_strike" -> Fx.show(new Blade(iron, who, yaw, 4, Math.toRadians(52), 12, 0.19));
         case "kd_warrior_crater_leap" -> {
            Fx.show(new Quake(valor, Kind.SLAB, p[0], p[1], p[2], 1.8, 4, 0, 1.4, 0.1, 0.35, 0.6));
            Fx.show(new Rush(valor, who, p, 0.95, true));
         }
         case "kd_warrior_gatehouse_roar" -> Fx.show(new Roar(valor, who, p, r > 0 ? r : 12));
         case "kd_warrior_gorebreaker_charge" -> Fx.show(new Rush(valor, who, p, 0.55, true));
         case "kd_warrior_whirling_ruin" -> Whirl.keep(-1 - who, iron, who, null, 4);
         case "kd_warrior_earthsplitter" -> {
            Fx.show(new Blade(valor, who, yaw, 3.4, 1.1, 82, 0.12));
            Fx.show(new Quake(valor, Kind.SLAB, p[0], p[1], p[2], r > 0 ? r + 0.6 : 8.6, 0.62, yaw, 2.8, 0.32, 1.65, 1));
            Fx.shake(p[0], p[1], p[2], 0.62, 24);
         }
         case "kd_warrior_iron_bulwark" -> Fx.show(new Bulwark(valor, who, p, t > 0 ? t : 6));
         case "kd_warrior_harrowing_chains" -> Fx.show(new Chains(valor, who, p, r > 0 ? r : 10));
         case "kd_warrior_last_stand_of_valdris" -> Fx.show(new Valor(valor, who, p, t > 0 ? t : 15));
         case "kd_ranger_swiftshot" -> {
            Cast.flash(hunt, who, 0.35);
            twang(hunt, who, yaw, 0.55);
         }
         case "kd_ranger_fan_of_shafts" -> {
            Cast.flash(hunt, who, 0.7);
            twang(hunt, who, yaw, 1.1);
         }
         case "kd_ranger_tumble" -> Fx.show(new Rush(hunt, who, p, 0.4, false));
         case "kd_ranger_skyfall_volley" -> {
            Cast.flash(hunt, who, 0.6);
            Entity w = Minecraft.getInstance().level.getEntity(who);
            if (w != null) {
               double[] h = Fx.hand(w);
               for (int i = some(9); i > 0; i--) {   // the volley goes up first
                  Fx.DOTS.add(Kind.GLOW).at(h[0], h[1], h[2]).go(rnd(-3, 3) - Math.sin(Math.toRadians(yaw)) * 5, rnd(20, 27), rnd(-3, 3) + Math.cos(Math.toRadians(yaw)) * 5).lives(rnd(0.3, 0.45)).size(0.06, 0.03).streaks(0.07).args(1, 0)
                     .colour(hunt.core(), 1, hunt.mid(), 0.6);
               }
            }
         }
         case "kd_ranger_snare_trap", "kd_ranger_briar_sentinel" -> Cast.flash(hunt, who, 0.4);
         case "kd_ranger_hawkcall" -> {
            if (q != null) {
               Fx.show(new Hawk(hunt, p, q));
            }
         }
         case "kd_ranger_farstrike" -> Fx.show(new Draw(hunt, who, p, 1));
         case "kd_ranger_horn_of_the_old_hunt" -> Fx.show(new Hunt(hunt, who, p, t > 0 ? t : 15));
         case "kd_necromancer_reap" -> {
            Fx.show(new Blade(e.or(Hue.SHADOW), who, yaw, 4.1, Math.toRadians(76), 0, 0.17));
            Fx.show(new Blade(soul, who, yaw, 3.2, Math.toRadians(70), 0, 0.23));
         }
         case "kd_necromancer_grave_burst", "kd_necromancer_raise_the_fallen", "kd_necromancer_ossuary_bowmen", "kd_necromancer_ossuary_colossus", "kd_necromancer_ossuary_lance", "kd_necromancer_hex_of_withering" -> Cast.flash(soul, who, 0.6);
         case "kd_necromancer_blood_tide" -> Fx.show(new Tide(e == Hue.SHADOW ? Hue.BLOOD : e.or(Hue.BLOOD), who, p, yaw, r > 0 ? r : 10, 0.61));
         case "kd_necromancer_marrow_cage" -> Fx.show(new Cage(soul, q == null ? p : q, r > 0 ? r : 5, t > 0 ? t : 5));
         default -> {
            return false;
         }
      }

      return true;
   }

   // the string let go
   private static void twang(Hue e, int who, double yaw, double size) {
      Entity w = Minecraft.getInstance().level.getEntity(who);
      if (w != null) {
         double[] h = Fx.hand(w);
         Vec3 d = w.getViewVector(1);
         double k = Fx.own(w) ? 1.1 : 0.2;
         Fx.show(new Hoop(e, h[0] + d.x * k, h[1] + d.y * k, h[2] + d.z * k, d.x, d.y, d.z, 0.05, size, 0.26, 0.75).goes(5));
      }
   }

   private static boolean burst(String by, Hue e, double[] p, double r) {
      Hue soul = e == Hue.SHADOW ? Hue.SOUL : e.or(Hue.SOUL);
      switch (by) {
         case "kd_warrior_sundering_strike", "kd_necromancer_reap", "kd_warrior_earthsplitter", "kd_necromancer_blood_tide", "kd_warrior_whirling_ruin", "kd_warrior_harrowing_chains", "kd_necromancer_marrow_cage",
            "kd_ranger_skyfall_volley", "kd_ranger_horn_of_the_old_hunt", "kd_necromancer_night_of_open_graves", "kd_necromancer_hex_of_withering", "kd_ranger_smoke_veil" -> {
            // what the cast has drawn already; a glyph's own blast still shows
            if (by.equals("kd_ranger_horn_of_the_old_hunt") && r > 8) {
               Fx.show(new Ripple(e.or(Hue.HUNT), p[0], p[1], p[2], r, 0.35));
            }

            return usual(by, r);
         }
         case "kd_warrior_crater_leap" -> {
            if (fresh(by, p)) {
               Fx.show(new Quake(e.or(Hue.VALOR), Kind.SLAB, p[0], p[1], p[2], 5, 4, 0, 2.8, 0.2, 1.05, 0.9));
               Fx.show(new Burst(e, p[0], p[1], p[2], 4, false));
               Fx.shake(p[0], p[1], p[2], 0.7, 26);
            }
         }
         case "kd_necromancer_ossuary_colossus" -> {
            if (fresh(by, p)) {
               Fx.show(new Quake(soul, Kind.BONE, p[0], p[1], p[2], 6, 4, 0, 3, 0.22, 1.9, 1));
               Fx.show(new Burst(e, p[0], p[1], p[2], 5, false));
               Fx.show(new Soul(soul, p[0], p[1] + 0.4, p[2], 1.3, 1.8, 2));
               Fx.shake(p[0], p[1], p[2], 0.85, 30);
            }
         }
         case "kd_necromancer_grave_burst" -> {
            Fx.show(new Quake(soul, Kind.BONE, p[0], p[1], p[2], Math.max(1.6, r * 0.72), 4, 0, 1.7, 0.12, 1.15, 1));
            Fx.show(new Burst(e, p[0], p[1], p[2], r * 0.8, false));
            Fx.show(new Soul(soul, p[0], p[1] + 0.3, p[2], 0.85, 1.4, 2.4));
         }
         case "kd_ranger_snare_trap" -> {
            Fx.show(new Fangs(e.or(Hue.HUNT), p, Math.min(2, r * 0.6)));
            Fx.show(new Burst(e, p[0], p[1], p[2], r, false));
         }
         default -> {
            return false;
         }
      }

      return true;
   }

   // the size an ability's own damage comes in
   private static boolean usual(String by, double r) {
      return switch (by) {
         case "kd_warrior_whirling_ruin" -> Math.abs(r - 4) < 0.1;
         case "kd_warrior_harrowing_chains" -> Math.abs(r - 10) < 0.1;
         case "kd_necromancer_marrow_cage", "kd_ranger_skyfall_volley", "kd_ranger_smoke_veil" -> r > 4;
         case "kd_necromancer_hex_of_withering" -> r > 5;
         case "kd_ranger_horn_of_the_old_hunt", "kd_necromancer_night_of_open_graves" -> r > 8;
         default -> Math.abs(r - 1.2) < 0.05;
      };
   }

   // one landing is told more than once (the fall, then its damage)
   private static boolean fresh(String by, double[] p) {
      double[] l = LAST.get(by);
      if (l != null && Fx.now - l[0] < 0.45 && Math.abs(l[1] - p[0]) + Math.abs(l[2] - p[2]) < 3) {
         return false;
      }

      LAST.put(by, new double[]{Fx.now, p[0], p[2]});
      return true;
   }

   private static boolean lasting(String by, Hue e, double[] p, double r, double t, int who) {
      switch (by) {
         case "kd_ranger_skyfall_volley" -> Fx.show(new Volley(e.or(Hue.HUNT), p, r, t));
         case "kd_ranger_smoke_veil" -> Fx.show(new Veil(e.or(Hue.HUNT), p, r, t));
         case "kd_necromancer_hex_of_withering" -> Fx.show(new Haunt(e.or(Hue.SHADOW), e == Hue.SHADOW ? Hue.SOUL : e.or(Hue.SOUL), who, p, r, t, false));
         case "kd_necromancer_night_of_open_graves" -> Fx.show(new Haunt(e.or(Hue.SHADOW), e == Hue.SHADOW ? Hue.SOUL : e.or(Hue.SOUL), who, p, r, t, true));
         default -> {
            return false;
         }
      }

      return true;
   }

   private static void line(String by, Hue e, double[] p, double[] q, int who) {
      double dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2], len = Math.hypot(dx, dz);
      Entity w = Minecraft.getInstance().level.getEntity(who);
      if (!by.equals("kd_ranger_farstrike")) {       // a blow that runs on through the floor
         double yaw = Math.toDegrees(Math.atan2(-dx, dz));
         Fx.show(new Quake(e.or(Hue.VALOR), Kind.SLAB, p[0], p[1], p[2], Math.max(2, len), 0.3, yaw, 1.3, 0.15, 0.75, 1));
         if (w != null && Math.abs(w.getX() - p[0]) + Math.abs(w.getZ() - p[2]) < 2.5) {     // theirs, not a servant's
            Fx.show(new Blade(e.or(Hue.VALOR), who, yaw, 3.4, 0.95, 78, 0.12));
         }

         Fx.shake(p[0], p[1], p[2], 0.26, 14);
         return;
      }

      double[] a = w == null ? new double[]{p[0], p[1] + 1.4, p[2]} : Fx.hand(w);
      Vec3 from = new Vec3(p[0], p[1] + 1.5, p[2]), to = from.add(dx, dy, dz);
      if (w != null) {
         HitResult hit = Minecraft.getInstance().level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, w));
         to = hit.getLocation();
      }

      Fx.show(new Lance(e.or(Hue.HUNT), a, new double[]{to.x, to.y, to.z}));
   }

   private static void rise(String what, Hue e, double[] p) {
      switch (what) {
         case "kd_summon_warbanner", "kd_summon_briar_sentinel", "kd_summon_tempest_spire" -> {
            // these draw themselves once their picture is there
         }
         case "kd_summon_hawk", "kd_summon_spirit_wolf" -> Fx.show(new Grave(e.or(Hue.HUNT), p, 1.4, false));
         case "kd_summon_ossuary_colossus" -> Fx.show(new Grave(Hue.SOUL, p, 3.2, true));
         default -> Fx.show(new Grave(e == Hue.SHADOW ? Hue.SOUL : e.or(Hue.SOUL), p, 1.5, true));
      }
   }
}
