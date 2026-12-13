package dev.monolith.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.device.GpuBackend;
import dev.monolith.render.RendererManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets Monolith decide whether Vulkan or OpenGL is tried first at startup. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
	@WrapOperation(
		method = "<init>",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/PreferredGraphicsApi;getBackendsToTry()[Lcom/mojang/renderpearl/api/device/GpuBackend;")
	)
	private GpuBackend[] monolith$orderBackends(PreferredGraphicsApi api, Operation<GpuBackend[]> original) {
		return RendererManager.orderBackends(original.call(api), api);
	}
}
