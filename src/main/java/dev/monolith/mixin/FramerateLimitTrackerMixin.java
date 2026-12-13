package dev.monolith.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import dev.monolith.module.ModuleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public class FramerateLimitTrackerMixin {
	@Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
	private void monolith$dynamicFps(CallbackInfoReturnable<Integer> cir) {
		if (ModuleManager.dynamicFps != null) cir.setReturnValue(ModuleManager.dynamicFps.limit(cir.getReturnValue()));
	}
}
