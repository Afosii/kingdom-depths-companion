package com.afosiio.depths.hud;

import com.afosiio.depths.Companion;
import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

// The four abilities on a bar of their own above the experience bar. While it's shown, the server keeps them out of the
// hotbar, so all nine slots there are free.
public final class SkillBar extends Part {
   private static final int CELL = 22;
   private static final int GAP = 2;
   private final long[] readyAt = new long[4];
   private final long[] flash = new long[4];
   private final long[] pressed = new long[4];

   public SkillBar() {
      super("skills", "Skill bar", new Config.Place(0.5F, 1, 0, -37));
   }

   public void press(int slot) {
      this.pressed[slot] = System.currentTimeMillis();
   }

   @Override
   public int width() {
      return CELL * 4 + GAP * 3;
   }

   @Override
   public int height() {
      return CELL;
   }

   @Override
   public void draw(GuiGraphicsExtractor g, float delta, boolean sample) {
      Font font = Minecraft.getInstance().font;
      long now = System.currentTimeMillis();
      for (int i = 0; i < 4; i++) {
         Depths.Ability a = Depths.hero.abilities[i];
         int x = i * (CELL + GAP);
         boolean down = now - this.pressed[i] < 120;
         g.fill(x, 0, x + CELL, CELL, 0xFF120E0C);
         g.outline(x + 1, 1, CELL - 2, CELL - 2, down ? 0xFFFFE6A8 : 0xFF6B5836);
         g.fill(x + 2, 2, x + CELL - 2, CELL - 2, 0xFF241D22);
         if (a != null) {
            g.item(a.icon(), x + 3, 3);
            shade(g, font, a, x + 3, 3, i, this.readyAt, this.flash, now);
         }

         KeyMapping k = Companion.ABILITY[i];
         if (!k.isUnbound()) {
            String name = shortKey(k);
            float s = name.length() > 2 ? 0.5F : 0.7F;
            g.pose().pushMatrix();
            g.pose().translate(x + 2, CELL - 1 - 8 * s);
            g.pose().scale(s, s);
            g.fill(-1, -1, font.width(name) + 1, 9, 0xC0120E0C);
            g.text(font, name, 0, 0, 0xFFFFE6A8, true);
            g.pose().popMatrix();
         }
      }
   }

   // Over a 16x16 icon: dark while it cools down, blue while there's not enough to pay for it, a flash when it's back.
   static void shade(GuiGraphicsExtractor g, Font font, Depths.Ability a, int x, int y, int i, long[] readyAt, long[] flash, long now) {
      if (a.locked()) {
         g.fill(x, y, x + 16, y + 16, 0xC0000000);
         return;
      }

      long left = a.left();
      if (left > 0) {
         int h = (int)Math.ceil(16.0 * Math.min(1, left / (double)Math.max(1, a.cooldown())));
         g.fill(x, y, x + 16, y + 16, 0x60000000);
         g.fill(x, y + 16 - h, x + 16, y + 16, 0xA0000000);
         String s = left >= 9950 ? String.valueOf((left + 999) / 1000) : String.format(Locale.ROOT, "%.1f", left / 1000.0);
         g.centeredText(font, s, x + 8, y + 4, 0xFFFFFFFF);
         readyAt[i] = now + left;
         return;
      }

      if (readyAt[i] != 0) {
         flash[i] = now;
         readyAt[i] = 0;
      }

      if (Depths.hero.resource < a.cost()) {
         g.fill(x, y, x + 16, y + 16, 0x901A2A6A);
      }

      float t = (now - flash[i]) / 350F;
      if (t < 1) {
         g.fill(x, y, x + 16, y + 16, (int)((1 - t) * 170) << 24 | 0xFFF2C0);
      }
   }

   static String shortKey(KeyMapping k) {
      String n = k.getTranslatedKeyMessage().getString();
      return switch (n.toLowerCase(Locale.ROOT)) {
         case "left button" -> "M1";
         case "right button" -> "M2";
         case "middle button" -> "M3";
         case "button 4" -> "M4";
         case "button 5" -> "M5";
         case "left shift", "right shift" -> "SHF";
         case "left control", "right control" -> "CTL";
         case "left alt", "right alt" -> "ALT";
         case "space" -> "SPC";
         case "caps lock" -> "CAP";
         default -> n.length() > 4 ? n.substring(0, 4) : n.toUpperCase(Locale.ROOT);
      };
   }
}
