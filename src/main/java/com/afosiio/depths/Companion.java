package com.afosiio.depths;

import com.afosiio.depths.fx.Fx;
import com.afosiio.depths.hud.Hud;
import com.afosiio.depths.screen.LayoutScreen;
import com.afosiio.depths.screen.MapScreen;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class Companion implements ClientModInitializer {
   public static final String ID = "kingdomdepths";
   private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(id("keys"));
   public static final KeyMapping[] ABILITY = {
      key("ability1", GLFW.GLFW_KEY_Z), key("ability2", GLFW.GLFW_KEY_X), key("ability3", GLFW.GLFW_KEY_C), key("ability4", GLFW.GLFW_KEY_R)
   };
   public static final KeyMapping POTION = key("potion", GLFW.GLFW_KEY_G);
   public static final KeyMapping CODEX = key("codex", GLFW.GLFW_KEY_K);
   public static final KeyMapping MAP = key("map", GLFW.GLFW_KEY_B);
   public static final KeyMapping LAYOUT = key("layout", GLFW.GLFW_KEY_O);

   public static final List<KeyMapping> KEYS = List.of(ABILITY[0], ABILITY[1], ABILITY[2], ABILITY[3], POTION, CODEX, MAP, LAYOUT);

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath(ID, path);
   }

   private static KeyMapping key(String name, int code) {
      return new KeyMapping("key.kingdomdepths." + name, InputConstants.Type.KEYSYM, code, CATEGORY);
   }

   @Override
   public void onInitializeClient() {
      Config.load();
      KEYS.forEach(KeyBindingHelper::registerKeyBinding);
      Link.register();
      Hud.register();
      Fx.register();
      ClientTickEvents.END_CLIENT_TICK.register(this::tick);
   }

   private void tick(Minecraft mc) {
      Link.tick(mc);
      Fx.tick(mc);
      if (mc.player == null) {
         return;
      }

      // The presses are always taken, so none of them wait around and go off later.
      for (int i = 0; i < ABILITY.length; i++) {
         while (ABILITY[i].consumeClick()) {
            Link.act("cast", i);
            Hud.SKILLS.press(i);
         }
      }

      while (POTION.consumeClick()) {
         Link.act("drink", -1);
      }

      while (CODEX.consumeClick()) {
         Link.act("codex", -1);
      }

      while (MAP.consumeClick()) {
         if (Depths.on && Depths.map != null) {
            mc.setScreen(new MapScreen());
         }
      }

      while (LAYOUT.consumeClick()) {
         if (Depths.on) {
            mc.setScreen(new LayoutScreen());
         }
      }
   }
}
