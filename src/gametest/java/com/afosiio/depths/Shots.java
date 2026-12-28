package com.afosiio.depths;

import com.afosiio.depths.fx.Fx;
import com.afosiio.depths.screen.KeysScreen;
import com.afosiio.depths.screen.LayoutScreen;
import com.afosiio.depths.screen.MapScreen;
import com.google.gson.JsonParser;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

// Tells the mod what a server would and takes a picture of everything it draws.
public final class Shots implements FabricClientGameTest {
   private static final String HUD = "{'life':640,'max':1000,'shield':120,'res':70,'resMax':100,'resName':'Mana','cls':'mage','lvl':12,'xp':0.4,'ab':["
      + "{'name':'Pyre Orb','item':'blaze_powder','model':'x','locked':false,'cd':3000,'cost':20,'left':0},"
      + "{'name':'Rime Nova','item':'snowball','model':'x','locked':false,'cd':600000,'cost':20,'left':300000},"
      + "{'name':'Ruinstar','item':'fire_charge','model':'x','locked':false,'cd':3000,'cost':90,'left':0},"
      + "{'name':'Ward','item':'amethyst_shard','model':'x','locked':true,'cd':3000,'cost':20,'left':0}],"
      + "'fx':[{'s':'damage+','n':'Damage','left':600000},{'s':'armor-','n':'Armor','left':300000}]}";
   private static final String MAP = "{'id':'a','ox':-20,'oz':-20,'title':'Floor 3','realm':'crypt','seen':2,'total':9,"
      + "'rooms':[[0,0,0,40,40,''],[1,60,5,90,35,'shrine'],[2,10,60,40,90,'?']],'ways':[[40,15,60,20,1],[20,40,25,60,0]],"
      + "'marks':[{'k':'down','n':'','x':200,'z':10,'yaw':0,'life':1},{'k':'ally','n':'Friend','x':70,'z':20,'yaw':90,'life':0.8}]}";

   @Override
   public void runTest(ClientGameTestContext c) {
      try (TestSingleplayerContext w = c.worldBuilder().create()) {
         w.getClientWorld().waitForChunksRender();
         String tag = "[custom_data={PublicBukkitValues:{\"kingdomdepths:rarity\":\"%s\"}}]";
         w.getServer().runCommand("give @a diamond_sword" + tag.formatted("LEGENDARY"));
         w.getServer().runCommand("give @a iron_helmet" + tag.formatted("EPIC"));
         w.getServer().runCommand("give @a bow" + tag.formatted("RARE"));
         c.waitTicks(20);
         c.runOnClient(mc -> {
            Depths.on = true;
            Depths.hud(JsonParser.parseString(HUD).getAsJsonObject());
            Depths.map(JsonParser.parseString(MAP).getAsJsonObject());
            Depths.upgrades = Set.of(0, 2);
         });
         c.waitTicks(20);
         c.takeScreenshot("hud");
         c.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
         c.waitTicks(5);
         c.takeScreenshot("inventory");
         c.setScreen(LayoutScreen::new);
         c.waitTicks(5);
         c.takeScreenshot("layout");
         c.setScreen(() -> new KeysScreen(null));
         c.waitTicks(5);
         c.takeScreenshot("keys");
         c.setScreen(MapScreen::new);
         c.waitTicks(5);
         c.takeScreenshot("map");
         c.setScreen(() -> null);
         this.spells(c, w);
      }
   }

