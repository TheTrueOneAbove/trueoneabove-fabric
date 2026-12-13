package dev.monolith.mixin;

import dev.monolith.module.ModuleManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clear Weather: client-side only, no rain/thunder drawn (also saves FPS). */
@Mixin(Level.class)
public class LevelMixin {
	@Inject(method = {"getRainLevel", "getThunderLevel"}, at = @At("HEAD"), cancellable = true)
	private void monolith$clearWeather(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel && ModuleManager.clearWeather != null && ModuleManager.clearWeather.isEnabled()) {
			cir.setReturnValue(0.0F);
		}
	}
}
