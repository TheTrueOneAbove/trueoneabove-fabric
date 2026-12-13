package dev.monolith.mixin;

import dev.monolith.module.ModuleManager;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Block Outline: recolours / thickens the normal (non high-contrast) block outline. */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
	private static final String TARGET = "Lnet/minecraft/client/renderer/LevelRenderer;submitHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/state/level/BlockOutlineRenderState;IFZ)V";

	@ModifyArg(method = "submitBlockOutline", at = @At(value = "INVOKE", target = TARGET, ordinal = 1), index = 4)
	private int monolith$outlineColor(int color) {
		return ModuleManager.blockOutline != null && ModuleManager.blockOutline.isEnabled() ? ModuleManager.blockOutline.color() : color;
	}

	@ModifyArg(method = "submitBlockOutline", at = @At(value = "INVOKE", target = TARGET, ordinal = 1), index = 5)
	private float monolith$outlineWidth(float width) {
		return ModuleManager.blockOutline != null && ModuleManager.blockOutline.isEnabled() ? width * ModuleManager.blockOutline.widthMultiplier() : width;
	}
}
