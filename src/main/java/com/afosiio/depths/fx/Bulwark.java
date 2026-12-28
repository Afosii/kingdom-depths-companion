package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Iron Bulwark: the clang of it going up, and a rim of light on the floor for as long as it holds.
final class Bulwark extends Around {
   private double sparks;
   private boolean rung;

   Bulwark(Hue e, int who, double[] at, double life) {
      super(e, who, at, 1.9, life);
   }

   private void ring(double strength) {
      Fx.show(new Hoop(this.e, this.x, this.y + (this.own ? 0.3 : 1), this.z, 0, 1, 0, 0.5, 2.6, 0.4, strength));
      for (int i = some(26); i > 0; i--) {
         double a = rnd(0, 6.283), s = rnd(2, 6);
         Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * 1.1, this.y + (this.own ? rnd(0.05, 0.5) : rnd(0.1, 1.7)), this.z + Math.sin(a) * 1.1).go(Math.cos(a) * s, rnd(0, 3), Math.sin(a) * s).lives(rnd(0.25, 0.7)).size(0.045, 0.01).falls(10, 0.8)
            .streaks(0.05).args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.7).floor(this.floor + 0.02);
      }
   }

   @Override
   void over() {
      this.ring(0.6);
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      if (!this.rung) {
         this.rung = true;
         this.ring(1);
         Fx.shake(this.x, this.y, this.z, 0.22, 12);
      }

      double left = this.life - this.age, k = show * (left < 1.5 ? 0.65 + 0.35 * Math.sin(this.age * 20) : 1);
      pen.kind(Kind.RING, this.seed).args(0.1, 0.45);
      this.lay(pen, 1.7, this.age * 0.8, Hue.a(this.e.mid(), k * 0.85));
      pen.kind(Kind.RING, this.seed + 7).args(0.3, 0.7);
      this.lay(pen, 1.45, -this.age, Hue.a(this.e.mid(), k * 0.35));
      for (this.sparks += dt * 12 * Fx.much; this.sparks > 1; this.sparks--) {
         double a = rnd(0, 6.283);
         Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * 1.55, this.floor + 0.05, this.z + Math.sin(a) * 1.55).go(0, this.own ? rnd(0.1, 0.5) : rnd(0.6, 1.9), 0).lives(rnd(0.4, 0.9)).size(0.04, 0.01).args(1, 0).colour(this.e.core(), 0.9, this.e.edge(), 0.7);
      }

      Fx.STONE.lamp(this.x, this.y + 0.8, this.z, 4.5, this.e.mid(), 0.45 * k);
   }
}
