package com.afosiio.depths.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Zombie;

// What somebody wears on top of what the game gives them: horns, a crown, spikes, ribs, fire in the eyes. Built once, in
// blocks, for a wearer of ordinary size; Worn carries it along with their head and chest.
final class Suit {
   // Where a body has what. Head measures count from the neck, the others from the ground.
   record Body(double neck, double ahead, double crown, double half, double face, double chest, double shoulder, double wide, double deep, double scale) {
      static final Body MAN = new Body(1.5, 0, 0.5, 0.25, 0.25, 1.15, 1.46, 0.3, 0.14, 1);
      static final Body WITHER = new Body(1.5, 0, 0.5, 0.25, 0.25, 1.15, 1.46, 0.3, 0.14, 1.2);
      static final Body ILLAGER = new Body(1.5, 0, 0.625, 0.25, 0.25, 1.15, 1.46, 0.32, 0.2, 0.9375);
      static final Body GOLEM = new Body(1.94, 0.125, 0.75, 0.25, 0.36, 1.66, 2.06, 0.72, 0.36, 1);
      static final Body SPIDER = new Body(0.56, 0.19, 0.25, 0.25, 0.5, 0.7, 0.8, 0.26, 0.2, 1);
      static final Body BLAZE = new Body(1.5, 0, 0.25, 0.25, 0.25, 0.9, 1.2, 0.3, 0.2, 1);

      static Body of(Entity e) {
         return switch (e) {
            case IronGolem g -> GOLEM;
            case Spider s -> SPIDER;
            case Blaze b -> BLAZE;
            case WitherSkeleton w -> WITHER;
            case AbstractSkeleton s -> MAN;
            case Zombie z -> MAN;
            case AbstractIllager i -> ILLAGER;
            default -> {
               double k = e instanceof LivingEntity l ? Math.max(0.1, l.getScale()) : 1, h = e.getBbHeight() / k, w = e.getBbWidth() / k;
               yield new Body(h * 0.8, 0, h * 0.2, w * 0.3, w * 0.42, h * 0.5, h * 0.78, w * 0.45, w * 0.4, 1);
            }
         };
      }

      boolean man() {
         return this == MAN || this == WITHER || this == ILLAGER;
      }
   }

   // A bending rod: x to the side, y up, z ahead, three numbers a point.
   static final class Part {
      final boolean head;
      final int kind, sides, seed;
      final double heat, coat, w0, w1, sway;
      final double[] p;

      Part(boolean head, int kind, double heat, double coat, double w0, double w1, int sides, double sway, int seed, double[] p) {
         this.head = head;
         this.kind = kind;
         this.heat = heat;
         this.coat = coat;
         this.w0 = w0;
         this.w1 = w1;
         this.sides = sides;
         this.sway = sway;
         this.seed = seed;
         this.p = p;
      }
   }

   // what it's made of: bone (coat: how charred), iron (coat: how golden), crystal
   private record Stuff(int kind, double heat, double coat) {
      static final Stuff BONE = new Stuff(Kind.BONE, 0.8, 0), CHAR = new Stuff(Kind.BONE, 1, 0.85), IRON = new Stuff(Kind.IRON, 0.9, 0), HOT = new Stuff(Kind.IRON, 1.8, 0), GOLD = new Stuff(Kind.IRON, 0.25, 1), EMBER = new Stuff(Kind.BONE, 2.4, 0.8),
         GLASS = new Stuff(Kind.ICE, 0, 0);
   }

   final Hue hue;
   final Body b;
   final List<Part> parts = new ArrayList<>();
   final List<double[]> eyes = new ArrayList<>();       // on the head: x y z size
   final List<double[]> lights = new ArrayList<>();     // glowing tips: head? x y z size
   double[] core;                                       // y z size of a fire in the chest
   Hue mantle;                                          // rags of light down the back
   int orbiters, orbitKind = Kind.ICE;
   double orbitR, orbitY;
   double embers, smoke, drops;
   boolean ground;                                      // a ring under their feet
   private int seed = 11;

   private Suit(Hue hue, Body b) {
      this.hue = hue;
      this.b = b;
   }

   // ------------------------------------------------------------------ pieces

   private Suit rod(boolean head, Stuff m, double w0, double w1, double sway, double... p) {
      this.parts.add(new Part(head, m.kind, m.heat, m.coat, w0, w1, m.kind == Kind.ICE ? 4 : 5, sway, this.seed += 37, p));
      return this;
   }

