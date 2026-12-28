package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// The ground opens and somebody's servant climbs out: a ring of thorns, earth thrown up, and claws that let go of it.
final class Grave extends Around {
   private final double r;
   private final double[][] claws;
   private final boolean bones;
   private double dots;

   // `bones`: something dead; otherwise a spirit that comes on the wind
   Grave(Hue e, double[] at, double r, boolean bones) {
      super(e, -1, at, r, bones ? 1.9 : 1.2);
      this.r = r;
      this.bones = bones;
      this.claws = new double[bones ? 4 + some(r * 1.6) : 0][];
      for (int i = 0; i < this.claws.length; i++) {
         this.claws[i] = new double[]{Math.PI * 2 * (i + rnd(-0.2, 0.2)) / this.claws.length, rnd(0.8, 1.3) * (0.55 + r * 0.32), rnd(0, 0.12), rnd(0, 6)};
      }

      double f = Stone.ground(at[0], at[1] + 0.4, at[2]);
      if (bones) {
         Fx.show(new Quake(e, Kind.SLAB, at[0], f, at[2], r * 0.95, 4, 0, 1.9, 0.14, r > 2 ? 0.55 : 0, 0.8));
         Quake.rubble(at[0], f, at[2], some(12 + r * 8), 2 + r * 0.6, 6 + r);
         Fx.show(new Soul(e, at[0] + rnd(-0.4, 0.4) * r, f + 0.3, at[2] + rnd(-0.4, 0.4) * r, 0.5 + r * 0.16, 1.5, 1.3));
         Fx.shake(at[0], at[1], at[2], 0.1 + r * 0.09, 12 + r * 3);
      }

      for (int i = some(bones ? 6 + r * 5 : 12); i > 0; i--) {
         double a = rnd(0, 6.283), s = rnd(0.5, 2.6) * (bones ? 1 : 2);
         Fx.DOTS.add(Kind.SMOKE).at(at[0], f + rnd(0.05, 0.4), at[2]).go(Math.cos(a) * s, rnd(0.2, 1), Math.sin(a) * s).lives(rnd(0.6, 1.3)).size(0.2, rnd(0.5, 1)).falls(-0.1, 1.8).spins(rnd(-0.8, 0.8)).colour(e.smoke(), 0.45, e.smoke(), 0.1);
      }
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double t = this.age;
      if (this.bones) {
         pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.35) * 1.1, 4);
         this.lay(pen, this.r, -t * 0.8, Hue.a(this.e.mid(), show * 0.95));
      } else {
         pen.kind(Kind.RING, this.seed).args(0.4, 0.8);
         this.lay(pen, this.r * (0.3 + 0.7 * Shapes.ease(t / 0.5)), t * 4, Hue.a(this.e.mid(), show * 0.9));
      }

      double[] p = new double[18];
      for (double[] c : this.claws) {
         double k = Shapes.spring((t - c[2]) / 0.18) * Math.min(1, Math.max(0, (this.life - 0.25 - t) / 0.35)), grip = 0.25 + 0.75 * Math.min(1, Math.max(0, (t - 0.25) / 0.5));
         if (k <= 0.02) {
            continue;
         }

         double ca = Math.cos(c[0]), sa = Math.sin(c[0]), len = c[1] * k;
         for (int i = 0; i < 6; i++) {               // up, out, and then over inwards as it takes hold
            double q = i / 5.0, d = this.r * 0.75 + Math.sin(q * 2.6) * 0.28 * len - q * q * 0.75 * len * grip;
            p[i * 3] = this.x + ca * d;
            p[i * 3 + 1] = this.floor - 0.1 + Math.sin(q * 1.9) * len;
            p[i * 3 + 2] = this.z + sa * d;
         }

         Shapes.tube(pen, Kind.BONE, 0.9, p, 6, 0.09 * (0.7 + this.r * 0.2), 0.012, 5, this.seed + (int)c[3], Hue.a(this.e.mid(), 1));
      }

      for (this.dots += dt * 30 * this.r * Fx.much; this.dots > 1; this.dots--) {
         this.ember(this.r * 0.9, 2.6, 0.045);
      }

      Fx.STONE.lamp(this.x, this.floor + 0.9, this.z, 3 + this.r * 1.3, this.e.mid(), show * 0.9);
   }
}
