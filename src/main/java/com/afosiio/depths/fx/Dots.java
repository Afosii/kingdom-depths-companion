package com.afosiio.depths.fx;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Sparks, embers, smoke, snow: thousands of small things that fly, fall and bounce.
final class Dots {
   static final Random R = new Random();
   private final List<Dot> all = new ArrayList<>();
   int most = 5000;

   static final class Dot {
      double x, y, z, vx, vy, vz, age, life = 1, size = 0.1, end = 0, pull, drag, floor = Double.NaN, bounce = 0.35, turn, spin, stretch, a = 1, b, rise = 0.05;
      int c0, c1, kind, seed = R.nextInt(9000);
      boolean ages;                         // the shader wants to know how old it is
      Runnable land;                        // when it touches the ground

      Dot at(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      Dot go(double x, double y, double z) {
         this.vx = x;
         this.vy = y;
         this.vz = z;
         return this;
      }

      Dot lives(double secs) {
         this.life = secs;
         return this;
      }

      Dot size(double from, double to) {
         this.size = from;
         this.end = to;
         return this;
      }

      Dot falls(double pull, double drag) {
         this.pull = pull;
         this.drag = drag;
         return this;
      }

      Dot colour(int from, double a0, int to, double a1) {
         this.c0 = Hue.a(from, a0);
         this.c1 = Hue.a(to, a1);
         return this;
      }

      Dot spins(double spin) {
         this.turn = R.nextDouble() * Math.PI * 2;
         this.spin = spin;
         return this;
      }

      Dot streaks(double secs) {
         this.stretch = secs;
         return this;
      }

      Dot args(double a, double b) {
         this.a = a;
         this.b = b;
         return this;
      }

      Dot floor(double y) {
         this.floor = y;
         return this;
      }
   }

   Dot add(int kind) {
      Dot d = new Dot();
      d.kind = kind;
      d.ages = kind == Kind.FIRE;
      if (this.all.size() < this.most) {
         this.all.add(d);
      }

      return d;
   }

   int count() {
      return this.all.size();
   }

   void clear() {
      this.all.clear();
   }

   void frame(Pen pen, double dt) {
      for (int i = this.all.size() - 1; i >= 0; i--) {
         Dot d = this.all.get(i);
         d.age += dt;
         if (d.age >= d.life) {
            this.all.set(i, this.all.getLast());
            this.all.removeLast();
            continue;
         }

         d.vy -= d.pull * dt;
         double k = d.drag <= 0 ? 1 : Math.exp(-d.drag * dt);
         d.vx *= k;
         d.vy *= k;
         d.vz *= k;
         d.x += d.vx * dt;
         d.y += d.vy * dt;
         d.z += d.vz * dt;
         d.turn += d.spin * dt;
         if (d.y < d.floor) {
            d.y = d.floor;
            d.vy = -d.vy * d.bounce;
            d.vx *= 0.6;
            d.vz *= 0.6;
            if (d.land != null) {
               d.land.run();
               d.land = null;
            }
         }

         double t = d.age / d.life, s = d.size + (d.end - d.size) * t;
         double show = Math.min(1, d.age / d.rise) * (1 - t * t);
         int c = Hue.mix(d.c0, d.c1, t) | (int)(((d.c0 >>> 24) * (1 - t) + (d.c1 >>> 24) * t) * (d.ages ? Math.min(1, d.age / d.rise) : show)) << 24;
         Layer l = d.kind == Kind.SMOKE ? Layer.SMOKE : Layer.GLOW;
         pen.kind(d.stretch > 0 ? Kind.BEAM : d.kind, d.seed).args(d.ages ? t : d.a, d.kind == Kind.FLARE ? d.turn : d.b);
         if (d.stretch > 0) {
            double q = d.stretch;
            pen.streak(l, d.x, d.y, d.z, d.x - d.vx * q, d.y - d.vy * q - 0.001, d.z - d.vz * q, s, s * 0.2, c, c & 0xFFFFFF);
         } else {
            pen.sprite(l, d.x, d.y, d.z, s, d.kind == Kind.FLARE ? 0 : d.turn, c);
         }
      }
   }
}
