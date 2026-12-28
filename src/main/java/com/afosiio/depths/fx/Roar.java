package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Gatehouse Roar: the shout itself, ring after ring of it, and the floor trembling under it.
final class Roar extends Around {
   private int waves;

   Roar(Hue e, int who, double[] at, double r) {
      super(e, who, at, r, 1.1);
      Fx.shake(at[0], at[1], at[2], 0.55, 22);
      Fx.show(new Quake(e, Kind.SLAB, at[0], at[1], at[2], 3.4, 4, 0, 1.8, 0.18, 0, 0.9));
      for (int i = some(46); i > 0; i--) {
         double a = rnd(0, 6.283), s = rnd(4, 11);
         Fx.DOTS.add(Kind.SMOKE).at(at[0] + Math.cos(a), at[1] + rnd(0.05, 0.4), at[2] + Math.sin(a)).go(Math.cos(a) * s, rnd(0.1, 0.8), Math.sin(a) * s).lives(rnd(0.6, 1.4)).size(0.35, rnd(0.9, 1.6)).falls(-0.1, 1.9).spins(rnd(-0.6, 0.6))
            .colour(e.smoke(), 0.34, e.smoke(), 0.1);
      }
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      while (this.waves < 4 && this.age > this.waves * 0.11) {
         double h = this.own ? 0.35 : this.tall * 0.8;
         Fx.show(new Hoop(this.e, this.x, this.y + h, this.z, 0, 1, 0, 0.6, this.reach * (1 - this.waves * 0.12), 0.75, 0.85 - this.waves * 0.15));
         Fx.show(new Ripple(this.e, this.x, this.floor, this.z, this.reach * (1 - this.waves * 0.1), 0.9 - this.waves * 0.18));
         this.waves++;
      }

      double k = 1 - this.age / this.life;
      for (int i = some(dt * 110 * k); i > 0; i--) {
         this.ember(this.reach * 0.6, 3.4, 0.05);
      }

      Fx.STONE.lamp(this.x, this.y + 1.2, this.z, this.reach, this.e.mid(), 1.1 * k * k);
   }
}
