package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.ArrayDeque;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

// Something that flies: a dart, a ball of fire, a bolt of any element. It's drawn where the server's own picture of it is.
final class Flyer implements Fx.Show {
   private static final double TRAIL = 0.34;        // seconds
   private final Display.ItemDisplay prop;
   private final Hue e;
   private final boolean orb, dart;
   private final int seed = Fx.R.nextInt(9000);
   private final ArrayDeque<double[]> been = new ArrayDeque<>();
   private double[] first, hand;                    // where it came from, and how far the hand is from there
   private double x, y, z, age, dots;
   private boolean moved;

   Flyer(Display.ItemDisplay prop, String name) {
      this.prop = prop;
      this.dart = name.equals("dart");
      this.orb = name.equals("fireball");
      this.e = this.dart ? Hue.HOLY : this.orb ? Hue.FIRE : Hue.of(name.substring(5));
   }

   private void start(double px, double py, double pz) {
      this.first = new double[]{px, py, pz};
      Minecraft mc = Minecraft.getInstance();
      for (Entity p : mc.level.players()) {
         Vec3 eye = p.getEyePosition();
         if (eye.distanceToSqr(px, py, pz) < 5) {
            double[] h = Fx.hand(p);
            this.hand = new double[]{h[0] - eye.x, h[1] - eye.y, h[2] - eye.z};
            break;
         }
      }
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      if (this.prop.isRemoved()) {
         if (this.moved && !this.orb) {
            Fx.show(new Burst(this.e, this.x, this.y, this.z, 0.75, false));
         }

         return false;
      }

      Vec3 p = this.prop.getPosition(pen.part);
      if (this.first == null) {
         this.start(p.x, p.y, p.z);
      }

      double gone = Math.sqrt(p.distanceToSqr(this.first[0], this.first[1], this.first[2]));
      this.moved |= gone > 0.05;
      if (!this.moved) {
         return this.age < 3;                       // a picture that stands still isn't a bolt
      }

      double k = this.hand == null ? 0 : Math.max(0, 1 - gone / 6);
      this.x = p.x + (this.hand == null ? 0 : this.hand[0] * k);
      this.y = p.y + (this.hand == null ? 0 : this.hand[1] * k);
      this.z = p.z + (this.hand == null ? 0 : this.hand[2] * k);
      this.been.addFirst(new double[]{this.x, this.y, this.z, this.age});
      while (this.been.size() > 2 && this.age - this.been.getLast()[3] > TRAIL || this.been.size() > 90) {
         this.been.removeLast();
      }

      double[] line = new double[this.been.size() * 3];
      int n = 0;
      for (double[] b : this.been) {
         line[n * 3] = b[0];
         line[n * 3 + 1] = b[1];
         line[n++ * 3 + 2] = b[2];
      }

      if (this.orb) {
         this.orb(pen, dt, line, n);
      } else {
         this.bolt(pen, dt, line, n);
      }

      return true;
   }

