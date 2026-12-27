package com.afosiio.depths.screen;

import com.afosiio.depths.Companion;
import com.afosiio.depths.Depths;
import com.afosiio.depths.hud.MapPart;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

// The whole floor, as far as it's known. Drag to move, scroll to zoom. The game goes on behind it.
public final class MapScreen extends Screen {
   private static final String[][] KEY = {
      {"down", "Way down"}, {"warden", "Warden"}, {"shrine", "Shrine"}, {"trader", "Trader"}, {"vault", "Vault"}, {"secret", "Secret room"}, {"captive", "Captive"}, {"well", "Wishing well"}
   };
   private double x, z;
   private float zoom;
   private String floor = "";

   public MapScreen() {
      super(Component.translatable("screen.kingdomdepths.map"));
   }

   private void fit(Depths.FloorMap m) {
      int x1 = Integer.MAX_VALUE, z1 = Integer.MAX_VALUE, x2 = Integer.MIN_VALUE, z2 = Integer.MIN_VALUE;
      for (Depths.Room r : m.rooms()) {
         x1 = Math.min(x1, r.x1());
         z1 = Math.min(z1, r.z1());
         x2 = Math.max(x2, r.x2());
         z2 = Math.max(z2, r.z2());
      }

      if (x1 > x2) {
         return;
      }

      this.floor = m.id();
      this.x = (x1 + x2) / 2.0;
      this.z = (z1 + z2) / 2.0;
      this.zoom = (float)Math.max(0.3, Math.min(3, Math.min((this.width - 60) / (double)(x2 - x1), (this.height - 80) / (double)(z2 - z1))));
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      super.extractRenderState(g, mouseX, mouseY, delta);
      Depths.FloorMap m = Depths.map;
      if (!Depths.on || m == null || this.minecraft.player == null) {
         this.onClose();
         return;
      }

      if (!this.floor.equals(m.id())) {
         this.fit(m);
      }

      int left = 16, top = 26, right = this.width - 16, bottom = this.height - 30;
      MapPart.frame(g, left, top, right - left, bottom - top);
      g.enableScissor(left + 2, top + 2, right - 2, bottom - 2);
      float cx = this.width / 2F;
      float cy = (top + bottom) / 2F;
      MapPart.paint(g, m, cx, cy, this.x, this.z, this.zoom, this.font, true);
      double px = this.minecraft.player.getX() - m.ox();
      double pz = this.minecraft.player.getZ() - m.oz();
      MapPart.arrow(g, cx + (float)((px - this.x) * this.zoom), cy + (float)((pz - this.z) * this.zoom), this.minecraft.player.getYRot(), 0xFFFFFFFF);
      g.disableScissor();
      g.centeredText(this.font, m.title() + "  -  " + m.seen() + " of " + m.total() + " rooms found", this.width / 2, 11, 0xFFE8DCC0);
      int kx = left;
      for (String[] k : KEY) {
         int w = this.font.width(k[1]) + 20;
         if (kx + w > right) {
            break;
         }

         MapPart.dot(g, kx + 5, this.height - 17, 2, MapPart.colour(k[0]));
         g.text(this.font, k[1], kx + 11, this.height - 21, 0xFFB9AD93, true);
         kx += w;
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      this.x -= dx / this.zoom;
      this.z -= dy / this.zoom;
      return true;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double sx, double sy) {
      float was = this.zoom;
      this.zoom = Math.max(0.3F, Math.min(6, this.zoom * (float)Math.pow(1.15, sy)));
      // the point under the mouse stays under it
      double ox = mouseX - this.width / 2.0;
      double oy = mouseY - (26 + this.height - 30) / 2.0;
      this.x += ox / was - ox / this.zoom;
      this.z += oy / was - oy / this.zoom;
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent e) {
      if (Companion.MAP.matches(e)) {
         this.onClose();
         return true;
      }

      return super.keyPressed(e);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
