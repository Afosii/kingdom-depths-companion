package com.afosiio.depths.fx;

// A soft ring running out over the ground: the beat of something that keeps hurting.
final class Ripple implements Fx.Show {
   private final Hue e;
   private final double x, z, r, strength;
   private final Stone.Face[] ground;
   private final int seed = Fx.R.nextInt(9000);
   private double age;

   Ripple(Hue e, double x, double y, double z, double r, double strength) {
      this.e = e;
      this.x = x;
      this.z = z;
      this.r = r;
      this.strength = strength;
      double floor = Stone.ground(x, y + 0.4, z);
      this.ground = Fx.STONE.floor(x, floor + 0.1, z, r + 0.5);
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age / 0.55;
      if (t >= 1) {
         return false;
      }

      pen.kind(Kind.RING, this.seed).args(0.3, 0.6);
      Stone.lay(pen, this.ground, this.x, this.z, Math.max(0.3, this.r * Shapes.ease(t)), 0, Hue.a(this.e.mid(), this.strength * (1 - t)));
      return true;
   }
}
