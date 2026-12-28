package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Marrow Cage: ribs breaking out of the floor behind the wall of bone and closing over it.
final class Cage extends Around {
   private final double[][] ribs;
   private double dots;

   Cage(Hue e, double[] at, double r, double life) {
      super(e, -1, at, r + 1.2, life + 0.4);
      this.ribs = new double[(int)(r * 2) + some(r)][];
      for (int i = 0; i < this.ribs.length; i++) {
         this.ribs[i] = new double[]{Math.PI * 2 * i / this.ribs.length + rnd(-0.06, 0.06), rnd(0.88, 1.12), rnd(0, 0.16), r + 0.75};
      }

      double f = Stone.ground(at[0], at[1] + 0.4, at[2]);
      for (int i = 0; i < 7; i++) {
         double a = i * 0.8976;
         Quake.rubble(at[0] + Math.cos(a) * r, f, at[2] + Math.sin(a) * r, some(6), 2, 6);
      }

      for (int i = some(26); i > 0; i--) {
         double a = rnd(0, 6.283);
         Fx.DOTS.add(Kind.SMOKE).at(at[0] + Math.cos(a) * r, f + rnd(0.1, 0.5), at[2] + Math.sin(a) * r).go(Math.cos(a) * rnd(-0.6, 1.4), rnd(0.3, 1.4), Math.sin(a) * rnd(-0.6, 1.4)).lives(rnd(0.7, 1.5)).size(0.35, rnd(0.8, 1.4)).falls(-0.1, 1.5)
            .spins(rnd(-0.6, 0.6)).colour(0x6E655A, 0.4, 0x6E655A, 0.1);
      }

      Fx.shake(at[0], at[1], at[2], 0.5, 20);
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double t = this.age, sink = Math.max(0, 1 - Math.max(0, t - this.life + 0.5) / 0.5);
      pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.5) * 1.1, 4);
      this.lay(pen, this.reach - 1.2, t * 0.35, Hue.a(this.e.mid(), show * 0.85));
      double[] p = new double[30];
      for (double[] b : this.ribs) {
         double k = Shapes.spring((t - b[2]) / 0.22) * sink;
         if (k <= 0.02) {
            continue;
         }

         double c = Math.cos(b[0]), s = Math.sin(b[0]), h = 5 * b[1] * k;
         for (int i = 0; i < 10; i++) {              // out a little at the hip, then over the top towards the middle
            double q = i / 9.0, d = b[3] + 0.55 * Math.sin(q * 2.4) - 3.3 * q * q * q;
            p[i * 3] = this.x + c * d;
            p[i * 3 + 1] = this.floor - 0.2 + h * Math.sin(q * 1.75);
            p[i * 3 + 2] = this.z + s * d;
         }

         Shapes.tube(pen, Kind.BONE, 0.7, p, 10, 0.2, 0.035, 5, this.seed + (int)(b[0] * 40), Hue.a(this.e.mid(), 1));
      }

      Fx.STONE.lamp(this.x, this.floor + 1.2, this.z, this.reach, this.e.mid(), show * 0.5);
      for (this.dots += dt * 22 * Fx.much; this.dots > 1; this.dots--) {
         this.ember(this.reach - 1.4, 1.8, 0.045);
      }
   }
}
