package com.afosiio.depths.hud;

import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

// A glass orb that fills with life or with the class's resource.
public final class Orb extends Part {
   private static final int R = 24;
   private final Function<Depths.Hero, double[]> value;   // {now, most, shield}
   private final Function<Depths.Hero, Integer> colour;
   private double shown = -1;
   private double trail = -1;

   public Orb(String id, String title, Config.Place start, Function<Depths.Hero, double[]> value, Function<Depths.Hero, Integer> colour) {
      super(id, title, start);
      this.value = value;
      this.colour = colour;
   }

   @Override
   public int width() {
      return R * 2 + 4;
   }

   @Override
   public int height() {
      return R * 2 + 4;
   }

   @Override
   public void draw(GuiGraphicsExtractor g, float delta, boolean sample) {
      double[] v = sample && !Depths.on ? new double[]{70, 100, 0} : this.value.apply(Depths.hero);
      double part = Math.max(0, Math.min(1, v[0] / v[1]));
      float step = Math.min(1, delta * 0.25F);
      this.shown = this.shown < 0 ? part : this.shown + (part - this.shown) * step;
      this.trail = this.trail < part ? part : this.trail + (part - this.trail) * step * 0.25;   // what was just lost fades after it
      int c = 0xFF000000 | this.colour.apply(Depths.hero);
      boolean low = this.id.equals("life") && part < 0.3;
      float beat = low ? 0.5F + 0.5F * (float)Math.sin(System.currentTimeMillis() / 160.0) : 0;
      int mid = R + 2;
      disc(g, mid, mid, R + 2, 0xFF120E0C);
      disc(g, mid, mid, R + 1, low ? mix(0xFF6B5836, 0xFFE03A2A, beat) : 0xFF6B5836);
      disc(g, mid, mid, R, 0xFF0B090B);
      double wave = System.currentTimeMillis() / 380.0;
      int inner = R - 1;
      for (int row = -inner; row <= inner; row++) {
         int half = half(inner, row);
         double up = (inner - row) / (inner * 2.0);   // 0 at the bottom, 1 at the top
         if (up <= this.shown) {
            float depth = (float)(up * 0.55 + 0.45);
            int line = mix(0xFF000000, c, depth);
            g.fill(mid - half, mid + row, mid + half, mid + row + 1, line);
            g.fill(mid - half, mid + row, mid - half + Math.max(1, half / 3), mid + row + 1, 0x18FFFFFF);
         } else if (up <= this.trail) {
            g.fill(mid - half, mid + row, mid + half, mid + row + 1, 0xFF5A1E1A);
         }
      }

      if (this.shown > 0.02 && this.shown < 0.98) {   // the surface moves a little
         int row = (int)Math.round(inner - this.shown * inner * 2);
         int half = half(inner, row);
         for (int x = -half; x < half; x++) {
            if (Math.sin(x * 0.35 + wave) > 0) {
               g.fill(mid + x, mid + row, mid + x + 1, mid + row + 1, mix(c, 0xFFFFFFFF, 0.45F));
            }
         }
      }

      if (v[2] > 0) {   // a shield: a pale ring
         ring(g, mid, mid, R, 0xFF9BE4FF);
      }

      g.fill(mid - 12, mid - 17, mid - 5, mid - 15, 0x50FFFFFF);
      g.fill(mid - 15, mid - 14, mid - 12, mid - 9, 0x38FFFFFF);
      Font font = Minecraft.getInstance().font;
      String t = shortNum(v[0]);
      g.text(font, t, mid - font.width(t) / 2, mid - 4, 0xFFFFFFFF, true);
      if (v[2] > 0) {
         String s = "+" + shortNum(v[2]);
         g.text(font, s, mid - font.width(s) / 2, mid + 6, 0xFF9BE4FF, true);
      }
   }

   private static int half(int r, int row) {
      return (int)Math.round(Math.sqrt(Math.max(0, r * r - row * row)));
   }

   private static void disc(GuiGraphicsExtractor g, int x, int y, int r, int c) {
      for (int row = -r; row <= r; row++) {
         int h = half(r, row);
         g.fill(x - h, y + row, x + h, y + row + 1, c);
      }
   }

   private static void ring(GuiGraphicsExtractor g, int x, int y, int r, int c) {
      for (int row = -r; row <= r; row++) {
         int h = half(r, row);
         int w = Math.max(1, h - half(r - 1, row));
         g.fill(x - h, y + row, x - h + w, y + row + 1, c);
         g.fill(x + h - w, y + row, x + h, y + row + 1, c);
      }
   }

   static int mix(int a, int b, float t) {
      int r = 0xFF000000;
      for (int s = 0; s <= 16; s += 8) {
         int x = a >> s & 255;
         int y = b >> s & 255;
         r |= Math.round(x + (y - x) * t) << s;
      }

      return r;
   }

   static String shortNum(double v) {
      return v >= 1e9 ? String.format(java.util.Locale.ROOT, "%.1fb", v / 1e9) : v >= 1e6 ? String.format(java.util.Locale.ROOT, "%.1fm", v / 1e6)
         : v >= 1e4 ? String.format(java.util.Locale.ROOT, "%.1fk", v / 1e3) : String.valueOf(Math.round(v));
   }
}
