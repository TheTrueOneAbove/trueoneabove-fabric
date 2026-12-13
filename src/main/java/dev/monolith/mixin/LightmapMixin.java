package dev.monolith.mixin;

import dev.monolith.module.ModuleManager;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fullbright: renders the world as if you had night vision. */
@Mixin(LightmapRenderStateExtractor.class)
public class LightmapMixin {
	@Inject(method = "extract", at = @At("RETURN"))
	private void monolith$fullbright(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
		if (ModuleManager.fullbright != null && ModuleManager.fullbright.isEnabled()) {
			state.nightVisionEffectIntensity = 1.0F;
			state.brightness = 1.0F;
		}
	}
}
