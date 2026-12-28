package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

// The Tempest Spire: the server's model stays, and gets a storm around its tip.
final class Spire implements Fx.Show {
   private static final double ORB = 3.33;
   static Hue next = Hue.LIGHTNING;                 // what the last one called was made of
   private final Display.ItemDisplay prop;
   private final Hue e = next;
   private final int seed = Fx.R.nextInt(9000);
   private Stone.Face[] ground;
   private double age, spark, dots;

   Spire(Display.ItemDisplay prop) {
      this.prop = prop;
   }

   // its lightning comes out of the orb, not out of the stand the server hides inside it
   double[] orb(double[] p) {
      Vec3 at = this.prop.position();
      double dx = at.x - p[0], dz = at.z - p[2];
      return dx * dx + dz * dz < 0.3 && p[1] > at.y - 0.5 && p[1] < at.y + 4 ? new double[]{at.x, at.y + ORB, at.z} : null;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      Vec3 p = this.prop.getPosition(pen.part);
      double x = p.x, y = p.y, z = p.z, top = y + ORB, t = this.age;
      if (this.prop.isRemoved()) {
         Fx.show(new Burst(this.e, x, y + 1, z, 1.2, false));
         return false;
      }

      if (this.ground == null) {                    // struck out of the sky
         this.ground = Fx.STONE.floor(x, y + 0.1, z, 2.6);
         double sky = Math.max(top + 0.5, Stone.ceiling(x, y + 2, z, 14));
         Fx.show(new Arc(Hue.LIGHTNING, new double[]{x + rnd(-1, 1), sky, z + rnd(-1, 1)}, new double[]{x, top, z}));
         Fx.show(new Burst(this.e, x, y + 0.2, z, 2.2, false));
      }

      pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.8) * 1.1, 1);
      Stone.lay(pen, this.ground, x, z, 1.9, t * 0.25, Hue.a(this.e.mid(), 0.5 + 0.12 * Math.sin(t * 5)));
      double jump = 0.8 + 0.2 * Math.sin(t * 37) * Math.sin(t * 23);
      double far = Math.max(0.1, pen.away(x, top, z)), out = Math.min(0.62, far * 0.5) / far;      // in front of its orb
      double gx = x + (pen.cx - x) * out, gy = top + (pen.cy - top) * out, gz = z + (pen.cz - z) * out;
      pen.kind(Kind.GLOW, 0).args(1.1, 0).sprite(Layer.GLOW, gx, gy, gz, 1.0 * jump, 0, Hue.a(this.e.mid(), 0.9));
      pen.kind(Kind.FLARE, 0).args(0, t * 2).sprite(Layer.GLOW, gx, gy, gz, 1.15 * jump, 0, Hue.a(this.e.mid(), 0.9));
      Fx.STONE.lamp(x, top, z, 6.5, this.e.mid(), 0.55 * jump);
      this.spark -= dt;
      if (this.spark < 0) {
         this.spark = rnd(0.05, 0.22) / Math.max(0.3, Fx.much);
         double a = rnd(0, 6.283), h = rnd(-1.6, 0.5), r = rnd(0.35, 0.95);
         Fx.show(new Arc(this.e == Hue.LIGHTNING ? this.e : Hue.LIGHTNING, new double[]{x, top, z}, new double[]{x + Math.cos(a) * r, top + h, z + Math.sin(a) * r}, 0.4));
      }

      for (this.dots += dt * 16 * Fx.much; this.dots > 1; this.dots--) {
         Fx.DOTS.add(this.e == Hue.FIRE ? Kind.FIRE : Kind.GLOW).at(x + rnd(-0.25, 0.25), top + rnd(-0.6, 0.2), z + rnd(-0.25, 0.25)).go(rnd(-0.8, 0.8), rnd(-0.2, 1.4), rnd(-0.8, 0.8)).lives(rnd(0.3, 0.9))
            .size(this.e == Hue.FIRE ? 0.18 : 0.05, 0.01).falls(this.e == Hue.FIRE ? -1 : 5, 0.5).args(this.e == Hue.FIRE ? 0 : 1, 0.4).colour(this.e.core(), 0.95, this.e.mid(), 0.7);
      }

      return true;
   }
}
