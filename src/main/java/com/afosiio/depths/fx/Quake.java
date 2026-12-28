package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;

// The ground breaks: cracks race through the floor, blocks of it are thrown up behind them, and sink back.
final class Quake implements Fx.Show {
   private final Hue e;
   private final double x, z, r, half, yaw, life, floor, run, heat;
   private final int kind, seed = Fx.R.nextInt(9000);
   private final Stone.Face[] ground;
   private final List<double[]> slabs = new ArrayList<>();
   private double age;

   // `half`: half the angle it goes into (4: all around), `run`: how long the cracks take, `big`: how high it throws, 0 for cracks only
   Quake(Hue e, int kind, double x, double y, double z, double r, double half, double yaw, double life, double run, double big, double heat) {
      this.e = e;
      this.kind = kind;
      this.x = x;
      this.z = z;
      this.r = r;
      this.half = half;
      this.yaw = Math.toRadians(yaw);
      this.life = life;
      this.run = run;
      this.heat = heat;
      this.floor = Stone.ground(x, y + 0.4, z);
      this.ground = Fx.STONE.floor(x, this.floor + 0.1, z, r + 0.5);
      boolean round = half > 3;
      int n = big <= 0 ? 0 : some(round ? 7 + r * 4.5 : 5 + r * 2.8);
      for (int i = 0; i < n; i++) {
         double a = round ? i * 2.39996 : rnd(-half, half) * 0.82, d = round ? r * rnd(0.42, 0.98) : r * (0.18 + 0.8 * (i + 0.5) / n);
         double[] w = this.way(a);
         double sx = x + w[0] * d, sz = z + w[1] * d, sy = Stone.ground(sx, this.floor + 0.6, sz) - 0.12;
         double grow = round ? 0.6 + 0.6 * d / r : 0.55 + 0.75 * d / r, h = big * grow * rnd(0.55, 1.25), lean = round ? rnd(0.35, 0.9) : rnd(0.15, 0.6);
         double[] up = Shapes.unit(w[0] * lean + rnd(-0.25, 0.25), 1, w[1] * lean + rnd(-0.25, 0.25));
         this.slabs.add(new double[]{sx, sy, sz, up[0], up[1], up[2], h, kind == Kind.BONE ? h * rnd(0.1, 0.17) : h * rnd(0.24, 0.42), run * d / r + rnd(0, 0.05), rnd(0, 6.28), Fx.R.nextInt(9000), 0});
      }

      this.dust(some(big <= 0 ? r * 2 : 6 + r * 3.5));
   }

   private double[] way(double a) {
      double t = this.yaw + a;
      return new double[]{-Math.sin(t), Math.cos(t)};
   }

   private void dust(int n) {
      for (int i = 0; i < n; i++) {
         double[] w = this.way(this.half > 3 ? rnd(0, 6.283) : rnd(-this.half, this.half));
         double d = this.r * rnd(0.05, 0.9), s = rnd(0.4, 2.2);
         Fx.DOTS.add(Kind.SMOKE).at(this.x + w[0] * d, this.floor + rnd(0.05, 0.4), this.z + w[1] * d).go(w[0] * s, rnd(0.3, 1.3), w[1] * s).lives(rnd(0.7, 1.7)).size(0.2 + this.r * 0.05, 0.6 + this.r * 0.13)
            .falls(0.2, 2).spins(rnd(-0.5, 0.5)).colour(this.e.smoke(), 0.36, this.e.smoke(), 0.1);
      }
   }

   // pieces of whatever the floor there is made of
   static void rubble(double x, double y, double z, int n, double out, double up) {
      Minecraft mc = Minecraft.getInstance();
      BlockState s = mc.level == null ? null : mc.level.getBlockState(BlockPos.containing(x, y - 0.3, z));
      if (s == null || s.isAir()) {
         return;
      }

      BlockParticleOption o = new BlockParticleOption(ParticleTypes.BLOCK, s);
      for (int i = 0; i < n; i++) {
         double a = rnd(0, 6.283), k = rnd(0.2, 1);
         mc.level.addParticle(o, x + Math.cos(a) * 0.3 * k, y + 0.15, z + Math.sin(a) * 0.3 * k, Math.cos(a) * out * k, up * rnd(0.4, 1), Math.sin(a) * out * k);
      }
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age;
      if (t > this.life) {
         return false;
      }

      double out = Math.min(1, (this.life - t) / (this.life * 0.35)), spread = Shapes.ease(t / this.run) * 1.05, hot = Math.max(0, 1 - t / (this.life * 0.8));
      pen.kind(Kind.QUAKE, this.seed).args(spread, this.half > 3 ? 4 : this.half);
      Stone.lay(pen, this.ground, this.x, this.z, this.r, -this.yaw, Hue.a(Hue.mix(0x000000, this.e.mid(), 0.25 + this.heat * hot), out));
      for (double[] s : this.slabs) {
         double a = t - s[8], end = this.life * 0.62 + (s[10] % 100) * 0.003 - s[8];
         if (a <= 0) {
            continue;
         }

         if (s[11] == 0) {
            s[11] = 1;
            rubble(s[0], s[1] + 0.12, s[2], some(3 + s[6] * 3), 3, 6);
         }

         double k = Shapes.spring(a / 0.13) * (a > end ? Math.max(0, 1 - (a - end) / 0.35) : 1);
         Shapes.slab(pen, this.kind, this.heat * hot, s[0], s[1], s[2], new double[]{s[3], s[4], s[5]}, s[6] * k, s[7], s[9], (int)s[10], Hue.a(this.e.mid(), 1));
      }

      if (this.heat > 0) {
         Fx.STONE.lamp(this.x - Math.sin(this.yaw) * (this.half > 3 ? 0 : this.r * 0.5), this.floor + 0.8, this.z + Math.cos(this.yaw) * (this.half > 3 ? 0 : this.r * 0.5), this.r + 2, this.e.mid(), this.heat * hot * 0.8);
      }

      return true;
   }
}
