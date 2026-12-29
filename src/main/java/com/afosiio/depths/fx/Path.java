package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.Depths;
import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

// The way to go: a band of soul-fire along the ground, and a spirit that flies ahead, waits for you and goes on.
// The server works the way out and sends the next stretch of it.
final class Path implements Fx.Show {
   private static final double SEEN = 34, LEAD = 6.5;
   private static Path now;
   private double[][] p = new double[0][];     // x y z, how far along
   private Hue e = Hue.HUNT;
   private Depths.Route route;
   private double me, spirit = -1, in, flap, dots, age;
   private final double[] tail = new double[14 * 3];
   private int tails;
   private final int seed = Fx.R.nextInt(9000);

   private Path() {
   }

   static void keep() {
      if (Depths.route != null && (now == null || !Fx.showing(Path.class).contains(now))) {
         now = new Path();
         Fx.show(now);
      }
   }

   // A new stretch goes on where the old one was, so nothing jumps.
   private void take(Depths.Route r) {
      double from = 0;
      if (this.p.length > 0) {
         double[] a = r.points()[0];
         double most = 36;
         for (double[] q : this.p) {
            double d = (q[0] - a[0]) * (q[0] - a[0]) + (q[1] - a[1]) * (q[1] - a[1]) + (q[2] - a[2]) * (q[2] - a[2]);
            if (d < most) {
               most = d;
               from = q[3];
            }
         }

         if (most >= 36) {                     // another way altogether
            this.in = 0;
            this.spirit = -1;
         }
      }

      this.route = r;
      this.e = r.gold() ? Hue.VALOR : Hue.HUNT;
      this.p = new double[r.points().length][];
      for (int i = 0; i < this.p.length; i++) {
         double[] a = r.points()[i];
         if (i > 0) {
            double[] b = this.p[i - 1];
            from += Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
         }

         this.p[i] = new double[]{a[0], a[1], a[2], from};
      }

      this.me = this.p[0][3];
      this.spirit = this.spirit < 0 ? this.me : Math.max(this.me, Math.min(this.p[this.p.length - 1][3], this.spirit));
   }

   private double[] at(double s) {
      for (int i = 1; i < this.p.length; i++) {
         double[] a = this.p[i - 1], b = this.p[i];
         if (s <= b[3] || i == this.p.length - 1) {
            double k = Math.max(0, Math.min(1, (s - a[3]) / Math.max(1e-6, b[3] - a[3])));
            return new double[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k};
         }
      }

      return this.p[0];
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      Minecraft mc = Minecraft.getInstance();
      Depths.Route r = Depths.route;
      if (r != null && r != this.route) {
         this.take(r);
      }

      this.age += dt;
      this.in = Math.max(0, Math.min(1, this.in + (r == null ? -dt * 2 : dt * 1.4)));
      if (mc.player == null || this.p.length < 2 || r == null && this.in <= 0) {
         return r != null && mc.player != null;
      }

      Vec3 you = mc.player.getPosition(pen.part);
      double most = 1e9, best = this.me;
      for (double[] q : this.p) {
         double d = Math.hypot(q[0] - you.x, q[2] - you.z) + Math.abs(q[1] - you.y) * 0.5;
         if (d < most) {
            most = d;
            best = q[3];
         }
      }

      this.me += (best - this.me) * (1 - Math.exp(-dt * 7));
      this.band(pen);
      this.fly(pen, dt);
      double end = this.p[this.p.length - 1][3];
      for (this.dots += dt * 9 * Fx.much; this.dots > 1; this.dots--) {      // it burns a little
         double s = this.me + rnd(2, SEEN * 0.7);
         if (s < end) {
            double[] q = this.at(s);
            Fx.DOTS.add(Kind.GLOW).at(q[0] + rnd(-0.35, 0.35), q[1] + 0.1, q[2] + rnd(-0.35, 0.35)).go(rnd(-0.1, 0.1), rnd(0.25, 0.9), rnd(-0.1, 0.1)).lives(rnd(0.6, 1.4)).size(0.035, 0.008).args(1, 0)
               .colour(this.e.core(), 0.8 * this.in, this.e.mid(), 0.4);
         }
      }

      return true;
   }

