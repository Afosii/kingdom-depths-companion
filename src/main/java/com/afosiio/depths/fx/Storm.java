package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

// A storm over a circle: a turning lid of cloud and what falls out of it. Hail and frost, burning ash, thunder, or - for
// what isn't weather - mist creeping over the ground.
final class Storm implements Fx.Show {
   private final Hue e;
   private final double r, life;
   private final int who, seed = Fx.R.nextInt(9000);
   private final boolean sky, pictured;
   private final double[][] puffs;
   private final List<double[]> hail = new ArrayList<>();
   private double x, y, z, floor, top, age, drops, stones, flash, gx = 1e9, gz;
   private Stone.Face[] ground = new Stone.Face[0];

   Storm(Hue e, double x, double y, double z, double r, double life, int who, boolean pictured) {
      this.e = e;
      this.x = x;
      this.y = y;
      this.z = z;
      this.r = r;
      this.life = life;
      this.who = who;
      this.pictured = pictured;             // the server has laid a circle of its own there
      this.sky = !pictured && (e == Hue.FROST || e == Hue.FIRE || e == Hue.LIGHTNING);
      this.puffs = new double[Fx.some(this.sky ? 16 + r * 3 : 8 + r * 2)][];
      for (int i = 0; i < this.puffs.length; i++) {
         // angle, distance, height, size, turn, its own shape
         this.puffs[i] = new double[]{rnd(0, 6.283), r * Math.sqrt(Fx.R.nextDouble()) * 0.98, rnd(-0.35, 0.45), rnd(0.24, 0.4) * r, rnd(0, 6.283), Fx.R.nextInt(9000)};
      }

      this.place();
      Fx.show(new Ripple(e, this.x, this.floor, this.z, r, 1));
   }

   // The damage it does twice a second isn't a blast.
   boolean pulse(double[] p, double r) {
      double dx = p[0] - this.x, dz = p[2] - this.z;
      if (Math.abs(r - this.r) > 0.6 || dx * dx + dz * dz > 6 || this.age > this.life + 0.5) {
         return false;
      }

      Fx.show(new Ripple(this.e, this.x, this.floor, this.z, this.r, 0.22));
      return true;
   }

   private void place() {
      if (Math.abs(this.x - this.gx) + Math.abs(this.z - this.gz) > 0.5) {
         this.gx = this.x;
         this.gz = this.z;
         this.floor = Stone.ground(this.x, this.y + 0.4, this.z);
         this.top = Math.min(this.floor + 8.5, Stone.ceiling(this.x, this.floor + 1.5, this.z, 9) - 0.7);
         this.ground = Fx.STONE.floor(this.x, this.floor + 0.1, this.z, this.r + 0.5);
      }
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      double t = this.age, show = Shapes.fade(t, this.life + 0.6, 0.7, 0.9);
      if (t > this.life + 0.6) {
         return false;
      }

      if (this.who >= 0) {
         Entity w = Minecraft.getInstance().level.getEntity(this.who);
         if (w == null) {
            return false;
         }

         Vec3 p = Fx.pos(w, pen);
         this.x = p.x;
         this.y = p.y;
         this.z = p.z;
      }

      this.place();
      this.floor(pen, t, show);
      this.cloud(pen, dt, t, show);
      if (this.sky && t < this.life) {
         this.falling(pen, dt, t, show);
      }

      this.stones(pen, dt);
      return true;
   }

