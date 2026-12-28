package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

// Lightwoven Ward: a shell of light woven around somebody. From the inside only the ring at your feet is there.
final class Ward implements Fx.Show {
   private static final int ROWS = 12, COLS = 20;
   private static final double R = 1.32;
   private final Hue e;
   private final int who, seed = Fx.R.nextInt(9000);
   private final double life;
   private Stone.Face[] ground = new Stone.Face[0];
   private double gx = 1e9, gy, gz, age, dots;

   Ward(Hue e, int who, double life) {
      this.e = e;
      this.who = who;
      this.life = life;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      Entity w = Minecraft.getInstance().level.getEntity(this.who);
      if (w == null) {
         return false;
      }

      Vec3 p = Fx.pos(w, pen);
      boolean own = Fx.own(w);
      if (this.age > this.life) {                    // it comes apart
         for (int i = Fx.some(own ? 16 : 40); i > 0; i--) {
            double a = rnd(0, 6.283), h = own ? rnd(-1, -0.6) : rnd(-0.8, 1), k = Math.sqrt(1 - h * h);
            Fx.DOTS.add(Kind.FLARE).at(p.x + Math.cos(a) * k * R, p.y + 1 + h * R, p.z + Math.sin(a) * k * R).go(Math.cos(a) * 1.6, rnd(-0.5, 1), Math.sin(a) * 1.6).lives(rnd(0.4, 1)).size(rnd(0.1, 0.22), 0.01).falls(3, 0.6)
               .spins(rnd(-3, 3)).colour(this.e.core(), 1, this.e.mid(), 0.7);
         }

         return false;
      }

      double t = this.age, show = Shapes.fade(t, this.life, 0.25, 0.4);
      double flicker = this.life - t < 1.5 ? 0.6 + 0.4 * Math.sin(t * 22) : 1;       // about to run out
      if (Math.abs(p.x - this.gx) + Math.abs(p.z - this.gz) + Math.abs(p.y - this.gy) > 0.4) {
         this.gx = p.x;
         this.gy = p.y;
         this.gz = p.z;
         this.ground = Fx.STONE.floor(p.x, p.y + 0.1, p.z, 2.4);
      }

      pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.5) * 1.1, 0);
      Stone.lay(pen, this.ground, p.x, p.z, 1.55, t * 0.5, Hue.a(this.e.mid(), (own ? 0.5 : 0.75) * show * flicker));
      if (!own) {
         this.dome(pen, p, Shapes.spring(t / 0.35) * R, show * flicker);
      }

      Fx.STONE.lamp(p.x, p.y + 0.8, p.z, 5, this.e.mid(), 0.5 * show * flicker);
      for (this.dots += dt * 14 * Fx.much; this.dots > 1; this.dots--) {
         double a = rnd(0, 6.283);
         Fx.DOTS.add(Kind.FLARE).at(p.x + Math.cos(a) * 1.4, p.y + 0.08, p.z + Math.sin(a) * 1.4).go(0, own ? rnd(0.1, 0.35) : rnd(0.5, 1.5), 0).lives(rnd(0.5, 1.1)).size(rnd(0.07, 0.15), 0.01).spins(rnd(-2, 2))
            .colour(this.e.core(), 0.85, this.e.mid(), 0.6);
      }

      return true;
   }

   private void dome(Pen pen, Vec3 p, double r, double strength) {
      double cx = p.x, cy = p.y + 0.95, cz = p.z;
      double[][] v = new double[(ROWS + 1) * (COLS + 1)][];
      for (int i = 0; i <= ROWS; i++) {
         double a = Math.PI * (0.04 + 0.7 * i / ROWS), s = Math.sin(a), c = Math.cos(a);
         for (int j = 0; j <= COLS; j++) {
            double b = Math.PI * 2 * (j % COLS) / COLS, nx = s * Math.cos(b), nz = s * Math.sin(b);
            double x = cx + nx * r, y = cy + c * r * 1.12, z = cz + nz * r;
            double ex = pen.cx - x, ey = pen.cy - y, ez = pen.cz - z, n = Math.max(1e-6, Math.sqrt(ex * ex + ey * ey + ez * ez));
            double rim = 1 - Math.abs((nx * ex + c * ey + nz * ez) / n);
            v[i * (COLS + 1) + j] = new double[]{x, y, z, j / (double)COLS * 12, a * 12 / (Math.PI * 2) * 1.3, 0.3 + 0.7 * rim * rim};
         }
      }

      pen.kind(Kind.SHELL, this.seed);
      for (int i = 0; i < ROWS; i++) {
         for (int j = 0; j < COLS; j++) {
            int o = i * (COLS + 1) + j;
            for (int c : new int[]{o, o + 1, o + COLS + 2, o + COLS + 1}) {
               double[] q = v[c];
               pen.vertex(Layer.GLOW, q[0], q[1], q[2], q[3], q[4], Hue.a(this.e.mid(), q[5] * strength));
            }
         }
      }
   }
}