   private void band(Pen pen) {
      int n = this.p.length;
      double end = this.p[n - 1][3];
      double px = 0, pz = 0;
      int pc = 0;
      pen.kind(Kind.PATH, this.seed).normal(0, 1, 0);
      for (int i = 0; i < n; i++) {
         double[] a = this.p[Math.max(0, i - 1)], b = this.p[Math.min(n - 1, i + 1)], q = this.p[i];
         double dx = b[0] - a[0], dz = b[2] - a[2], m = Math.max(1e-6, Math.hypot(dx, dz)), s = q[3] - this.me;
         double show = Math.max(0, Math.min(1, (s - 0.9) / 2.2)) * Math.max(0, Math.min(1, (SEEN - s) / 12)) * Math.max(0, Math.min(1, (end - q[3] + 0.4) / 1.5));
         double sx = -dz / m * 0.46, sz = dx / m * 0.46;
         int c = Hue.a(this.e.mid(), show * this.in);
         if (i > 0 && (c >>> 24) + (pc >>> 24) > 0) {
            double[] o = this.p[i - 1];
            pen.vertex(Layer.GLOW, o[0] - px, o[1] + 0.09, o[2] - pz, o[3], -1, pc);
            pen.vertex(Layer.GLOW, o[0] + px, o[1] + 0.09, o[2] + pz, o[3], 1, pc);
            pen.vertex(Layer.GLOW, q[0] + sx, q[1] + 0.09, q[2] + sz, q[3], 1, c);
            pen.vertex(Layer.GLOW, q[0] - sx, q[1] + 0.09, q[2] - sz, q[3], -1, c);
         }

         px = sx;
         pz = sz;
         pc = c;
      }

      for (double s = Math.ceil(this.me / 6) * 6; s < Math.min(end, this.me + 20); s += 6) {
         double[] q = this.at(s);
         Fx.STONE.lamp(q[0], q[1] + 0.4, q[2], 2.4, this.e.mid(), 0.28 * this.in);
      }
   }

   private void fly(Pen pen, double dt) {
      double end = this.p[this.p.length - 1][3];
      double goal = Math.min(end, this.me + LEAD + Math.sin(this.age * 0.7) * 1.3);
      this.spirit += (goal - this.spirit) * (1 - Math.exp(-dt * 2.4));
      double[] q = this.at(this.spirit);
      double x = q[0] + Math.sin(this.age * 1.9) * 0.22, y = q[1] + 1.25 + Math.sin(this.age * 2.6) * 0.14, z = q[2] + Math.cos(this.age * 1.6) * 0.22;
      this.flap += dt;
      if (this.tails == 0 || this.flap > 0.045) {         // where it was, for its tail
         this.flap = 0;
         System.arraycopy(this.tail, 0, this.tail, 3, this.tail.length - 3);
         this.tails = Math.min(14, this.tails + 1);
      }

      this.tail[0] = x;
      this.tail[1] = y;
      this.tail[2] = z;
      double k = this.in * (0.9 + 0.1 * Math.sin(this.age * 5));
      pen.kind(Kind.BEAM, this.seed).args(0.5, 0.25).ribbon(Layer.GLOW, this.tail, this.tails, 0.16, 0.01, Hue.a(this.e.mid(), k * 0.8), this.e.edge() & 0xFFFFFF);
      pen.kind(Kind.GLOW, 0).args(1, 0).sprite(Layer.GLOW, x, y, z, 0.42, 0, Hue.a(this.e.mid(), k));
      pen.kind(Kind.FLARE, 0).args(0, this.age * 0.8).sprite(Layer.GLOW, x, y, z, 0.5, 0, Hue.a(this.e.core(), k * 0.8));
      Fx.STONE.lamp(x, y, z, 4.5, this.e.mid(), 0.55 * k);
   }
}