   private Suit both(boolean head, Stuff m, double w0, double w1, double sway, double... p) {
      double[] q = p.clone();
      for (int i = 0; i < q.length; i += 3) {
         q[i] = -q[i];
      }

      return this.rod(head, m, w0, w1, sway, p).rod(head, m, w0, w1, sway, q);
   }

   private Suit eyes(double size) {
      if (this.b == Body.SPIDER) {
         for (int i = 0; i < 4; i++) {
            double x = 0.05 + 0.055 * i, y = 0.02 + (i % 2) * 0.09;
            this.eyes.add(new double[]{x, y, this.b.face + 0.02, size * (i == 0 ? 0.8 : 0.5)});
            this.eyes.add(new double[]{-x, y, this.b.face + 0.02, size * (i == 0 ? 0.8 : 0.5)});
         }
      } else {
         double y = this.b == Body.GOLEM ? 0.42 : this.b == Body.BLAZE ? 0 : this.b.crown * 0.47;
         this.eyes.add(new double[]{this.b.half * 0.48, y, this.b.face + 0.02, size});
         this.eyes.add(new double[]{-this.b.half * 0.48, y, this.b.face + 0.02, size});
      }

      return this;
   }

   // out of the temples, up, and then forward or back (curl above or below nothing)
   private Suit horns(Stuff m, double len, double curl, double wide) {
      double x = this.b.half * 0.92, y = this.b.crown * 0.74;
      double[] p = new double[21];
      for (int i = 0; i < 7; i++) {
         double k = i / 6.0;
         p[i * 3] = x + len * (0.62 * Math.sin(k * 1.9) - 0.12 * k * k);
         p[i * 3 + 1] = y + len * (0.95 * k * k + 0.1 * k);
         p[i * 3 + 2] = len * curl * k * k * (1.5 - 0.5 * k);
      }

      return this.both(true, m, wide, 0.006, 0, p);
   }

   // a stag's: a beam that sweeps back, with tines, each ending in a light if there's a colour for it
   private Suit antlers(Stuff m, double len, double wide, boolean lit) {
      double x = this.b.half * 0.7, y = this.b.crown * 0.94;
      this.both(true, m, wide, wide * 0.35, 0, x, y, 0, x + 0.16 * len, y + 0.3 * len, -0.1 * len, x + 0.42 * len, y + 0.62 * len, -0.14 * len, x + 0.5 * len, y + 1.05 * len, 0.02 * len);
      double[][] tines = {{0.16, 0.3, -0.1, 0.12, 0.5, 0.26}, {0.42, 0.62, -0.14, 0.78, 0.86, 0.04}, {0.46, 0.82, -0.08, 0.26, 1.14, -0.2}};
      for (double[] t : tines) {
         this.both(true, m, wide * 0.55, 0.006, 0, x + t[0] * len, y + t[1] * len, t[2] * len, x + (t[0] + t[3]) / 2 * len, y + (t[1] + t[4]) / 2 * len - 0.03, (t[2] + t[5]) / 2 * len, x + t[3] * len, y + t[4] * len, t[5] * len);
         if (lit) {
            for (int s = -1; s <= 1; s += 2) {
               this.lights.add(new double[]{1, s * (x + t[3] * len), y + t[4] * len, t[5] * len, 0.11 * len});
            }
         }
      }

      return this;
   }

   // a band around the head with `n` points, every other one lower
   private Suit crown(Stuff m, int n, double tall, double lean, double wide) {
      double r = this.b.half * 1.3, y = this.b.crown * 0.82;
      double[] band = new double[17 * 3];
      for (int i = 0; i < 17; i++) {
         double a = Math.PI * 2 * i / 16;
         band[i * 3] = Math.cos(a) * r;
         band[i * 3 + 1] = y;
         band[i * 3 + 2] = Math.sin(a) * r;
      }

      this.rod(true, m, wide * 0.9, wide * 0.9, 0, band);
      for (int i = 0; i < n; i++) {
         double a = Math.PI * 2 * i / n + Math.PI / 2, h = tall * (i % 2 == 0 ? 1 : 0.6), c = Math.cos(a), s = Math.sin(a);
         this.rod(true, m, wide, 0.006, 0, c * r, y, s * r, c * (r + lean * 0.35), y + h * 0.5, s * (r + lean * 0.35), c * (r + lean), y + h, s * (r + lean));
      }

      return this;
   }

