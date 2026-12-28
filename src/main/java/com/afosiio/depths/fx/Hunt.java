package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Horn of the Old Hunt: the call rolling out over the floor, and the old pack's wind running circles around whoever blew it.
final class Hunt extends Around {
   private double dots;
   private int calls;

   Hunt(Hue e, int who, double[] at, double life) {
      super(e, who, at, 4.2, life);
      Fx.shake(at[0], at[1], at[2], 0.3, 20);
   }

   @Override
   double out() {
      return 1.2;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      while (this.calls < 4 && this.age > this.calls * 0.24) {
         double h = this.own ? 0.4 : this.tall * 0.9;
         Fx.show(new Hoop(this.e, this.x, this.y + h, this.z, 0, 1, 0, 0.5, 12, 1.1, 0.75 - this.calls * 0.12));
         Fx.show(new Ripple(this.e, this.x, this.floor, this.z, 12, 0.7));
         this.calls++;
      }

      double written = Math.max(0, 1 - Math.max(0, this.age - 2) / 0.8);
      if (written > 0) {
         pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(this.age / 0.5) * 1.1, 3);
         this.lay(pen, 4, this.age * 0.5, Hue.a(this.e.mid(), written * 0.9));
      }

      int bands = 2 + (int)(3 * Fx.much), n = 16;
      double[] line = new double[n * 3];
      for (int i = 0; i < bands; i++) {
         double r = 2.1 + 1.6 * ((i * 0.41) % 1), a0 = this.age * (2.6 + 0.35 * i) + i * 2.1;
         for (int j = 0; j < n; j++) {
            double a = a0 - j * 0.12;                // low over the ground, bounding like a running animal
            line[j * 3] = this.x + Math.cos(a) * r;
            line[j * 3 + 1] = this.floor + 0.35 + Math.abs(Math.sin(a * 2.5 + i)) * (this.own ? 0.25 : 0.55);
            line[j * 3 + 2] = this.z + Math.sin(a) * r;
         }

         pen.kind(Kind.BEAM, this.seed + i * 17).args(0.2, 0.55).ribbon(Layer.GLOW, line, n, 0.24, 0.03, Hue.a(this.e.mid(), show * 0.6), Hue.a(this.e.edge(), 0));
      }

      for (this.dots += dt * 16 * Fx.much; this.dots > 1; this.dots--) {
         double a = rnd(0, 6.283), d = rnd(1.8, 4);
         Fx.DOTS.add(Kind.SMOKE).at(this.x + Math.cos(a) * d, this.floor + 0.15, this.z + Math.sin(a) * d).go(-Math.sin(a) * 3, rnd(0, 0.4), Math.cos(a) * 3).lives(rnd(0.6, 1.2)).size(0.2, 0.6).falls(-0.1, 1).spins(rnd(-0.6, 0.6)).colour(this.e.smoke(), 0.26 * show, this.e.smoke(), 0.05);
         this.ember(3.6, 1.2, 0.04);
      }

      Fx.STONE.lamp(this.x, this.y + 0.8, this.z, 6, this.e.mid(), 0.4 * show + Math.max(0, 0.8 - this.age));
   }
}
