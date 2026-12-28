package com.afosiio.depths.screen;

import com.afosiio.depths.Companion;
import com.afosiio.depths.Config;
import com.afosiio.depths.Link;
import com.afosiio.depths.fx.Fx;
import com.afosiio.depths.hud.Hud;
import com.afosiio.depths.hud.Part;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

// Move, resize or hide each piece of the HUD.
public final class LayoutScreen extends Screen {
   private Part held;
   private double gripX, gripY;

   public LayoutScreen() {
      super(Component.translatable("screen.kingdomdepths.layout"));
   }

   @Override
   protected void init() {
      int x = this.width / 2 - 170;
      int y = this.height / 2 - 10;
      Config c = Config.get();
      this.addRenderableWidget(this.toggle("Slot borders", c.slotBorders, x, y, () -> c.slotBorders = !c.slotBorders));
      this.addRenderableWidget(this.toggle("Upgrade arrows", c.upgradeArrows, x + 115, y, () -> c.upgradeArrows = !c.upgradeArrows));
      this.addRenderableWidget(Button.builder(Component.literal("Map zoom: " + Math.round(c.mapZoom * 100) + "%"), b -> {
         c.mapZoom = c.mapZoom >= 1.6F ? 0.4F : c.mapZoom + 0.2F;
         this.rebuildWidgets();
      }).bounds(x + 230, y, 110, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Spell effects: " + Fx.LEVELS[c.effects]), b -> {
         c.effects = (c.effects + 3) % 4;
         this.rebuildWidgets();
      }).bounds(x, y + 24, 168, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Screen shake: " + (c.shake ? "on" : "off")), b -> {
         c.shake = !c.shake;
         this.rebuildWidgets();
      }).bounds(x + 172, y + 24, 168, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Keys..."), b -> this.minecraft.gui.setScreen(new KeysScreen(this))).bounds(x, y + 48, 110, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Reset"), b -> Hud.PARTS.forEach(Part::restore)).bounds(x + 115, y + 48, 110, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(x + 230, y + 48, 110, 20).build());
   }

   private Button toggle(String name, boolean on, int x, int y, Runnable flip) {
      return Button.builder(Component.literal(name + ": " + (on ? "on" : "off")), b -> {
         flip.run();
         this.rebuildWidgets();
      }).bounds(x, y, 110, 20).build();
   }

   private Part at(double mx, double my) {
      for (int i = Hud.PARTS.size() - 1; i >= 0; i--) {
         Part p = Hud.PARTS.get(i);
         int x = p.x(this.width);
         int y = p.y(this.height);
         if (mx >= x && my >= y && mx < x + p.width() * p.place().scale && my < y + p.height() * p.place().scale) {
            return p;
         }
      }

      return null;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      super.extractRenderState(g, mouseX, mouseY, delta);
      Part over = this.held != null ? this.held : this.at(mouseX, mouseY);
      for (Part p : Hud.PARTS) {
         p.render(g, delta, true);
         int x = p.x(this.width);
         int y = p.y(this.height);
         int w = Math.round(p.width() * p.place().scale);
         int h = Math.round(p.height() * p.place().scale);
         if (!p.place().shown) {
            g.fill(x, y, x + w, y + h, 0xB0201010);
            g.centeredText(this.font, "hidden", x + w / 2, y + h / 2 - 4, 0xFFFF7A66);
         }

         g.outline(x - 1, y - 1, w + 2, h + 2, p == over ? 0xFFFFE6A8 : 0x60FFFFFF);
      }

      g.centeredText(this.font, "Drag to move  -  scroll to resize  -  right-click to hide or show", this.width / 2, this.height / 2 - 40, 0xFFE8DCC0);
      if (over != null) {
         g.centeredText(this.font, over.title + "  " + Math.round(over.place().scale * 100) + "%", this.width / 2, this.height / 2 - 27, 0xFFFFE6A8);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
      if (super.mouseClicked(e, twice)) {
         return true;
      }

      Part p = this.at(e.x(), e.y());
      if (p == null) {
         return false;
      }

      if (e.button() == 1) {
         p.place().shown = !p.place().shown;
      } else if (e.button() == 0) {
         this.held = p;
         this.gripX = e.x() - p.x(this.width);
         this.gripY = e.y() - p.y(this.height);
      }

      return true;
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      if (this.held == null) {
         return super.mouseDragged(e, dx, dy);
      }

      this.held.moveTo((int)Math.round(e.x() - this.gripX), (int)Math.round(e.y() - this.gripY), this.width, this.height);
      return true;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent e) {
      this.held = null;
      return super.mouseReleased(e);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double sx, double sy) {
      Part p = this.at(mouseX, mouseY);
      if (p == null) {
         return false;
      }

      int x = p.x(this.width);
      int y = p.y(this.height);
      p.place().scale = Math.max(0.5F, Math.min(2.5F, Math.round((p.place().scale + Math.signum((float)sy) * 0.1F) * 10) / 10F));
      p.moveTo(x, y, this.width, this.height);
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent e) {
      if (Companion.LAYOUT.matches(e)) {
         this.onClose();
         return true;
      }

      return super.keyPressed(e);
   }

   @Override
   public void onClose() {
      for (Part p : Hud.PARTS) {
         if (p.untouched()) {
            Config.get().parts.remove(p.id);
         }
      }

      Config.save();
      Link.barShown();
      super.onClose();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
