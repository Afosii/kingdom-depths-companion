package com.afosiio.depths.screen;

import com.afosiio.depths.Companion;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;

// Click a row, then press the key or mouse button it should have. The same keys are in Minecraft's own Controls too.
public final class KeysScreen extends Screen {
   private final Screen back;
   private KeyMapping waiting;

   public KeysScreen(Screen back) {
      super(Component.translatable("screen.kingdomdepths.keys"));
      this.back = back;
   }

   @Override
   protected void init() {
      int y = this.top();
      for (KeyMapping k : Companion.KEYS) {
         MutableComponent t = k == this.waiting ? Component.literal("> press a key <").withStyle(ChatFormatting.YELLOW)
            : k.getTranslatedKeyMessage().copy().withStyle(this.clash(k) == null ? ChatFormatting.WHITE : ChatFormatting.RED);
         this.addRenderableWidget(Button.builder(t, b -> {
            this.waiting = k;
            this.rebuildWidgets();
         }).bounds(this.width / 2 + 10, y, 100, 18).build());
         y += 20;
      }

      this.addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
         for (KeyMapping k : Companion.KEYS) {
            k.setKey(k.getDefaultKey());
         }

         this.changed();
      }).bounds(this.width / 2 - 104, y + 8, 100, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(this.width / 2 + 4, y + 8, 100, 20).build());
   }

   private int top() {
      return Math.max(34, this.height / 2 - (Companion.KEYS.size() * 20 + 28) / 2);
   }

   private void changed() {
      this.waiting = null;
      KeyMapping.resetMapping();
      this.minecraft.options.save();
      this.rebuildWidgets();
   }

   // something else on the same key (both would go off); keys that do nothing in a normal game don't count
   private KeyMapping clash(KeyMapping k) {
      if (!k.isUnbound()) {
         for (KeyMapping o : this.minecraft.options.keyMappings) {
            boolean elsewhere = o.getCategory() == KeyMapping.Category.CREATIVE || o.getCategory() == KeyMapping.Category.DEBUG || o.getCategory() == KeyMapping.Category.SPECTATOR
               || o.getName().equals("key.quickActions");
            if (o != k && !elsewhere && o.same(k)) {
               return o;
            }
         }
      }

      return null;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      super.extractRenderState(g, mouseX, mouseY, delta);
      int y = this.top();
      g.centeredText(this.font, "Click a key to change it. Esc clears it.", this.width / 2, y - 16, 0xFFE8DCC0);
      for (KeyMapping k : Companion.KEYS) {
         String name = Component.translatable(k.getName()).getString();
         g.text(this.font, name, this.width / 2 - 4 - this.font.width(name), y + 5, 0xFFE8DCC0, true);
         KeyMapping o = this.clash(k);
         if (o != null) {
            g.text(this.font, "also: " + Component.translatable(o.getName()).getString(), this.width / 2 + 116, y + 5, 0xFFFF7A66, true);
         }

         y += 20;
      }
   }

   @Override
   public boolean keyPressed(KeyEvent e) {
      if (this.waiting == null) {
         return super.keyPressed(e);
      }

      this.waiting.setKey(e.isEscape() ? InputConstants.UNKNOWN : InputConstants.getKey(e));
      this.changed();
      return true;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
      if (this.waiting == null) {
         return super.mouseClicked(e, twice);
      }

      this.waiting.setKey(InputConstants.Type.MOUSE.getOrCreate(e.button()));
      this.changed();
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.gui.setScreen(this.back);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