   private void floor(Pen pen, double t, double show) {
      switch (this.e.name()) {
         case "frost" -> pen.kind(Kind.FROST, this.seed).args(1.25 * Shapes.ease(t / 1.4), this.r);
         case "fire" -> pen.kind(Kind.LAVA, this.seed).args(0.35 + 0.05 * Math.sin(t * 3), this.r);
         default -> pen.kind(Kind.SCORCH, this.seed);
      }

      Stone.lay(pen, this.ground, this.x, this.z, this.r, this.who >= 0 ? 0 : this.seed, Hue.a(this.e.mid(), show * (this.e == Hue.FROST ? 0.95 : 0.7)));
      // where it ends
      pen.kind(Kind.RING, this.seed).args(0.05, 0.25);
      Stone.lay(pen, this.ground, this.x, this.z, this.r, t * 0.3, Hue.a(this.e.mid(), show * 0.95));
      pen.args(0.2, 0.7);
      Stone.lay(pen, this.ground, this.x, this.z, this.r, -t * 0.5, Hue.a(this.e.mid(), show * 0.4));
      double written = Math.max(0, 1 - Math.max(0, t - 1.2) / 0.8);
      if (!this.pictured && (written > 0 || !this.sky)) {
         pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.9) * 1.1, this.e == Hue.FROST ? 2 : 1);
         Stone.lay(pen, this.ground, this.x, this.z, this.r * 0.97, t * 0.3, Hue.a(this.e.mid(), show * Math.max(written, this.sky ? 0 : 0.45) * 0.8));
      }
   }

   private void cloud(Pen pen, double dt, double t, double show) {
      int dark = Hue.mix(this.e.smoke(), 0x232A34, this.e == Hue.FROST ? 0.62 : 0.35);
      boolean calm = Minecraft.getInstance().options.hideLightningFlash().get();
      this.flash = Math.max(0, this.flash - dt * 5);
      if (this.sky && !calm && Fx.R.nextDouble() < dt * (this.e == Hue.LIGHTNING ? 2.6 : 0.7)) {
         this.flash = 1;
      }

      for (double[] p : this.puffs) {
         double a = p[0] + t * (this.sky ? 0.75 : 0.3) * (1.35 - p[1] / this.r * 0.6), d = p[1] * (0.35 + 0.65 * Shapes.ease(t / 0.9));
         double px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d, py = this.sky ? this.top + p[2] : this.floor + 0.35 + p[2] * 0.6;
         double near = Math.min(1, Math.max(0, (pen.away(px, py, pz) - 1) / 3));      // never a wall of grey in front of you
         int c = Hue.mix(dark, this.e.mid(), 0.12 + this.flash * 0.55);
         pen.kind(Kind.SMOKE, (int)p[5]).sprite(Layer.SMOKE, px, py, pz, p[3] * (0.6 + 0.4 * show) * (this.sky ? 1 : 0.55), p[4] + t * 0.2, Hue.a(c, show * (this.sky ? 0.72 : 0.4) * near));
      }

      if (this.sky) {
         double lit = this.e == Hue.FIRE ? 0.55 : 0.28 + this.flash * 0.9;
         pen.kind(Kind.GLOW, 0).args(0, 0).sprite(Layer.GLOW, this.x, this.top, this.z, this.r * 0.9, 0, Hue.a(this.e.mid(), show * lit * 0.4));
         Fx.STONE.lamp(this.x, this.top - 0.6, this.z, Math.min(12, this.r + 4), this.e.mid(), show * lit);
         Fx.STONE.lamp(this.x, this.floor + 1.4, this.z, this.r + 1, this.e.mid(), show * 0.3);
         // the wind
         int n = 1 + (int)(5 * Fx.much), steps = 14;
         double[] line = new double[steps * 3];
         for (int i = 0; i < n; i++) {
            double h = (i + 0.5) / n, rad = this.r * (0.62 + 0.36 * h), a0 = t * (2.1 + 0.3 * i) + i * 2.4;
            for (int j = 0; j < steps; j++) {
               double a = a0 - j * 0.11;
               line[j * 3] = this.x + Math.cos(a) * rad;
               line[j * 3 + 1] = this.floor + 0.4 + (this.top - this.floor - 0.8) * h + Math.sin(a * 2 + i) * 0.35;
               line[j * 3 + 2] = this.z + Math.sin(a) * rad;
            }

            pen.kind(Kind.BEAM, this.seed + i * 19).args(0, 0.7).ribbon(Layer.GLOW, line, steps, 0.34, 0.05, Hue.a(this.e.mid(), show * 0.38), Hue.a(this.e.mid(), 0));
         }
      } else {
         Fx.STONE.lamp(this.x, this.floor + 1, this.z, this.r + 2, this.e.mid(), show * 0.45);
      }

      if (this.e == Hue.LIGHTNING && this.flash > 0.93) {
         double a = rnd(0, 6.283), b = a + rnd(1, 3), d = this.r * 0.7;
         Fx.show(new Arc(this.e, new double[]{this.x + Math.cos(a) * d, this.top, this.z + Math.sin(a) * d}, new double[]{this.x + Math.cos(b) * d, this.top - 0.3, this.z + Math.sin(b) * d}));
         this.flash = 0.92;
      }
   }

   private void falling(Pen pen, double dt, double t, double show) {
      double area = this.r * this.r;
      double each = this.e == Hue.FROST ? 5 : this.e == Hue.FIRE ? 1.5 : 1.2;
      for (this.drops = Math.min(60, this.drops + dt * area * each * Fx.much * show); this.drops > 1; this.drops--) {
         double a = rnd(0, 6.283), d = this.r * Math.sqrt(Fx.R.nextDouble()), px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d;
         double wx = -Math.sin(a) * 2.6, wz = Math.cos(a) * 2.6, h = this.top - this.floor;
         if (this.e == Hue.FIRE) {
            Fx.DOTS.add(Kind.GLOW).at(px, this.top - rnd(0, 0.6), pz).go(wx * 0.5, -rnd(1.6, 3.4), wz * 0.5).lives(rnd(1.4, 2.8)).size(rnd(0.03, 0.08), 0.02).falls(0.6, 0).args(1, 0).colour(this.e.core(), 1, this.e.edge(), 0.9)
               .floor(this.floor + 0.04);
         } else if (Fx.R.nextInt(4) == 0 && this.e == Hue.FROST) {
            // snow on the wind
            Fx.DOTS.add(Kind.GLOW).at(px, this.floor + rnd(0.3, h), pz).go(wx * 1.6, rnd(-1.2, -0.3), wz * 1.6).lives(rnd(0.6, 1.4)).size(rnd(0.03, 0.07), 0.03).args(0.8, 0).colour(0xFFFFFF, 0.8, this.e.mid(), 0.6);
         } else {
            double speed = rnd(13, 17);
            Fx.DOTS.add(Kind.GLOW).at(px - wx * h / speed, this.top, pz - wz * h / speed).go(wx, -speed, wz).lives(h / speed).size(0.035, 0.03).streaks(0.055).args(1, 0).colour(this.e.core(), 0.85, this.e.mid(), 0.8);
         }
      }

      if (this.e == Hue.FROST) {
         for (this.stones = Math.min(6, this.stones + dt * area * 0.42 * Fx.much * show); this.stones > 1; this.stones--) {
            double a = rnd(0, 6.283), d = this.r * Math.sqrt(Fx.R.nextDouble()) * 0.95, px = this.x + Math.cos(a) * d, pz = this.z + Math.sin(a) * d;
            // where it lands, how long it has fallen, size, drift, its own shape
            this.hail.add(new double[]{px, Stone.ground(px, this.floor + 0.8, pz), pz, 0, rnd(0.35, 0.8), -Math.sin(a) * 0.2, Math.cos(a) * 0.2, Fx.R.nextInt(9000)});
         }
      }
   }

   private void stones(Pen pen, double dt) {
      for (int i = this.hail.size() - 1; i >= 0; i--) {
         double[] s = this.hail.get(i);
         s[3] += dt;
         double h = this.top - 0.4 - s[3] * 15;
         double fall = (this.top - 0.4 - s[1]) / 15, stuck = s[3] - fall;
         double len = s[4];
         double[] down = {s[5], -Math.sqrt(1 - s[5] * s[5] - s[6] * s[6]), s[6]};
         if (stuck < 0) {                            // point first
            double back = h - s[1];
            Shapes.shard(pen, s[0] - down[0] * back, h + len, s[2] - down[2] * back, down, len, len * 0.17, 0, (int)s[7], Hue.a(this.e.mid(), 1));
         } else if (stuck < 0.5) {
            if (stuck - dt < 0) {
               for (int k = Fx.some(6); k > 0; k--) {
                  Fx.DOTS.add(Kind.GLOW).at(s[0], s[1] + 0.08, s[2]).go(rnd(-2, 2), rnd(0.8, 3), rnd(-2, 2)).lives(rnd(0.25, 0.6)).size(0.045, 0.01).falls(11, 0.4).args(1, 0).colour(this.e.core(), 0.95, this.e.mid(), 0.7).floor(s[1] + 0.02);
               }
            }

            double k = 1 - Math.max(0, stuck - 0.25) / 0.25;       // sticks in the ground, then melts
            Shapes.shard(pen, s[0], s[1] + len * 0.6 * k, s[2], down, len * k, len * 0.17 * k, 0, (int)s[7], Hue.a(this.e.mid(), 1));
         } else {
            this.hail.remove(i);
         }
      }
   }
}
