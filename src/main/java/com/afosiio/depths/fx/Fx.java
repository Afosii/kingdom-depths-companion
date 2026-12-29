package com.afosiio.depths.fx;

import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import com.afosiio.depths.Link;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

// The spell effects. The server says what happened and where ("a fire blast here, this big"); how it looks is up to us, and
// nothing in here can change what it did. With effects off the server goes back to its own particles and pictures.
public final class Fx {
   public static final String[] LEVELS = {"off", "low", "medium", "crazy"};
   private static final double[] MUCH = {0, 0.35, 0.65, 1};
   private static final int[] DOTS_MOST = {0, 700, 2200, 6000}, LAMPS = {0, 2, 6, 14}, FACES = {0, 2500, 9000, 26000};
   static final Random R = new Random();
   static final Dots DOTS = new Dots();
   static final Stone STONE = new Stone();
   private static final List<Show> SHOWS = new ArrayList<>(), FRESH = new ArrayList<>();
   private static final Map<Integer, String> PICTURES = new HashMap<>();     // the server's effect pictures we've met
   private static final Map<Integer, Hue> STARS = new HashMap<>();
   private static Object world;
   private static long last;
   private static boolean said, shaders;
   private static int ticks;
   private static double shake, shakeTime;
   static double now, much = 1;

   private Fx() {
   }

   // Something that's drawn for a while; false when it's over.
   interface Show {
      boolean frame(Pen pen, double dt);
   }

   public static void register() {
      Gpu.hook(Fx::frame);
   }

   public static int level() {
      return shaders ? 0 : Math.max(0, Math.min(3, Config.get().effects));
   }

   private static boolean on() {
      return Depths.on && Depths.effects && level() > 0;
   }

   public static void reset() {
      clear();
      Worn.forget();
      said = false;
   }

   private static void clear() {
      SHOWS.clear();
      FRESH.clear();
      PICTURES.clear();
      STARS.clear();
      DOTS.clear();
      STONE.clear();
      Acts.clear();
      Worn.clear();
      shake = 0;
   }

   static boolean show(Show s) {
      return SHOWS.size() + FRESH.size() < 400 && FRESH.add(s);
   }

   static void later(double secs, Runnable then) {
      double[] t = {0};
      show((pen, dt) -> {
         t[0] += dt;
         if (t[0] < secs) {
            return true;
         }

         then.run();
         return false;
      });
   }

   static <T extends Show> List<T> showing(Class<T> type) {
      List<T> l = new ArrayList<>();
      for (List<Show> from : List.of(SHOWS, FRESH)) {
         for (Show s : from) {
            if (type.isInstance(s)) {
               l.add(type.cast(s));
            }
         }
      }

      return l;
   }

   // how many of `n`, at this level of detail
   static int some(double n) {
      double k = n * much;
      return (int)k + (R.nextDouble() < k - (int)k ? 1 : 0);
   }

   static double rnd(double from, double to) {
      return from + R.nextDouble() * (to - from);
   }

   // ------------------------------------------------------------------ once a frame, once a tick

   private static void frame(Pen pen) {
      long t = System.nanoTime();
      double dt = last == 0 ? 0 : Math.min(0.1, (t - last) / 1e9);
      last = t;
      if (!on()) {
         if (!SHOWS.isEmpty() || !FRESH.isEmpty()) {
            clear();
         }

         return;
      }

      now += dt;
      Path.keep();
      Worn.keep();
      int lv = level();
      much = MUCH[lv];
      DOTS.most = DOTS_MOST[lv];
      shake = Math.max(0, shake - dt * (1.2 + shake * 1.6));
      shakeTime += dt;
      SHOWS.addAll(FRESH);
      FRESH.clear();
      SHOWS.removeIf(s -> {
         try {
            return !s.frame(pen, dt);
         } catch (RuntimeException e) {
            LoggerFactory.getLogger("Kingdom Depths").warn("An effect broke off", e);
            return true;
         }
      });
      DOTS.frame(pen, dt);
      STONE.shine(pen, now, LAMPS[lv], FACES[lv]);
   }

