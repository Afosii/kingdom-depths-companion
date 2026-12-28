package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Smoke Veil: a bank of smoke that swallows everybody in it. For whoever stands inside it's thin enough to fight in.
final class Veil extends Around {
   private final double[][] puffs;

   Veil(Hue e, double[] at, double r, double life) {
      super(e, -1, at, r, life + 0.8);
      this.puffs = new double[some(14 + r * 7)][];
      for (int i = 0; i < this.puffs.length; i++) {
         // angle, distance, height, size, turn, its own shape
         this.puffs[i] = new double[]{rnd(0, 6.283), r * Math.sqrt(Fx.R.nextDouble()) * 0.92, rnd(0.1, 1.9), rnd(1, 1.9), rnd(0, 6.283), Fx.R.nextInt(9000)};
      }

      for (int i = some(26); i > 0; i--) {
         double a = rnd(0, 6.283), s = rnd(4, 11);
         Fx.DOTS.add(Kind.SMOKE).at(at[0], at[1] + rnd(0.1, 0.9), at[2]).go(Math.cos(a) * s, rnd(0.2, 1.8), Math.sin(a) * s).lives(rnd(0.6, 1.2)).size(0.4, rnd(1, 1.7)).falls(-0.2, 2.8).spins(rnd(-0.8, 0.8)).colour(0x8C9694, 0.5, e.smoke(), 0.2);
      }
   }

   @Override
   double out() {
      return 1.1;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double cx = pen.cx - this.x, cz = pen.cz - this.z, inside = Math.max(0, Math.min(1, (this.reach + 1 - Math.hypot(cx, cz)) / 1.5));
      if (Math.abs(pen.cy - this.floor) > 5) {
         inside = 0;
      }

      for (double[] p : this.puffs) {
         double a = p[0] + this.age * 0.28 * (1.3 - p[1] / this.reach * 0.6), d = p[1] * Shapes.ease(this.age / 0.45);
         double px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d, py = this.floor + p[2] * (0.4 + 0.6 * show) + Math.sin(this.age * 0.8 + p[5]) * 0.12;
         double near = Math.min(1, Math.max(0, (pen.away(px, py, pz) - 1.2) / 2.4));
         int c = Hue.mix(this.e.smoke(), 0x9AA5A3, 0.25 + 0.45 * p[2] / 1.9);
         pen.kind(Kind.SMOKE, (int)p[5]).sprite(Layer.SMOKE, px, py, pz, p[3] * (0.55 + 0.45 * show) * (this.reach / 5), p[4] + this.age * 0.15, Hue.a(c, show * near * (inside > 0 ? 0.62 - 0.4 * inside : 0.62)));
      }

      pen.kind(Kind.RING, this.seed).args(0.07, 0.4);
      this.lay(pen, this.reach, this.age * 0.2, Hue.a(this.e.mid(), show * 0.5));
   }
}
