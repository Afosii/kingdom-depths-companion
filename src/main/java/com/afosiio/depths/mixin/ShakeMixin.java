package com.afosiio.depths.mixin;

import com.afosiio.depths.fx.Fx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Big blasts shake the picture, the way being hurt tilts it.
@Mixin(GameRenderer.class)
abstract class ShakeMixin {
   @Inject(method = "bobHurt", at = @At("HEAD"))
   private void kingdomdepths$shake(CameraRenderState camera, PoseStack pose, CallbackInfo ci) {
      Fx.shake(pose);
   }
}
