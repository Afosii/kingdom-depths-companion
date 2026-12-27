package com.afosiio.depths;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

// The rarity the server wrote on an item, as a colour.
public final class Rarity {
   private Rarity() {
   }

   public static int colour(ItemStack it) {
      CustomData d = it.get(DataComponents.CUSTOM_DATA);
      if (d == null || d.isEmpty()) {
         return 0;
      }

      return switch (d.copyTag().getCompoundOrEmpty("PublicBukkitValues").getStringOr("kingdomdepths:rarity", "")) {
         case "COMMON" -> 0xFFB8B8B8;
         case "UNCOMMON" -> 0xFF4FD04A;
         case "RARE" -> 0xFF4A74FF;
         case "EPIC" -> 0xFFB04AE8;
         case "LEGENDARY" -> 0xFFFFA51E;
         case "MYTHIC" -> 0xFFFF4040;
         default -> 0;
      };
   }
}
