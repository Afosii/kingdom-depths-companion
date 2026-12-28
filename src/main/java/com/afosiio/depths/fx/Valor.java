package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Last Stand of Valdris: the floor breaks under them, light breaks out of it, and they burn like a forge until it's over.
final class Valor extends Around {
   private double fire, embers, beat;

   Valor(Hue e, int who, double[] at, double life) {
      super(e, who, at, 4.5, life);
      Fx.shake(at[0], at[1], at[2], 0.7, 26);
      Fx.show(new Quake(e, Kind.SLAB, at[0], at[1], at[2], 5, 4, 0, 3.2, 0.28, 0.8, 1));
      Fx.show(new Ripple(e, at[0], at[1], at[2], 9, 1));
   }

   @Override
   double out() {
      return 1;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double t = this.age, start = Math.max(0, 1 - t / 1.3);
      if (start > 0) {                               // the light out of the cracks
         int n = 4 + (int)(7 * Fx.much);
         for (int i = 0; i < n; i++) {
            double a = i * 2.39996 + this.seed, d = 1.2 + 2.9 * ((i * 0.37 + this.seed * 0.1) % 1), px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d, k = Math.min(1, t / 0.12) * start;
            pen.kind(Kind.BEAM, this.seed + i).args(0.4, 0.2).streak(Layer.GLOW, px, this.floor, pz, px, this.floor + 6.5 * k, pz, 0.16, 0.3, Hue.a(this.e.mid(), k * 0.85), this.e.mid() & 0xFFFFFF);
         }
      }

      pen.kind(Kind.RING, this.seed).args(0.22, 0.8);
      this.lay(pen, 2.1 + 0.12 * Math.sin(t * 4), t * 1.2, Hue.a(this.e.mid(), show * 0.7));
      this.beat += dt;
      if (this.beat > 1.6) {
         this.beat = 0;
         Fx.show(new Ripple(this.e, this.x, this.floor, this.z, this.reach, 0.5));
      }

      for (this.fire += dt * (this.own ? 9 : 26) * Fx.much * show; this.fire > 1; this.fire--) {
         double a = rnd(0, 6.283), d = this.own ? rnd(1, 1.6) : rnd(0.3, 0.75);
         Fx.DOTS.add(Kind.FIRE).at(this.x + Math.cos(a) * d, this.floor + rnd(0.05, 0.3), this.z + Math.sin(a) * d).go(Math.cos(a) * 0.3, this.own ? rnd(0.2, 0.6) : rnd(1, 2.6), Math.sin(a) * 0.3).lives(rnd(0.4, 0.8)).size(0.2, this.own ? 0.22 : 0.42).falls(-0.6, 0.8)
            .spins(rnd(-1, 1)).args(0.1, 0.9).colour(this.e.mid(), 0.7, this.e.edge(), 0.6);
      }

      for (this.embers += dt * 42 * Fx.much * show; this.embers > 1; this.embers--) {
         this.ember(this.reach, 2.4, 0.045);
      }

      Fx.STONE.lamp(this.x, this.y + 1.2, this.z, 7.5, this.e.mid(), show * (0.75 + 0.1 * Math.sin(t * 11)) + start);
   }
}