   // a light on every tall point of such a crown
   private Suit tips(int n, double tall, double lean) {
      double r = this.b.half * 1.3 + lean;
      for (int i = 0; i < n; i += 2) {
         double a = Math.PI * 2 * i / n + Math.PI / 2;
         this.lights.add(new double[]{1, Math.cos(a) * r, this.b.crown * 0.82 + tall, Math.sin(a) * r, 0.09});
      }

      return this;
   }

   // a sunburst standing behind the head
   private Suit halo(Stuff m, int n, double r, double wide) {
      double y = this.b.crown * 0.55, z = -this.b.half * 1.35;
      double[] ring = new double[21 * 3];
      for (int i = 0; i < 21; i++) {
         double a = Math.PI * 2 * i / 20;
         ring[i * 3] = Math.cos(a) * r;
         ring[i * 3 + 1] = y + Math.sin(a) * r;
         ring[i * 3 + 2] = z;
      }

      this.rod(true, m, wide, wide, 0, ring);
      for (int i = 0; i < n; i++) {
         double a = Math.PI * 2 * (i + 0.5) / n, c = Math.cos(a), s = Math.sin(a), far = r * (i % 2 == 0 ? 1.75 : 1.4);
         this.rod(true, m, wide * 0.9, 0.006, 0, c * r, y + s * r, z, c * (r + far) / 2, y + s * (r + far) / 2, z, c * far, y + s * far, z);
      }

      return this;
   }

   private Suit shoulders(Stuff m, int n, double len, double wide) {
      for (int i = 0; i < n; i++) {
         double k = n == 1 ? 0.5 : i / (double)(n - 1), out = this.b.wide * (0.75 + 0.45 * k), y = this.b.shoulder + (this.b == Body.GOLEM ? 0.02 : 0.03) - 0.05 * k, l = len * (1 - 0.28 * k), z = (i % 2 == 0 ? 0.05 : -0.07) * (this.b == Body.GOLEM ? 2.4 : 1);
         double root = Math.min(out, this.b.wide * 0.62);          // rooted in the chest: arms move about
         this.both(false, m, wide * (1 - 0.2 * k), 0.006, 0, root, y - 0.12, z * 0.6, out, y - 0.03, z, out + l * (0.2 + 0.3 * k), y + l * 0.55, z * 1.3, out + l * (0.3 + 0.62 * k), y + l * (1 - 0.25 * k), z * 1.8);
      }

      return this;
   }

   private Suit spine(Stuff m, int n, double len, double wide) {
      boolean flat = this.b == Body.SPIDER;
      for (int i = 0; i < n; i++) {
         double k = (i + 0.5) / n, l = len * (0.7 + 0.6 * Math.sin(k * Math.PI));
         if (flat) {                                    // along the back, over the abdomen
            double z = 0.1 - 1.15 * k, y = this.b.shoulder + 0.1 * Math.sin(k * 2.6), side = (i % 3 - 1) * 0.16;
            this.rod(false, m, wide, 0.006, 0, side, y - 0.08, z, side * 1.4, y + l * 0.55, z - l * 0.12, side * 1.9, y + l, z - l * 0.4);
         } else {
            double y = this.b.shoulder - (this.b.shoulder - this.b.chest + 0.32) * k, z = -this.b.deep;
            this.rod(false, m, wide, 0.006, 0, 0, y, z + 0.03, 0, y + l * 0.2, z - l * 0.6, 0, y + l * 0.65, z - l);
         }
      }

      return this;
   }

