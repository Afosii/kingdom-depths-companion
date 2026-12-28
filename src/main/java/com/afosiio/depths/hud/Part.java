package com.afosiio.depths.hud;

import com.afosiio.depths.Config;
import net.minecraft.client.gui.GuiGraphics;

// One movable piece of the HUD. It draws itself from 0,0 to width,height; where that is on the screen comes from Config.
public abstract class Part {
   public final String id;
   public final String title;
   private final Config.Place start;

   protected Part(String id, String title, Config.Place start) {
      this.id = id;
      this.title = title;
      this.start = start;
   }

   public abstract int width();

   public abstract int height();

   // sample: drawn in the layout editor, where there may be nothing real to show
   public abstract void draw(GuiGraphics g, float delta, boolean sample);

   public Config.Place place() {
      return Config.get().parts.computeIfAbsent(this.id, k -> this.copy());
   }

   public void restore() {
      Config.get().parts.put(this.id, this.copy());
   }

   // still where it started: nothing to remember, so a better default in a later version reaches everyone who never moved it
   public boolean untouched() {
      Config.Place p = this.place();
      return p.ax == this.start.ax && p.ay == this.start.ay && p.dx == this.start.dx && p.dy == this.start.dy && p.scale == 1 && p.shown == this.start.shown;
   }

   private Config.Place copy() {
      Config.Place p = new Config.Place(this.start.ax, this.start.ay, this.start.dx, this.start.dy);
      p.shown = this.start.shown;
      return p;
   }

   public int x(int screen) {
      Config.Place p = this.place();
      int w = Math.round(this.width() * p.scale);
      return Math.max(0, Math.min(screen - w, Math.round(screen * p.ax - w * p.ax) + p.dx));
   }

   public int y(int screen) {
      Config.Place p = this.place();
      int h = Math.round(this.height() * p.scale);
      return Math.max(0, Math.min(screen - h, Math.round(screen * p.ay - h * p.ay) + p.dy));
   }

   // Puts it there and remembers it from the nearest edge or centre, so it stays put when the window changes size.
   public void moveTo(int x, int y, int screenW, int screenH) {
      Config.Place p = this.place();
      int w = Math.round(this.width() * p.scale);
      int h = Math.round(this.height() * p.scale);
      x = Math.max(0, Math.min(screenW - w, x));
      y = Math.max(0, Math.min(screenH - h, y));
      p.ax = near(x + w / 2F, screenW);
      p.ay = near(y + h / 2F, screenH);
      p.dx = x - Math.round(screenW * p.ax - w * p.ax);
      p.dy = y - Math.round(screenH * p.ay - h * p.ay);
   }

   private static float near(float middle, int screen) {
      return middle < screen / 3F ? 0 : middle > screen * 2F / 3F ? 1 : 0.5F;
   }

   public static void outline(GuiGraphics g, int x, int y, int w, int h, int c) {
      g.fill(x, y, x + w, y + 1, c);
      g.fill(x, y + h - 1, x + w, y + h, c);
      g.fill(x, y + 1, x + 1, y + h - 1, c);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
   }

   public void render(GuiGraphics g, float delta, boolean sample) {
      g.pose().pushMatrix();
      g.pose().translate(this.x(g.guiWidth()), this.y(g.guiHeight()));
      g.pose().scale(this.place().scale, this.place().scale);
      this.draw(g, delta, sample);
      g.pose().popMatrix();
   }
}
