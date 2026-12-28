package com.afosiio.depths.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

// Something that goes on around somebody (or a place) for a while, on the ground they're walking over.
abstract class Around implements Fx.Show {
   final Hue e;
   final int who, seed = Fx.R.nextInt(9000);
   final double reach;
   double life, age, x, y, z, floor, tall = 1.8;
   boolean own;                            // seen through the eyes of whoever it's around
   Stone.Face[] ground = new Stone.Face[0];
   private double gx = 1e9, gy, gz;

   // `who`: -1 for a place
   Around(Hue e, int who, double[] at, double reach, double life) {
      this.e = e;
      this.who = who;
      this.reach = reach;
      this.life = life;
      if (at != null) {
         this.x = at[0];
         this.y = at[1];
         this.z = at[2];
      }
   }

   // `show`: 0..1, how much of it there is right now
   abstract void draw(Pen pen, double dt, double show);

   double in() {
      return 0.25;
   }

   double out() {
      return 0.5;
   }

   void over() {
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      this.age += dt;
      if (this.who >= 0) {
         Entity w = Minecraft.getInstance().level.getEntity(this.who);
         if (w == null) {
            return false;
         }

         Vec3 p = Fx.pos(w, pen);
         this.x = p.x;
         this.y = p.y;
         this.z = p.z;
         this.tall = w.getBbHeight();
         this.own = Fx.own(w);
      }

      if (this.age >= this.life) {
         this.over();
         return false;
      }

      if (Math.abs(this.x - this.gx) + Math.abs(this.z - this.gz) + Math.abs(this.y - this.gy) > 0.3 + this.reach * 0.06) {
         this.gx = this.x;
         this.gy = this.y;
         this.gz = this.z;
         this.floor = Stone.ground(this.x, this.y + 0.4, this.z);
         this.ground = this.reach <= 0 ? new Stone.Face[0] : Fx.STONE.floor(this.x, this.floor + 0.1, this.z, this.reach * 1.06 + 0.8);
      }

      this.draw(pen, dt, Shapes.fade(this.age, this.life, this.in(), this.out()));
      return true;
   }

   // a picture on the ground around them
   void lay(Pen pen, double r, double turn, int argb) {
      Stone.lay(pen, this.ground, this.x, this.z, r, turn, argb);
   }

   void ember(double r, double up, double size) {
      double a = Fx.rnd(0, 6.283), d = r * Math.sqrt(Fx.R.nextDouble());
      Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * d, this.floor + 0.06, this.z + Math.sin(a) * d).go(Fx.rnd(-0.3, 0.3), Fx.rnd(0.4, 1) * up, Fx.rnd(-0.3, 0.3)).lives(Fx.rnd(0.6, 1.6)).size(size * Fx.rnd(0.6, 1.3), 0.008)
         .falls(-0.3, 0.5).args(1, 0).colour(this.e.core(), 1, this.e.edge(), 0.85);
   }
}
