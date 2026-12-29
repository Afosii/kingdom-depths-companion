package com.afosiio.depths;

import com.afosiio.depths.fx.Fx;
import com.afosiio.depths.hud.Hud;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// The conversation with the server: small JSON messages on our own channels. The server decides everything; we show what
// it says and pass on key presses.
public final class Link {
   private static final Logger LOG = LoggerFactory.getLogger("Kingdom Depths");
   private static final int PROTOCOL = 1;
   private static final CustomPacketPayload.Type<Message> HELLO = type("hello");
   private static final CustomPacketPayload.Type<Message> HUD = type("hud");
   private static final CustomPacketPayload.Type<Message> MAP = type("map");
   private static final CustomPacketPayload.Type<Message> LOOT = type("loot");
   private static final CustomPacketPayload.Type<Message> FX = type("fx");
   private static final CustomPacketPayload.Type<Message> TRAIL = type("trail");
   private static final CustomPacketPayload.Type<Message> ACT = type("act");
   private static boolean greeted;
   private static int wait;

   public record Message(CustomPacketPayload.Type<Message> type, String json) implements CustomPacketPayload {
   }

   private Link() {
   }

   private static CustomPacketPayload.Type<Message> type(String name) {
      return new CustomPacketPayload.Type<>(Companion.id(name));
   }

   private static StreamCodec<RegistryFriendlyByteBuf, Message> codec(CustomPacketPayload.Type<Message> type) {
      return CustomPacketPayload.codec((m, buf) -> buf.writeBytes(m.json.getBytes(StandardCharsets.UTF_8)), buf -> {
         byte[] b = new byte[buf.readableBytes()];
         buf.readBytes(b);
         return new Message(type, new String(b, StandardCharsets.UTF_8));
      });
   }

   static void register() {
      PayloadTypeRegistry.serverboundPlay().register(HELLO, codec(HELLO));
      PayloadTypeRegistry.serverboundPlay().register(ACT, codec(ACT));
      PayloadTypeRegistry.clientboundPlay().register(HELLO, codec(HELLO));
      listen(HUD, Depths::hud);
      listen(MAP, Depths::map);
      listen(LOOT, Depths::loot);
      listen(FX, Fx::hear);
      listen(TRAIL, Depths::trail);
      ClientPlayNetworking.registerGlobalReceiver(HELLO, (m, c) -> read(m, o -> {
         Depths.reset();
         Fx.reset();
         Depths.effects = o.has("fx");
         Depths.news = Depths.effects ? Math.min(3, o.get("fx").getAsInt()) : 0;
         Depths.allEffects = Depths.news >= 2;
         Depths.trails = o.has("trail");
         Depths.on = o.get("on").getAsBoolean() && o.get("p").getAsInt() == PROTOCOL;
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> forget());
      ClientPlayConnectionEvents.JOIN.register((h, s, c) -> forget());
   }

   private static void listen(CustomPacketPayload.Type<Message> type, Consumer<JsonObject> to) {
      PayloadTypeRegistry.clientboundPlay().register(type, codec(type));
      ClientPlayNetworking.registerGlobalReceiver(type, (m, c) -> read(m, to));
   }

   private static void read(Message m, Consumer<JsonObject> to) {
      try {
         to.accept(JsonParser.parseString(m.json).getAsJsonObject());
      } catch (RuntimeException e) {
         LOG.warn("Couldn't read a {} message", m.type.id(), e);
      }
   }

   private static void forget() {
      greeted = false;
      wait = 0;
      Depths.reset();
      Fx.reset();
   }

   // Says hello once the server has shown that it knows the channel; servers without the Depths never hear from us.
   static void tick(Minecraft mc) {
      if (greeted || mc.player == null || ++wait % 10 != 0 || !ClientPlayNetworking.canSend(HELLO)) {
         return;
      }

      greeted = true;
      JsonObject o = new JsonObject();
      o.addProperty("v", FabricLoader.getInstance().getModContainer(Companion.ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
      o.addProperty("p", PROTOCOL);
      o.addProperty("bar", Hud.SKILLS.place().shown);
      ClientPlayNetworking.send(new Message(HELLO, o.toString()));
   }

   // tells the server whether the abilities are on our bar or belong in the hotbar
   public static void barShown() {
      act("bar", Hud.SKILLS.place().shown ? 1 : 0);
   }

   // tells the server whether we draw the spells or it should go on doing that with particles
   public static void effects(boolean ours) {
      act("fx", ours ? Math.max(1, Depths.news) : 0);
      if (Depths.trails) {
         act("trail", ours ? 1 : 0);
      }
   }

   static void act(String what, int n) {
      if (!Depths.on || !ClientPlayNetworking.canSend(ACT)) {
         return;
      }

      JsonObject o = new JsonObject();
      o.addProperty("a", what);
      if (n >= 0) {
         o.addProperty("n", n);
      }

      ClientPlayNetworking.send(new Message(ACT, o.toString()));
   }
}
