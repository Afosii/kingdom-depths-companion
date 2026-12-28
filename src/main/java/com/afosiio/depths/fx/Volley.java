package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.ArrayList;
import java.util.List;

// Skyfall Volley: a mark on the floor, and a sky full of arrows coming down on it. They stay stuck for a moment.
final class Volley extends Around {
   private final double top;
   private final List<double[]> arrows = new ArrayList<>();
   private double drops;

   Volley(Hue e, double[] at, double r, double life) {
      super(e, -1, at, r, life + 1.5);
      double f = Stone.ground(at[0], at[1] + 0.4, at[2]);
      this.top = Math.min(f + 13, Stone.ceiling(at[0], f + 1.5, at[2], 13) - 0.2);
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double raining = this.life - 1.5 - this.age;
      double mark = Math.min(1, this.age / 0.2) * Math.max(0, Math.min(1, raining / 0.4 + 1));
      pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(this.age / 0.3) * 1.1, 3);
      this.lay(pen, this.reach, this.age * 0.4, Hue.a(this.e.mid(), mark * 0.85));
      Fx.STONE.lamp(this.x, this.floor + 1.3, this.z, this.reach + 1, this.e.mid(), 0.4 * mark);
      if (raining > 0) {
         for (this.drops += dt * (6 + this.reach * this.reach * 1.9) * Fx.much; this.drops > 1; this.drops--) {
            double a = rnd(0, 6.283), d = this.reach * Math.sqrt(Fx.R.nextDouble()) * 0.97, px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d;
            double[] w = Shapes.unit(rnd(-0.16, 0.16) + 0.14, -1, rnd(-0.16, 0.16) + 0.08);
            // where it lands, its way, how long it has flown, how long it is
            this.arrows.add(new double[]{px, Stone.ground(px, this.floor + 0.8, pz), pz, w[0], w[1], w[2], 0, rnd(0.6, 0.8)});
         }
      }

      double speed = 34;
      double[] shaft = new double[6];
      for (int i = this.arrows.size() - 1; i >= 0; i--) {
         double[] s = this.arrows.get(i);
         s[6] += dt;
         double fall = (this.top - s[1]) / (speed * -s[4]), stuck = s[6] - fall, len = s[7];
         if (stuck > 1.1) {
            this.arrows.remove(i);
            continue;
         }

         double back = Math.max(0, -stuck) * speed, sink = stuck > 0.8 ? (stuck - 0.8) / 0.3 : 0, shiver = stuck > 0 ? Math.sin(stuck * 70) * 0.05 * Math.exp(-stuck * 9) : 0;
         double x = s[0] - s[3] * back, y = s[1] - s[4] * back - sink * len, z = s[2] - s[5] * back;
         shaft[0] = x + s[3] * 0.12;
         shaft[1] = y + s[4] * 0.12;
         shaft[2] = z + s[5] * 0.12;
         shaft[3] = x - s[3] * len + shiver;
         shaft[4] = y - s[4] * len;
         shaft[5] = z - s[5] * len + shiver;
         Shapes.tube(pen, Kind.BONE, 0, shaft, 2, 0.026, 0.02, 3, this.seed + i, Hue.a(this.e.mid(), 1));
         double glow = stuck < 0 ? 1 : Math.max(0, 1 - stuck / 0.7);
         pen.kind(Kind.GLOW, 0).args(0.7, 0).sprite(Layer.GLOW, shaft[3], shaft[4], shaft[5], 0.13, 0, Hue.a(this.e.mid(), 0.35 + 0.5 * glow));
         if (stuck < 0) {
            pen.kind(Kind.BEAM, i).args(0.7, 0.3).streak(Layer.GLOW, x, y, z, x - s[3] * 2.6, y - s[4] * 2.6, z - s[5] * 2.6, 0.07, 0.01, Hue.a(this.e.mid(), 0.9), this.e.edge() & 0xFFFFFF);
         } else if (stuck - dt < 0) {
            for (int k = some(4); k > 0; k--) {
               Fx.DOTS.add(Kind.GLOW).at(s[0], s[1] + 0.05, s[2]).go(rnd(-2.4, 2.4), rnd(0.8, 3.6), rnd(-2.4, 2.4)).lives(rnd(0.2, 0.5)).size(0.04, 0.01).falls(11, 0.4).streaks(0.04).args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.6);
            }

            Fx.DOTS.add(Kind.SMOKE).at(s[0], s[1] + 0.1, s[2]).go(rnd(-0.6, 0.6), rnd(0.2, 0.7), rnd(-0.6, 0.6)).lives(rnd(0.4, 0.8)).size(0.14, 0.45).falls(-0.1, 2).spins(rnd(-0.6, 0.6)).colour(this.e.smoke(), 0.3, this.e.smoke(), 0.08);
            if (Fx.R.nextInt(5) == 0) {
               Quake.rubble(s[0], s[1], s[2], 3, 1.4, 3);
               Fx.shake(s[0], s[1], s[2], 0.16, 11);
            }
         }
      }
   }
}