   // a cage around the chest, open at the front where the fire is
   private Suit ribs(Stuff m, int n, double wide) {
      // bodies are boxes, so the cage is a rounded box as well, a finger wider than armour
      double w = this.b == Body.GOLEM ? 0.68 : this.b.man() ? 0.37 : this.b.wide * 1.1, d = this.b == Body.GOLEM ? 0.43 : this.b.man() ? 0.225 : this.b.deep * 1.2;
      for (int i = 0; i < n; i++) {
         double y = this.b.shoulder - 0.12 * (this.b == Body.GOLEM ? 1.4 : 1) - i * (this.b == Body.GOLEM ? 0.19 : 0.13), t = 1 - 0.06 * i;
         double[] p = new double[21];
         for (int j = 0; j < 7; j++) {
            double a = Math.PI * (-0.5 + 0.86 * j / 6.0);          // from the back round to beside the breastbone
            p[j * 3] = Math.sqrt(Math.max(0, Math.cos(a))) * w * t;
            p[j * 3 + 1] = y - 0.05 * Math.sin(Math.PI * j / 6.0) - 0.02 * j / 6.0;
            p[j * 3 + 2] = Math.signum(Math.sin(a)) * Math.sqrt(Math.abs(Math.sin(a))) * d * t;
         }

         this.both(false, m, wide, wide * 0.45, 0, p);
      }

      return this;
   }

   private Suit tusks(Stuff m, double len, double wide) {
      double x = this.b.half * 0.8, y = this.b.crown * 0.12, z = this.b.face * 0.85;
      return this.both(true, m, wide, 0.006, 0, x, y, z, x + len * 0.25, y - len * 0.12, z + len * 0.4, x + len * 0.28, y + len * 0.2, z + len * 0.78, x + len * 0.1, y + len * 0.62, z + len * 0.86);
   }

   // chains, tentacles, stitched-on legs: hang from the back and drag behind
   private Suit hang(Stuff m, int n, double len, double wide, double tip, double sway) {
      for (int i = 0; i < n; i++) {
         double k = n == 1 ? 0 : i / (double)(n - 1) * 2 - 1, x = k * this.b.wide * 1.1, y = this.b.shoulder - 0.06 - 0.1 * Math.abs(k), z = -this.b.deep - 0.02;
         double[] p = new double[24];
         for (int j = 0; j < 8; j++) {
            double t = j / 7.0;
            p[j * 3] = x * (1 + 0.6 * t);
            p[j * 3 + 1] = Math.max(0.06, y - len * t * (1 - 0.15 * Math.abs(k)));
            p[j * 3 + 2] = z - 0.16 * Math.sin(t * 2.2) - 0.1 * t * (i % 2);
         }

         this.rod(false, m, wide, tip, sway, p);
      }

      return this;
   }

   // legs folded out of the back like a spider's
   private Suit legs(Stuff m, double len, double wide) {
      for (int i = 0; i < 3; i++) {
         double y = this.b.shoulder - 0.08 - i * 0.15, up = 0.75 - i * 0.42, z = -this.b.deep;
         this.both(false, m, wide, 0.006, 0.25, 0.08, y, z, 0.3 * len, y + 0.35 * len * up, z - 0.22 * len, 0.78 * len, y + 0.72 * len * up, z - 0.26 * len, 1.02 * len, y + 0.3 * len * up - 0.1, z - 0.1 * len, 1.12 * len, y - 0.5 * len, z + 0.06 * len);
      }

      return this;
   }

   private Suit core(double size) {
      this.core = new double[]{this.b.chest, this.b.deep + 0.02, size};
      return this;
   }

   private Suit mantle(Hue h) {
      this.mantle = h;
      return this;
   }

   private Suit orbit(int kind, int n, double r, double y) {
      this.orbitKind = kind;
      this.orbiters = n;
      this.orbitR = r;
      this.orbitY = y;
      return this;
   }

   // embers rising, smoke at the feet, things dripping off them; how many a second
   private Suit air(double embers, double smoke, double drops) {
      this.embers = embers;
      this.smoke = smoke;
      this.drops = drops;
      return this;
   }

   private Suit ground() {
      this.ground = true;
      return this;
   }

   // ------------------------------------------------------------------ who wears what

   private static final Hue GRAVE = new Hue("grave", 0xEFFFE4, 0x8CF25E, 0x2C8F3A, 0x16241E), COLD = new Hue("cold", 0xF2FFFF, 0x5FD3E6, 0x1F6FA8, 0x18222A), ROT = new Hue("rot", 0xFFF0FA, 0xE070C0, 0x7A2C78, 0x2A3A18),
      LAMP = new Hue("lamp", 0xFFF4DC, 0xF2A34A, 0xB85A18, 0x2E2A24), TIDE = new Hue("tide", 0xF0FFFC, 0x4FD8C4, 0x1C7C92, 0x22383C), SLAG = new Hue("slag", 0xFFF0C8, 0xFF7A1A, 0xD8300A, 0x1C1512),
      VOID = new Hue("void", 0xF0E4FF, 0x9F6BFF, 0x5B1FB0, 0x120A1C), MIRROR = new Hue("mirror", 0xFFFFFF, 0xE8E4F0, 0x9A86D0, 0x2A2636), SUN = new Hue("sun", 0xFFFBE4, 0xF2C94C, 0xB8781A, 0x2A1A3A),
      BLIGHT = new Hue("blight", 0xFFF0FF, 0xD13FA8, 0x6A2A9A, 0x1E1420);

