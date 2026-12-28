package com.afosiio.depths.fx;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.Random;

// Something that leaps from one point to another: lightning, or a beam of any other element.
final class Arc implements Fx.Show {
   private final Hue e;
   private final double[] a, b;
   private final double size, len;
   private final int seed = Fx.R.nextInt(1 << 20);
   private double age;

   Arc(Hue e, double[] a, double[] b) {
      this(e, a, b, 1);
      for (int i = Fx.some(e == Hue.LIGHTNING ? 14 : 5); i > 0; i--) {
         Fx.DOTS.add(Kind.GLOW).at(b[0], b[1], b[2]).go(Fx.rnd(-4, 4), Fx.rnd(-1, 5), Fx.rnd(-4, 4)).lives(Fx.rnd(0.2, 0.7)).size(0.05, 0.02).falls(9, 1).streaks(0.05).args(1, 0).colour(e.core(), 1, e.edge(), 0.8);
      }
   }

   Arc(Hue e, double[] a, double[] b, double size) {
      this.e = e;
      this.a = a;
      this.b = b;
      this.size = size;
      this.len = Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double life = this.size < 1 ? 0.12 : this.e == Hue.LIGHTNING ? 0.42 : 0.3, k = 1 - this.age / life;
      if (k <= 0) {
         return false;
      }

      if (this.e == Hue.LIGHTNING) {
         Random q = new Random(this.seed + (int)(this.age * 24) * 6151L);
         double s = Math.min(1, k * 1.7) * (0.65 + 0.35 * q.nextDouble());
         Shapes.bolt(pen, q, this.a, this.b, this.e, 0.075 * this.size, s, this.size < 1 ? 0 : 2 + (int)(Math.min(4, this.len * 0.5) * Fx.much));
         if (this.size >= 1 && Fx.much > 0.5) {
            Shapes.bolt(pen, q, this.a, this.b, this.e, 0.035, s * 0.7, 0);
         }
      } else {
         pen.kind(Kind.BEAM, this.seed).args(0.8, 0.5).streak(Layer.GLOW, this.a[0], this.a[1], this.a[2], this.b[0], this.b[1], this.b[2], 0.17 * k + 0.03, 0.17 * k + 0.03, Hue.a(this.e.mid(), k), Hue.a(this.e.mid(), k));
         pen.args(0, 0).streak(Layer.GLOW, this.a[0], this.a[1], this.a[2], this.b[0], this.b[1], this.b[2], 0.4, 0.4, Hue.a(this.e.edge(), k * 0.4), Hue.a(this.e.edge(), k * 0.4));
      }

      if (this.size >= 1) {
         pen.kind(Kind.FLARE, 0).args(0, this.seed + this.age * 3).sprite(Layer.GLOW, this.b[0], this.b[1], this.b[2], 0.9 * k + 0.2, 0, Hue.a(this.e.mid(), k));
         pen.kind(Kind.GLOW, 0).args(0.6, 0).sprite(Layer.GLOW, this.a[0], this.a[1], this.a[2], 0.4, 0, Hue.a(this.e.mid(), k * 0.7));
         if (this.e != Hue.PLAIN) {
            Fx.STONE.lamp(this.b[0], this.b[1] + 0.3, this.b[2], 6, this.e.mid(), k * 1.2);
            Fx.STONE.lamp(this.a[0], this.a[1], this.a[2], 4.5, this.e.edge(), k * 0.6);
         }
      }

      return true;
   }
}
