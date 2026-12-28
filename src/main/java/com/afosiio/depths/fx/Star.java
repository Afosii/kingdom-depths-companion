package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.function.Supplier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

// The Wandering Star: a slow sun in two turning rings of runes.
final class Star implements Fx.Show {
   private final Display.ItemDisplay prop;
   private final Supplier<Hue> hue;
   private final int seed = Fx.R.nextInt(9000);
   private double x, y = -1e9, z, age, dots, beat = 9;

   Star(Display.ItemDisplay prop, Supplier<Hue> hue) {
      this.prop = prop;
      this.hue = hue;
   }

   // its damage every second is a gentle ring, its end a real blast
   boolean pulse(double[] p, double r) {
      double dx = p[0] - this.x, dy = p[1] - this.y, dz = p[2] - this.z;
      if (r > 3.5 || dx * dx + dy * dy + dz * dz > 4) {
         return false;
      }

      this.beat = 0;
      Fx.show(new Ripple(this.hue.get(), this.x, this.y - 1.2, this.z, r, 0.8));
      return true;
   }

   // the star itself, also for the small ones that circle you
   static void draw(Pen pen, Hue e, double x, double y, double z, double size, double t, double strength) {
      double breath = 1 + 0.07 * Math.sin(t * 7);
      pen.kind(Kind.GLOW, 0).args(0.8, 0).sprite(Layer.GLOW, x, y, z, size * 2.1 * breath, 0, Hue.a(e.edge(), 0.7 * strength));
      pen.args(2, 0).sprite(Layer.GLOW, x, y, z, size * 0.95, 0, Hue.a(e.mid(), strength));
      pen.kind(Kind.FIRE, 11).args(0.1, 0).sprite(Layer.GLOW, x, y, z, size * 0.62, t * 1.3, Hue.a(e.mid(), 0.7 * strength));
      pen.kind(Kind.FLARE, 0).args(0, t * 0.8).sprite(Layer.GLOW, x, y, z, size * 2 * breath, 0, Hue.a(e.mid(), strength));
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      this.beat += dt;
      if (this.prop.isRemoved()) {
         return false;
      }

      Hue e = this.hue.get();
      Vec3 p = this.prop.getPosition(pen.part);
      this.x = p.x;
      this.y = p.y;
      this.z = p.z;
      double t = this.age, in = Shapes.spring(t / 0.4), push = Math.max(0, 1 - this.beat / 0.5), size = 0.62 * in * (1 + 0.35 * push);
      draw(pen, e, this.x, this.y, this.z, size, t, 1);
      for (int i = 0; i < 2; i++) {                 // the rings
         double a = t * (i == 0 ? 0.9 : -0.7) + i, tilt = i == 0 ? 0.45 : 1.15, r = (i == 0 ? 1.15 : 0.86) * in * (1 + 0.2 * push);
         double ax = Math.cos(a), az = Math.sin(a), bx = -az * Math.sin(tilt), by = Math.cos(tilt), bz = ax * Math.sin(tilt);
         pen.kind(Kind.SIGIL, this.seed + i).args(1.1, i).plate(Layer.GLOW, this.x, this.y, this.z, ax * r, 0, az * r, bx * r, by * r, bz * r, Hue.a(e.mid(), 0.75));
      }

      if (push > 0) {
         pen.kind(Kind.RING, this.seed).args(0.22, 0.3).sprite(Layer.GLOW, this.x, this.y, this.z, 0.6 + 2.4 * Shapes.ease(1 - push), 0, Hue.a(e.mid(), push * 0.8));
      }

      Fx.STONE.lamp(this.x, this.y, this.z, 9.5, e.mid(), 0.85 + 0.6 * push);
      for (this.dots += dt * 60 * Fx.much; this.dots > 1; this.dots--) {
         double a = rnd(0, 6.283), h = rnd(-1, 1), r = Math.sqrt(1 - h * h) * 1.3;
         double sx = Math.cos(a) * r, sy = h * 1.3, sz = Math.sin(a) * r;       // falls into it
         Fx.DOTS.add(Fx.R.nextInt(3) == 0 ? Kind.FLARE : Kind.GLOW).at(this.x + sx, this.y + sy, this.z + sz).go(-sx * 1.1 - sz * 0.9, -sy * 1.1, -sz * 1.1 + sx * 0.9).lives(rnd(0.5, 0.9)).size(rnd(0.05, 0.15), 0.01)
            .spins(rnd(-2, 2)).args(1, 0).colour(e.mid(), 0.9, e.core(), 0.9);
      }

      return true;
   }
}
