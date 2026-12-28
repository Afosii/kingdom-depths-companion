package com.afosiio.depths.fx;

import com.afosiio.depths.Companion;
import com.afosiio.depths.mixin.RenderTypeMaker;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;

// The only part that knows how this version of the game draws.
final class Gpu {
   // in the order they're drawn
   enum Layer {
      LIGHT(false), CHUNK(false), SOLID(true), GROUND(true), SMOKE(true), GLOW(true);

      final boolean effect;
      final Batch batch = new Batch();
      private RenderType type;

      Layer(boolean effect) {
         this.effect = effect;
      }
   }

   private static StagedVertexBuffer buffer;

   private Gpu() {
   }

   // Vertices waiting to be drawn: x y z u v colour, and for effects also kind+seed, two arguments, normal.
   static final class Batch {
      private static final int SIZE = 9;
      private int[] data = new int[SIZE * 1024];
      private int n;

      void add(float x, float y, float z, float u, float v, int argb, int kindSeed, int args, int normal) {
         if (this.n + SIZE > this.data.length) {
            this.data = java.util.Arrays.copyOf(this.data, this.data.length * 2);
         }

         int[] d = this.data;
         int i = this.n;
         d[i] = Float.floatToRawIntBits(x);
         d[i + 1] = Float.floatToRawIntBits(y);
         d[i + 2] = Float.floatToRawIntBits(z);
         d[i + 3] = Float.floatToRawIntBits(u);
         d[i + 4] = Float.floatToRawIntBits(v);
         d[i + 5] = argb;
         d[i + 6] = kindSeed;
         d[i + 7] = args;
         d[i + 8] = normal;
         this.n = i + SIZE;
      }
   }

   private static RenderPipeline.Builder pipeline(String name, String shader) {
      return RenderPipeline.builder()
         .withLocation(Companion.id("pipeline/" + name))
         .withVertexShader(Companion.id("core/" + shader))
         .withFragmentShader(Companion.id("core/" + shader))
         .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
         .withBindGroupLayout(BindGroupLayouts.PROJECTION)
         .withBindGroupLayout(BindGroupLayouts.FOG)
         .withPrimitiveTopology(PrimitiveTopology.QUADS)
         .withCull(false);
   }

   private static DepthStencilState depth(boolean write, boolean onSurface) {
      return onSurface ? new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), write, 1.0F, 10.0F) : new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), write);
   }

   private static RenderType type(Layer l) {
      if (l.type == null) {
         String name = "depths_" + l.name().toLowerCase(java.util.Locale.ROOT);
         RenderPipeline.Builder b;
         if (l.effect) {
            b = pipeline(name, "fx").withBindGroupLayout(BindGroupLayouts.GLOBALS)
               .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
               .withDepthStencilState(depth(l == Layer.SOLID, l == Layer.GROUND))
               .withVertexBinding(0, DefaultVertexFormat.ENTITY);
            if (l == Layer.SMOKE || l == Layer.GLOW) {
               b.withShaderDefine("NEAR_FADE");
            }
         } else {
            b = pipeline(name, "lit").withBindGroupLayout(BindGroupLayouts.SAMPLER0)
               .withDepthStencilState(depth(l == Layer.CHUNK, l == Layer.LIGHT))
               .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
            if (l == Layer.LIGHT) {
               b.withShaderDefine("ADDED").withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA));
            }
         }

         RenderPipeline p = b.build();
         RenderSetup.RenderSetupBuilder s = RenderSetup.builder(oit -> oit == null ? p : null);
         if (!l.effect) {
            s.withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS);
         }

         l.type = RenderTypeMaker.kingdomdepths$create(name, s.createRenderSetup());
      }

      return l.type;
   }

   // Calls `frame` once a frame when the world has been drawn, then draws what it left in the layers.
   static void hook(Consumer<Pen> frame) {
      Pen pen = new Pen();
      LevelRenderEvents.AFTER_RENDER_PASS.register(c -> {
         Minecraft mc = Minecraft.getInstance();
         Camera cam = mc.gameRenderer.mainCamera();
         if (mc.level == null || mc.player == null || !cam.isInitialized()) {
            return;
         }

         pen.look(cam.position(), cam.leftVector(), cam.upVector(), cam.forwardVector(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
         frame.accept(pen);
         draw();
      });
   }

   private static void draw() {
      List<Layer> full = new ArrayList<>();
      List<StagedVertexBuffer.Draw> draws = new ArrayList<>();
      for (Layer l : Layer.values()) {
         if (l.batch.n > 0) {
            if (buffer == null) {
               buffer = new StagedVertexBuffer(() -> "Kingdom Depths", 1 << 18);
            }

            RenderType t = type(l);
            StagedVertexBuffer.Draw d = buffer.appendDraw(t.format(), t.primitiveTopology());
            write(l, buffer.getVertexBuilder(d));
            l.batch.n = 0;
            full.add(l);
            draws.add(d);
         }
      }

      if (full.isEmpty()) {
         return;
      }

      buffer.upload();
      List<PreparedRenderType> ready = new ArrayList<>();
      for (int i = 0; i < full.size(); i++) {
         ready.add(type(full.get(i)).prepare());
         buffer.requestIndexCount(draws.get(i));
      }

      RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).resizeToRequestedIndexCount();
      RenderTarget to = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
         () -> "Kingdom Depths", RenderPassLayouts.COLOR_DEPTH, to.getColorTextureView(), Optional.empty(), to.getDepthTextureView(), OptionalDouble.empty())) {
         RenderSystem.bindDefaultUniforms(pass);
         for (int i = 0; i < full.size(); i++) {
            ready.get(i).drawFromBuffer(buffer.getExecuteInfo(draws.get(i)), pass);
         }
      }

      buffer.endDraw();
      buffer.endFrame();
   }

   private static void write(Layer l, VertexConsumer vc) {
      Batch b = l.batch;
      int[] d = b.data;
      for (int i = 0; i < b.n; i += Batch.SIZE) {
         vc.addVertex(Float.intBitsToFloat(d[i]), Float.intBitsToFloat(d[i + 1]), Float.intBitsToFloat(d[i + 2])).setColor(d[i + 5]).setUv(Float.intBitsToFloat(d[i + 3]), Float.intBitsToFloat(d[i + 4]));
         if (l.effect) {
            int k = d[i + 6];
            int a = d[i + 7];
            int n = d[i + 8];
            vc.setUv1(k & 0xFFFF, k >>> 16).setUv2((short)a, a >> 16).setNormal((byte)n / 127F, (byte)(n >> 8) / 127F, (byte)(n >> 16) / 127F);
         }
      }
   }
}
