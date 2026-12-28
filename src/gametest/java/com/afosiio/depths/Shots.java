package com.afosiio.depths;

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
      }
   }
}
