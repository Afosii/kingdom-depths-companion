package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

// Twin Stars: small suns that circle whoever called them, on the path the server moves them along.
final class Orbit implements Fx.Show {
   private static final int STEPS = 14;
   private final Hue e;
   private final int who, n;
   private final double r, life;
   private final double[] line = new double[STEPS * 3];
   private double age, dots;

   Orbit(Hue e, int who, int n, double r, double life) {
      this.e = e;
      this.who = who;
      this.n = Math.min(6, n);
      this.r = r;
      this.life = life;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      Entity w = Minecraft.getInstance().level.getEntity(this.who);
      if (w == null || this.age > this.life) {
         return false;
      }

      Vec3 p = Fx.pos(w, pen);
      double k = this.age * 20, in = Shapes.spring(this.age / 0.4) * Math.min(1, (this.life - this.age) / 0.15);
      this.dots += dt * 26 * Fx.much;
      for (int s = 0; s < this.n; s++) {
         for (int i = 0; i < STEPS; i++) {
            this.put(i, p, k - i * 0.55, s);
         }

         double x = this.line[0], y = this.line[1], z = this.line[2];
         pen.kind(Kind.BEAM, s * 31).args(0.5, 0.3).ribbon(Layer.GLOW, this.line, STEPS, 0.24 * in, 0.02, Hue.a(this.e.mid(), 0.8), Hue.a(this.e.edge(), 0));
         Star.draw(pen, this.e, x, y, z, 0.34 * in, this.age + s, 1);
         Fx.STONE.lamp(x, y, z, 5, this.e.mid(), 0.7);
         if (this.dots > 1) {
            Fx.DOTS.add(Kind.FLARE).at(x, y, z).go(rnd(-0.4, 0.4), rnd(-0.3, 0.5), rnd(-0.4, 0.4)).lives(rnd(0.4, 0.9)).size(rnd(0.08, 0.16), 0.01).spins(rnd(-2, 2)).colour(this.e.core(), 0.9, this.e.mid(), 0.7);
         }
      }

      this.dots = this.dots > 1 ? this.dots - 1 : this.dots;
      return true;
   }

   private void put(int i, Vec3 p, double k, int s) {
      double a = k * 0.18 + Math.PI * 2 * s / this.n;
      this.line[i * 3] = p.x + Math.cos(a) * this.r;
      this.line[i * 3 + 1] = p.y + 1.1 + Math.sin(k * 0.12 + s * 1.7) * 0.35;
      this.line[i * 3 + 2] = p.z + Math.sin(a) * this.r;
   }
}