   private void orb(Pen pen, double dt, double[] line, int n) {
      double t = this.age;
      pen.kind(Kind.BEAM, this.seed).args(0, 0.9).ribbon(Layer.GLOW, line, n, 0.62, 0.1, Hue.a(this.e.mid(), 0.75), Hue.a(this.e.edge(), 0));
      pen.args(0.9, 0.5).ribbon(Layer.GLOW, line, n, 0.3, 0.02, Hue.a(this.e.core(), 0.8), Hue.a(this.e.mid(), 0));
      pen.kind(Kind.GLOW, 0).args(0.4, 0).sprite(Layer.GLOW, this.x, this.y, this.z, 1.7, 0, Hue.a(this.e.edge(), 0.75));
      for (int i = 0; i < 3; i++) {
         pen.kind(Kind.FIRE, this.seed + i * 37).args(0.12 + i * 0.09, 0).sprite(Layer.GLOW, this.x, this.y, this.z, 0.62 + i * 0.16, t * (i % 2 == 0 ? 3 : -2.2) + i, Hue.a(this.e.mid(), 0.95));
      }

      pen.kind(Kind.GLOW, 0).args(1.4, 0).sprite(Layer.GLOW, this.x, this.y, this.z, 0.5, 0, Hue.a(this.e.core(), 1));
      Fx.STONE.lamp(this.x, this.y, this.z, 7.5, this.e.mid(), 0.95 + 0.12 * Math.sin(t * 31));
      for (this.dots += dt * 70 * Fx.much; this.dots > 1; this.dots--) {
         if (Fx.R.nextInt(3) > 0) {
            Fx.DOTS.add(Kind.FIRE).at(this.x + rnd(-0.15, 0.15), this.y + rnd(-0.15, 0.15), this.z + rnd(-0.15, 0.15)).go(rnd(-0.4, 0.4), rnd(0, 0.8), rnd(-0.4, 0.4)).lives(rnd(0.25, 0.55)).size(0.34, 0.12)
               .spins(rnd(-2, 2)).args(0, 1).colour(this.e.mid(), 0.75, this.e.edge(), 0.6);
         } else {
            Fx.DOTS.add(Kind.GLOW).at(this.x, this.y, this.z).go(rnd(-1.4, 1.4), rnd(-0.6, 1.6), rnd(-1.4, 1.4)).lives(rnd(0.4, 1)).size(0.05, 0.015).falls(4, 0.8).streaks(0.04).args(1, 0)
               .colour(this.e.core(), 1, this.e.edge(), 0.9);
         }
      }
   }

   private void bolt(Pen pen, double dt, double[] line, int n) {
      double t = this.age, size = this.dart ? 0.55 : 0.7;
      if (this.e == Hue.LIGHTNING) {
         Random q = new Random(this.seed + (int)(t * 30) * 977L);
         int from = n - 1;
         Shapes.bolt(pen, q, new double[]{this.x, this.y, this.z}, new double[]{line[from * 3], line[from * 3 + 1], line[from * 3 + 2]}, this.e, 0.045, 1, 2);
      }

      pen.kind(Kind.BEAM, this.seed).args(0, this.dart ? 0.25 : 0.6).ribbon(Layer.GLOW, line, n, size * 0.42, 0.02, Hue.a(this.e.mid(), 0.85), Hue.a(this.e.edge(), 0));
      pen.args(1, 0).ribbon(Layer.GLOW, line, n, size * 0.15, 0.01, Hue.a(this.e.core(), 0.95), Hue.a(this.e.mid(), 0));
      pen.kind(Kind.GLOW, 0).args(1, 0).sprite(Layer.GLOW, this.x, this.y, this.z, size, 0, Hue.a(this.e.mid(), 0.85));
      pen.kind(Kind.FLARE, 0).args(0, t * 5 + this.seed).sprite(Layer.GLOW, this.x, this.y, this.z, size * (0.95 + 0.15 * Math.sin(t * 27)), 0, Hue.a(this.e.mid(), 1));
      Fx.STONE.lamp(this.x, this.y, this.z, 4.5, this.e.mid(), 0.65);
      for (this.dots += dt * 34 * Fx.much; this.dots > 1; this.dots--) {
         boolean smoky = this.e == Hue.SHADOW || this.e == Hue.POISON;
         if (smoky && Fx.R.nextBoolean()) {
            Fx.DOTS.add(Kind.SMOKE).at(this.x, this.y, this.z).go(rnd(-0.3, 0.3), rnd(-0.1, 0.4), rnd(-0.3, 0.3)).lives(rnd(0.3, 0.7)).size(0.14, 0.36).spins(rnd(-1, 1)).colour(this.e.smoke(), 0.5, this.e.smoke(), 0.2);
         } else {
            Fx.DOTS.add(Fx.R.nextInt(3) == 0 ? Kind.FLARE : Kind.GLOW).at(this.x + rnd(-0.1, 0.1), this.y + rnd(-0.1, 0.1), this.z + rnd(-0.1, 0.1)).go(rnd(-0.5, 0.5), rnd(-0.4, 0.5), rnd(-0.5, 0.5))
               .lives(rnd(0.3, 0.9)).size(rnd(0.05, 0.14), 0.01).falls(this.e == Hue.FROST ? 1.5 : 0.4, 0.6).spins(rnd(-2, 2)).args(1, 0).colour(this.e.core(), 0.95, this.e.mid(), 0.7);
         }
      }
   }
}
