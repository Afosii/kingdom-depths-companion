package com.afosiio.depths.hud;

import com.afosiio.depths.Companion;
import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class Hud {
   public static final Part LIFE = new Orb("life", "Life", new Config.Place(0.5F, 1, -152, -4), h -> new double[]{h.life, h.max, h.shield}, h -> 0xD0221E);
   public static final Part RESOURCE = new Orb("resource", "Resource", new Config.Place(0.5F, 1, 152, -4), h -> new double[]{h.resource, h.resourceMax, 0}, h -> switch (h.cls) {
      case "warrior" -> 0xE8872A;
      case "ranger" -> 0x4FBF3F;
      case "mage" -> 0x2F6BE8;
      case "necromancer" -> 0x9A3FD0;
      default -> 0x8A8A8A;
   });
   public static final Part MAP = new MapPart();
   public static final Part EFFECTS = new EffectsPart();
   public static final SkillBar SKILLS = new SkillBar();
   public static final List<Part> PARTS = List.of(LIFE, RESOURCE, SKILLS, MAP, EFFECTS);
   private static final long[] readyAt = new long[4];
   private static final long[] flash = new long[4];

   private Hud() {
   }

   public static void register() {
      HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Companion.id("abilities"), Hud::abilities);
      HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Companion.id("hud"), Hud::parts);   // chat stays readable on top
      // the life orb takes the place of the hearts, food and armour (none of them mean anything in the Depths)
      BooleanSupplier orb = () -> Depths.on && LIFE.place().shown;
      hide(VanillaHudElements.HEALTH_BAR, orb);
      hide(VanillaHudElements.FOOD_BAR, orb);
      hide(VanillaHudElements.ARMOR_BAR, orb);
      // the name of the item you switch to makes room for the skill bar
      HudElementRegistry.replaceElement(VanillaHudElements.HELD_ITEM_TOOLTIP, old -> (g, d) -> {
         boolean up = Depths.on && SKILLS.place().shown && SKILLS.y(g.guiHeight()) < g.guiHeight() - 48 && SKILLS.y(g.guiHeight()) > g.guiHeight() - 80;
         g.pose().pushMatrix();
         g.pose().translate(0, up ? -26 : 0);
         old.extractRenderState(g, d);
         g.pose().popMatrix();
      });
      // the vanilla effect icons sit where the minimap is
      HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, old -> (g, d) -> {
         boolean aside = Depths.on && Depths.map != null && MAP.place().shown && MAP.y(g.guiHeight()) < 50
            && MAP.x(g.guiWidth()) + MAP.width() * MAP.place().scale > g.guiWidth() - 60;
         g.pose().pushMatrix();
         if (aside) {
            g.pose().translate(MAP.x(g.guiWidth()) - g.guiWidth() - 2, 0);
         }

         old.extractRenderState(g, d);
         g.pose().popMatrix();
      });
   }

   private static void hide(Identifier element, BooleanSupplier when) {
      HudElementRegistry.replaceElement(element, old -> (g, d) -> {
         if (!when.getAsBoolean()) {
            old.extractRenderState(g, d);
         }
      });
   }

   private static void parts(GuiGraphicsExtractor g, DeltaTracker d) {
      Minecraft mc = Minecraft.getInstance();
      if (!Depths.on || mc.gui.hud.isHidden() || mc.player == null || mc.gui.screen() instanceof com.afosiio.depths.screen.LayoutScreen) {
         return;
      }

      boolean ghost = mc.player.isSpectator();          // the fallen only watch: the map is all they need
      for (Part p : PARTS) {
         if (p.place().shown && (!ghost || p == MAP)) {
            p.render(g, d.getRealtimeDeltaTicks(), false);
         }
      }
   }

   // With the skill bar hidden the abilities stay in the hotbar. On those four slots: a shade that runs out with the cooldown, the seconds left and the key.
   private static void abilities(GuiGraphicsExtractor g, DeltaTracker d) {
      Minecraft mc = Minecraft.getInstance();
      if (!Depths.on || SKILLS.place().shown || mc.gui.hud.isHidden() || mc.player == null || mc.player.isSpectator()) {
         return;
      }

      long now = System.currentTimeMillis();
      for (int i = 0; i < 4; i++) {
         Depths.Ability a = Depths.hero.abilities[i];
         if (a == null) {
            continue;
         }

         int x = g.guiWidth() / 2 - 90 + (i + 1) * 20 + 2;
         int y = g.guiHeight() - 19;
         SkillBar.shade(g, mc.font, a, x, y, i, readyAt, flash, now);
         KeyMapping k = Companion.ABILITY[i];
         if (!k.isUnbound()) {
            g.pose().pushMatrix();
            g.pose().translate(x - 1, y - 2);
            g.pose().scale(0.6F, 0.6F);
            g.text(mc.font, SkillBar.shortKey(k), 0, 0, 0xFFFFE6A8, true);
            g.pose().popMatrix();
         }
      }
   }
}
