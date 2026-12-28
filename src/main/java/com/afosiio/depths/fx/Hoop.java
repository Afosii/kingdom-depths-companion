package com.afosiio.depths.fx;

import com.afosiio.depths.fx.Gpu.Layer;

// A ring in the air, across the way something went (or a sound), growing as it fades.
final class Hoop implements Fx.Show {
   private final Hue e;
   private final double x, y, z, from, to, life, strength;
   private final double[] d, a, b;
   private final int seed = Fx.R.nextInt(9000);
   private double age, vx, vy, vz;

   Hoop(Hue e, double x, double y, double z, double dx, double dy, double dz, double from, double to, double life, double strength) {
      this.e = e;
      this.x = x;
      this.y = y;
      this.z = z;
      this.from = from;
      this.to = to;
      this.life = life;
      this.strength = strength;
      this.d = Shapes.unit(dx, dy, dz);
      this.a = Math.abs(this.d[1]) > 0.95 ? new double[]{1, 0, 0} : Shapes.unit(-this.d[2], 0, this.d[0]);
      this.b = new double[]{this.d[1] * this.a[2] - this.d[2] * this.a[1], this.d[2] * this.a[0] - this.d[0] * this.a[2], this.d[0] * this.a[1] - this.d[1] * this.a[0]};
   }

   // it moves along, `speed` blocks a second
   Hoop goes(double speed) {
      this.vx = this.d[0] * speed;
      this.vy = this.d[1] * speed;
      this.vz = this.d[2] * speed;
      return this;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age / this.life;
      if (t >= 1) {
         return false;
      }

      double r = this.from + (this.to - this.from) * Shapes.ease(t), s = this.age;
      pen.kind(Kind.RING, this.seed).args(0.32, 0.5);
      pen.plate(Layer.GLOW, this.x + this.vx * s, this.y + this.vy * s, this.z + this.vz * s, this.a[0] * r, this.a[1] * r, this.a[2] * r, this.b[0] * r, this.b[1] * r, this.b[2] * r, Hue.a(this.e.mid(), this.strength * (1 - t)));
      return true;
   }
}