   static Hue realm(String realm) {
      return switch (realm) {
         case "hollows" -> ROT;
         case "temple" -> TIDE;
         case "forge" -> SLAG;
         case "throne" -> VOID;
         default -> COLD;
      };
   }

   // `look`: a servant's or a boss's own name, or "warden:<realm>", "elite:<realm>"
   static Suit of(String look, Entity e) {
      Body b = Body.of(e);
      int c = look.indexOf(':');
      if (c > 0) {
         return look.startsWith("warden") ? warden(look.substring(c + 1), b) : elite(look.substring(c + 1), b);
      }

      return switch (look) {
         // the Necromancer's
         case "kd_summon_skeletal_warrior" -> new Suit(GRAVE, b).eyes(0.085).horns(Stuff.BONE, 0.42, 0.55, 0.055).shoulders(Stuff.BONE, 2, 0.34, 0.05).spine(Stuff.BONE, 3, 0.24, 0.04).air(5, 0, 0);
         case "kd_summon_skeletal_archer" -> new Suit(GRAVE, b).eyes(0.075).antlers(Stuff.BONE, 0.42, 0.036, false).spine(Stuff.BONE, 4, 0.3, 0.032).air(4, 0, 0);
         case "kd_summon_grave_thrall" -> new Suit(GRAVE, b).eyes(0.1).ribs(Stuff.BONE, 3, 0.026).spine(Stuff.BONE, 4, 0.22, 0.036).air(8, 3, 0);
         case "kd_summon_ossuary_colossus" -> new Suit(GRAVE, b).eyes(0.1).horns(Stuff.BONE, 0.95, 0.7, 0.12).tusks(Stuff.BONE, 0.42, 0.06).ribs(Stuff.BONE, 4, 0.06).core(0.42).shoulders(Stuff.BONE, 4, 0.8, 0.13)
            .spine(Stuff.BONE, 5, 0.6, 0.1).air(16, 5, 0).ground();
         case "kd_summon_spirit_wolf" -> new Suit(Hue.HUNT, b).air(12, 0, 0);

         // the Crypt's
         case "crypt_bone_king" -> new Suit(COLD, b).eyes(0.1).crown(Stuff.GOLD, 10, 0.42, 0.1, 0.034).shoulders(Stuff.BONE, 3, 0.5, 0.07).ribs(Stuff.BONE, 4, 0.03).core(0.24).spine(Stuff.BONE, 5, 0.34, 0.05).mantle(Hue.SHADOW)
            .air(14, 5, 0).ground();
         case "crypt_candlewife" -> new Suit(COLD, b).eyes(0.085).candles().mantle(COLD).air(8, 2, 3);
         case "crypt_gravedigger" -> new Suit(COLD, b).eyes(0.09).spine(Stuff.IRON, 4, 0.42, 0.045).shoulders(Stuff.BONE, 2, 0.3, 0.06).hang(Stuff.IRON, 3, 1.0, 0.028, 0.02, 0.3).air(5, 6, 0);

         // the Hollows'
         case "hollows_halloran" -> new Suit(LAMP, b).eyes(0.09).antlers(Stuff.BONE, 0.8, 0.06, true).shoulders(Stuff.BONE, 3, 0.34, 0.06).spine(Stuff.BONE, 5, 0.36, 0.055).core(0.18).air(16, 5, 0).ground();
         case "hollows_lamplighter" -> new Suit(LAMP, b).eyes(0.075).antlers(Stuff.BONE, 0.6, 0.04, true).orbit(Kind.FLARE, 7, 0.95, 1.5).air(9, 2, 0);
         case "hollows_vessakith" -> new Suit(ROT, b).eyes(0.09).crown(Stuff.CHAR, 8, 0.26, 0.12, 0.03).spine(Stuff.CHAR, 12, 0.36, 0.05).tusks(Stuff.CHAR, 0.2, 0.035).brood().air(18, 4, 0).ground();

         // the Temple's
         case "temple_odran_vell" -> new Suit(TIDE, b).eyes(0.09).horns(Stuff.GLASS, 0.5, -0.4, 0.06).shoulders(Stuff.GLASS, 3, 0.38, 0.06).hang(Stuff.IRON, 4, 1.05, 0.028, 0.02, 0.35).air(8, 0, 8);
         case "temple_hoardshell" -> new Suit(SUN, b).eyes(0.09).spine(Stuff.GOLD, 11, 0.34, 0.055).tusks(Stuff.GOLD, 0.26, 0.045).air(10, 0, 3);
         case "temple_ysolde" -> new Suit(TIDE, b).eyes(0.09).crown(Stuff.GOLD, 9, 0.52, 0.04, 0.032).halo(Stuff.GLASS, 12, 0.42, 0.024).hang(Stuff.CHAR, 7, 1.35, 0.06, 0.008, 1).orbit(Kind.ICE, 6, 1.0, 1.3).air(10, 0, 10).ground();

         // the Forge's
         case "forge_ossric_vell" -> new Suit(SLAG, b).eyes(0.09).horns(Stuff.EMBER, 0.62, -0.5, 0.075).ribs(Stuff.HOT, 4, 0.03).core(0.22).shoulders(Stuff.EMBER, 3, 0.42, 0.065).hang(Stuff.IRON, 9, 1.35, 0.03, 0.022, 0.5).air(14, 4, 0);
         case "forge_the_ninety_ninth" -> new Suit(VOID, b).eyes(0.1).crown(Stuff.HOT, 9, 0.5, 0.22, 0.05).orbit(Kind.IRON, 9, 0.85, 1.1).air(20, 4, 0).ground();
         case "forge_korrag" -> new Suit(SLAG, b).eyes(0.12).horns(Stuff.EMBER, 1.0, 0.8, 0.15).tusks(Stuff.EMBER, 0.4, 0.06).ribs(Stuff.HOT, 4, 0.05).core(0.55).chimneys().shoulders(Stuff.EMBER, 4, 0.85, 0.15).hang(Stuff.IRON, 6, 1.5, 0.05, 0.035, 0.3).air(26, 6, 4).ground();

         // the Throne's
         case "throne_reflected_queen" -> new Suit(MIRROR, b).eyes(0.075).crown(Stuff.GOLD, 7, 0.24, 0.05, 0.02).halo(Stuff.GLASS, 14, 0.38, 0.022).orbit(Kind.ICE, 9, 0.95, 1.2).mantle(VOID).air(8, 0, 0);
         case "throne_dawn_promise" -> new Suit(SUN, b).eyes(0.07).halo(Stuff.GOLD, 16, 0.46, 0.028).crown(Stuff.CHAR, 7, 0.3, 0.02, 0.022).mantle(VOID).air(10, 5, 0).ground();
         case "throne_ser_hadrian" -> new Suit(VOID, b).eyes(0.09).horns(Stuff.CHAR, 0.55, -0.7, 0.065).shoulders(Stuff.GOLD, 3, 0.36, 0.06).mantle(VOID).air(8, 3, 0);
         case "throne_aurelion" -> new Suit(VOID, b).eyes(0.09).crown(Stuff.GOLD, 11, 0.6, 0.12, 0.045).tips(11, 0.6, 0.12).shoulders(Stuff.GOLD, 3, 0.48, 0.07).mantle(VOID).orbit(Kind.ICE, 7, 1.05, 1.35).core(0.18).air(18, 6, 0).ground();

         // out of the rifts
         case "throne_rift_guardian_morrowgrave" -> new Suit(BLIGHT, b).eyes(0.09).antlers(Stuff.BONE, 0.95, 0.055, true).ribs(Stuff.BONE, 4, 0.03).core(0.2).spine(Stuff.BONE, 6, 0.36, 0.05).shoulders(Stuff.BONE, 3, 0.36, 0.055).air(20, 4, 0).ground();
         case "throne_rift_guardian_scaldtide" -> new Suit(SLAG, b).eyes(0.11).horns(Stuff.GLASS, 0.85, -0.5, 0.13).ribs(Stuff.HOT, 4, 0.05).core(0.5).chimneys().shoulders(Stuff.GLASS, 4, 0.75, 0.14).air(16, 12, 6).ground();
         case "throne_rift_guardian_glassbrood" -> new Suit(VOID, b).eyes(0.09).crown(Stuff.GOLD, 7, 0.22, 0.08, 0.024).spine(Stuff.GLASS, 14, 0.42, 0.06).tusks(Stuff.CHAR, 0.2, 0.035).orbit(Kind.ICE, 6, 1.1, 1.0).air(14, 0, 0).ground();
         case "throne_rift_guardian_stitched_sovereign" -> new Suit(BLIGHT, b).eyes(0.1).crown(Stuff.BONE, 9, 0.44, 0.1, 0.036).ribs(Stuff.HOT, 4, 0.03).core(0.24).legs(Stuff.CHAR, 1.05, 0.05).mantle(VOID).air(18, 6, 0).ground();
         default -> look.contains("_") ? warden(look.substring(0, look.indexOf('_')), b) : elite("", b);
      };
   }

