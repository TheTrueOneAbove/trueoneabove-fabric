package dev.monolith.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.monolith.module.ModuleManager;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Block Entity Culling: skip far block entities before their render state is built. */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
	@WrapOperation(method = "tryExtractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"))
	private boolean monolith$cull(BlockEntityRenderer<?, ?> renderer, BlockEntity be, Vec3 camera, Operation<Boolean> original) {
		if (ModuleManager.blockEntityCulling != null && ModuleManager.blockEntityCulling.shouldSkip(be, camera)) return false;
		return original.call(renderer, be, camera);
	}
}
