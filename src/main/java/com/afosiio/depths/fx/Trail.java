package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

// What an arrow, a thorn or a lance of bone draws behind it. The thing itself stays the server's picture.
final class Trail implements Fx.Show {
   private static final int MOST = 14;
   private final Display.ItemDisplay prop;
   private final Hue e;
   private final double wide;
   private final boolean bone;
   private final double[] line = new double[MOST * 3];
   private int n;
   private double age, dots, rings, gone;

   Trail(Display.ItemDisplay prop, Hue e, double wide, boolean bone) {
      this.prop = prop;
      this.e = e;
      this.wide = wide;
      this.bone = bone;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      if (this.prop.isRemoved()) {
         if (this.gone == 0 && this.n > 0) {         // it struck something
            for (int i = Fx.some(this.bone ? 22 : 7); i > 0; i--) {
               Fx.DOTS.add(Kind.GLOW).at(this.line[0], this.line[1], this.line[2]).go(rnd(-3.5, 3.5), rnd(-0.5, 4), rnd(-3.5, 3.5)).lives(rnd(0.2, 0.6)).size(0.045, 0.01).falls(10, 1).streaks(0.05).args(1, 0)
                  .colour(this.e.core(), 1, this.e.mid(), 0.7);
            }
         }

         this.gone += dt;
         if (this.gone > 0.22 || this.n < 2) {
            return false;
         }
      } else {
         Vec3 p = this.prop.getPosition(pen.part);
         double dx = p.x - this.line[0], dy = p.y - this.line[1], dz = p.z - this.line[2];
         if (this.n == 0 || dx * dx + dy * dy + dz * dz > 0.09) {
            System.arraycopy(this.line, 0, this.line, 3, (MOST - 1) * 3);
            this.n = Math.min(MOST, this.n + 1);
            this.rings += Math.sqrt(dx * dx + dy * dy + dz * dz);
         }

         this.line[0] = p.x;
         this.line[1] = p.y;
         this.line[2] = p.z;
      }

      double show = 1 - this.gone / 0.22;
      if (this.n < 2) {
         return true;
      }

      pen.kind(Kind.BEAM, 3).args(0.5, 0.45).ribbon(Layer.GLOW, this.line, this.n, this.wide, this.wide * 0.15, Hue.a(this.e.mid(), 0.8 * show), Hue.a(this.e.edge(), 0));
      pen.args(1, 0).ribbon(Layer.GLOW, this.line, this.n, this.wide * 0.35, 0.005, Hue.a(this.e.core(), 0.9 * show), Hue.a(this.e.mid(), 0));
      if (this.gone == 0) {
         double x = this.line[0], y = this.line[1], z = this.line[2];
         pen.kind(Kind.GLOW, 0).args(0.7, 0).sprite(Layer.GLOW, x, y, z, this.wide * 2.6, 0, Hue.a(this.e.mid(), 0.6));
         Fx.STONE.lamp(x, y, z, this.bone ? 5 : 3, this.e.mid(), this.bone ? 0.7 : 0.35);
         for (this.dots += dt * (this.bone ? 90 : 22) * Fx.much; this.dots > 1; this.dots--) {
            Fx.DOTS.add(this.bone && Fx.R.nextInt(4) == 0 ? Kind.SMOKE : Kind.GLOW).at(x + rnd(-0.1, 0.1), y + rnd(-0.1, 0.1), z + rnd(-0.1, 0.1)).go(rnd(-0.7, 0.7), rnd(-0.4, 0.8), rnd(-0.7, 0.7)).lives(rnd(0.25, 0.7))
               .size(this.bone ? 0.06 : 0.03, 0.01).falls(2, 1).args(1, 0).colour(this.e.mid(), 0.8, this.e.edge(), 0.4);
         }

         if (this.bone && this.rings > 2.4) {        // the air closes behind it
            this.rings = 0;
            Fx.show(new Hoop(this.e, x, y, z, this.line[0] - this.line[3], this.line[1] - this.line[4], this.line[2] - this.line[5], 0.25, 1.15, 0.35, 0.8));
         }
      }

      return true;
   }
}
