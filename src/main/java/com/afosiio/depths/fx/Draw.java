package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Farstrike being drawn: everything around the bow runs into the arrow until it can't hold any more.
final class Draw extends Around {
   private double dots, rings;

   Draw(Hue e, int who, double[] at, double life) {
      super(e, who, at, 2.4, life);
   }

   @Override
   double in() {
      return 0.05;
   }

   @Override
   double out() {
      return 0.04;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      var w = net.minecraft.client.Minecraft.getInstance().level.getEntity(this.who);
      double[] h = Fx.hand(w);
      double k = this.age / this.life, far = this.own ? 0.9 : 1.9;
      for (this.dots += dt * (30 + 90 * k) * Fx.much; this.dots > 1; this.dots--) {
         double[] d = Shapes.unit(rnd(-1, 1), rnd(-0.7, 1), rnd(-1, 1));
         double t = rnd(0.18, 0.32), r = far * rnd(0.6, 1.1);
         Fx.DOTS.add(Kind.GLOW).at(h[0] + d[0] * r, h[1] + d[1] * r, h[2] + d[2] * r).go(-d[0] * r / t, -d[1] * r / t, -d[2] * r / t).lives(t).size(0.025, 0.045).streaks(0.06).args(1, 0).colour(this.e.edge(), 0.7, this.e.core(), 1);
      }

      double s = (this.own ? 0.16 : 0.42) * (0.3 + k), shiver = 1 + 0.12 * Math.sin(this.age * 60) * k;
      pen.kind(Kind.GLOW, 0).args(1, 0).sprite(Layer.GLOW, h[0], h[1], h[2], s * 1.6 * shiver, 0, Hue.a(this.e.mid(), show * (0.3 + 0.6 * k)));
      pen.kind(Kind.FLARE, 0).args(0, this.age * 4).sprite(Layer.GLOW, h[0], h[1], h[2], s * 2 * shiver, 0, Hue.a(this.e.core(), show * k));
      pen.kind(Kind.RING, this.seed).args(0.2, 0.7);
      this.lay(pen, 0.5 + 1.8 * (1 - k), this.age * 3, Hue.a(this.e.mid(), show * k * 0.9));
      this.rings += dt;
      if (this.rings > 0.24) {
         this.rings = 0;
         Fx.show(new Ripple(this.e, this.x, this.floor, this.z, 2.4, 0.25 + 0.4 * k));
      }

      Fx.STONE.lamp(h[0], h[1], h[2], 3 + 4 * k, this.e.mid(), k);
   }
}