   public static void tick(Minecraft mc) {
      if (++ticks % 20 == 1) {
         shaders = shaderPack();
      }

      if (world != mc.level) {
         world = mc.level;
         clear();
      }

      if (!Depths.on || !Depths.effects || mc.level == null) {
         return;
      }

      boolean want = level() > 0;
      if (want != said) {
         said = want;
         Link.effects(want);
      }

      if (!want) {
         return;
      }

      for (Entity e : mc.level.entitiesForRendering()) {
         if (e instanceof Display.ItemDisplay d && !PICTURES.containsKey(d.getId())) {
            meet(d);
         }
      }

      if (ticks % 40 == 0) {
         PICTURES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
         if (STARS.size() > 40) {
            STARS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
         }
      }
   }

   // Iris and the like draw the world their own way and don't know our shaders, so then the usual effects stay.
   private static boolean shaderPack() {
      if (!FabricLoader.getInstance().isModLoaded("iris")) {
         return false;
      }

      try {
         Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
         return (boolean)c.getMethod("isShaderPackInUse").invoke(c.getMethod("getInstance").invoke(null));
      } catch (ReflectiveOperationException | RuntimeException e) {
         return true;
      }
   }

   // ------------------------------------------------------------------ the server's pictures

   private static String meet(Display.ItemDisplay d) {
      CustomModelData m = d.getSlot(0) == null ? null : d.getSlot(0).get().get(DataComponents.CUSTOM_MODEL_DATA);
      String s = m == null ? null : m.getString(0);
      if (s == null) {
         return "";                                // its item hasn't arrived yet, or it isn't one of ours
      }

      String name = s.startsWith("depths:fx_") ? s.substring(10) : "";
      if (PICTURES.put(d.getId(), name) == null && !name.isEmpty()) {
         if (name.equals("dart") || name.equals("fireball") || name.startsWith("bolt_") && !name.equals("bolt_physical")) {
            show(new Flyer(d, name));
         } else if (name.equals("star")) {
            show(new Star(d, () -> STARS.getOrDefault(d.getId(), Hue.HOLY)));
         } else if (name.equals("tempest_spire")) {
            show(new Spire(d));
         } else if (Depths.allEffects) {
            switch (name) {
               case "arrow" -> show(new Trail(d, Hue.HUNT, 0.12, false));
               case "thorn" -> show(new Trail(d, Hue.WILD, 0.11, false));
               case "bone_lance" -> show(new Trail(d, Hue.SOUL, 0.26, true));
               case "great_arrow" -> show(new Trail(d, Hue.HUNT, 0.3, true));
               case "warbanner", "briar_sentinel", "trap", "grave_hand" -> show(new Planted(d, name));
               default -> {
               }
            }
         }
      }

      return name;
   }

   // the ones we draw ourselves
   public static boolean hides(Entity e) {
      if (!(e instanceof Display.ItemDisplay d) || !on()) {
         return false;
      }

      String n = PICTURES.get(d.getId());
      if (n == null) {
         n = meet(d);
      }

      return switch (n) {
         case "dart", "fireball", "star", "rift", "ring_frost", "spikes_frost", "ward", "sigil_frost", "icicle", "sigil_fire", "meteor", "ring_fire" -> true;
         case "slash_steel", "slash_shadow", "roar", "whirl", "spikes_stone", "spikes_bone", "crater", "chains", "sigil_target", "sigil_hunt", "sigil_hex", "sigil_grave", "rib", "blood_wave" -> Depths.allEffects;
         default -> n.startsWith("bolt_") && !n.equals("bolt_physical");
      };
   }

   // ------------------------------------------------------------------ what the server tells us

