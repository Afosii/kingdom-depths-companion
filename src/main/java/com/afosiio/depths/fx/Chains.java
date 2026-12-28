package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Harrowing Chains: hooks thrown out all around, biting into the floor, and hauled back in with whatever they caught.
final class Chains extends Around {
   private static final double THROW = 0.13, BITE = 0.2, HAUL = 0.5;
   private final double[] turn;
   private boolean bitten;
   private double scrape;

   Chains(Hue e, int who, double[] at, double r) {
      super(e, who, at, r, 0.95);
      this.turn = new double[5 + some(5)];
      for (int i = 0; i < this.turn.length; i++) {
         this.turn[i] = Math.PI * 2 * (i + rnd(-0.18, 0.18)) / this.turn.length;
      }

      Fx.shake(at[0], at[1], at[2], 0.3, 18);
   }

   @Override
   double in() {
      return 0.01;
   }

   @Override
   double out() {
      return 0.15;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double t = this.age, d = t < THROW ? Shapes.ease(t / THROW) : t < BITE ? 1 : 1 - Math.pow(Math.min(1, (t - BITE) / HAUL), 1.6);
      double len = 0.8 + (this.reach - 0.8) * d, from = this.y + (this.own ? 0.35 : this.tall * 0.55);
      if (t >= THROW && !this.bitten) {
         this.bitten = true;
         Fx.show(new Ripple(this.e, this.x, this.floor, this.z, this.reach, 0.7));
      }

      this.scrape += dt * 60 * Fx.much;
      boolean dust = this.scrape > 1 && t > THROW && d > 0.05;
      for (double a : this.turn) {
         double cx = Math.cos(a), cz = Math.sin(a), hx = this.x + cx * len, hz = this.z + cz * len, hy = Stone.ground(hx, this.floor + 0.8, hz) + (t < THROW ? 0.6 * (1 - d) : 0.12);
         this.chain(pen, new double[]{this.x + cx * 0.5, from, this.z + cz * 0.5}, new double[]{hx, hy, hz}, t < BITE ? 0.05 : 0.35 * d, show);
         this.hook(pen, hx, hy, hz, cx, cz);
         pen.kind(Kind.GLOW, 0).args(0.6, 0).sprite(Layer.GLOW, hx, hy + 0.1, hz, 0.42, 0, Hue.a(this.e.mid(), show * 0.55));
         if (dust) {
            Fx.DOTS.add(Kind.SMOKE).at(hx, hy, hz).go(cx + rnd(-0.6, 0.6), rnd(0.3, 1.1), cz + rnd(-0.6, 0.6)).lives(rnd(0.4, 0.9)).size(0.12, 0.45).falls(-0.1, 1.5).spins(rnd(-1, 1)).colour(this.e.smoke(), 0.34, this.e.smoke(), 0.1);
            Fx.DOTS.add(Kind.GLOW).at(hx, hy, hz).go(cx * rnd(0, 3) + rnd(-1.5, 1.5), rnd(1, 3.5), cz * rnd(0, 3) + rnd(-1.5, 1.5)).lives(rnd(0.2, 0.5)).size(0.035, 0.01).falls(11, 0.5).streaks(0.05).args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.7);
         }
      }

      if (this.scrape > 1) {
         this.scrape = 0;
      }

      Fx.STONE.lamp(this.x, this.y + 1, this.z, 6, this.e.mid(), 0.5 * show);
   }

   private void chain(Pen pen, double[] a, double[] b, double sag, double show) {
      double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      int n = Math.max(2, (int)(len / 0.44));
      double[] u = Shapes.unit(dx, dy, dz), s = Math.abs(u[1]) > 0.95 ? new double[]{1, 0, 0} : Shapes.unit(-u[2], 0, u[0]);
      double[] up = {u[1] * s[2] - u[2] * s[1], u[2] * s[0] - u[0] * s[2], u[0] * s[1] - u[1] * s[0]};
      double[] p = new double[21];
      double l = len / n * 0.68;
      for (int i = 0; i < n; i++) {
         double f = (i + 0.5) / n, x = a[0] + dx * f, y = a[1] + dy * f - Math.sin(Math.PI * f) * sag, z = a[2] + dz * f;
         double[] w = i % 2 == 0 ? s : up;                 // every other link is turned a quarter
         for (int j = 0; j < 7; j++) {
            double q = Math.PI * 2 * (j % 6) / 6, c = Math.cos(q) * l, k = Math.sin(q) * 0.105;
            p[j * 3] = x + u[0] * c + w[0] * k;
            p[j * 3 + 1] = y + u[1] * c + w[1] * k;
            p[j * 3 + 2] = z + u[2] * c + w[2] * k;
         }

         Shapes.tube(pen, Kind.IRON, 0.8 * show, p, 7, 0.034, 0.034, 3, this.seed + i, Hue.a(this.e.mid(), 1));
      }
   }

   private void hook(Pen pen, double x, double y, double z, double cx, double cz) {
      double[] p = new double[15];
      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 5; i++) {
            double q = i / 4.0, bend = Math.sin(q * 2.3) * 0.3;
            double out = 0.12 + 0.26 * Math.sin(q * 2.6) - q * 0.1;
            p[i * 3] = x + cx * out - cz * bend * side;
            p[i * 3 + 1] = y + 0.14 - q * q * 0.2;
            p[i * 3 + 2] = z + cz * out + cx * bend * side;
         }

         Shapes.tube(pen, Kind.IRON, 1, p, 5, 0.06, 0.012, 4, this.seed + side, Hue.a(this.e.mid(), 1));
      }
   }
}
