package com.afosiio.depths.fx;

import com.afosiio.depths.fx.Gpu.Layer;
import net.minecraft.client.Minecraft;

// Where a friend fell: their soul circles the totem and won't leave, and a thread of light shows the place from afar.
final class Tomb extends Around {
   private static final Hue SOUL = new Hue("fallen", 0xF2FFFF, 0x7FE6F2, 0x2F8FB4, 0x142028);
   private final Runnable gone;
   private final double[] line = new double[16 * 3];
   private double dots, sigh = 1.5;

   // `who`: the head that turns above the stone
   Tomb(int who, Runnable gone) {
      super(SOUL, who, null, 1.7, 1e9);
      this.gone = gone;
   }

   @Override
   public boolean frame(Pen pen, double dt) {
      if (Minecraft.getInstance().level.getEntity(this.who) != null && super.frame(pen, dt)) {
         return true;
      }

      this.gone.run();
      return false;
   }

   @Override
   void draw(Pen pen, double dt, double show) {
      double t = this.age, in = Shapes.ease(t / 1.2), breath = 0.8 + 0.2 * Math.sin(t * 2.2);
      pen.kind(Kind.SIGIL, this.seed).args(Shapes.ease(t / 0.9) * 1.1, 4);
      this.lay(pen, 1.6, t * 0.35, Hue.a(SOUL.mid(), 0.75 * breath * in));
      pen.kind(Kind.BEAM, this.seed).args(0.35, 0.4).streak(Layer.GLOW, this.x, this.floor, this.z, this.x, this.floor + 9 * in, this.z, 0.2, 0.05, Hue.a(SOUL.mid(), 0.4 * breath), SOUL.mid() & 0xFFFFFF);
      for (int s = 0; s < 3; s++) {
         for (int i = 0; i < 16; i++) {
            double k = t * 1.5 - i * 0.11 + Math.PI * 2 * s / 3, r = 0.72 + 0.1 * Math.sin(t + s);
            this.line[i * 3] = this.x + Math.cos(k) * r;
            this.line[i * 3 + 1] = this.floor + 0.85 + 0.5 * Math.sin(k * 0.7 + s * 2.1);
            this.line[i * 3 + 2] = this.z + Math.sin(k) * r;
         }

         pen.kind(Kind.BEAM, this.seed + s * 31).args(0.5, 0.35).ribbon(Layer.GLOW, this.line, 16, 0.1 * in, 0.01, Hue.a(SOUL.mid(), 0.85), Hue.a(SOUL.edge(), 0));
         pen.kind(Kind.GLOW, 0).args(2, 0).sprite(Layer.GLOW, this.line[0], this.line[1], this.line[2], 0.15 * in, 0, Hue.a(SOUL.mid(), 1));
      }

      this.sigh += dt;
      if (this.sigh > 3.4) {
         this.sigh = 0;
         Fx.show(new Soul(SOUL, this.x, this.floor + 1.1, this.z, 0.42, 2.1, 0.7));
      }

      for (this.dots += dt * 14 * Fx.much; this.dots > 1; this.dots--) {
         this.ember(1.4, 1.1, 0.04);
      }

      Fx.STONE.lamp(this.x, this.floor + 1.2, this.z, 6, SOUL.mid(), 0.75 * breath * in);
   }
}
