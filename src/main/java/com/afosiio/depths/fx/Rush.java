package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Somebody hurled forward: the air torn open behind them, dust off their heels, and for the heavy ones the floor cracking.
final class Rush extends Around {
   private static final int MOST = 22, PROW = 12;
   private final boolean heavy;
   private final double[] line = new double[MOST * 3];
   private final double[] band = new double[MOST * 3];
   private final double[] prow = new double[PROW * 3];
   private int n;
   private double gone, dust;

   Rush(Hue e, int who, double[] at, double life, boolean heavy) {
      super(e, who, at, 0, life + 0.3);
      this.heavy = heavy;
   }

   @Override
   double in() {
      return 0.03;
   }

   @Override
   double out() {
      return 0.3;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double dx = this.x - this.line[0], dy = this.y - this.line[1], dz = this.z - this.line[2], step = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (this.n == 0 || step > 0.3) {
         System.arraycopy(this.line, 0, this.line, 3, (MOST - 1) * 3);
         this.n = Math.min(MOST, this.n + 1);
         if (this.n > 1 && step < 6) {
            this.gone += step;
            if (this.gone > 2.1) {
               this.gone = 0;
               this.stamp(dx / step, dy / step, dz / step);
            }
         }
      }

      this.line[0] = this.x;
      this.line[1] = this.y;
      this.line[2] = this.z;
      if (this.n < 3) {
         return;
      }

      double sx = this.line[0] - this.line[6], sz = this.line[2] - this.line[8], m = Math.max(1e-6, Math.hypot(sx, sz));
      sx /= m;
      sz /= m;
      int bands = this.heavy ? 5 : 3;
      for (int b = 0; b < bands; b++) {
         double h = this.own ? 0.12 + b * 0.13 : 0.2 + (this.tall - 0.3) * b / (bands - 1), side = (b % 2 == 0 ? 1 : -1) * (0.3 + 0.12 * Math.sin(this.seed + b * 2.3));
         for (int i = 0; i < this.n; i++) {
            double sway = side + Math.sin(i * 0.7 + b + this.age * 9) * 0.07;
            this.band[i * 3] = this.line[i * 3] - sz * sway;
            this.band[i * 3 + 1] = this.line[i * 3 + 1] + h;
            this.band[i * 3 + 2] = this.line[i * 3 + 2] + sx * sway;
         }

         pen.kind(Kind.BEAM, this.seed + b * 31).args(0.25, 0.6).ribbon(Layer.GLOW, this.band, this.n, this.heavy ? 0.17 : 0.09, 0.02, Hue.a(this.e.mid(), show * 0.75), Hue.a(this.e.edge(), 0));
      }

      if (this.y - Stone.ground(this.x, this.y + 0.3, this.z) < 0.6) {   // the air thrown aside, as a ship throws water
         for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < PROW; i++) {
               double k = i / (PROW - 1.0), along = 3.1 - k * 4.4, wide = s * (0.05 + 1.75 * Math.pow(k, 0.75) + 0.05 * Math.sin(this.age * 31 + i));
               this.prow[i * 3] = this.x + sx * along - sz * wide;
               this.prow[i * 3 + 1] = this.y + 0.1 + 0.42 * k * (1 - k) * 2;
               this.prow[i * 3 + 2] = this.z + sz * along + sx * wide;
            }

            pen.kind(Kind.BEAM, this.seed + 400 + s * 17).args(0.25, 0.6).ribbon(Layer.GLOW, this.prow, PROW, this.heavy ? 0.1 : 0.05, this.heavy ? 0.3 : 0.14, Hue.a(this.e.core(), show * (this.heavy ? 0.85 : 0.6)), Hue.a(this.e.edge(), 0));
         }
      }

      for (this.dust += dt * (this.heavy ? 70 : 26) * Fx.much; this.dust > 1; this.dust--) {
         Fx.DOTS.add(Kind.SMOKE).at(this.x + rnd(-0.4, 0.4), this.y + rnd(0.02, 0.25), this.z + rnd(-0.4, 0.4)).go(-sx * rnd(0, 2) + rnd(-0.6, 0.6), rnd(0.2, 1), -sz * rnd(0, 2) + rnd(-0.6, 0.6)).lives(rnd(0.4, 1)).size(0.16, rnd(0.4, 0.75))
            .falls(-0.1, 2).spins(rnd(-0.6, 0.6)).colour(this.e.smoke(), 0.3, this.e.smoke(), 0.08);
         if (this.heavy || Fx.R.nextInt(3) == 0) {
            Fx.DOTS.add(Kind.GLOW).at(this.x + rnd(-0.3, 0.3), this.y + 0.08, this.z + rnd(-0.3, 0.3)).go(-sx * rnd(1, 5) + rnd(-1, 1), rnd(0.8, 3.4), -sz * rnd(1, 5) + rnd(-1, 1)).lives(rnd(0.25, 0.7)).size(0.04, 0.01).falls(10, 0.6).streaks(0.05)
               .args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.7);
         }
      }

      Fx.STONE.lamp(this.x, this.y + 0.7, this.z, 4.5, this.e.mid(), 0.5 * show);
   }

   private void stamp(double dx, double dy, double dz) {
      double f = Stone.ground(this.x, this.y + 0.3, this.z);
      if (!this.own) {
         Fx.show(new Hoop(this.e, this.x, this.y + 0.95, this.z, dx, dy, dz, 0.4, this.heavy ? 1.7 : 1.1, 0.4, this.heavy ? 0.6 : 0.4));
      }

      if (this.heavy && this.y - f < 0.8) {
         Fx.show(new Quake(this.e, Kind.SLAB, this.x, f, this.z, 1.5, 4, 0, 1.5, 0.1, 0.42, 0.8));
         Fx.shake(this.x, this.y, this.z, 0.24, 14);
      }
   }
}