   // every kind of effect, in front of a wall at night
   private void spells(ClientGameTestContext c, TestSingleplayerContext w) {
      var s = w.getServer();
      s.runCommand("time set midnight");
      s.runCommand("gamerule minecraft:send_command_feedback false");
      s.runCommand("execute at @p run fill ~-12 ~-1 ~-4 ~12 ~-1 ~16 minecraft:deepslate_bricks");
      s.runCommand("execute at @p run fill ~-12 ~ ~14 ~12 ~9 ~14 minecraft:stone_bricks");
      s.runCommand("execute at @p run fill ~4 ~ ~7 ~6 ~1 ~9 minecraft:polished_deepslate");
      s.runCommand("execute at @p run tp @p ~ ~ ~ 0 12");
      c.waitTicks(40);
      c.runOnClient(mc -> {
         Depths.on = true;
         Depths.effects = true;
      });
      c.waitTicks(5);
      this.hear(c, "'k':'fall','e':'fire','p':[0,0,8],'r':6,'t':1.5");
      this.shoot(c, "fx_fall", 14, 12);
      c.waitTicks(4);
      this.hear(c, "'k':'burst','e':'fire','p':[0,0,8],'r':6");
      this.hear(c, "'k':'zone','e':'fire','p':[0,0,8],'r':6,'t':4");
      this.shoot(c, "fx_fire", 3, 6, 20);
      c.waitTicks(90);
      this.hear(c, "'k':'burst','e':'frost','p':[0,0,6],'r':6");
      this.shoot(c, "fx_frost", 4, 10);
      c.waitTicks(80);
      this.hear(c, "'k':'arc','e':'lightning','p':[-5,3,6],'q':[4,1,10]");
      this.hear(c, "'k':'step','e':'shadow','p':[-4,0,8],'q':[3,0,6]");
      this.shoot(c, "fx_arc", 1, 4);
      c.waitTicks(60);
      this.hear(c, "'k':'storm','e':'frost','p':[0,0,8],'r':7,'t':6");
      this.shoot(c, "fx_storm", 30, 30);
      c.waitTicks(120);
      String shown = "execute at @p run summon item_display ~%d ~1 ~7 {item:{id:\"minecraft:amethyst_shard\",count:1,components:{\"minecraft:custom_model_data\":{strings:[\"depths:fx_%s\"]}}}}";
      s.runCommand(shown.formatted(-3, "star"));
      s.runCommand(shown.formatted(3, "tempest_spire"));
      this.shoot(c, "fx_pictures", 30, 20);
      s.runCommand("kill @e[type=item_display]");
      c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
      this.hear(c, "'k':'cast','id':'kd_mage_lightwoven_ward','e':'fire','w':ME,'t':5");
      this.hear(c, "'k':'orbit','e':'holy','w':ME,'n':2,'r':3,'t':6");
      this.shoot(c, "fx_ward", 12, 20);
      c.waitTicks(120);
      this.classes(c);
   }

   // the other three classes
   private void classes(ClientGameTestContext c) {
      c.runOnClient(mc -> {
         Depths.allEffects = true;
         mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
      });
      this.cast(c, "kd_warrior_sundering_strike", "'r':4", 0, 1);
      this.cast(c, "kd_warrior_earthsplitter", "'r':8", 5, 8);
      this.cast(c, "kd_warrior_gatehouse_roar", "'r':12", 3);
      this.cast(c, "kd_warrior_harrowing_chains", "'r':10", 3, 3);
      this.cast(c, "kd_warrior_last_stand_of_valdris", "'t':3", 10, 20);
      this.cast(c, "kd_ranger_hawkcall", "'q':[0,0,8]", 3, 3, 3);
      this.cast(c, "kd_ranger_farstrike", "'r':20", 8, 8);
      this.cast(c, "kd_necromancer_reap", "'r':4", 0, 1);
      this.cast(c, "kd_necromancer_blood_tide", "'r':10", 4, 6);
      this.cast(c, "kd_necromancer_marrow_cage", "'q':[0,0,8],'r':4,'t':3", 8, 12);
      c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
      this.cast(c, "kd_warrior_iron_bulwark", "'t':3", 12);
   }

   private void cast(ClientGameTestContext c, String id, String more, int... after) {
      this.hear(c, "'k':'cast','id':'" + id + "','e':'" + (id.contains("necromancer") ? "shadow" : "physical") + "','w':ME,'p':[0,0,0],'y':0," + more);
      this.shoot(c, "fx_" + id.substring(3), after);
      c.waitTicks(70);
   }

   // like the server would, but with places seen from the player
   private void hear(ClientGameTestContext c, String what) {
      c.runOnClient(mc -> {
         var o = JsonParser.parseString("{" + what.replace("ME", "" + mc.player.getId()) + "}").getAsJsonObject();
         for (String k : new String[]{"p", "q"}) {
            if (o.has(k)) {
               var a = o.getAsJsonArray(k);
               double[] at = {mc.player.getX(), mc.player.getY(), mc.player.getZ()};
               for (int i = 0; i < 3; i++) {
                  a.set(i, new com.google.gson.JsonPrimitive(a.get(i).getAsDouble() + at[i]));
               }
            }
         }

         Fx.hear(o);
      });
   }

   private void shoot(ClientGameTestContext c, String name, int... after) {
      for (int i = 0; i < after.length; i++) {
         c.waitTicks(after[i]);
         c.takeScreenshot(name + i);
      }
   }
}
