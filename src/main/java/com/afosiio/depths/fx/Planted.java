package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.Random;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

// Things that are set down and stay: the warbanner, the briar sentinel, a snare, a dead hand. The thing itself is the
// server's picture; this is what it does to the place around it.
final class Planted implements Fx.Show {
   private final Display.ItemDisplay prop;
   private final String what;
   private final Hue e;
   private final int seed = Fx.R.nextInt(9000);
   private final double reach;
   private double age, x, y, z, floor, dots, beat;
   private Stone.Face[] ground;
   private double[][] vines;

   Planted(Display.ItemDisplay prop, String what) {
      this.prop = prop;
      this.what = what;
      this.e = switch (what) {
         case "warbanner" -> Hue.VALOR;
         case "briar_sentinel" -> Hue.WILD;
         case "trap" -> Hue.HUNT;
         default -> Hue.SOUL;
      };
      this.reach = switch (what) {
         case "warbanner" -> 10;
         case "briar_sentinel" -> 2.4;
         default -> 1.3;
      };
   }

   private void begin() {
      Vec3 p = this.prop.position();
      this.x = p.x;
      this.y = p.y;
      this.z = p.z;
      this.floor = Stone.ground(p.x, p.y + 0.4, p.z);
      this.ground = Fx.STONE.floor(p.x, this.floor + 0.1, p.z, this.reach + 0.6);
      switch (this.what) {
         case "warbanner" -> {
            Fx.shake(this.x, this.y, this.z, 0.35, 18);
            Fx.show(new Quake(this.e, Kind.SLAB, this.x, this.floor, this.z, 2.6, 4, 0, 2.4, 0.16, 0.5, 1));
            Fx.show(new Ripple(this.e, this.x, this.floor, this.z, this.reach, 1));
         }
         case "briar_sentinel" -> {
            this.vines = new double[4 + some(4)][];
            Random q = new Random(this.seed);
            for (int i = 0; i < this.vines.length; i++) {      // which way, how far it reaches, how high, how it winds
               this.vines[i] = new double[]{Math.PI * 2 * (i + q.nextDouble() * 0.6) / this.vines.length, 0.9 + q.nextDouble() * 1.1, 0.35 + q.nextDouble() * 1.1, q.nextDouble() * 6.28, q.nextBoolean() ? 1 : -1};
            }

            Fx.show(new Quake(this.e, Kind.SLAB, this.x, this.floor, this.z, 1.7, 4, 0, 1.6, 0.16, 0.3, 0.6));
         }
         case "trap" -> Fx.show(new Ripple(this.e, this.x, this.floor, this.z, 1.6, 0.6));
         default -> {
            Quake.rubble(this.x, this.floor, this.z, some(9), 1.6, 5);
            for (int i = some(4); i > 0; i--) {
               Fx.DOTS.add(Kind.SMOKE).at(this.x + rnd(-0.2, 0.2), this.floor + 0.1, this.z + rnd(-0.2, 0.2)).go(rnd(-0.5, 0.5), rnd(0.3, 0.9), rnd(-0.5, 0.5)).lives(rnd(0.6, 1.2)).size(0.2, 0.55).falls(-0.1, 1.4).spins(rnd(-0.6, 0.6))
                  .colour(0x3A3029, 0.4, 0x3A3029, 0.1);
            }
         }
      }
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      if (this.prop.isRemoved()) {
         return false;
      }

      if (this.ground == null) {
         this.begin();
      }

      this.age += dt;
      double in = Math.min(1, this.age / 0.6);
      switch (this.what) {
         case "warbanner" -> this.banner(pen, dt, in);
         case "briar_sentinel" -> this.briar(pen, dt);
         case "trap" -> {
            double k = 0.45 + 0.25 * Math.sin(this.age * 3.2);
            pen.kind(Kind.RING, this.seed).args(0.12, 0.5);
            Stone.lay(pen, this.ground, this.x, this.z, 0.95, this.age * 0.5, Hue.a(this.e.mid(), in * k));
            this.beat += dt;
            if (this.beat > 1.3) {                   // the light runs along its teeth
               this.beat = 0;
               double a = rnd(0, 6.283);
               Fx.DOTS.add(Kind.FLARE).at(this.x + Math.cos(a) * 0.6, this.floor + 0.22, this.z + Math.sin(a) * 0.6).lives(0.5).size(0.22, 0.02).spins(2).colour(this.e.core(), 0.9, this.e.mid(), 0.5);
            }
         }
         default -> {
            pen.kind(Kind.GLOW, 0).args(0.2, 0);
            Stone.lay(pen, this.ground, this.x, this.z, 0.9, 0, Hue.a(this.e.mid(), in * 0.45));
            Fx.STONE.lamp(this.x, this.floor + 0.5, this.z, 2.2, this.e.mid(), 0.3 * in);
            for (this.dots += dt * 5 * Fx.much; this.dots > 1; this.dots--) {
               Fx.DOTS.add(Kind.GLOW).at(this.x + rnd(-0.4, 0.4), this.floor + 0.1, this.z + rnd(-0.4, 0.4)).go(0, rnd(0.4, 1.3), 0).lives(rnd(0.5, 1.1)).size(0.04, 0.01).args(1, 0).colour(this.e.core(), 0.9, this.e.edge(), 0.5);
            }
         }
      }

      return true;
   }

