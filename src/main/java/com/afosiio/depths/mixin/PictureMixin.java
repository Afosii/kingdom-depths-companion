package com.afosiio.depths.mixin;

import com.afosiio.depths.fx.Fx;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Leaves out the server's spell pictures that we draw ourselves.
@Mixin(EntityRenderDispatcher.class)
abstract class PictureMixin {
   @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
   private void kingdomdepths$ours(Entity e, Frustum f, double x, double y, double z, float partial, CallbackInfoReturnable<Boolean> ci) {
      if (Fx.hides(e)) {
         ci.setReturnValue(false);
      }
   }
}
