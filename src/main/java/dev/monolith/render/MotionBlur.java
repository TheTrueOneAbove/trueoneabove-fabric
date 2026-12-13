package dev.monolith.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.GpuFormat;
import dev.monolith.MonolithClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Cheap, good-looking motion blur that works on Vulkan and OpenGL.
 *
 * Each frame, right after the world is drawn (before the HUD, so text never smears):
 *   1. one full-screen pass blends the previous frame over the new one, then
 *   2. one GPU copy saves the result for the next frame.
 * That's a single textured triangle and a texture copy: no extra scene passes,
 * no multi-sample shader chains. The blend strength adapts to your frame rate,
 * so the trail looks the same at 60 or 240 FPS.
 */
public final class MotionBlur {
	public static final RenderPipeline PIPELINE = RenderPipelines.register(
		RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath(MonolithClient.MOD_ID, "pipeline/motion_blur"))
			.withVertexShader("core/screenquad")
			.withFragmentShader(Identifier.fromNamespaceAndPath(MonolithClient.MOD_ID, "core/motion_blur"))
			.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.ENTITY_OUTLINE_BLIT), GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_COLOR))
			.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
			.build()
	);

	private static @Nullable TextureTarget history;
	private static boolean historyValid;
	private static long lastFrame;
	private static boolean failed;

	private MotionBlur() {}

	/** Forces class loading so the pipeline is registered before resources load. */
	public static void init() {}

	/** @param strength 0..1, the share of the previous frame kept at a 60 FPS reference. */
	public static void apply(RenderTarget main, float strength) {
		if (failed) return;
		try {
			applyInner(main, strength);
		} catch (Throwable t) {
			failed = true;
			MonolithClient.LOGGER.error("[Monolith] Motion blur failed and was turned off for this session", t);
		}
	}

	private static void applyInner(RenderTarget main, float strength) {
		if (main.getColorTexture() == null || main.getColorTextureView() == null) return;
		if (history == null || history.width != main.width || history.height != main.height) {
			if (history != null) history.destroyBuffers();
			history = new TextureTarget("Monolith motion blur", main.width, main.height, main.getColorTexture().getFormat(), null);
			historyValid = false;
		}

		long now = System.nanoTime();
		float dt = lastFrame == 0 ? 1f / 60f : Math.min(0.25f, (now - lastFrame) / 1e9f);
		lastFrame = now;
		// Same visual trail length at any FPS: keep "strength" per 1/60 s.
		float alpha = (float) Math.pow(Math.max(0f, Math.min(0.95f, strength)), dt * 60f);

		if (historyValid && alpha > 0.01f) {
			var uniforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(1f, 1f, 1f, alpha));
			try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
				.createRenderPass(() -> "Monolith motion blur", main.getColorTextureView(), Optional.empty(), null, OptionalDouble.empty())) {
				pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("DynamicTransforms", uniforms);
				pass.setUniform("InSampler", history.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
				pass.draw(3, 1, 0, 0);
			}
		}
		history.copyColorFrom(main);
		historyValid = true;
	}

	/** Drop the stored frame (e.g. after toggling, so an old frame doesn't flash in). */
	public static void reset() {
		historyValid = false;
		lastFrame = 0;
	}

	public static boolean hasFailed() {
		return failed;
	}

	public static Minecraft mc() {
		return Minecraft.getInstance();
	}
}
