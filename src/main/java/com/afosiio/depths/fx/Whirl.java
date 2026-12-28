package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.HashMap;
import java.util.Map;

// Steel and wind going round: around somebody who spins, or as a small whirlwind that wanders off on its own.
final class Whirl extends Around {
   private static final int COLS = 18;
   private static final Map<Integer, Whirl> ONES = new HashMap<>();
   private final double r;
   private double tx, ty, tz, dust, sparks;

   private Whirl(Hue e, int who, double[] at, double r) {
      super(e, who, at, r, 0.8);
      this.r = r;
   }

   static void clear() {
      ONES.clear();
   }

   // goes on for as long as it's told to; `key` tells them apart
   static void keep(int key, Hue e, int who, double[] at, double r) {
      Whirl w = ONES.get(key);
      if (w == null || w.age >= w.life) {
         ONES.values().removeIf(o -> o.age >= o.life);
         w = new Whirl(e, who, at, r);
         ONES.put(key, w);
         Fx.show(w);
      }

      w.life = w.age + (who >= 0 ? 0.8 : 0.45);
      if (at != null) {
         w.tx = at[0];
         w.ty = at[1];
         w.tz = at[2];
      }
   }

   @Override
   double out() {
      return 0.28;                                   // it's told to go on before that begins, so it doesn't flicker
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      if (this.who < 0) {                            // it's told where it is a few times a second and glides in between
         double k = 1 - Math.exp(-dt * 9);
         this.x += (this.tx - this.x) * k;
         this.y += (this.ty - this.y) * k;
         this.z += (this.tz - this.z) * k;
      }

      double h = this.own ? 0.8 : this.who >= 0 ? this.tall * 1.15 : 2.1, dim = this.own ? 0.4 : 1;
      pen.kind(Kind.RING, this.seed).args(0.35, 0.8);
      this.lay(pen, this.r * 0.97, this.age * 5, Hue.a(this.e.mid(), show * 0.55));
      for (int layer = 0; layer < 2; layer++) {
         double low = this.r * (layer == 0 ? 0.62 : 0.32), high = this.r * (layer == 0 ? 0.94 : 0.55);
         pen.kind(Kind.WIND, this.seed + layer * 57);
         for (int i = 0; i < COLS; i++) {
            double a = Math.PI * 2 * i / COLS, b = Math.PI * 2 * (i + 1) / COLS;
            int c = Hue.a(this.e.mid(), show * dim * (layer == 0 ? 0.75 : 0.5));
            pen.vertex(Layer.GLOW, this.x + Math.cos(a) * low, this.y + 0.04, this.z + Math.sin(a) * low, i / (double)COLS, -1, c);
            pen.vertex(Layer.GLOW, this.x + Math.cos(b) * low, this.y + 0.04, this.z + Math.sin(b) * low, (i + 1) / (double)COLS, -1, c);
            pen.vertex(Layer.GLOW, this.x + Math.cos(b) * high, this.y + h, this.z + Math.sin(b) * high, (i + 1) / (double)COLS, 1, c);
            pen.vertex(Layer.GLOW, this.x + Math.cos(a) * high, this.y + h, this.z + Math.sin(a) * high, i / (double)COLS, 1, c);
         }
      }

      if (this.who >= 0) {                           // the blades
         for (int i = 0; i < 3; i++) {
            double f = this.age * 15 + i * 2.094, by = this.y + (this.own ? 0.3 + i * 0.12 : this.tall * (0.35 + i * 0.17)), q = this.r * (1 - i * 0.08);
            double tip = Math.sin(this.age * 5 + i) * 0.09 * q;
            pen.kind(Kind.SLASH, this.seed + i * 131).args(1, 1.35);
            pen.plate(Layer.GLOW, this.x, by, this.z, -Math.sin(f) * q, tip, Math.cos(f) * q, Math.cos(f) * q, -tip, Math.sin(f) * q, Hue.a(i == 0 ? this.e.core() : this.e.mid(), show * (this.own ? 0.55 : 0.95)));
         }
      }

      for (this.dust += dt * (8 + this.r * 9) * Fx.much; this.dust > 1; this.dust--) {
         double a = rnd(0, 6.283), d = this.r * rnd(0.5, 1), s = rnd(3, 7);
         Fx.DOTS.add(Kind.SMOKE).at(this.x + Math.cos(a) * d, this.floor + rnd(0.05, 0.3), this.z + Math.sin(a) * d).go(-Math.sin(a) * s, rnd(0.2, 1.2), Math.cos(a) * s).lives(rnd(0.4, 0.9)).size(0.15, rnd(0.35, 0.8)).falls(-0.2, 2.2)
            .spins(rnd(-1, 1)).colour(this.e.smoke(), 0.3 * show, this.e.smoke(), 0.08);
      }

      for (this.sparks += dt * (6 + this.r * 10) * Fx.much; this.sparks > 1; this.sparks--) {
         double a = rnd(0, 6.283), d = this.r * 0.9, s = rnd(6, 12);
         Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * d, this.y + rnd(0.1, h), this.z + Math.sin(a) * d).go(-Math.sin(a) * s + Math.cos(a) * 2, rnd(-0.5, 2.5), Math.cos(a) * s + Math.sin(a) * 2).lives(rnd(0.15, 0.45)).size(0.035, 0.01).falls(7, 1)
            .streaks(0.045).args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.7);
      }

      Fx.STONE.lamp(this.x, this.y + 0.8, this.z, this.r + 2.5, this.e.mid(), 0.45 * show);
   }
}
