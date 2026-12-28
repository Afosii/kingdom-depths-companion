package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

// The path a weapon has just cut through the air.
final class Blade implements Fx.Show {
   private static boolean left;
   private final Hue e;
   private final int who, seed = Fx.R.nextInt(9000);
   private final double reach, half, roll, yaw, secs, side = left ? 1 : -1;
   private double age, sparks;

   // `roll`: 0 lies flat, 90 comes straight down
   Blade(Hue e, int who, double yaw, double reach, double half, double roll, double secs) {
      this.e = e;
      this.who = who;
      this.yaw = Math.toRadians(yaw);
      this.reach = reach;
      this.half = half;
      this.roll = Math.toRadians(roll);
      this.secs = secs;
      left = !left;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      Entity w = Minecraft.getInstance().level.getEntity(this.who);
      double k = this.age / this.secs;
      if (w == null || k >= 3.6) {
         return false;
      }

      Vec3 p = Fx.pos(w, pen);
      double at = k < 1 ? Shapes.ease(k) : 1 + (k - 1) / 2.6, fx = -Math.sin(this.yaw), fz = Math.cos(this.yaw), rx = -fz, rz = fx;
      double tall = w.getBbHeight(), y = p.y + tall * (this.roll > 1 ? 0.62 : 0.58);
      double c = Math.cos(this.roll) * this.side, s = -Math.sin(this.roll);
      double show = k < 1.8 ? 1 : (3.6 - k) / 1.8;
      for (int i = 0; i < 3; i++) {                  // a few of them close together give it some body
         double r = this.reach * (1 - i * 0.07), dy = (i - 1) * 0.05;
         pen.kind(Kind.SLASH, this.seed + i * 331).args(at - i * 0.05, this.half);
         pen.plate(Layer.GLOW, p.x, y + dy, p.z, rx * c * r, s * r, rz * c * r, fx * r, (this.roll > 1 ? -0.12 : -0.03) * r, fz * r, Hue.a(i == 0 ? this.e.core() : this.e.mid(), show * (1 - i * 0.22)));
      }

      if (k < 1.1) {
         double a = (Math.min(1, at) * 2 - 1) * this.half, u = Math.sin(a) * this.reach * 0.93, v = Math.cos(a) * this.reach * 0.93;
         double tx = p.x + rx * c * u + fx * v, ty = y + s * u, tz = p.z + rz * c * u + fz * v;
         Fx.STONE.lamp(tx, ty, tz, 4.5, this.e.mid(), 0.55);
         for (this.sparks += dt * 130 * Fx.much; this.sparks > 1; this.sparks--) {
            Fx.DOTS.add(Kind.GLOW).at(tx, ty, tz).go(rx * c * 5 * rnd(0.2, 1) + rnd(-1, 1), s * 5 * rnd(0.2, 1) + rnd(-0.5, 1.5), rz * c * 5 * rnd(0.2, 1) + rnd(-1, 1)).lives(rnd(0.15, 0.45)).size(0.035, 0.01).falls(8, 1).streaks(0.05)
               .args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.7);
         }
      }

      return true;
   }
}
