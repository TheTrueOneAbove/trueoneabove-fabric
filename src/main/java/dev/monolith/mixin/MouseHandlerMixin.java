package dev.monolith.mixin;

import dev.monolith.module.ModuleManager;
import dev.monolith.module.hud.CpsCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Shadow @Final private Minecraft minecraft;

	@Inject(method = "onButton", at = @At("HEAD"))
	private void monolith$countClicks(long handle, MouseButtonInfo info, int action, CallbackInfo ci) {
		if (action == 1 && minecraft.gui.screen() == null) {
			if (info.button() == 1) CpsCounter.click(true);
			else if (info.button() == 3) CpsCounter.click(false);
		}
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void monolith$zoomScroll(long handle, double xoffset, double yoffset, CallbackInfo ci) {
		if (minecraft.gui.screen() == null && ModuleManager.zoom != null && ModuleManager.zoom.onScroll(yoffset)) ci.cancel();
	}
}
