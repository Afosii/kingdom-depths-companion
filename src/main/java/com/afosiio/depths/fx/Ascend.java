package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;
import static com.afosiio.depths.fx.Fx.some;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

// Raised from the dead: a column of light, souls that spiral into it, rings that climb it, and for a breath, wings.
final class Ascend extends Around {
   private static final Hue SOUL = new Hue("raised", 0xF6FFFF, 0x7FE6F2, 0x2F8FB4, 0x142028), GOLD = new Hue("raised gold", 0xFFFFF0, 0xFFD98A, 0xE09A2A, 0x3A2A18);
   private static final int STEPS = 18;
   private final int body;                     // they come back a moment after the news of it does
   private final double[] line = new double[STEPS * 3];
   private double rings, dots;
   private int climbed;

   Ascend(int who, double[] at) {
      super(SOUL, -1, at, 3.4, 2.8);
      this.body = who;
      Fx.shake(at[0], at[1], at[2], 0.45, 20);
      double f = Stone.ground(at[0], at[1] + 0.4, at[2]);
      Fx.show(new Ripple(SOUL, at[0], f, at[2], 6.5, 1));
      for (int i = 0; i < 5; i++) {
         double a = Math.PI * 2 * i / 5, r = rnd(1.2, 2.4);
         Fx.show(new Soul(i % 2 == 0 ? SOUL : GOLD, at[0] + Math.cos(a) * r, f + rnd(0.1, 0.6), at[2] + Math.sin(a) * r, rnd(0.4, 0.65), rnd(1.5, 2.3), rnd(1.4, 2.4)));
      }

      for (int i = some(70); i > 0; i--) {
         double a = rnd(0, 6.283), s = rnd(1.5, 6.5);
         Fx.DOTS.add(Fx.R.nextInt(4) == 0 ? Kind.FLARE : Kind.GLOW).at(at[0], f + rnd(0.2, 1.6), at[2]).go(Math.cos(a) * s, rnd(1, 6), Math.sin(a) * s).lives(rnd(0.6, 1.5)).size(rnd(0.05, 0.14), 0.01).falls(4.5, 1.3).spins(rnd(-3, 3)).args(1.2, 0)
            .colour(i % 3 == 0 ? GOLD.core() : SOUL.core(), 1, i % 3 == 0 ? GOLD.edge() : SOUL.edge(), 0.7).floor(f + 0.03);
      }
   }

   @Override
   double in() {
      return 0.08;
   }