   private static Suit warden(String realm, Body b) {
      Suit s = new Suit(realm(realm), b).eyes(0.095);
      Stuff m = switch (realm) {
         case "temple" -> Stuff.GLASS;
         case "forge" -> Stuff.EMBER;
         case "throne" -> Stuff.CHAR;
         default -> Stuff.BONE;
      };
      if (realm.equals("hollows")) {
         s.antlers(m, 0.55, 0.045, true);
      } else if (b == Body.SPIDER) {
         s.crown(m, 7, 0.22, 0.08, 0.028);
      } else {
         s.horns(m, 0.5, realm.equals("throne") ? -0.6 : 0.6, 0.058);
      }

      if (b.man() || b == Body.GOLEM) {
         s.shoulders(m, 3, b == Body.GOLEM ? 0.55 : 0.36, b == Body.GOLEM ? 0.1 : 0.055);
      }

      return s.spine(m, b == Body.SPIDER ? 9 : 4, 0.3, 0.045).air(12, 4, 0).ground();
   }

   private static Suit elite(String realm, Body b) {
      Suit s = new Suit(realm(realm), b).eyes(0.075).air(4, 0, 0);
      return b.man() ? s.shoulders(realm.equals("forge") ? Stuff.EMBER : realm.equals("temple") ? Stuff.GLASS : Stuff.BONE, 2, 0.28, 0.05) : s;
   }

