package com.afosiio.depths.mixin;

import com.afosiio.depths.Config;
import com.afosiio.depths.Depths;
import com.afosiio.depths.Rarity;
import com.afosiio.depths.hud.Part;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Rarity colours behind Depths items in every inventory screen, and a green arrow on anything better than what you wear.
@Mixin(AbstractContainerScreen.class)
abstract class SlotMixin {
   @Inject(method = "renderSlot", at = @At("HEAD"))
   private void kingdomdepths$under(GuiGraphics g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
      if (!Depths.on || !Config.get().slotBorders || !slot.hasItem()) {
         return;
      }

      int c = Rarity.colour(slot.getItem());
      if (c != 0) {
         g.fillGradient(slot.x, slot.y, slot.x + 16, slot.y + 16, c & 0xFFFFFF | 0x18000000, c & 0xFFFFFF | 0x70000000);
         Part.outline(g, slot.x, slot.y, 16, 16, c & 0xFFFFFF | 0xC0000000);
      }
   }

   @Inject(method = "renderSlot", at = @At("TAIL"))
   private void kingdomdepths$over(GuiGraphics g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
      if (!Depths.on || !Config.get().upgradeArrows || !(slot.container instanceof Inventory) || !slot.hasItem() || !Depths.upgrades.contains(slot.getContainerSlot())) {
         return;
      }

      int x = slot.x + 12;
      int y = slot.y + 1;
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
