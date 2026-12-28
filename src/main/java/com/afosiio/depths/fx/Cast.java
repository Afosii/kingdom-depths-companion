package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

// The moment a spell leaves the hand.
final class Cast implements Fx.Show {
   private final Hue e;
   private final int who;
   private final double size;
   private double age;

   private Cast(Hue e, int who, double size) {
      this.e = e;
      this.who = who;
      this.size = size;
   }

   static void flash(Hue e, int who, double size) {
      Fx.show(new Cast(e, who, size));
   }

   static void of(String id, Hue e, int who, double t) {
      switch (id) {
         case "kd_mage_lumen_darts" -> Fx.show(new Cast(e, who, 0.45));
         case "kd_mage_pyre_orb", "kd_mage_stormlash", "kd_mage_wandering_star" -> Fx.show(new Cast(e, who, 0.8));
         case "kd_mage_lightwoven_ward" -> Fx.show(new Ward(e, who, t > 0 ? t : 8));
         case "kd_mage_tempest_spire" -> {
            Spire.next = e;
            Fx.show(new Cast(e, who, 0.6));
         }
         case "kd_mage_whiteout", "kd_mage_ruinstar" -> Fx.show(new Cast(e, who, 1));
         default -> {
         }
      }
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      Entity w = Minecraft.getInstance().level.getEntity(this.who);
      double life = 0.22;
      if (w == null || this.age > life) {
         return false;
      }

      double[] h = Fx.hand(w);
      if (this.age == 0) {
         for (int i = Fx.some(7 * this.size + 3); i > 0; i--) {
            Fx.DOTS.add(Kind.GLOW).at(h[0], h[1], h[2]).go(rnd(-1.6, 1.6), rnd(-0.6, 1.8), rnd(-1.6, 1.6)).lives(rnd(0.2, 0.55)).size(0.04, 0.01).falls(3, 1).streaks(0.05).args(1, 0).colour(this.e.core(), 1, this.e.mid(), 0.7);
         }
      }

      this.age += dt + 1e-6;
      double k = Math.max(0, 1 - this.age / life), s = this.size * (Fx.own(w) ? 0.5 : 1);
      pen.kind(Kind.GLOW, 0).args(1, 0).sprite(Layer.GLOW, h[0], h[1], h[2], s * (0.7 + 0.4 * k), 0, Hue.a(this.e.mid(), k * 0.8));
      pen.kind(Kind.FLARE, 0).args(0, this.age * 9).sprite(Layer.GLOW, h[0], h[1], h[2], s, 0, Hue.a(this.e.mid(), k));
      Fx.STONE.lamp(h[0], h[1], h[2], 5, this.e.mid(), k * this.size);
      return true;
   }
}
