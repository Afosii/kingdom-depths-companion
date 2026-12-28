package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;

// A blast: a flash, a ring racing outward, whatever the element throws about, and the mark it leaves on the ground.
final class Burst implements Fx.Show {
   private final Hue e;
   private final double x, y, z, r, floor;
   private final boolean star, low;
   private final int seed = Fx.R.nextInt(9000);
   private final Stone.Face[] ground;
   private final List<double[]> shards = new ArrayList<>();
   private final double mark, turn = rnd(0, 6.28);
   private double age, sparkle;

   Burst(Hue e, double x, double y, double z, double r, boolean star) {
      this.e = e;
      this.x = x;
      this.z = z;
      this.r = r;
      this.star = star;
      this.floor = Stone.ground(x, y + 0.2, z);
      boolean low = Math.abs(y - this.floor) < 2.2;
      this.low = low;
      this.y = low && r > 1.4 ? this.floor + 0.35 : y;
      this.ground = low && r >= 1 ? Fx.STONE.floor(x, this.floor + 0.1, z, r * 1.35 + 0.5) : new Stone.Face[0];
      this.mark = r < 1.5 ? 0 : e == Hue.PLAIN || e == Hue.HOLY ? 1.6 : Math.min(7, 2.4 + r * 0.6);
      switch (e.name()) {
         case "fire" -> this.fire();
         case "frost" -> this.frost();
         case "lightning" -> this.lightning();
         case "holy" -> this.holy();
         case "physical" -> this.plain();
         default -> this.murk();
      }

      if (r >= 1.4) {
         Fx.shake(x, y, z, star ? 1 : Math.min(0.62, (e == Hue.FIRE || e == Hue.PLAIN ? 0.2 : 0.12) + r * 0.055), 12 + r * 4);
      }
   }

   private double[] way(double up) {
      double a = rnd(0, Math.PI * 2), h = rnd(-0.15, 1) * up;
      double n = Math.sqrt(1 + h * h);
      return new double[]{Math.cos(a) / n, h / n, Math.sin(a) / n};
   }

   private void sparks(double n, double speed, double pull, double size) {
      for (int i = some(n); i > 0; i--) {
         double[] d = this.way(1.6);
         double s = speed * rnd(0.35, 1.15);
         Fx.DOTS.add(Kind.GLOW).at(this.x + d[0] * 0.2, this.y + 0.1, this.z + d[2] * 0.2).go(d[0] * s, d[1] * s + 1.5, d[2] * s).lives(rnd(0.45, 1.3)).size(size * rnd(0.6, 1.4), size * 0.3)
            .falls(pull, 0.7).streaks(0.05).args(1, 0).colour(this.e.core(), 1, this.e.edge(), 0.9).floor(this.floor + 0.03);
      }
   }

