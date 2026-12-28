package com.afosiio.depths.mixin;

import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import com.afosiio.depths.Rarity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Rarity colours behind Depths items in every inventory screen, and a green arrow on anything better than what you wear.
@Mixin(SlotWidget.class)
abstract class SlotMixin extends AbstractWidget {
   @Shadow
   @Final
   private Slot slot;

   private SlotMixin(int x, int y, int width, int height, Component message) {
      super(x, y, width, height, message);
   }

   @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
   private void kingdomdepths$under(GuiGraphicsExtractor g, CallbackInfo ci) {
      if (!Depths.on || !Config.get().slotBorders || !this.slot.hasItem()) {
         return;
      }

      int c = Rarity.colour(this.slot.getItem());
      if (c != 0) {
         int x = this.getX() + (this.getWidth() - 16) / 2;
         int y = this.getY() + (this.getHeight() - 16) / 2;
         g.fillGradient(x, y, x + 16, y + 16, c & 0xFFFFFF | 0x18000000, c & 0xFFFFFF | 0x70000000);
         g.outline(x, y, 16, 16, c & 0xFFFFFF | 0xC0000000);
      }
   }

   @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
   private void kingdomdepths$over(GuiGraphicsExtractor g, CallbackInfo ci) {
      if (!Depths.on || !Config.get().upgradeArrows || !(this.slot.container instanceof Inventory) || !this.slot.hasItem() || !Depths.upgrades.contains(this.slot.getContainerSlot())) {
         return;
      }

      int x = this.getX() + (this.getWidth() - 16) / 2 + 12;
      int y = this.getY() + (this.getHeight() - 16) / 2 + 1;
      for (int row = 0; row < 4; row++) {
         g.fill(x - row - 1, y + row - 1, x + row + 2, y + row + 1, 0xFF0C2A0C);
      }

      g.fill(x - 2, y + 3, x + 3, y + 8, 0xFF0C2A0C);
      for (int row = 0; row < 4; row++) {
         g.fill(x - row, y + row, x + row + 1, y + row + 1, 0xFF5CF04A);
      }

      g.fill(x - 1, y + 4, x + 2, y + 7, 0xFF5CF04A);
   }
}
