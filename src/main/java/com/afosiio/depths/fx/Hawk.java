package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Hawkcall: the spirit of the hawk drops out of the air onto its prey, rakes it, and is gone upward again.
final class Hawk implements Fx.Show {
   private static final double DIVE = 0.2, LIFE = 0.75;
   private final Hue e;
   private final double[] from, prey, away;
   private final int seed = Fx.R.nextInt(9000);
   private double age, dots;

   Hawk(Hue e, double[] who, double[] prey) {
      this.e = e;
      this.prey = new double[]{prey[0], prey[1] + 1, prey[2]};
      double dx = prey[0] - who[0], dz = prey[2] - who[2], m = Math.max(0.5, Math.hypot(dx, dz));
      double up = Math.min(6.5, Stone.ceiling(prey[0], prey[1] + 1.2, prey[2], 8) - prey[1] - 0.6);
      this.from = new double[]{prey[0] - dx / m * 5.5, prey[1] + up, prey[2] - dz / m * 5.5};
      this.away = new double[]{prey[0] + dx / m * 5, prey[1] + up * 0.9, prey[2] + dz / m * 5};
   }

   private double[] at(double t) {
      double k = t < DIVE ? Math.pow(t / DIVE, 1.5) : (t - DIVE) / (LIFE - DIVE);
      double[] a = t < DIVE ? this.from : this.prey, b = t < DIVE ? this.prey : this.away, p = new double[3];
      double ease = t < DIVE ? k : Shapes.ease(k);
      for (int i = 0; i < 3; i++) {
         p[i] = a[i] + (b[i] - a[i]) * ease;
      }

      return p;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      double was = this.age;
      this.age += dt;
      double t = this.age;
      if (t >= LIFE) {
         return false;
      }

      double[] p = this.at(t), q = this.at(Math.max(0, t - 0.03));
      double[] d = t < 0.03 ? Shapes.unit(this.prey[0] - this.from[0], this.prey[1] - this.from[1], this.prey[2] - this.from[2]) : Shapes.unit(p[0] - q[0], p[1] - q[1], p[2] - q[2]);
      double show = Math.min(1, t / 0.05) * Math.min(1, (LIFE - t) / 0.3), flap = t < DIVE ? 0.75 : 0.25 + 0.55 * Math.sin((t - DIVE) * 24);
      double sx = -d[2], sz = d[0], m = Math.max(1e-6, Math.hypot(sx, sz));
      sx /= m;
      sz /= m;
      double[] line = new double[15];
      pen.kind(Kind.BEAM, this.seed);
      for (int side = -1; side <= 1; side += 2) {
         for (int f = 0; f < 5; f++) {               // the feathers of one wing, the long ones first
            double span = 1.55 - f * 0.2, back = 0.2 + f * 0.24;
            for (int i = 0; i < 5; i++) {
               double u = i / 4.0, out = span * u * (t < DIVE ? 0.62 : 1), sweep = back * u + (t < DIVE ? 0.75 * u * u : 0.2 * u * u), lift = Math.sin(u * 1.9) * flap * 0.65;
               line[i * 3] = p[0] + sx * side * out - d[0] * sweep;
               line[i * 3 + 1] = p[1] + lift - d[1] * sweep;
               line[i * 3 + 2] = p[2] + sz * side * out - d[2] * sweep;
            }

            pen.args(0.55, 0.15).ribbon(Layer.GLOW, line, 5, 0.17, 0.04, Hue.a(this.e.core(), show * 0.8), Hue.a(this.e.mid(), show * 0.75));
         }
      }

      pen.args(0.9, 0).streak(Layer.GLOW, p[0] + d[0] * 0.55, p[1] + d[1] * 0.55, p[2] + d[2] * 0.55, p[0] - d[0] * 0.95, p[1] - d[1] * 0.95, p[2] - d[2] * 0.95, 0.12, 0.3, Hue.a(this.e.core(), show), Hue.a(this.e.mid(), show * 0.5));
      pen.args(0.2, 0.6).streak(Layer.GLOW, p[0], p[1], p[2], p[0] - d[0] * 3.4, p[1] - d[1] * 3.4, p[2] - d[2] * 3.4, 0.5, 0.05, Hue.a(this.e.mid(), show * 0.5), this.e.edge() & 0xFFFFFF);
      pen.kind(Kind.GLOW, 0).args(0.4, 0).sprite(Layer.GLOW, p[0], p[1], p[2], 1.5, 0, Hue.a(this.e.mid(), show * 0.4));
      Fx.STONE.lamp(p[0], p[1], p[2], 6, this.e.mid(), show * 0.9);
      for (this.dots += dt * 90 * Fx.much; this.dots > 1; this.dots--) {
         Fx.DOTS.add(Kind.GLOW).at(p[0] + rnd(-0.6, 0.6), p[1] + rnd(-0.2, 0.3), p[2] + rnd(-0.6, 0.6)).go(-d[0] * 2 + rnd(-0.6, 0.6), rnd(-0.6, 0.4), -d[2] * 2 + rnd(-0.6, 0.6)).lives(rnd(0.3, 0.9)).size(0.05, 0.01).falls(0.8, 1.5).args(0.9, 0)
            .colour(this.e.core(), 0.9, this.e.edge(), 0.5);
      }

      if (was < DIVE && t >= DIVE) {
         Fx.show(new Rake(this.e, this.prey));
         Fx.shake(this.prey[0], this.prey[1], this.prey[2], 0.32, 15);
         for (int i = some(26); i > 0; i--) {
            Fx.DOTS.add(Kind.GLOW).at(this.prey[0], this.prey[1], this.prey[2]).go(rnd(-5, 5), rnd(-1, 5), rnd(-5, 5)).lives(rnd(0.25, 0.7)).size(0.05, 0.01).falls(9, 1).streaks(0.05).args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.7);
         }
      }

      return true;
   }

   // three claw marks, hanging in the air
   private static final class Rake implements Fx.Show {
      private final Hue e;
      private final double[] p;
      private double age;

      private Rake(Hue e, double[] p) {
         this.e = e;
         this.p = p;
      }

      @Override
      public boolean frame(Pen pen, double dt) {
         this.age += dt;
         double k = this.age / 0.13;
         if (k > 3) {
            return false;
         }

         double at = k < 1 ? Shapes.ease(k) : 1 + (k - 1) / 2;
         for (int i = -1; i <= 1; i++) {
            pen.kind(Kind.SLASH, i + 5).args(at - Math.abs(i) * 0.04, 0.95);
            double o = i * 0.34;
            pen.sprite(Layer.GLOW, this.p[0] - pen.ux * 0.9 + pen.lx * o, this.p[1] - pen.uy * 0.9 + pen.ly * o - 0.1, this.p[2] - pen.uz * 0.9 + pen.lz * o, 1.35, 0.75, Hue.a(this.e.mid(), Math.min(1, 3 - k)));
         }

         return true;
      }
   }
}
