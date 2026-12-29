package com.afosiio.depths;

import com.afosiio.depths.fx.Fx;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;

// Photographs what servants and bosses wear, from the front and from behind.
public final class Looks implements FabricClientGameTest {
   private static final String BONES = "head:{id:\"iron_helmet\"}";
   private static final String[][] WHO = {
      {"kd_summon_skeletal_warrior", "skeleton", "1", "head:{id:\"chainmail_helmet\"},mainhand:{id:\"iron_sword\"},offhand:{id:\"shield\"}"},
      {"kd_summon_skeletal_archer", "skeleton", "1", "head:{id:\"leather_helmet\"},mainhand:{id:\"bow\"}"},
      {"kd_summon_grave_thrall", "zombie", "0.9", ""},
      {"kd_summon_ossuary_colossus", "iron_golem", "1.3", ""},
      {"crypt_bone_king", "skeleton", "3.4", "head:{id:\"golden_helmet\"},chest:{id:\"leather_chestplate\"},legs:{id:\"chainmail_leggings\"},mainhand:{id:\"golden_sword\"}"},
      {"crypt_candlewife", "evoker", "1.7", ""},
      {"crypt_gravedigger", "zombie", "2.3", "head:{id:\"leather_helmet\"},chest:{id:\"leather_chestplate\"},legs:{id:\"leather_leggings\"},mainhand:{id:\"iron_shovel\"}"},
      {"hollows_halloran", "zombie", "2.8", "head:{id:\"brown_mushroom_block\"},chest:{id:\"chainmail_chestplate\"},legs:{id:\"leather_leggings\"},mainhand:{id:\"iron_hoe\"}"},
      {"hollows_lamplighter", "evoker", "1.6", ""},
      {"hollows_vessakith", "spider", "4", ""},
      {"temple_odran_vell", "drowned", "2.4", "head:{id:\"iron_helmet\"},chest:{id:\"iron_chestplate\"},legs:{id:\"iron_leggings\"},mainhand:{id:\"mace\"}"},
      {"temple_hoardshell", "spider", "2", ""},
      {"temple_ysolde", "drowned", "3", "head:{id:\"turtle_helmet\"},chest:{id:\"golden_chestplate\"},mainhand:{id:\"lightning_rod\"}"},
      {"forge_ossric_vell", "wither_skeleton", "2.4", "head:{id:\"diamond_helmet\"},chest:{id:\"diamond_chestplate\"},legs:{id:\"diamond_leggings\"},mainhand:{id:\"mace\"}"},
      {"forge_the_ninety_ninth", "blaze", "2.6", ""},
      {"forge_korrag", "iron_golem", "3.4", ""},
      {"throne_reflected_queen", "illusioner", "1.9", ""},
      {"throne_dawn_promise", "illusioner", "2.2", ""},
      {"throne_ser_hadrian", "wither_skeleton", "1.6", "head:{id:\"netherite_helmet\"},chest:{id:\"netherite_chestplate\"},legs:{id:\"netherite_leggings\"},mainhand:{id:\"netherite_sword\"}"},
      {"throne_aurelion", "wither_skeleton", "2.6", "head:{id:\"netherite_helmet\"},chest:{id:\"netherite_chestplate\"},legs:{id:\"netherite_leggings\"},mainhand:{id:\"netherite_sword\"}"},
      {"throne_rift_guardian_morrowgrave", "bogged", "3", "mainhand:{id:\"bow\"}"},
      {"throne_rift_guardian_scaldtide", "iron_golem", "2", ""},
      {"throne_rift_guardian_glassbrood", "spider", "3", ""},
      {"throne_rift_guardian_stitched_sovereign", "zombie", "3.5", "head:{id:\"golden_helmet\"},chest:{id:\"netherite_chestplate\"},legs:{id:\"iron_leggings\"},mainhand:{id:\"mace\"}"},
      {"warden:crypt", "skeleton", "1.6", BONES}, {"warden:hollows", "zombie", "1.6", BONES}, {"warden:temple", "drowned", "1.6", BONES}, {"warden:forge", "iron_golem", "1.4", ""}, {"warden:throne", "vindicator", "1.6", ""}, {"warden:crypt", "spider", "1.8", ""},
      {"elite:crypt", "skeleton", "1.2", BONES}, {"elite:forge", "wither_skeleton", "1.2", ""}};

