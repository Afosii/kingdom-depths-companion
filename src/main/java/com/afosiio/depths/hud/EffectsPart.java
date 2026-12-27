package com.afosiio.depths.hud;

import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

// What is strengthening or weakening you right now, with the time left. Empty while nothing is.
public final class EffectsPart extends Part {
   private static final int MOST = 5;

   public EffectsPart() {
      super("effects", "Buffs", new Config.Place(0, 1, 6, -62));
   }

   @Override
   public int width() {
      return 96;
   }

   @Override
   public int height() {
      return MOST * 11;
   }

   @Override
   public void draw(GuiGraphicsExtractor g, float delta, boolean sample) {
      long now = System.currentTimeMillis();
      List<Depths.Effect> all = Depths.hero.effects.stream().filter(e -> e.until() > now).limit(MOST).toList();
      if (all.isEmpty() && sample) {
         all = List.of(new Depths.Effect("Damage", true, now + 8000), new Depths.Effect("Armor", false, now + 3000));
      }

      Font font = Minecraft.getInstance().font;
      int y = this.height() - 11;
      for (Depths.Effect e : all) {
         int c = e.good() ? 0xFF8FE38A : 0xFFFF7A66;
         String left = (e.until() - now + 999) / 1000 + "s";
         g.fill(0, y, this.width(), y + 10, 0x80100D10);
         g.fill(0, y, 2, y + 10, c);
         g.text(font, font.plainSubstrByWidth(e.name(), 66), 5, y + 1, 0xFFE8DCC0, true);
         g.text(font, left, this.width() - font.width(left) - 2, y + 1, c, true);
         y -= 11;
      }
   }
}
