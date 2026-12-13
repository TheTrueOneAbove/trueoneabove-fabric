package dev.monolith.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.monolith.module.ModuleManager;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low Fire: shift the burning overlay down. */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
	@Inject(method = "submitFire", at = @At("HEAD"))
	private static void monolith$lowFirePush(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
		poseStack.pushPose();
		if (ModuleManager.lowFire != null && ModuleManager.lowFire.isEnabled()) poseStack.translate(0.0F, ModuleManager.lowFire.offset(), 0.0F);
	}

	@Inject(method = "submitFire", at = @At("RETURN"))
	private static void monolith$lowFirePop(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
		poseStack.popPose();
	}
}
