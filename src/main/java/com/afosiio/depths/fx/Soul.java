package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// A soul let go: it climbs, looks at you, and thins out.
final class Soul implements Fx.Show {
   private final Hue e;
   private final double x, z, size, life, rise, drift;
   private final int seed = Fx.R.nextInt(9000);
   private double y, age, dots;

   Soul(Hue e, double x, double y, double z, double size, double life, double rise) {
      this.e = e;
      this.x = x;
      this.y = y;
      this.z = z;
      this.size = size;
      this.life = life;
      this.rise = rise;
      this.drift = rnd(0, 6.283);
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      if (this.age >= this.life) {
         return false;
      }

      this.y += this.rise * dt * (0.5 + this.age / this.life);
      double k = Shapes.fade(this.age, this.life, 0.2, this.life * 0.55), px = this.x + Math.sin(this.age * 1.8 + this.drift) * 0.22, pz = this.z + Math.cos(this.age * 1.5 + this.drift) * 0.22;
      pen.kind(Kind.GHOST, this.seed).stand(Layer.GLOW, px, this.y, pz, this.size * 0.62, this.size, Hue.a(this.e.mid(), k * 0.85));
      Fx.STONE.lamp(px, this.y + this.size, pz, 3 + this.size, this.e.mid(), k * 0.45);
      for (this.dots += dt * 9 * Fx.much; this.dots > 1; this.dots--) {
         Fx.DOTS.add(Kind.GLOW).at(px + rnd(-0.2, 0.2) * this.size, this.y + rnd(0, 0.6), pz + rnd(-0.2, 0.2) * this.size).go(0, rnd(-0.3, 0.4), 0).lives(rnd(0.5, 1.1)).size(0.035, 0.01).args(1, 0).colour(this.e.core(), 0.8, this.e.edge(), 0.4);
      }

      return true;
   }
}
