package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;

// Ruinstar: a circle writes itself on the ground, the air above tears open, and a burning star comes through.
final class Fall implements Fx.Show {
   private final Hue e;
   private final double x, z, r, wait, floor, top, fall, leanX, leanZ, size;
   private final Stone.Face[] ground;
   private final int seed = Fx.R.nextInt(9000);
   private final long born = System.nanoTime();
   private double age, dots;
   private boolean down;

   Fall(Hue e, double x, double y, double z, double r, double wait) {
      this.e = e;
      this.x = x;
      this.z = z;
      this.r = r;
      this.wait = Math.max(0.08, wait);
      this.floor = Stone.ground(x, y + 0.4, z);
      this.top = Math.max(3, Stone.ceiling(x, this.floor + 1, z, 26) - this.floor - 0.15);
      this.fall = Math.min(this.wait * 0.75, Math.max(0.3, this.top / 21));
      double a = rnd(0, 6.283);
      this.leanX = Math.cos(a) * this.top * 0.16;
      this.leanZ = Math.sin(a) * this.top * 0.16;
      this.size = 0.3 + r * 0.17;
      this.ground = Fx.STONE.floor(x, this.floor + 0.1, z, r + 0.5);
   }

   // the server's blast is this one landing
   boolean lands(double[] p) {
      double dx = p[0] - this.x, dz = p[2] - this.z;
      if (this.down || this.age < this.wait * 0.5 || dx * dx + dz * dz > 1) {
         return false;
      }

      this.down = true;
      return this.r > 4.5;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age = (System.nanoTime() - this.born) / 1e9;       // by the clock: a hitch must not leave it hanging in the air
      double t = this.age;
      if (this.down || t > this.wait + 0.5) {
         return false;
      }

      double k = Math.min(1, t / this.wait), up = this.floor + this.top;
      pen.kind(Kind.SIGIL, this.seed).args(k * 1.25, this.e == Hue.FROST ? 2 : 1);
      Stone.lay(pen, this.ground, this.x, this.z, this.r, t * 0.35, Hue.a(this.e.mid(), 0.55 + 0.45 * k));
      if (k > 0.5) {
         pen.kind(Kind.GLOW, 0).args(0.4, 0);
         Stone.lay(pen, this.ground, this.x, this.z, this.r * (k - 0.5) * 1.6, 0, Hue.a(this.e.edge(), (k - 0.5) * 1.4));
      }

      double open = Shapes.ease((t - 0.1) / (this.wait * 0.45)), rx = this.x + this.leanX, rz = this.z + this.leanZ, w = this.size * 2.4 * open;
      if (open > 0.02) {
         double c = Math.cos(t * 0.5), s = Math.sin(t * 0.5);
         pen.kind(Kind.RIFT, this.seed).args(0.8, 0).plate(Layer.GLOW, rx, up, rz, c * w, 0, s * w, -s * w, 0, c * w, Hue.a(this.e.mid(), open));
         Fx.STONE.lamp(rx, up - 0.8, rz, 6 + this.r * 0.7, this.e.mid(), open * 0.8);
      }

      double f = (t - (this.wait - this.fall)) / this.fall;
      if (f > 0) {
         double q = Math.min(1, 0.35 * f + 0.65 * f * f);
         this.meteor(pen, dt, q, t);
      }

      Fx.STONE.lamp(this.x, this.floor + 0.6, this.z, this.r + 2, this.e.edge(), 0.25 + 0.6 * k * k);
      return true;
   }

   private void meteor(Pen pen, double dt, double q, double t) {
      double x = this.x + this.leanX * (1 - q), y = this.floor + this.size * 0.4 + (this.top - this.size * 0.4) * (1 - q), z = this.z + this.leanZ * (1 - q);
      double tail = Math.min(this.top * 0.85, 9) * Math.min(1, q * 2 + 0.05), n = Math.sqrt(this.leanX * this.leanX + this.leanZ * this.leanZ + this.top * this.top);
      double dx = this.leanX / n, dy = this.top / n, dz = this.leanZ / n;
      tail = Math.min(tail, (this.floor + this.top - y) / dy);       // it comes out of the rift
      double ex = x + dx * tail, ey = y + dy * tail, ez = z + dz * tail;
      pen.kind(Kind.BEAM, this.seed).args(0, 0.9).streak(Layer.GLOW, x, y, z, ex, ey, ez, this.size * 2.3, this.size * 0.5, Hue.a(this.e.mid(), 0.95), Hue.a(this.e.edge(), 0));
      pen.args(1, 0.5).streak(Layer.GLOW, x, y, z, ex, ey, ez, this.size * 1.1, 0.05, Hue.a(this.e.core(), 0.95), Hue.a(this.e.mid(), 0));
      pen.kind(Kind.GLOW, 0).args(0.5, 0).sprite(Layer.GLOW, x, y, z, this.size * 3.6, 0, Hue.a(this.e.mid(), 0.85));
      Shapes.rock(pen, this.e == Hue.FROST ? Kind.ICE : Kind.ROCK, x, y, z, this.size, t * 5, this.seed, Hue.a(this.e.mid(), 1));
      for (int i = 0; i < 3; i++) {
         pen.kind(Kind.FIRE, this.seed + i * 53).args(0.15 + i * 0.12, 0).sprite(Layer.GLOW, x + dx * i * this.size * 0.5, y + dy * i * this.size * 0.5, z + dz * i * this.size * 0.5, this.size * (1.75 - i * 0.2), t * 4 + i * 2,
            Hue.a(this.e.mid(), 0.75));
      }

      Fx.STONE.lamp(x, y, z, 6 + this.r, this.e.mid(), 1.3);
      for (this.dots += dt * (60 + this.r * 20) * Fx.much; this.dots > 1; this.dots--) {
         int c = Fx.R.nextInt(5);
         double s = this.size;
         if (c < 2) {
            Fx.DOTS.add(Kind.FIRE).at(x + rnd(-s, s) * 0.6, y + rnd(0, s), z + rnd(-s, s) * 0.6).go(dx * 3 + rnd(-0.7, 0.7), dy * 3, dz * 3 + rnd(-0.7, 0.7)).lives(rnd(0.35, 0.8)).size(s * 0.75, s * 0.4).spins(rnd(-2, 2)).args(0, 1)
               .colour(this.e.mid(), 0.85, this.e.edge(), 0.7);
         } else if (c == 2) {
            Fx.DOTS.add(Kind.SMOKE).at(x + dx * s, y + dy * s, z + dz * s).go(rnd(-0.4, 0.4), rnd(0.2, 1), rnd(-0.4, 0.4)).lives(rnd(0.8, 1.8)).size(s * 0.6, s * 1.7).spins(rnd(-0.6, 0.6)).colour(this.e.smoke(), 0.5, this.e.smoke(), 0.2);
         } else {
            Fx.DOTS.add(Kind.GLOW).at(x, y, z).go(rnd(-3, 3), rnd(-1, 4), rnd(-3, 3)).lives(rnd(0.5, 1.4)).size(0.07, 0.02).falls(6, 0.6).streaks(0.05).args(1, 0).colour(this.e.core(), 1, this.e.edge(), 0.8).floor(this.floor + 0.03);
         }
      }
   }
}
