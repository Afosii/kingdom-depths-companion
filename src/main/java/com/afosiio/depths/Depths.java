package com.afosiio.depths;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;

// What the server last told us. Outside the Depths `on` is false and nothing in the mod draws or sends anything.
public final class Depths {
   public static boolean on;
   public static boolean effects;           // it tells us about spells, so we may draw them ourselves
   public static boolean allEffects;        // and about every class's, not just the Mage's
   public static int news;                  // how much it has to tell: 1 the Mage's, 2 every class's, 3 who wears what as well
   public static boolean trails;                 // the server can leave the guiding trail to us
   public static Route route;                    // null: none
   public static Hero hero = new Hero();
   public static FloorMap map;
   public static List<Mark> marks = List.of();
   public static Set<Integer> upgrades = Set.of();

   private Depths() {
   }

   public static final class Hero {
      public double life, max = 1, shield, resource, resourceMax = 1, xp;
      public String resourceName = "", cls = "";
      public int level;
      public Ability[] abilities = new Ability[4];
      public List<Effect> effects = List.of();
   }

   public record Ability(String name, ItemStack icon, boolean locked, long cooldown, double cost, long readyAt) {
      public long left() {
         return Math.max(0, this.readyAt - System.currentTimeMillis());
      }
   }

   public record Effect(String name, boolean good, long until) {
   }

   public record Room(int id, int x1, int z1, int x2, int z2, String sign) {
   }

   public record Way(int x1, int z1, int x2, int z2, boolean walked) {
   }

   public record FloorMap(String id, int ox, int oz, String title, String realm, int seen, int total, List<Room> rooms, List<Way> ways) {
   }

   public record Mark(String kind, String name, double x, double z, float yaw, double life) {
   }

   // the way to go that the server has worked out: points on the ground, about a block apart
   public record Route(double[][] points, boolean gold) {
   }

   static void reset() {
      trails = false;
      route = null;
      on = false;
      effects = false;
      allEffects = false;
      news = 0;
      hero = new Hero();
      map = null;
      marks = List.of();
      upgrades = Set.of();
   }

   // ------------------------------------------------------------------ reading messages

   static void hud(JsonObject o) {
      long now = System.currentTimeMillis();
      Hero h = new Hero();
      h.life = num(o, "life", 0);
      h.max = Math.max(1, num(o, "max", 1));
      h.shield = num(o, "shield", 0);
      h.resource = num(o, "res", 0);
      h.resourceMax = Math.max(1, num(o, "resMax", 1));
      h.resourceName = str(o, "resName");
      h.cls = str(o, "cls");
      h.level = (int)num(o, "lvl", 1);
      h.xp = num(o, "xp", 0);
      JsonArray ab = arr(o, "ab");
      for (int i = 0; i < Math.min(4, ab.size()); i++) {
         JsonObject a = ab.get(i).getAsJsonObject();
         if (a.has("name")) {
            h.abilities[i] = new Ability(str(a, "name"), icon(str(a, "item"), str(a, "model")), a.has("locked") && a.get("locked").getAsBoolean(), (long)num(a, "cd", 0), num(a, "cost", 0), now + (long)num(a, "left", 0));
         }
      }

      List<Effect> fx = new ArrayList<>();
      for (JsonElement e : arr(o, "fx")) {
         JsonObject x = e.getAsJsonObject();
         String s = str(x, "s");
         boolean good = !s.endsWith("-");
         String name = x.has("n") ? str(x, "n") : s.replaceAll("[+-]$", "").replace('_', ' ');
         fx.add(new Effect(name.isEmpty() ? "Effect" : Character.toUpperCase(name.charAt(0)) + name.substring(1), good, now + (long)num(x, "left", 0)));
      }

      h.effects = fx;
      hero = h;
   }

   static void map(JsonObject o) {
      if (o.has("none")) {
         map = null;
         marks = List.of();
         return;
      }

      if (o.has("rooms")) {
         List<Room> rooms = new ArrayList<>();
         for (JsonElement e : arr(o, "rooms")) {
            JsonArray a = e.getAsJsonArray();
            rooms.add(new Room(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt(), a.get(5).getAsString()));
         }

         List<Way> ways = new ArrayList<>();
         for (JsonElement e : arr(o, "ways")) {
            JsonArray a = e.getAsJsonArray();
            ways.add(new Way(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt() == 1));
         }

         map = new FloorMap(str(o, "id"), (int)num(o, "ox", 0), (int)num(o, "oz", 0), str(o, "title"), str(o, "realm"), (int)num(o, "seen", 0), (int)num(o, "total", 0), rooms, ways);
      }

      if (o.has("marks")) {
         List<Mark> l = new ArrayList<>();
         for (JsonElement e : arr(o, "marks")) {
            JsonObject m = e.getAsJsonObject();
            l.add(new Mark(str(m, "k"), str(m, "n"), num(m, "x", 0), num(m, "z", 0), (float)num(m, "yaw", 0), num(m, "life", 1)));
         }

         marks = l;
      }
   }

   static void trail(JsonObject o) {
      JsonArray a = arr(o, "p");
      if (o.has("off") || a.size() < 6) {
         route = null;
         return;
      }

      double[][] p = new double[Math.min(200, a.size() / 3)][];
      for (int i = 0; i < p.length; i++) {
         p[i] = new double[]{num(o, "ox", 0) + a.get(i * 3).getAsInt() / 10.0, a.get(i * 3 + 1).getAsInt() / 10.0, num(o, "oz", 0) + a.get(i * 3 + 2).getAsInt() / 10.0};
      }

      route = new Route(p, str(o, "k").equals("gold"));
   }

   static void loot(JsonObject o) {
      Set<Integer> s = new HashSet<>();
      for (JsonElement e : arr(o, "up")) {
         s.add(e.getAsInt());
      }

      upgrades = s;
   }

   // the same picture the server's own item for it has (the resource pack picks it by this string)
   private static ItemStack icon(String item, String model) {
      Identifier id = Identifier.tryParse(item);
      ItemStack it = new ItemStack(id == null ? Items.PAPER : BuiltInRegistries.ITEM.getValue(id));
      it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(model), List.of()));
      return it;
   }

   private static double num(JsonObject o, String k, double or) {
      return o.has(k) ? o.get(k).getAsDouble() : or;
   }

   private static String str(JsonObject o, String k) {
      return o.has(k) ? o.get(k).getAsString() : "";
   }

   private static JsonArray arr(JsonObject o, String k) {
      return o.has(k) ? o.getAsJsonArray(k) : new JsonArray();
   }
}
