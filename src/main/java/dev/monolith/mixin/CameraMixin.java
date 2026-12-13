package dev.monolith.mixin;

import dev.monolith.module.ModuleManager;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void monolith$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
		if (ModuleManager.zoom != null) cir.setReturnValue(cir.getReturnValue() * ModuleManager.zoom.fovMultiplier(partialTicks));
	}
}