   public static void hear(JsonObject o) {
      if (!on()) {
         return;
      }

      if (o.get("k").getAsString().equals("looks")) {
         Worn.hear(o);
         return;
      }

      double[] p = at(o, "p"), q = at(o, "q");
      Hue e = Hue.of(o.has("e") ? o.get("e").getAsString() : "");
      double r = o.has("r") ? o.get("r").getAsDouble() : 0, t = o.has("t") ? o.get("t").getAsDouble() : 0;
      int who = o.has("w") ? o.get("w").getAsInt() : -1;
      String kind = o.get("k").getAsString();
      if (Depths.allEffects && Acts.hear(kind, o, e, p, q, r, t, who)) {
         return;
      }

      switch (kind) {
         case "cast" -> Cast.of(o.get("id").getAsString(), e, who, t);
         case "burst" -> burst(e, p, Math.max(0.4, Math.min(14, r)));
         case "arc" -> show(new Arc(e, near(p), q));
         case "zone" -> show(new Pool(e, p[0], p[1], p[2], r, t));
         case "storm" -> show(new Storm(e, p[0], p[1], p[2], r, t, who, o.has("s")));
         case "fall" -> show(new Fall(e, p[0], p[1], p[2], r, t));
         case "step" -> {
            show(new Rift(e, p[0], p[1], p[2], q));
            show(new Rift(e, q[0], q[1], q[2], null));
         }
         case "raise" -> show(new Ascend(who, p));
         case "star" -> STARS.put(who, e);
         case "orbit" -> show(new Orbit(e, who, o.get("n").getAsInt(), r, t));
         default -> {
         }
      }
   }

   private static double[] at(JsonObject o, String k) {
      if (!o.has(k)) {
         return null;
      }

      JsonArray a = o.getAsJsonArray(k);
      return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
   }

   private static void burst(Hue e, double[] p, double r) {
      for (Storm s : showing(Storm.class)) {
         if (s.pulse(p, r)) {
            return;                                 // its own beat, not a blast
         }
      }

      for (Star s : showing(Star.class)) {
         if (s.pulse(p, r)) {
            return;
         }
      }

      boolean star = false;
      for (Fall f : showing(Fall.class)) {
         star |= f.lands(p);
      }

      show(new Burst(e, p[0], p[1], p[2], r, star));
   }

   // ------------------------------------------------------------------ people

   static Vec3 pos(Entity e, Pen pen) {
      return e.getPosition(pen.part);
   }

   static boolean own(Entity e) {
      Minecraft mc = Minecraft.getInstance();
      return e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
   }

   // where a spell leaves them: the hand, for ourselves the corner of the screen where it is
   static double[] hand(Entity e) {
      Minecraft mc = Minecraft.getInstance();
      if (own(e)) {
         var c = mc.gameRenderer.getMainCamera();
         Vec3 p = c.position();
         var f = c.forwardVector();
         var l = c.leftVector();
         var u = c.upVector();
         return new double[]{p.x + f.x() * 1.1 - l.x() * 0.55 - u.x() * 0.4, p.y + f.y() * 1.1 - l.y() * 0.55 - u.y() * 0.4, p.z + f.z() * 1.1 - l.z() * 0.55 - u.z() * 0.4};
      }

      Vec3 p = e.getPosition(1);
      double a = Math.toRadians(e.getViewYRot(1)), s = Math.sin(a), k = Math.cos(a);
      return new double[]{p.x - s * 0.6 - k * 0.42, p.y + 1.25, p.z + k * 0.6 - s * 0.42};
   }

   // a bolt the server starts between someone's eyes leaves their hand instead
   private static double[] near(double[] p) {
      for (Spire s : showing(Spire.class)) {
         double[] orb = s.orb(p);
         if (orb != null) {
            return orb;
         }
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         for (Entity e : mc.level.players()) {
            Vec3 eye = e.getEyePosition();
            double dx = eye.x - p[0], dy = eye.y - p[1], dz = eye.z - p[2];
            if (dx * dx + dy * dy + dz * dz < 0.6) {
               return hand(e);
            }
         }
      }

      return p;
   }

   // ------------------------------------------------------------------ shaking

   static void shake(double x, double y, double z, double strength, double reach) {
      Vec3 c = Minecraft.getInstance().gameRenderer.getMainCamera().position();
      double d = Math.sqrt(c.distanceToSqr(x, y, z));
      shake = Math.min(1, Math.max(shake, strength * Math.max(0, 1 - d / reach)));
   }

   // The picture rolls and jolts; where you aim stays where it was.
   public static void shake(PoseStack pose) {
      if (shake <= 0.01 || !Config.get().shake || !on()) {
         return;
      }

      double k = shake * shake, t = shakeTime;
      pose.mulPose(new Quaternionf().rotateZ((float)Math.toRadians(k * 2.6 * (Math.sin(t * 41) + 0.6 * Math.sin(t * 67 + 1)))));
      pose.translate(k * 0.11 * Math.sin(t * 53 + 2), k * 0.13 * Math.sin(t * 47), 0);
   }
}
