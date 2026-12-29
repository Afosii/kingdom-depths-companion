package com.afosiio.depths.fx;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

// Puts shapes into the layers. Everything is given in world coordinates.
final class Pen {
   double cx, cy, cz;                      // the camera
   float lx, ly, lz, ux, uy, uz, fx, fy, fz;  // its left, up and forward
   float part;                             // how far we are into the current tick
   private int kindSeed, args, normal = 0x7F00;

   void look(Vec3 pos, Vector3fc left, Vector3fc up, Vector3fc forward, float part) {
      this.cx = pos.x;
      this.cy = pos.y;
      this.cz = pos.z;
      this.lx = left.x();
      this.ly = left.y();
      this.lz = left.z();
      this.ux = up.x();
      this.uy = up.y();
      this.uz = up.z();
      this.fx = forward.x();
      this.fy = forward.y();
      this.fz = forward.z();
      this.part = part;
   }

   double away(double x, double y, double z) {
      double dx = x - this.cx, dy = y - this.cy, dz = z - this.cz;
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   // which way we are from there
   double[] toward(double x, double y, double z) {
      return Shapes.unit(this.cx - x, this.cy - y, this.cz - z);
   }

   Pen kind(int kind, int seed) {
      this.kindSeed = kind & 0xFFFF | (seed & 0x7FFF) << 16;
      this.args = 0;
      this.normal = 0x7F00;
      return this;
   }

   Pen args(double a, double b) {
      this.args = pack(a) & 0xFFFF | pack(b) << 16;
      return this;
   }

   private static int pack(double v) {
      return (int)Math.max(-32700, Math.min(32700, v * 1000));
   }

   Pen normal(double x, double y, double z) {
      this.normal = (int)(x * 127) & 255 | ((int)(y * 127) & 255) << 8 | ((int)(z * 127) & 255) << 16;
      return this;
   }

   void vertex(Layer l, double x, double y, double z, double u, double v, int argb) {
      l.batch.add((float)(x - this.cx), (float)(y - this.cy), (float)(z - this.cz), (float)u, (float)v, argb, this.kindSeed, this.args, this.normal);
   }

   // a square facing you
   void sprite(Layer l, double x, double y, double z, double size, double turn, int argb) {
      double c = Math.cos(turn) * size, s = Math.sin(turn) * size;
      double ax = this.lx * c + this.ux * s, ay = this.ly * c + this.uy * s, az = this.lz * c + this.uz * s;
      double bx = this.ux * c - this.lx * s, by = this.uy * c - this.ly * s, bz = this.uz * c - this.lz * s;
      this.plate(l, x, y, z, ax, ay, az, bx, by, bz, argb);
   }

   // a rectangle around a point, with its two half-sides
   void plate(Layer l, double x, double y, double z, double ax, double ay, double az, double bx, double by, double bz, int argb) {
      this.vertex(l, x - ax - bx, y - ay - by, z - az - bz, -1, -1, argb);
      this.vertex(l, x - ax + bx, y - ay + by, z - az + bz, -1, 1, argb);
      this.vertex(l, x + ax + bx, y + ay + by, z + az + bz, 1, 1, argb);
      this.vertex(l, x + ax - bx, y + ay - by, z + az - bz, 1, -1, argb);
   }

   // a square standing upright that turns to face you
   void stand(Layer l, double x, double y, double z, double w, double h, int argb) {
      double n = Math.max(0.001, Math.hypot(this.lx, this.lz));
      this.plate(l, x, y + h, z, this.lx / n * w, 0, this.lz / n * w, 0, h, 0, argb);
   }

   // a band from a to b, as wide as it says, turned to face you
   void streak(Layer l, double ax, double ay, double az, double bx, double by, double bz, double wa, double wb, int ca, int cb) {
      double dx = bx - ax, dy = by - ay, dz = bz - az;
      double ex = (ax + bx) / 2 - this.cx, ey = (ay + by) / 2 - this.cy, ez = (az + bz) / 2 - this.cz;
      double sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex;
      double n = Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (n < 1e-6) {
         return;
      }

      sx /= n;
      sy /= n;
      sz /= n;
      this.vertex(l, ax - sx * wa, ay - sy * wa, az - sz * wa, 0, -1, ca);
      this.vertex(l, ax + sx * wa, ay + sy * wa, az + sz * wa, 0, 1, ca);
      this.vertex(l, bx + sx * wb, by + sy * wb, bz + sz * wb, 1, 1, cb);
      this.vertex(l, bx - sx * wb, by - sy * wb, bz - sz * wb, 1, -1, cb);
   }

   // a band through `n` points (x y z x y z ...); w0 and c0 at the first, w1 and c1 at the last
   void ribbon(Layer l, double[] p, int n, double w0, double w1, int c0, int c1) {
      if (n < 2) {
         return;
      }

      double px = 0, py = 0, pz = 0, pu = 0;
      int pc = 0;
      double pw = 0;
      for (int i = 0; i < n; i++) {
         int a = Math.max(0, i - 1) * 3, b = Math.min(n - 1, i + 1) * 3, o = i * 3;
         double dx = p[b] - p[a], dy = p[b + 1] - p[a + 1], dz = p[b + 2] - p[a + 2];
         double ex = p[o] - this.cx, ey = p[o + 1] - this.cy, ez = p[o + 2] - this.cz;
         double sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex;
         double m = Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz));
         sx /= m;
         sy /= m;
         sz /= m;
         double f = i / (double)(n - 1), w = w0 + (w1 - w0) * f;
         int c = Hue.mix(c0, c1, f) | (int)((c0 >>> 24) * (1 - f) + (c1 >>> 24) * f) << 24;
         if (i > 0) {
            int q = o - 3;
            this.vertex(l, p[q] - px * pw, p[q + 1] - py * pw, p[q + 2] - pz * pw, pu, -1, pc);
            this.vertex(l, p[q] + px * pw, p[q + 1] + py * pw, p[q + 2] + pz * pw, pu, 1, pc);
            this.vertex(l, p[o] + sx * w, p[o + 1] + sy * w, p[o + 2] + sz * w, f, 1, c);
            this.vertex(l, p[o] - sx * w, p[o + 1] - sy * w, p[o + 2] - sz * w, f, -1, c);
         }

         px = sx;
         py = sy;
         pz = sz;
         pw = w;
         pc = c;
         pu = f;
      }
   }

   // the same with its place on the whole thing: v0 at a and b, v1 at c and d
   void facet(Layer l, double[] a, double[] b, double[] c, double[] d, double v0, double v1, int argb) {
      double x1 = b[0] - a[0], y1 = b[1] - a[1], z1 = b[2] - a[2], x2 = d[0] - a[0], y2 = d[1] - a[1], z2 = d[2] - a[2];
      double nx = y1 * z2 - z1 * y2, ny = z1 * x2 - x1 * z2, nz = x1 * y2 - y1 * x2;
      double n = Math.max(1e-6, Math.sqrt(nx * nx + ny * ny + nz * nz));
      this.normal(nx / n, ny / n, nz / n);
      this.vertex(l, a[0], a[1], a[2], -1, v0, argb);
      this.vertex(l, b[0], b[1], b[2], 1, v0, argb);
      this.vertex(l, c[0], c[1], c[2], 1, v1, argb);
      this.vertex(l, d[0], d[1], d[2], -1, v1, argb);
   }

   // four corners of a flat facet, with its own normal
   void facet(Layer l, double[] a, double[] b, double[] c, double[] d, int argb) {
      double x1 = b[0] - a[0], y1 = b[1] - a[1], z1 = b[2] - a[2], x2 = d[0] - a[0], y2 = d[1] - a[1], z2 = d[2] - a[2];
      double nx = y1 * z2 - z1 * y2, ny = z1 * x2 - x1 * z2, nz = x1 * y2 - y1 * x2;
      double n = Math.max(1e-6, Math.sqrt(nx * nx + ny * ny + nz * nz));
      this.normal(nx / n, ny / n, nz / n);
      this.vertex(l, a[0], a[1], a[2], -1, -1, argb);
      this.vertex(l, b[0], b[1], b[2], 1, -1, argb);
      this.vertex(l, c[0], c[1], c[2], 1, 1, argb);
      this.vertex(l, d[0], d[1], d[2], -1, 1, argb);
   }
}
