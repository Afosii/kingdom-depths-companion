package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.Random;

// Farstrike let go: a line of light through everything, the air wound up around it and closing behind it.
final class Lance implements Fx.Show {
   private static final double LIFE = 0.75;
   private final Hue e;
   private final double[] a, b, d, s, u;
   private final double len;
   private final int seed = Fx.R.nextInt(9000);
   private double age;

   Lance(Hue e, double[] a, double[] b) {
      this.e = e;
      this.a = a;
      this.b = b;
      this.len = Math.max(0.1, Math.sqrt(Math.pow(b[0] - a[0], 2) + Math.pow(b[1] - a[1], 2) + Math.pow(b[2] - a[2], 2)));
      this.d = Shapes.unit(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
      this.s = Math.abs(this.d[1]) > 0.95 ? new double[]{1, 0, 0} : Shapes.unit(-this.d[2], 0, this.d[0]);
      this.u = new double[]{this.d[1] * this.s[2] - this.d[2] * this.s[1], this.d[2] * this.s[0] - this.d[0] * this.s[2], this.d[0] * this.s[1] - this.d[1] * this.s[0]};
      Fx.shake(a[0], a[1], a[2], 0.6, 20);
      for (double q = 1.6; q < this.len; q += 3.4) {
         double k = q;
         Fx.later(q / 170, () -> Fx.show(new Hoop(e, a[0] + this.d[0] * k, a[1] + this.d[1] * k, a[2] + this.d[2] * k, this.d[0], this.d[1], this.d[2], 0.15, 1.5 - k * 0.02, 0.5, 0.85)));
      }

      for (int i = some(this.len * 5); i > 0; i--) {
         double q = rnd(0, this.len), t = rnd(0, 6.283), c = Math.cos(t), v = Math.sin(t), k = rnd(0.8, 3.5);
         double wx = this.s[0] * c + this.u[0] * v, wy = this.s[1] * c + this.u[1] * v, wz = this.s[2] * c + this.u[2] * v;
         Fx.DOTS.add(Kind.GLOW).at(a[0] + this.d[0] * q + wx * 0.1, a[1] + this.d[1] * q + wy * 0.1, a[2] + this.d[2] * q + wz * 0.1).go(wx * k + this.d[0] * 5, wy * k + this.d[1] * 5, wz * k + this.d[2] * 5).lives(rnd(0.35, 1.1))
            .size(0.045, 0.01).falls(1.5, 1.8).args(1, 0).colour(e.core(), 1, e.edge(), 0.7);
      }

      for (int i = some(24); i > 0; i--) {
         Fx.DOTS.add(Kind.GLOW).at(b[0], b[1], b[2]).go(rnd(-6, 6) - this.d[0] * 3, rnd(-1, 6), rnd(-6, 6) - this.d[2] * 3).lives(rnd(0.3, 0.9)).size(0.055, 0.01).falls(10, 0.8).streaks(0.05).args(1, 0).colour(e.core(), 1, e.mid(), 0.7);
      }
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double k = 1 - this.age / LIFE;
      if (k <= 0) {
         return false;
      }

      double[] a = this.a, b = this.b;
      double w = 0.3 * k * k + 0.02;
      pen.kind(Kind.BEAM, this.seed).args(0, 0.1).streak(Layer.GLOW, a[0], a[1], a[2], b[0], b[1], b[2], w * 2.6, w * 3.4, Hue.a(this.e.edge(), k * 0.45), Hue.a(this.e.edge(), k * 0.45));
      pen.args(0.9, 0.25).streak(Layer.GLOW, a[0], a[1], a[2], b[0], b[1], b[2], w, w * 1.2, Hue.a(this.e.mid(), k), Hue.a(this.e.mid(), k));
      pen.args(1, 0).streak(Layer.GLOW, a[0], a[1], a[2], b[0], b[1], b[2], w * 0.35, w * 0.35, Hue.a(this.e.core(), k), Hue.a(this.e.core(), k));
      int n = Math.min(90, Math.max(8, (int)(this.len * 3 * Math.max(0.5, Fx.much))));
      double[] p = new double[n * 3];
      for (int c = 0; c < 2; c++) {                  // two threads wound round it, coming loose
         double r = 0.16 + (1 - k) * 0.6;
         for (int i = 0; i < n; i++) {
            double q = this.len * i / (n - 1), t = q * 1.9 - this.age * 7 + c * Math.PI, x = Math.cos(t) * r, y = Math.sin(t) * r;
            for (int j = 0; j < 3; j++) {
               p[i * 3 + j] = a[j] + this.d[j] * q + this.s[j] * x + this.u[j] * y;
            }
         }

         pen.kind(Kind.BEAM, this.seed + c).args(0.4, 0.3).ribbon(Layer.GLOW, p, n, 0.045, 0.045, Hue.a(this.e.mid(), k * 0.8), Hue.a(this.e.mid(), k * 0.8));
      }

      Random q = new Random(this.seed);
      for (int i = 0; i < 3; i++) {
         double f = (i + q.nextDouble()) / 3;
         Fx.STONE.lamp(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f, 6, this.e.mid(), k * 0.9);
      }

      pen.kind(Kind.FLARE, 0).args(0, this.age * 2).sprite(Layer.GLOW, b[0], b[1], b[2], 1.7 * k, 0, Hue.a(this.e.mid(), k));
      return true;
   }
}