   @Override
   double out() {
      return 0.9;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      Entity w = this.body < 0 ? null : Minecraft.getInstance().level.getEntity(this.body);
      this.own = w != null && Fx.own(w);
      double t = this.age, flash = Math.max(0, 1 - t / 0.35), wide = (0.55 + 0.9 * flash) * (1 - 0.6 * Shapes.ease((t - 1.4) / 1.4)), up = 14 * Shapes.ease(t / 0.35);
      // the column, soft outside and white within; from the inside only its foot
      if (!this.own) {
         pen.kind(Kind.BEAM, this.seed).args(0.2, 0.55).streak(Layer.GLOW, this.x, this.floor, this.z, this.x, this.floor + up, this.z, wide * 1.7, wide, Hue.a(SOUL.mid(), 0.55 * show), SOUL.mid() & 0xFFFFFF);
         pen.kind(Kind.BEAM, this.seed + 9).args(1, 0.2).streak(Layer.GLOW, this.x, this.floor, this.z, this.x, this.floor + up, this.z, wide * 0.6, wide * 0.25, Hue.a(GOLD.mid(), 0.75 * show), GOLD.mid() & 0xFFFFFF);
      }

      pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.4) * 1.1, 4);
      this.lay(pen, 2.7, t * 0.9, Hue.a(SOUL.mid(), show));
      pen.kind(Kind.RING, this.seed + 3).args(0.16, 0.6);
      this.lay(pen, 3.2, -t * 0.6, Hue.a(GOLD.mid(), show * 0.8));
      for (int s = 0; s < 4 && !this.own; s++) {    // souls winding up it
         for (int i = 0; i < STEPS; i++) {
            double k = Math.max(0, t * 1.15 - i * 0.03), a = k * 5.2 + Math.PI / 2 * s, r = Math.max(0.2, 1.9 - k * 0.62);
            this.line[i * 3] = this.x + Math.cos(a) * r;
            this.line[i * 3 + 1] = this.floor + 0.1 + k * k * 1.25;
            this.line[i * 3 + 2] = this.z + Math.sin(a) * r;
         }

         Hue h = s % 2 == 0 ? SOUL : GOLD;
         pen.kind(Kind.BEAM, this.seed + s * 41).args(0.6, 0.25).ribbon(Layer.GLOW, this.line, STEPS, 0.17, 0.02, Hue.a(h.mid(), show), Hue.a(h.edge(), 0));
         pen.kind(Kind.GLOW, 0).args(2, 0).sprite(Layer.GLOW, this.line[0], this.line[1], this.line[2], 0.3, 0, Hue.a(h.mid(), show));
      }

      for (this.rings += dt; this.climbed < 5 && this.rings > 0.17; this.rings -= 0.17) {
         Fx.show(new Hoop(this.climbed % 2 == 0 ? SOUL : GOLD, this.x, this.floor + 0.2, this.z, 0, 1, 0, 0.6, 1.5 + 0.12 * this.climbed, 0.9, this.own ? 0.35 : 0.8).goes(this.own ? 1 : 3.2));
         this.climbed++;
      }

      if (w instanceof LivingEntity e && !this.own) {
         this.wings(pen, Fx.pos(e, pen), Math.toRadians(e.yBodyRot), t, show);
      }

      for (this.dots += dt * 46 * Fx.much * show; this.dots > 1; this.dots--) {
         this.ember(2.2, 3.6, 0.05);
      }

      Fx.STONE.lamp(this.x, this.floor + 1.6, this.z, 11, Hue.mix(SOUL.mid(), GOLD.mid(), 0.35), show * 0.9 + flash);
   }

   private void wings(Pen pen, Vec3 at, double yaw, double t, double show) {
      double open = Shapes.spring((t - 0.25) / 0.6), c = Math.cos(yaw), s = Math.sin(yaw), beat = 0.16 * Math.sin(t * 4.4);
      if (t < 0.25) {
         return;
      }

      double[] p = new double[33];
      for (int side = -1; side <= 1; side += 2) {
         for (int f = 0; f < 12; f++) {
            // the first feathers reach highest and furthest, the last hang down close to the body
            double k = f / 11.0, len = (2.9 - 1.5 * k) * open, lift = 1.15 - 1.5 * k + beat * (1 - 0.6 * k);
            for (int i = 0; i < 11; i++) {
               double q = i / 10.0, a = side * (0.1 + len * q * (0.62 + 0.3 * k)), up = 1.25 + len * (0.62 * Math.sin(q * 1.9) * lift - 0.34 * q * q), back = -0.22 - 0.35 * q * open;
               p[i * 3] = at.x + a * c - back * s;
               p[i * 3 + 1] = at.y + up;
               p[i * 3 + 2] = at.z + a * s + back * c;
            }

            Hue h = f < 4 ? GOLD : SOUL;
            pen.kind(Kind.BEAM, this.seed + f * 17 + side).args(0.05, 0.9).ribbon(Layer.GLOW, p, 11, 0.1, 0.5 - 0.16 * k, Hue.a(h.mid(), show * 0.75), Hue.a(h.edge(), show * 0.4));
            pen.kind(Kind.BEAM, this.seed + f * 29 + side).args(0.7, 0.15).ribbon(Layer.GLOW, p, 11, 0.07, 0.02, Hue.a(h.core(), show * 0.7), Hue.a(h.mid(), 0));
         }
      }
   }
}
