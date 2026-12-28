package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;

// Ground that keeps hurting: molten stone with flames on it, frost, a crackling patch, a poisoned puddle.
final class Pool implements Fx.Show {
   private final Hue e;
   private final double x, z, r, life, floor;
   private final Stone.Face[] ground;
   private final double[][] flames;
   private final int seed = Fx.R.nextInt(9000);
   private double age, dots, spark;

   Pool(Hue e, double x, double y, double z, double r, double life) {
      this.e = e;
      this.x = x;
      this.z = z;
      this.r = r;
      this.life = life + 0.3;
      this.floor = Stone.ground(x, y + 0.5, z);
      this.ground = Fx.STONE.floor(x, this.floor + 0.1, z, r + 0.5);
      this.flames = new double[e == Hue.FIRE ? Fx.some(4 + r * r * 1.1) : 0][];
      for (int i = 0; i < this.flames.length; i++) {
         double a = rnd(0, 6.283), d = r * Math.sqrt(Fx.R.nextDouble()) * 0.9, fx = x + Math.cos(a) * d, fz = z + Math.sin(a) * d;
         // where, how high, when it starts, its own shape
         this.flames[i] = new double[]{fx, Stone.ground(fx, this.floor + 0.6, fz), fz, rnd(0.3, 1.0) * (1.2 - 0.55 * d / r), rnd(0, 0.35), Fx.R.nextInt(9000)};
      }
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age, show = Shapes.fade(t, this.life, 0.2, 0.6);
      if (t >= this.life) {
         return false;
      }

      switch (this.e.name()) {
         case "fire" -> pen.kind(Kind.LAVA, this.seed).args(0.75 * show + 0.08 * Math.sin(t * 4), this.r);
         case "frost" -> pen.kind(Kind.FROST, this.seed).args(1.25 * Shapes.ease(t / 0.4), this.r);
         case "holy" -> pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.4) * 1.1, 0);
         default -> pen.kind(Kind.SCORCH, this.seed);
      }

      Stone.lay(pen, this.ground, this.x, this.z, this.r, this.seed + (this.e == Hue.HOLY ? t * 0.6 : 0), Hue.a(this.e.mid(), show * (this.e == Hue.HOLY ? 0.7 : 0.95)));
      if (this.e != Hue.FIRE) {                      // where it ends
         pen.kind(Kind.RING, this.seed).args(0.12, 0.4);
         Stone.lay(pen, this.ground, this.x, this.z, this.r, 0, Hue.a(this.e.mid(), show * 0.45));
      }

      for (double[] f : this.flames) {
         double k = Shapes.fade(t - f[4], this.life - f[4], 0.25, 0.7);
         if (k > 0) {
            double h = f[3] * k * (0.9 + 0.2 * Math.sin(t * 9 + f[5]));
            pen.kind(Kind.FLAME, (int)f[5]).stand(Layer.GLOW, f[0], f[1] - 0.04, f[2], h * 0.8 + 0.06, h, Hue.a(this.e.mid(), 0.95 * k));
         }
      }

      Fx.STONE.lamp(this.x, this.floor + 0.8, this.z, this.r + 3.5, this.e.mid(), show * (this.e == Hue.FIRE ? 0.7 + 0.1 * Math.sin(t * 13) : 0.4));
      for (this.dots += dt * (4 + this.r * this.r * 1.6) * Fx.much; this.dots > 1; this.dots--) {
         double a = rnd(0, 6.283), d = this.r * Math.sqrt(Fx.R.nextDouble());
         Dots.Dot o = Fx.DOTS.add(this.e == Hue.POISON || this.e == Hue.SHADOW ? Kind.SMOKE : Kind.GLOW).at(this.x + Math.cos(a) * d, this.floor + 0.08, this.z + Math.sin(a) * d);
         if (o.kind == Kind.SMOKE) {
            o.go(rnd(-0.15, 0.15), rnd(0.2, 0.7), rnd(-0.15, 0.15)).lives(rnd(0.6, 1.4)).size(0.2, 0.55).spins(rnd(-0.6, 0.6)).colour(this.e.smoke(), 0.4, this.e.smoke(), 0.2);
         } else {
            o.go(rnd(-0.4, 0.4), rnd(0.7, 2.4), rnd(-0.4, 0.4)).lives(rnd(0.5, 1.5)).size(rnd(0.025, 0.055), 0.01).falls(-0.4, 0.5).args(1, 0).colour(this.e.core(), 1, this.e.edge(), 0.9);
         }
      }

      if (this.e == Hue.FIRE) {                      // licks that tear loose
         for (this.spark += dt * (2 + this.r * 1.7) * Fx.much; this.spark > 1; this.spark--) {
            double a = rnd(0, 6.283), d = this.r * Math.sqrt(Fx.R.nextDouble()) * 0.85;
            Fx.DOTS.add(Kind.FIRE).at(this.x + Math.cos(a) * d, this.floor + rnd(0.1, 0.4), this.z + Math.sin(a) * d).go(rnd(-0.3, 0.3), rnd(0.9, 2), rnd(-0.3, 0.3)).lives(rnd(0.4, 0.8) * show + 0.05)
               .size(rnd(0.22, 0.4), rnd(0.3, 0.55)).falls(-0.8, 0.8).spins(rnd(-1, 1)).args(0.1, 0.9).colour(this.e.mid(), 0.75 * show, this.e.edge(), 0.6 * show);
         }
      }

      if (this.e == Hue.LIGHTNING && (this.spark -= dt) < 0) {
         this.spark = rnd(0.05, 0.2) / Math.max(0.3, Fx.much);
         double a = rnd(0, 6.283), d = this.r * rnd(0, 0.9), px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d;
         Fx.show(new Arc(this.e, new double[]{px, this.floor + 0.05, pz}, new double[]{px + rnd(-0.9, 0.9), this.floor + rnd(0.05, 0.7), pz + rnd(-0.9, 0.9)}, 0.45));
      }

      return true;
   }
}
