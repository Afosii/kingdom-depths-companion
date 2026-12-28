package com.afosiio.depths.fx;

// The colours of an element: its white-hot heart, itself, its far edge, and its smoke.
record Hue(String name, int core, int mid, int edge, int smoke) {
   static final Hue FIRE = new Hue("fire", 0xFFE9B0, 0xFF7A1E, 0xD8300A, 0x1C1512);
   static final Hue FROST = new Hue("frost", 0xF0FBFF, 0x86D4FF, 0x2B78DC, 0xBFE4F7);
   static final Hue LIGHTNING = new Hue("lightning", 0xFFFFFF, 0xFFE778, 0x7A5CFF, 0x3A3448);
   static final Hue HOLY = new Hue("holy", 0xFFFFFF, 0xC9ACFF, 0x7D48FF, 0x3A2A55);
   static final Hue SHADOW = new Hue("shadow", 0xEBC8FF, 0x9238F0, 0x4A1090, 0x120A1C);
   static final Hue POISON = new Hue("poison", 0xE6FFB4, 0x7EDB34, 0x2C8A1C, 0x2A3A18);
   static final Hue PLAIN = new Hue("physical", 0xFFF6E4, 0xE0CDAE, 0x9A7F5C, 0x6A6056);

   // what the classes use when no element is in play
   static final Hue STEEL = new Hue("steel", 0xFFFFFF, 0xCBD8EA, 0x7088A8, 0x6A6056);
   static final Hue VALOR = new Hue("valor", 0xFFF6D0, 0xFFB43C, 0xE0581A, 0x5A4632);
   static final Hue WILD = new Hue("wild", 0xF6FFE0, 0xA2E868, 0x3A9A4C, 0x5C6848);
   static final Hue HUNT = new Hue("hunt", 0xF0FFFA, 0x74F0D2, 0x1F9AA0, 0x35504E);
   static final Hue SOUL = new Hue("soul", 0xF0FFEA, 0x7CF2AE, 0x1F8F6B, 0x16241E);
   static final Hue BLOOD = new Hue("blood", 0xFF9C90, 0xC8141C, 0x64060E, 0x24080A);

   Hue or(Hue own) {
      return this == PLAIN ? own : this;
   }

   static Hue of(String element) {
      return switch (element == null ? "" : element) {
         case "fire" -> FIRE;
         case "frost" -> FROST;
         case "lightning" -> LIGHTNING;
         case "holy" -> HOLY;
         case "shadow" -> SHADOW;
         case "poison" -> POISON;
         default -> PLAIN;
      };
   }

   static int a(int rgb, double alpha) {
      return rgb & 0xFFFFFF | (int)(Math.max(0, Math.min(1, alpha)) * 255) << 24;
   }

   static int mix(int a, int b, double t) {
      double k = Math.max(0, Math.min(1, t));
      int r = (int)((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k);
      int g = (int)((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k);
      int c = (int)((a & 255) * (1 - k) + (b & 255) * k);
      return r << 16 | g << 8 | c;
   }
}
