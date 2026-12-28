package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;

// Blood Tide: wave after wave of it rolling out over the floor, and what it took coming back to whoever let it go.
final class Tide implements Fx.Show {
   private static final int COLS = 14;
   private final Hue e;
   private final double x, y, z, r, half, yaw, floor;
   private final int who, seed = Fx.R.nextInt(9000);
   private final double[][] pools;
   private double age, drops;
   private boolean back;

   Tide(Hue e, int who, double[] at, double yaw, double r, double half) {
      this.e = e;
      this.who = who;
      this.x = at[0];
      this.y = at[1];
      this.z = at[2];
      this.r = r;
      this.half = half;
      this.yaw = Math.toRadians(yaw);
      this.floor = Stone.ground(at[0], at[1] + 0.4, at[2]);
      this.pools = new double[some(3 + r)][];
      for (int i = 0; i < this.pools.length; i++) {
         double a = rnd(-half, half) * 0.8, d = r * (0.2 + 0.72 * (i + rnd(0, 1)) / this.pools.length);
         this.pools[i] = new double[]{this.x - Math.sin(this.yaw + a) * d, this.z + Math.cos(this.yaw + a) * d, rnd(0.7, 1.7), d, rnd(0, 6.283)};
      }

      Fx.shake(at[0], at[1], at[2], 0.34, 16);
   }

   private double front(double t) {
      return 1 + (this.r - 1) * Shapes.ease(t / 0.55);
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age;
      if (t > 3.4) {
         return false;
      }

      for (double[] p : this.pools) {
         double k = Math.min(1, Math.max(0, (this.front(t) - p[3]) / 1.5)) * Math.min(1, (3.4 - t) / 1.2);
         if (k > 0) {
            pen.kind(Kind.BLOOD, this.seed + (int)(p[3] * 90)).args(k, 1);
            Stone.lay(pen, this.face(p), p[0], p[1], p[2] * (0.6 + 0.4 * k), p[4], Hue.a(this.e.mid(), 1));
         }
      }

      double lit = 0;
      for (int w = 0; w < 3; w++) {
         double s = t - w * 0.09;
         if (s <= 0 || s > 0.85) {
            continue;
         }

         double d = this.front(s) * (1 - w * 0.13), left = 1 - Math.max(0, s - 0.35) / 0.5, h = (0.7 + 0.14 * d) * Math.min(1, s / 0.08) * (1 - w * 0.2) * (0.35 + 0.65 * left);
         this.wall(pen, d, h, left, w);
         lit = Math.max(lit, left);
         if (w == 0 && s < 0.6) {
            for (this.drops += dt * 190 * Fx.much; this.drops > 1; this.drops--) {
               double a = this.yaw + rnd(-this.half, this.half), fx = -Math.sin(a), fz = Math.cos(a), v = rnd(2, 7);
               Fx.DOTS.add(Fx.R.nextInt(3) == 0 ? Kind.SMOKE : Kind.GLOW).at(this.x + fx * d, this.floor + rnd(0.3, 1) * h * 1.6, this.z + fz * d).go(fx * v + rnd(-1, 1), rnd(0.5, 4), fz * v + rnd(-1, 1)).lives(rnd(0.35, 0.9)).size(rnd(0.04, 0.09), 0.03)
                  .falls(12, 0.4).args(1, 0).colour(this.e.mid(), 0.95, this.e.edge(), 0.9).floor(this.floor + 0.03);
            }
         }
      }

      if (lit > 0) {
         double d = this.front(t);
         Fx.STONE.lamp(this.x - Math.sin(this.yaw) * d, this.floor + 1, this.z + Math.cos(this.yaw) * d, 6, this.e.mid(), lit);
      }

      if (t > 0.4 && !this.back) {
         this.back = true;
         this.home();
      }

      return true;
   }

   private Stone.Face[] face(double[] p) {
      return Fx.STONE.floor(p[0], this.floor + 0.1, p[1], p[2] + 0.4);
   }

   // a curved wall leaning forward, `d` away
   private void wall(Pen pen, double d, double h, double left, int w) {
      pen.kind(Kind.BLOOD, this.seed + w * 71).args(left, 0);
      int c = Hue.a(this.e.mid(), Math.min(1, left * 1.6));
      double[] was = null;
      for (int i = 0; i <= COLS; i++) {
         double u = i * 2.0 / COLS - 1, a = this.yaw + u * this.half, fx = -Math.sin(a), fz = Math.cos(a), q = d * (1 - 0.13 * u * u), lean = h * 0.55;
         double gx = this.x + fx * q, gz = this.z + fz * q, gy = Stone.ground(gx, this.floor + 0.8, gz) - 0.05, up = h * 2 * (1 - 0.35 * u * u);
         double[] now = {gx, gy, gz, gx + fx * lean, gy + up, gz + fz * lean, u};
         if (was != null) {
            pen.vertex(Layer.SMOKE, was[0], was[1], was[2], was[6], -1, c);
            pen.vertex(Layer.SMOKE, now[0], now[1], now[2], now[6], -1, c);
            pen.vertex(Layer.SMOKE, now[3], now[4], now[5], now[6], 1, c);
            pen.vertex(Layer.SMOKE, was[3], was[4], was[5], was[6], 1, c);
         }

         was = now;
      }
   }

   private void home() {
      var w = net.minecraft.client.Minecraft.getInstance().level.getEntity(this.who);
      if (w == null) {
         return;
      }

      boolean own = Fx.own(w);
      for (int i = some(34); i > 0; i--) {
         double a = this.yaw + rnd(-this.half, this.half) * 0.9, d = this.r * rnd(0.25, 0.95), px = this.x - Math.sin(a) * d, pz = this.z + Math.cos(a) * d, py = this.floor + rnd(0.2, 1.4), t = rnd(0.35, 0.65);
         Fx.DOTS.add(Kind.GLOW).at(px, py, pz).go((w.getX() - px) / t, (w.getY() + (own ? 0.2 : 1) - py) / t + 1.6 * t, (w.getZ() - pz) / t).lives(t).size(0.06, 0.03).falls(3.2, 0).streaks(0.06).args(1, 0).colour(this.e.mid(), 0.9, this.e.core(), 1);
      }
   }
}
