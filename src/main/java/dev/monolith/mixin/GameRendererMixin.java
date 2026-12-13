package dev.monolith.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.monolith.module.ModuleManager;
import dev.monolith.render.MotionBlur;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Shadow @Final private RenderTarget mainRenderTarget;

	/** Motion blur runs after the world and its post effects, before the HUD is drawn. */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;applyPostEffects()V", shift = At.Shift.AFTER))
	private void monolith$motionBlur(CallbackInfo ci) {
		if (ModuleManager.motionBlur != null && ModuleManager.motionBlur.isEnabled()) {
			MotionBlur.apply(mainRenderTarget, ModuleManager.motionBlur.strength());
		}
	}

	/** No Hurt Cam: skip the screen tilt when you take damage (death animation is kept). */
	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void monolith$noHurtCam(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
		if (ModuleManager.noHurtCam != null && ModuleManager.noHurtCam.isEnabled() && !cameraState.entityRenderState.isDeadOrDying) {
			ci.cancel();
		}
	}
}