   // seven candles in a ring, their flames cold
   private Suit candles() {
      double r = this.b.half * 1.1, y = this.b.crown * 0.96;
      for (int i = 0; i < 7; i++) {
         double a = Math.PI * 2 * i / 7 + Math.PI / 2, x = Math.cos(a) * r, z = Math.sin(a) * r, h = 0.17 + 0.07 * (i * 3 % 4) / 3.0;
         this.rod(true, Stuff.BONE, 0.036, 0.03, 0, x, y, z, x, y + h * 0.5, z, x, y + h, z);
         this.lights.add(new double[]{1, x, y + h + 0.07, z, 0.1});
      }

      return this;
   }

   // eggs that glow through the abdomen
   private Suit brood() {
      for (int i = 0; i < 9; i++) {
         double a = i * 2.4, k = 0.55 + 0.45 * ((i * 5) % 9) / 9.0;
         this.lights.add(new double[]{0, Math.cos(a) * 0.32 * k, this.b.chest + 0.06 + 0.13 * k, -0.62 + Math.sin(a) * 0.36 * k, 0.12 + 0.04 * (i % 3)});
      }

      return this;
   }

   private Suit chimneys() {
      for (int i = 0; i < 2; i++) {
         double x = 0.3, y = this.b.shoulder - 0.2, z = -this.b.deep - 0.02, h = i == 0 ? 0.85 : 0.6;
         x += i * 0.17;
         this.both(false, Stuff.HOT, 0.085, 0.075, 0, x, y, z, x + 0.02, y + h * 0.5, z - 0.05, x + 0.05, y + h, z - 0.1);
         this.lights.add(new double[]{0, x + 0.05, y + h + 0.05, z - 0.1, 0.15});
         this.lights.add(new double[]{0, -x - 0.05, y + h + 0.05, z - 0.1, 0.15});
      }

      return this;
   }
}
