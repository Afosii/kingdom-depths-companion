package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Ground that belongs to the dead: a ring of thorns, mist, shadows reaching up out of it and souls going round. Small for a
// hex, and the whole hall for the Night of Open Graves.
final class Haunt extends Around {
   private final Hue souls;
   private final double[][] ghosts, puffs, arms;
   private final boolean night;
   private double dots, loose;

   Haunt(Hue e, Hue souls, int who, double[] at, double r, double life, boolean night) {
      super(e, who, at, r, life + 0.6);
      this.souls = souls;
      this.night = night;
      this.ghosts = new double[some(night ? 15 : 5)][];
      for (int i = 0; i < this.ghosts.length; i++) {
         // angle, distance, height, size, how fast, its own shape
         this.ghosts[i] = new double[]{Math.PI * 2 * i / this.ghosts.length, r * (night ? rnd(0.3, 0.95) : rnd(0.55, 0.85)), rnd(0.2, night ? 2.6 : 0.8), rnd(0.55, night ? 1.15 : 0.75), rnd(0.35, 0.8) * (Fx.R.nextInt(4) == 0 ? -1 : 1), Fx.R.nextInt(9000)};
      }

      this.puffs = new double[some(8 + r * 2.6)][];
      for (int i = 0; i < this.puffs.length; i++) {
         this.puffs[i] = new double[]{rnd(0, 6.283), r * Math.sqrt(Fx.R.nextDouble()) * 0.96, rnd(0.1, 0.5), rnd(0.9, 1.7), rnd(0, 6.283), Fx.R.nextInt(9000)};
      }

      this.arms = new double[some(night ? 16 : 9)][];
      for (int i = 0; i < this.arms.length; i++) {
         this.arms[i] = new double[]{rnd(0, 6.283), r * rnd(0.25, 0.95), rnd(0.9, 2.1), rnd(0, 6.283), rnd(0, 0.6)};
      }

      Fx.show(new Ripple(e, at[0], at[1], at[2], r, 1));
      if (night) {
         Fx.show(new Quake(souls, Kind.SLAB, at[0], at[1], at[2], Math.min(7, r * 0.6), 4, 0, 3, 0.35, 0.5, 0.9));
         Fx.shake(at[0], at[1], at[2], 0.6, 26);
      }
   }

   @Override
   double in() {
      return 0.6;
   }

   @Override
   double out() {
      return 0.9;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double t = this.age, r = this.reach;
      pen.kind(Kind.SCORCH, this.seed);
      this.lay(pen, r, this.seed, Hue.a(this.e.edge(), show * 0.75));
      pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.9) * 1.1, 4);
      this.lay(pen, r * 0.98, t * 0.22, Hue.a(this.e.mid(), show * 0.8));
      pen.kind(Kind.RING, this.seed).args(0.05, 0.3);
      this.lay(pen, r, -t * 0.3, Hue.a(this.e.mid(), show * 0.9));
      for (double[] p : this.puffs) {
         double a = p[0] + t * 0.22, d = p[1] * (0.4 + 0.6 * Shapes.ease(t / 0.8)), px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d, py = this.floor + p[2];
         double near = Math.min(1, Math.max(0, (pen.away(px, py, pz) - 1) / 3));
         pen.kind(Kind.SMOKE, (int)p[5]).sprite(Layer.SMOKE, px, py, pz, p[3], p[4] + t * 0.15, Hue.a(Hue.mix(this.e.smoke(), this.e.edge(), 0.25), show * near * 0.42));
      }

      double[] line = new double[21];
      for (double[] m : this.arms) {                 // shadows feeling about for something to hold
         double k = Math.min(1, Math.max(0, (t - m[4]) / 0.7)) * show, ax = this.x + Math.cos(m[0]) * m[1], az = this.z + Math.sin(m[0]) * m[1];
         if (k <= 0) {
            continue;
         }

         for (int i = 0; i < 7; i++) {
            double q = i / 6.0, w = q * q * 0.45;
            line[i * 3] = ax + Math.sin(t * 2.1 + m[3] + q * 3) * w;
            line[i * 3 + 1] = this.floor + m[2] * q * k;
            line[i * 3 + 2] = az + Math.cos(t * 1.7 + m[3] + q * 3) * w;
         }

         pen.kind(Kind.BEAM, (int)(m[3] * 99)).args(0.1, 0.5).ribbon(Layer.GLOW, line, 7, 0.2, 0.02, Hue.a(this.e.mid(), k * 0.8), Hue.a(this.e.edge(), k * 0.3));
      }

      for (double[] g : this.ghosts) {
         double a = g[0] + t * g[4], gx = this.x + Math.cos(a) * g[1], gz = this.z + Math.sin(a) * g[1], gy = this.floor + g[2] * Math.min(1, t / 0.9) + Math.sin(t * 1.4 + g[5]) * 0.18;
         double near = Math.min(1, Math.max(0, (pen.away(gx, gy + g[3], gz) - 1.5) / 2));
         pen.kind(Kind.GHOST, (int)g[5]).stand(Layer.GLOW, gx, gy, gz, g[3] * 0.62, g[3], Hue.a(this.souls.mid(), show * near * 0.7));
      }

      Fx.STONE.lamp(this.x, this.floor + 1.4, this.z, Math.min(11, r + 1.5), this.e.mid(), show * 0.6);
      int lamps = this.night ? 3 : 1;
      for (int i = 0; i < lamps && i < this.ghosts.length; i++) {
         double[] g = this.ghosts[i * this.ghosts.length / lamps];
         double a = g[0] + t * g[4];
         Fx.STONE.lamp(this.x + Math.cos(a) * g[1], this.floor + g[2] + 0.6, this.z + Math.sin(a) * g[1], 4, this.souls.mid(), show * 0.6);
      }

      for (this.dots += dt * (6 + r * r * 0.35) * Fx.much; this.dots > 1; this.dots--) {
         this.ember(r, 1.5, 0.045);
      }

      this.loose += dt * Fx.much;
      if (this.night && this.loose > 0.45 && t < this.life - 1.2) {
         this.loose = 0;
         double a = rnd(0, 6.283), d = r * rnd(0.2, 0.9);
         Fx.show(new Soul(this.souls, this.x + Math.cos(a) * d, this.floor, this.z + Math.sin(a) * d, rnd(0.6, 1), 1.7, 2));
      }
   }
}
