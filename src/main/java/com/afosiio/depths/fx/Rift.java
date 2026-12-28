package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;

// Veilstep: the air tears open where they left and where they come out, and a streak joins the two.
final class Rift implements Fx.Show {
   private static final double LIFE = 0.85;
   private final Hue e;
   private final double x, y, z;
   private final double[] line;
   private final int seed = Fx.R.nextInt(9000);
   private double age;

   Rift(Hue e, double x, double y, double z, double[] to) {
      this.e = e;
      this.x = x;
      this.y = y + 1.05;
      this.z = z;
      this.line = to == null ? null : Shapes.jag(Fx.R, new double[]{x, this.y, z}, new double[]{to[0], to[1] + 1.05, to[2]}, 0.35, 4);
      for (int i = Fx.some(26); i > 0; i--) {
         double a = rnd(0, 6.283), h = rnd(-1, 1);
         Fx.DOTS.add(Kind.FLARE).at(x + Math.cos(a) * 0.4, this.y + h, z + Math.sin(a) * 0.4).go(Math.cos(a) * rnd(0.6, 2.4), rnd(-0.6, 1.6), Math.sin(a) * rnd(0.6, 2.4)).lives(rnd(0.4, 1.1)).size(rnd(0.1, 0.22), 0.01)
            .falls(0, 1.4).spins(rnd(-3, 3)).colour(e.core(), 1, e.mid(), 0.7);
      }

      if (this.line != null) {
         int n = this.line.length / 3;
         for (int i = Fx.some(44); i > 0; i--) {
            int o = Fx.R.nextInt(n) * 3;
            Fx.DOTS.add(Fx.R.nextBoolean() ? Kind.GLOW : Kind.FLARE).at(this.line[o] + rnd(-0.3, 0.3), this.line[o + 1] + rnd(-0.8, 0.8), this.line[o + 2] + rnd(-0.3, 0.3)).go(rnd(-0.3, 0.3), rnd(0, 0.7), rnd(-0.3, 0.3))
               .lives(rnd(0.4, 1.2)).size(rnd(0.05, 0.16), 0.01).spins(rnd(-2, 2)).args(1, 0).colour(e.core(), 0.9, e.edge(), 0.7);
         }
      }

      Fx.show(new Ripple(e, x, y, z, 2, 0.9));
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age / LIFE;
      if (t >= 1) {
         return false;
      }

      double open = t < 0.25 ? Shapes.ease(t / 0.25) : 1 - Math.pow((t - 0.25) / 0.75, 2.2);
      if (pen.away(this.x, this.y, this.z) > 1.1) {
         pen.kind(Kind.RIFT, this.seed).args(0.12 + 0.62 * open, 0).stand(Layer.GLOW, this.x, this.y - 1.35, this.z, 1.35, 1.35, Hue.a(this.e.mid(), Math.min(1, open * 1.6)));
      }

      if (this.line != null) {
         double k = Math.max(0, 1 - this.age / 0.45);
         int n = this.line.length / 3;
         pen.kind(Kind.BEAM, this.seed).args(0, 0.8).ribbon(Layer.GLOW, this.line, n, 0.75 * k, 0.45 * k, Hue.a(this.e.edge(), k * 0.8), Hue.a(this.e.edge(), k * 0.8));
         pen.args(1, 0.2).ribbon(Layer.GLOW, this.line, n, 0.16 * k, 0.1 * k, Hue.a(this.e.mid(), k), Hue.a(this.e.core(), k));
      }

      Fx.STONE.lamp(this.x, this.y, this.z, 6.5, this.e.mid(), open * 1.1);
      return true;
   }
}
