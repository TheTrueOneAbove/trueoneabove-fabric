package dev.monolith.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.monolith.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No Pumpkin Overlay: hides the carved-pumpkin view blocker (other camera overlays stay). */
@Mixin(Hud.class)
public class HudMixin {
	@WrapWithCondition(method = "extractCameraOverlays", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/Hud;extractTextureOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;F)V", ordinal = 0))
	private boolean monolith$noPumpkin(Hud hud, GuiGraphicsExtractor g, Identifier texture, float alpha) {
		return ModuleManager.noPumpkin == null || !ModuleManager.noPumpkin.isEnabled() || !texture.getPath().contains("pumpkin");
	}
}