   @Override
   public void runTest(ClientGameTestContext c) {
      try (TestSingleplayerContext w = c.worldBuilder().create()) {
         var s = w.getServer();
         c.waitTicks(80);
         s.runCommand("gamerule minecraft:send_command_feedback false");
         s.runCommand("difficulty hard");
         s.runCommand("gamerule minecraft:spawn_mobs false");
         s.runCommand("time set midnight");
         s.runCommand("gamemode creative @a");
         s.runCommand("execute at @p run fill ~-16 ~-1 ~-6 ~16 ~-1 ~20 minecraft:deepslate_bricks");
         s.runCommand("execute at @p run fill ~-16 ~ ~18 ~16 ~14 ~18 minecraft:stone_bricks");
         s.runCommand("execute at @p run fill ~-16 ~15 ~-6 ~16 ~15 ~18 minecraft:deepslate_tiles");
         s.runCommand("execute at @p run fill ~-7 ~14 ~8 ~7 ~14 ~8 minecraft:sea_lantern replace minecraft:air");
         s.runCommand("execute at @p run tp @p ~ ~ ~ 0 0");
         c.runOnClient(mc -> {
            Depths.on = true;
            Depths.effects = true;
            Depths.allEffects = true;
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0);
         });
         c.waitTicks(10);
         for (int i = 0; i < WHO.length; i++) {
            this.portrait(c, w, i);
         }

         this.fallen(c, w);
      }
   }

   private void portrait(ClientGameTestContext c, TestSingleplayerContext w, int i) {
      String[] k = WHO[i];
      double size = Double.parseDouble(k[2]) * switch (k[1]) {
         case "iron_golem" -> 1.45;
         case "spider" -> 0.72;
         default -> 1;
      };
      double ahead = 1.6 + size * 2.5, side = 0.62 * size + 0.25;
      this.stand(w, k, -side * 1.25, ahead, 160);
      this.stand(w, k, side * 1.25, ahead, 35);
      w.getServer().runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 " + (int)Math.round(Math.toDegrees(Math.atan2(1.62 - size * 1.15, ahead))));
      c.waitTicks(8);
      this.dress(c);
      c.waitTicks(34);
      c.takeScreenshot("look_%02d_%s".formatted(i, k[0].replace(':', '_').replace("throne_rift_guardian", "rift").replace("kd_summon_", "")));
      if (i == 3 || i == 15) {
         w.getServer().runCommand("kill @e[type=!player]");
         c.waitTicks(4);
         c.takeScreenshot("look_%02d_falls".formatted(i));
         c.waitTicks(26);
      }

      w.getServer().runCommand("execute as @e[type=!player] at @s run tp @s ~ ~-200 ~");
      w.getServer().runCommand("kill @e[type=!player]");
      c.waitTicks(24);
   }

   private void stand(TestSingleplayerContext w, String[] k, double x, double z, int yaw) {
      w.getServer().runCommand("execute at @p run summon " + k[1] + " ~" + x + " ~ ~" + z + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,CustomNameVisible:0b,CustomName:\"" + k[0] + "\",Rotation:[" + yaw + "f,0f],attributes:[{id:\"minecraft:scale\",base:"
         + k[2] + "d}],equipment:{" + k[3] + "}}");
   }

   // the wearers carry the name of what they should wear
   private void dress(ClientGameTestContext c) {
      c.runOnClient(mc -> {
         JsonArray all = new JsonArray();
         Map<Integer, String> found = new TreeMap<>();
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getCustomName() != null) {
               found.put(e.getId(), e.getCustomName().getString());
            }
         }

         found.forEach((id, look) -> {
            JsonArray one = new JsonArray();
            one.add(id);
            one.add(look);
            all.add(one);
         });
         JsonObject o = new JsonObject();
         o.addProperty("k", "looks");
         o.add("l", all);
         Fx.hear(o);
      });
   }

   // a totem, and somebody raised at it
   private void fallen(ClientGameTestContext c, TestSingleplayerContext w) {
      var s = w.getServer();
      s.runCommand("execute at @p run setblock ~ ~ ~6 minecraft:chiseled_deepslate");
      s.runCommand("execute at @p run summon item_display ~ ~1.35 ~6 {CustomName:\"totem\",item:{id:\"minecraft:skeleton_skull\",count:1}}");
      s.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 6");
      c.waitTicks(10);
      this.dress(c);
      for (int i = 0; i < 3; i++) {
         c.waitTicks(24);
         c.takeScreenshot("tomb_" + i);
      }

      s.runCommand("execute at @p run setblock ~ ~ ~6 minecraft:air");
      s.runCommand("kill @e[type=item_display]");
      s.runCommand("execute at @p run summon zombie ~ ~ ~6 {NoAI:1b,Silent:1b,CustomName:\"risen\",Rotation:[150f,0f],equipment:{head:{id:\"iron_helmet\"},chest:{id:\"iron_chestplate\"},legs:{id:\"iron_leggings\"}}}");
      c.waitTicks(10);
      c.runOnClient(mc -> {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getCustomName() != null && e.getCustomName().getString().equals("risen")) {
               JsonArray at = new JsonArray();
               at.add(e.getX());
               at.add(e.getY());
               at.add(e.getZ());
               JsonObject o = new JsonObject();
               o.addProperty("k", "raise");
               o.addProperty("w", e.getId());
               o.add("p", at);
               Fx.hear(o);
            }
         }
      });
      int[] after = {3, 5, 8, 10, 12};
      for (int i = 0; i < after.length; i++) {
         c.waitTicks(after[i]);
         c.takeScreenshot("raise_" + i);
      }

      // ourselves: through our own eyes, then from behind
      s.runCommand("kill @e[type=zombie]");
      c.waitTicks(40);
      for (int v = 0; v < 2; v++) {
         boolean out = v == 1;
         c.runOnClient(mc -> {
            mc.options.setCameraType(out ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON);
            JsonArray at = new JsonArray();
            at.add(mc.player.getX());
            at.add(mc.player.getY());
            at.add(mc.player.getZ());
            JsonObject o = new JsonObject();
            o.addProperty("k", "raise");
            o.addProperty("w", mc.player.getId());
            o.add("p", at);
            Fx.hear(o);
         });
         for (int i = 0; i < 3; i++) {
            c.waitTicks(i == 0 ? 6 : 12);
            c.takeScreenshot((out ? "raise_own_out_" : "raise_own_in_") + i);
         }

         c.waitTicks(50);
      }
   }
}