   private void rubble(double n) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }

      BlockState s = mc.level.getBlockState(BlockPos.containing(this.x, this.floor - 0.3, this.z));
      if (!s.isAir()) {
         BlockParticleOption o = new BlockParticleOption(ParticleTypes.BLOCK, s);
         for (int i = some(n); i > 0; i--) {
            double[] d = this.way(1.3);
            mc.level.addParticle(o, this.x + d[0] * this.r * rnd(0.1, 0.6), this.floor + 0.2, this.z + d[2] * this.r * rnd(0.1, 0.6), d[0] * rnd(2, 7), rnd(2, 9), d[2] * rnd(2, 7));
         }
      }
   }

   private void puffs(double n, double speed, double size, int colour, double alpha, double life) {
      for (int i = some(n); i > 0; i--) {
         double[] d = this.way(0.35);
         double s = speed * rnd(0.3, 1);
         Fx.DOTS.add(Kind.SMOKE).at(this.x + d[0] * this.r * 0.2, this.y + rnd(0, 0.4), this.z + d[2] * this.r * 0.2).go(d[0] * s, rnd(0.1, 0.9), d[2] * s).lives(life * rnd(0.6, 1.2))
            .size(size * 0.5, size * rnd(1, 1.6)).falls(-0.4, 2.4).spins(rnd(-0.5, 0.5)).colour(colour, alpha, colour, alpha * 0.4);
      }
   }

   private void fire() {
      double r = this.r, k = this.star ? 1.5 : 1;
      for (int i = some((8 + r * 9) * k); i > 0; i--) {
         double[] d = this.way(1.1);
         double s = r * rnd(0.6, 3.1);
         Fx.DOTS.add(Kind.FIRE).at(this.x + d[0] * r * 0.12, this.y + d[1] * r * 0.12, this.z + d[2] * r * 0.12).go(d[0] * s, d[1] * s, d[2] * s).lives(rnd(0.4, 0.95) * (0.8 + r * 0.07))
            .size(r * 0.16 + 0.1, r * rnd(0.26, 0.46) + 0.1).falls(-1.6, 4.2).spins(rnd(-1.4, 1.4)).args(0, 1).colour(this.e.mid(), 0.95, this.e.edge(), 0.9);
      }

      this.sparks((12 + r * 16) * k, 4 + r * 1.3, 11, 0.05 + r * 0.008);
      this.puffs(4 + r * 3, r * 1.1, 0.35 + r * 0.2, this.e.smoke(), 0.5, 2.1);
      if (r >= 2.5) {
         this.rubble(r * 9 * k);
      }

      if (this.star) {
         double top = Stone.ceiling(this.x, this.floor + 1, this.z, 16) - this.floor;
         for (int i = some(46); i > 0; i--) {          // a pillar of fire
            double h = rnd(0, 1);
            Fx.DOTS.add(Kind.FIRE).at(this.x + rnd(-1, 1), this.floor + h * 2, this.z + rnd(-1, 1)).go(rnd(-1, 1), rnd(3, 1.7 * top), rnd(-1, 1)).lives(rnd(0.6, 1.5)).size(rnd(0.7, 1.2), rnd(1.3, 2.3))
               .falls(-1, 1.5).spins(rnd(-1, 1)).args(0, 1).colour(this.e.mid(), 1, this.e.edge(), 0.9);
         }
      }
   }

   private void frost() {
      double r = this.r;
      int n = !this.low ? 0 : r < 1.4 ? some(5) : some(7 + r * 5);
      for (int i = 0; i < n; i++) {
         double a = i * 2.39996 + this.turn, d = r < 1.4 ? rnd(0.05, 0.3) : r * Math.sqrt((i + 0.5) / n) * rnd(0.92, 1.04);
         double sx = this.x + Math.cos(a) * d, sz = this.z + Math.sin(a) * d, sy = Stone.ground(sx, this.floor + 0.6, sz) - 0.05;
         double wait = d / r * 0.16 + rnd(0, 0.05), lean = 0.25 + 0.55 * d / r, side = rnd(-0.55, 0.55), big = Fx.R.nextInt(3) == 0 ? 1.55 : 0.85;
         double h = (0.32 + 0.13 * r) * rnd(0.55, 1.2) * (0.45 + 0.85 * d / r) * big;
         this.shard(sx, sy, sz, a, lean, side, h, h * rnd(0.12, 0.19), wait);
         for (int j = some(big > 1 ? 3.4 : 1.2); j > 0; j--) {        // little ones around its foot
            double b = rnd(0, 6.283), w = h * 0.2 + 0.04;
            this.shard(sx + Math.cos(b) * w, sy, sz + Math.sin(b) * w, b, rnd(0.5, 1.1), 0, h * rnd(0.25, 0.55), h * rnd(0.07, 0.11), wait + rnd(0.02, 0.09));
         }
      }

      this.puffs(5 + r * 4, r * 2, 0.4 + r * 0.14, this.e.smoke(), 0.2, 1.7);
      this.sparks(6 + r * 7, 3 + r, 7, 0.045);
      for (int i = some(10 + r * 12); i > 0; i--) {
         double a = rnd(0, 6.283), d = r * Math.sqrt(Fx.R.nextDouble());
         Fx.DOTS.add(Kind.FLARE).at(this.x + Math.cos(a) * d, this.floor + rnd(0.1, 1.6), this.z + Math.sin(a) * d).go(Math.cos(a) * 0.6, rnd(0.1, 0.8), Math.sin(a) * 0.6).lives(rnd(0.7, 2.2))
            .size(rnd(0.08, 0.24), 0.02).falls(0.35, 0.8).spins(rnd(-1, 1)).colour(this.e.core(), 0.95, this.e.mid(), 0.7);
      }
   }

   // leaning outward along `a` and `side`ways; when it bursts out comes last
   private void shard(double x, double y, double z, double a, double lean, double side, double h, double w, double wait) {
      double dx = Math.cos(a) * lean - Math.sin(a) * side, dz = Math.sin(a) * lean + Math.cos(a) * side, m = Math.sqrt(1 + dx * dx + dz * dz);
      this.shards.add(new double[]{x, y, z, dx / m, 1 / m, dz / m, h, w, wait, rnd(0, 6), Fx.R.nextInt(9000), rnd(0, 0.35)});
   }

   private void lightning() {
      this.sparks(14 + this.r * 14, 5 + this.r * 1.6, 9, 0.045);
      this.puffs(2 + this.r, this.r * 0.8, 0.4 + this.r * 0.14, this.e.smoke(), 0.3, 1.2);
      if (this.r >= 2.5) {
         this.rubble(this.r * 5);
      }
   }

   private void holy() {
      for (int i = some(12 + this.r * 10); i > 0; i--) {
         double a = rnd(0, 6.283), d = this.r * Math.sqrt(Fx.R.nextDouble());
         Fx.DOTS.add(Kind.FLARE).at(this.x + Math.cos(a) * d, this.y + rnd(-0.1, 0.5), this.z + Math.sin(a) * d).go(-Math.sin(a) * 1.4, rnd(0.8, 3.2), Math.cos(a) * 1.4).lives(rnd(0.6, 1.5))
            .size(rnd(0.12, 0.3), 0.02).falls(-0.5, 0.9).spins(rnd(-3, 3)).colour(this.e.core(), 1, this.e.mid(), 0.8);
      }

      this.sparks(6 + this.r * 6, 3 + this.r, 4, 0.05);
   }

   private void murk() {
      this.puffs(8 + this.r * 6, this.r * 1.7, 0.4 + this.r * 0.2, this.e.smoke(), 0.62, 1.5);
      for (int i = some(8 + this.r * 7); i > 0; i--) {
         double[] d = this.way(0.8);
         double s = this.r * rnd(0.5, 2.2);
         Fx.DOTS.add(Kind.FIRE).at(this.x, this.y + 0.1, this.z).go(d[0] * s, d[1] * s, d[2] * s).lives(rnd(0.4, 0.9)).size(0.12 + this.r * 0.08, 0.2 + this.r * 0.2).falls(-0.8, 3.4).spins(rnd(-1, 1))
            .args(0, 0.9).colour(this.e.mid(), 0.9, this.e.edge(), 0.8);
      }

      this.sparks(8 + this.r * 8, 3 + this.r, this.e == Hue.POISON ? 12 : 2, 0.05);
   }

   private void plain() {
      this.puffs(5 + this.r * 4, this.r * 1.9, 0.3 + this.r * 0.16, this.e.smoke(), 0.42, 1.1);
      this.sparks(5 + this.r * 5, 4 + this.r, 13, 0.04);
      this.rubble(4 + this.r * 7);
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age, r = this.r;
      double life = Math.max(this.mark, this.e == Hue.FROST ? 2.1 : 0.8);
      if (t > life) {
         return false;
      }

      // the flash
      double f = Math.max(0, 1 - t / (this.star ? 0.4 : 0.2)) * Math.max(0, Math.min(1, (pen.away(this.x, this.y, this.z) - 1.5) / (1 + r * 0.5)));   // never in your own face
      if (f > 0) {
         pen.kind(Kind.GLOW, this.seed).args(1, 0).sprite(Layer.GLOW, this.x, this.y + r * 0.15, this.z, r * (1.1 + (1 - f) * 0.9), 0, Hue.a(this.e.mid(), f * 0.85));
         if (this.e != Hue.PLAIN) {
            pen.kind(Kind.FLARE, this.seed).args(0, this.turn).sprite(Layer.GLOW, this.x, this.y + r * 0.2, this.z, r * (1.3 + (1 - f) * 0.7), 0, Hue.a(this.e.core(), f));
         }
      }

      // the ring over the ground, a second one behind it for the big ones
      this.wave(pen, t, 0.42 + r * 0.02, 1.06, 0.9);
      if (r >= 3) {
         this.wave(pen, t - 0.13, 0.6 + r * 0.03, this.star ? 1.3 : 0.9, 0.55);
      }

      this.mark(pen, t);
      switch (this.e.name()) {
         case "frost" -> this.shards(pen, t);
         case "lightning" -> this.crackle(pen, t);
         case "holy" -> this.rays(pen, t);
         default -> {
         }
      }

      double glow = Math.max(0, 1 - t / (this.star ? 1.5 : 0.75));
      double ember = this.e == Hue.FIRE && this.mark > 0 ? 0.3 * Math.max(0, 1 - t / this.mark) : 0;
      Fx.STONE.lamp(this.x, this.y + 0.7, this.z, r * 1.7 + 2.5, this.e.mid(), (this.e == Hue.PLAIN ? 0.4 : 1.5) * glow * glow + ember);
      return true;
   }

   private void wave(Pen pen, double t, double life, double far, double strength) {
      if (t <= 0 || t >= life || this.ground.length == 0) {
         return;
      }

      double k = Shapes.ease(t / life), size = Math.max(0.2, this.r * far * k);
      pen.kind(Kind.RING, this.seed).args(0.24 + 0.2 * (1 - k), 0.7);
      Stone.lay(pen, this.ground, this.x, this.z, size, 0, Hue.a(this.e.mid(), strength * (1 - t / life)));
   }

   private void mark(Pen pen, double t) {
      if (this.mark <= 0 || this.ground.length == 0) {
         return;
      }

      double out = Math.min(1, (this.mark - t) / (this.mark * 0.4)), in = Math.min(1, t / 0.12);
      switch (this.e.name()) {
         case "fire" -> pen.kind(Kind.LAVA, this.seed).args(Math.max(0, 0.95 - t / this.mark * 1.15), this.r);
         case "frost" -> pen.kind(Kind.FROST, this.seed).args(1.25 * Shapes.ease(t / 0.35), this.r);
         case "holy" -> pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.35) * 1.05, 0);
         default -> pen.kind(Kind.SCORCH, this.seed);
      }

      if (this.e == Hue.HOLY) {
         Stone.lay(pen, this.ground, this.x, this.z, this.r * (0.6 + 0.4 * Shapes.ease(t / 0.3)), t * 0.7, Hue.a(this.e.mid(), 0.85 * Math.max(0, 1 - t / 1.0)));
      } else {
         Stone.lay(pen, this.ground, this.x, this.z, this.r * 0.98, this.turn, Hue.a(this.e.mid(), in * out * (this.e == Hue.PLAIN ? 0.6 : 1)));
      }
   }

   private void shards(Pen pen, double t) {
      for (double[] s : this.shards) {
         double a = t - s[8], end = 1.35 + s[11];
         if (a <= 0 || a > end + 0.25) {
            continue;
         }

         double k = Shapes.spring(a / 0.16) * (a > end ? 1 - (a - end) / 0.25 : 1);
         if (a > end && s[6] > 0 && Fx.R.nextDouble() < 0.5) {      // it breaks up
            double h = s[6] * rnd(0.2, 0.9);
            Fx.DOTS.add(Kind.GLOW).at(s[0] + s[3] * h, s[1] + s[4] * h, s[2] + s[5] * h).go(rnd(-1.5, 1.5), rnd(0.5, 2.5), rnd(-1.5, 1.5)).lives(rnd(0.3, 0.7)).size(0.05, 0.01).falls(9, 0.5).args(1, 0)
               .colour(this.e.core(), 0.9, this.e.mid(), 0.6).floor(this.floor + 0.02);
         }

         Shapes.shard(pen, s[0], s[1], s[2], new double[]{s[3], s[4], s[5]}, s[6] * k, s[7] * Math.min(1, k), s[9], (int)s[10], Hue.a(this.e.mid(), 1));
      }
   }

   private void crackle(Pen pen, double t) {
      double life = 0.4 + this.r * 0.05;
      if (t < life) {
         Random q = new Random(this.seed + (int)(t * 26) * 7919L);
         double k = (1 - t / life) * (0.6 + 0.4 * q.nextDouble());
         int n = 3 + (int)(this.r * 1.6 * Fx.much);
         for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * (i + q.nextDouble() * 0.7) / n, d = this.r * (0.55 + q.nextDouble() * 0.45);
            Shapes.bolt(pen, q, new double[]{this.x, this.y + 0.15, this.z}, new double[]{this.x + Math.cos(a) * d, this.floor + 0.08 + q.nextDouble() * 0.5, this.z + Math.sin(a) * d}, this.e, 0.045 + this.r * 0.006, k, 1);
         }
      }

      this.sparkle += Fx.much * (t < 1.4 ? 1 : 0) * 0.12;
      if (this.sparkle > 1 && this.r > 1) {
         this.sparkle = 0;
         double a = rnd(0, 6.283), d = this.r * rnd(0.1, 0.9);
         double[] p = {this.x + Math.cos(a) * d, this.floor + 0.05, this.z + Math.sin(a) * d};
         Fx.show(new Arc(this.e, p, new double[]{p[0] + rnd(-0.8, 0.8), p[1] + rnd(0.1, 0.8), p[2] + rnd(-0.8, 0.8)}, 0.4));
      }
   }

   private void rays(Pen pen, double t) {
      double life = 0.75;
      if (t > life || this.r < 1.4) {
         return;
      }

      Random q = new Random(this.seed);
      int n = 3 + (int)(this.r * 1.5 * Fx.much);
      double k = Math.sin(Math.PI * Math.min(1, t / life));
      pen.kind(Kind.BEAM, this.seed).args(0.35, 0);
      for (int i = 0; i < n; i++) {
         double a = q.nextDouble() * 6.283 + t * 0.6, d = this.r * Math.sqrt(q.nextDouble()) * 0.85, h = (1.4 + this.r * 0.6) * (0.6 + q.nextDouble() * 0.7), w = 0.1 + q.nextDouble() * 0.16;
         double px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d;
         pen.streak(Layer.GLOW, px, this.floor, pz, px, this.floor + h * (0.4 + 0.6 * k), pz, w, w * 1.5, Hue.a(this.e.mid(), k * 0.75), this.e.mid());
      }
   }
}
