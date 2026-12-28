package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// A snare going off: iron teeth out of the floor, snapping together.
final class Fangs extends Around {
   private final int n = 9 + some(5);
   private final double r;

   Fangs(Hue e, double[] at, double r) {
      super(e, -1, at, r, 1.5);
      this.r = r;
      Fx.shake(at[0], at[1], at[2], 0.34, 14);
      for (int i = some(30); i > 0; i--) {
         double a = rnd(0, 6.283), s = rnd(1, 5);
         Fx.DOTS.add(Kind.GLOW).at(at[0] + Math.cos(a) * 0.5, at[1] + rnd(0.2, 1.2), at[2] + Math.sin(a) * 0.5).go(Math.cos(a) * s, rnd(0.5, 5), Math.sin(a) * s).lives(rnd(0.25, 0.8)).size(0.045, 0.01).falls(11, 0.6).streaks(0.05).args(1, 0)
            .colour(e.core(), 1, e.mid(), 0.7);
      }
   }

   @Override
   double in() {
      return 0.02;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double t = this.age, up = Shapes.spring(t / 0.09) * Math.min(1, Math.max(0, (this.life - t) / 0.35)), shut = Math.min(1, Math.max(0, (t - 0.06) / 0.07));
      double[] p = new double[18];
      for (int ring = 0; ring < 2; ring++) {
         int teeth = ring == 0 ? this.n : this.n - 3;
         double base = this.r * (ring == 0 ? 0.55 : 0.9), h = (ring == 0 ? 1.5 : 0.9) * up;
         for (int i = 0; i < teeth; i++) {
            double a = Math.PI * 2 * (i + ring * 0.5) / teeth + this.seed, c = Math.cos(a), s = Math.sin(a), lean = ring == 0 ? base * 0.8 * shut : -0.35;
            for (int j = 0; j < 6; j++) {
               double q = j / 5.0, d = base + Math.sin(q * Math.PI) * 0.16 - lean * q * q;
               p[j * 3] = this.x + c * d;
               p[j * 3 + 1] = this.floor - 0.08 + h * q;
               p[j * 3 + 2] = this.z + s * d;
            }

            Shapes.tube(pen, Kind.IRON, 0.7 * show, p, 6, 0.09, 0.012, 4, this.seed + i, Hue.a(this.e.mid(), 1));
         }
      }

      pen.kind(Kind.RING, this.seed).args(0.2, 0.6);
      this.lay(pen, this.r, t, Hue.a(this.e.mid(), show * 0.8 * Math.max(0, 1 - t)));
      Fx.STONE.lamp(this.x, this.floor + 0.8, this.z, this.r + 2, this.e.mid(), show * Math.max(0.15, 1 - t * 1.5));
   }
}
