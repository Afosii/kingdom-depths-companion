package com.afosiio.depths.fx;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.Random;

// Shapes more than one spell uses.
final class Shapes {
   private Shapes() {
   }

   // a jagged line from a to b in 2^levels steps
   static double[] jag(Random r, double[] a, double[] b, double wild, int levels) {
      int n = 1 << levels;
      double[] p = new double[(n + 1) * 3];
      for (int i = 0; i < 3; i++) {
         p[i] = a[i];
         p[n * 3 + i] = b[i];
      }

      double k = wild;
      for (int step = n; step > 1; step /= 2, k *= 0.52) {
         for (int i = step / 2; i < n; i += step) {
            for (int j = 0; j < 3; j++) {
               p[i * 3 + j] = (p[(i - step / 2) * 3 + j] + p[(i + step / 2) * 3 + j]) / 2 + (r.nextDouble() * 2 - 1) * k;
            }
         }
      }

      return p;
   }

   // a bolt of lightning: a white core, the element around it, a wide glow, and forks
   static void bolt(Pen pen, Random r, double[] a, double[] b, Hue e, double wide, double strength, int forks) {
      double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 0.05) {
         return;
      }

      double[] p = jag(r, a, b, Math.min(1.1, 0.12 + len * 0.085), len > 5 ? 5 : len > 1.5 ? 4 : 3);
      int n = p.length / 3;
      line(pen, p, n, e, wide, strength, 1);
      for (int i = 0; i < forks; i++) {
         int from = (1 + r.nextInt(Math.max(1, n - 2))) * 3;
         double l = len * (0.14 + r.nextDouble() * 0.22), w = 0.9;
         double[] s = {p[from], p[from + 1], p[from + 2]};
         double[] t = {s[0] + (dx / len + (r.nextDouble() * 2 - 1) * w) * l, s[1] + (dy / len + (r.nextDouble() * 2 - 1) * w) * l, s[2] + (dz / len + (r.nextDouble() * 2 - 1) * w) * l};
         double[] f = jag(r, s, t, 0.1 + l * 0.1, 3);
         line(pen, f, f.length / 3, e, wide * 0.55, strength * 0.8, 0);
      }
   }

   private static void line(Pen pen, double[] p, int n, Hue e, double wide, double strength, double tail) {
      pen.kind(Kind.BEAM, 0);
      pen.ribbon(Layer.GLOW, p, n, wide * 4.2, wide * (tail * 3.4 + 0.4), Hue.a(e.edge(), strength * 0.45), Hue.a(e.edge(), strength * 0.4 * tail));
      pen.args(0.9, 0);
      pen.ribbon(Layer.GLOW, p, n, wide * 1.3, wide * (tail + 0.2), Hue.a(e.mid(), strength), Hue.a(e.mid(), strength * (0.4 + tail * 0.6)));
      pen.ribbon(Layer.GLOW, p, n, wide * 0.45, wide * (tail * 0.4 + 0.05), Hue.a(e.core(), strength), Hue.a(e.core(), strength * (0.4 + tail * 0.6)));
   }

   // a crystal standing on `x y z`, leaning along the unit vector `d`
   static void shard(Pen pen, double x, double y, double z, double[] d, double len, double w, double turn, int seed, int argb) {
      if (len < 0.02) {
         return;
      }

      double ax = d[1] * 1 - d[2] * 0, ay = d[2] * 0 - d[0] * 1, az = 0;
      if (Math.abs(ax) + Math.abs(ay) < 0.05) {
         ax = 1;
         ay = 0;
      }

      double n = Math.sqrt(ax * ax + ay * ay + az * az);
      ax /= n;
      ay /= n;
      double bx = d[1] * az - d[2] * ay, by = d[2] * ax - d[0] * az, bz = d[0] * ay - d[1] * ax;
      int sides = 5;
      double[][] foot = new double[sides + 1][], neck = new double[sides + 1][];
      for (int i = 0; i <= sides; i++) {
         double t = turn + Math.PI * 2 * (i % sides) / sides, c = Math.cos(t), s = Math.sin(t), k = w * (1 + 0.22 * Math.sin(seed + i % sides * 2.4));
         foot[i] = new double[]{x + (ax * c + bx * s) * k * 0.8, y + (ay * c + by * s) * k * 0.8, z + (az * c + bz * s) * k * 0.8};
         double h = len * (0.62 + 0.1 * Math.sin(seed * 1.7 + i % sides * 1.9));
         neck[i] = new double[]{x + d[0] * h + (ax * c + bx * s) * k, y + d[1] * h + (ay * c + by * s) * k, z + d[2] * h + (az * c + bz * s) * k};
      }

      double[] tip = {x + d[0] * len, y + d[1] * len, z + d[2] * len};
      pen.kind(Kind.ICE, seed);
      for (int i = 0; i < sides; i++) {
         pen.facet(Layer.SOLID, foot[i], foot[i + 1], neck[i + 1], neck[i], argb);
         pen.facet(Layer.SOLID, neck[i], neck[i + 1], tip, tip, argb);
      }
   }

   // a lumpy ball
   static void rock(Pen pen, int kind, double x, double y, double z, double r, double turn, int seed, int argb) {
      int rows = 7, cols = 10;
      double[][] p = new double[(rows + 1) * (cols + 1)][];
      double ct = Math.cos(turn), st = Math.sin(turn);
      for (int i = 0; i <= rows; i++) {
         double a = Math.PI * i / rows;
         for (int j = 0; j <= cols; j++) {
            double b = Math.PI * 2 * (j % cols) / cols;
            double nx = Math.sin(a) * Math.cos(b), ny = Math.cos(a), nz = Math.sin(a) * Math.sin(b);
            double k = r * (1 + 0.16 * Math.sin(nx * 5 + seed) + 0.13 * Math.sin(ny * 6.3 + nz * 4.1 + seed * 2) + 0.08 * Math.sin(nz * 11 + nx * 7));
            double q = ny * ct - nz * st, s = ny * st + nz * ct;
            p[i * (cols + 1) + j] = new double[]{x + nx * k, y + q * k, z + s * k, j / (double)cols * 4, i / (double)rows * 2, nx, q, s};
         }
      }

      pen.kind(kind, seed);
      for (int i = 0; i < rows; i++) {
         for (int j = 0; j < cols; j++) {
            for (int c : new int[]{i * (cols + 1) + j, i * (cols + 1) + j + 1, (i + 1) * (cols + 1) + j + 1, (i + 1) * (cols + 1) + j}) {
               double[] v = p[c];
               pen.normal(v[5], v[6], v[7]).vertex(Layer.SOLID, v[0], v[1], v[2], v[3], v[4], argb);
            }
         }
      }
   }

   static double ease(double t) {
      double k = Math.max(0, Math.min(1, t));
      return 1 - (1 - k) * (1 - k) * (1 - k);
   }

   // grows a little too far and settles
   static double spring(double t) {
      if (t >= 1) {
         return 1;
      }

      double k = Math.max(0, t) - 1;
      return 1 + 2.7 * k * k * k + 1.7 * k * k;
   }

   static double fade(double age, double life, double in, double out) {
      return Math.max(0, Math.min(1, Math.min(age / in, (life - age) / out)));
   }
}