   private void banner(Pen pen, double dt, double in) {
      double r = this.reach * Shapes.ease(this.age / 0.8);
      pen.kind(Kind.RING, this.seed).args(0.04, 0.3);
      Stone.lay(pen, this.ground, this.x, this.z, r, this.age * 0.12, Hue.a(this.e.mid(), in * 0.8));
      pen.kind(Kind.RING, this.seed + 3).args(0.12, 0.8);
      Stone.lay(pen, this.ground, this.x, this.z, r * 0.985, -this.age * 0.2, Hue.a(this.e.edge(), in * 0.45));
      this.beat += dt;
      if (this.beat > 2) {                           // like a drum
         this.beat = 0;
         Fx.show(new Ripple(this.e, this.x, this.floor, this.z, this.reach, 0.4));
      }

      double k = in * (0.5 + 0.12 * Math.sin(this.age * 2.4));
      pen.kind(Kind.BEAM, this.seed).args(0.15, 0.25).streak(Layer.GLOW, this.x, this.floor, this.z, this.x, this.floor + 7, this.z, 0.5, 0.95, Hue.a(this.e.mid(), k * 0.5), this.e.mid() & 0xFFFFFF);
      Fx.STONE.lamp(this.x, this.floor + 2, this.z, 8, this.e.mid(), k);
      for (this.dots += dt * 26 * Fx.much; this.dots > 1; this.dots--) {
         double a = rnd(0, 6.283), d = Fx.R.nextInt(3) == 0 ? this.reach : this.reach * Math.sqrt(Fx.R.nextDouble());
         Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * d, this.floor + 0.06, this.z + Math.sin(a) * d).go(rnd(-0.2, 0.2), rnd(0.5, 1.5), rnd(-0.2, 0.2)).lives(rnd(0.8, 1.9)).size(rnd(0.025, 0.05), 0.01).falls(-0.2, 0.3).args(1, 0)
            .colour(this.e.core(), 0.95, this.e.edge(), 0.7);
      }
   }

   private void briar(Pen pen, double dt) {
      double[] p = new double[27];
      for (double[] v : this.vines) {
         double grown = Shapes.ease((this.age - 0.05) / 0.9);
         if (grown <= 0) {
            continue;
         }

         for (int i = 0; i < 9; i++) {
            double q = i / 8.0 * grown, a = v[0] + v[4] * q * 1.5, d = 0.25 + v[1] * q;
            double sway = Math.sin(this.age * 1.7 + v[3] + q * 4) * 0.05 * q;
            p[i * 3] = this.x + Math.cos(a) * d + sway;
            p[i * 3 + 1] = this.floor - 0.05 + v[2] * Math.sin(Math.PI * Math.min(1, q * 1.08)) + 0.04;
            p[i * 3 + 2] = this.z + Math.sin(a) * d + sway;
         }

         Shapes.tube(pen, Kind.IRON, 0.75, p, 9, 0.075, 0.018, 4, this.seed, Hue.a(this.e.mid(), 1));
         for (int i = 1; i < 8; i++) {               // thorns
            double t = v[3] + i * 2.4;
            double[] d = Shapes.unit(Math.cos(t), 0.6, Math.sin(t));
            Shapes.slab(pen, Kind.BONE, 0, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], d, 0.17 * grown, 0.03, 0, this.seed + i, Hue.a(this.e.mid(), 1));
         }
      }

      Fx.STONE.lamp(this.x, this.floor + 1, this.z, 3.5, this.e.mid(), 0.3);
      for (this.dots += dt * 7 * Fx.much; this.dots > 1; this.dots--) {
         double a = rnd(0, 6.283), d = rnd(0.2, 1.7);
         Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * d, this.floor + rnd(0.1, 1.6), this.z + Math.sin(a) * d).go(-Math.sin(a) * 0.5, rnd(-0.1, 0.5), Math.cos(a) * 0.5).lives(rnd(0.7, 1.6)).size(0.04, 0.015).falls(0.1, 0.4).args(0.8, 0)
            .colour(this.e.core(), 0.8, this.e.edge(), 0.6);
      }
   }
}
