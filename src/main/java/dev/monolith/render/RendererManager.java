package dev.monolith.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import dev.monolith.MonolithClient;
import dev.monolith.config.MonolithConfig;
import dev.monolith.util.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;

import java.util.Arrays;
import java.util.Comparator;

/**
 * Minecraft 26.3 ships two renderers: Vulkan and OpenGL. Vanilla's "Default" tries
 * OpenGL first. Monolith's "Auto" mode instead picks per device:
 *  - PC: Vulkan first (usually higher and steadier FPS), OpenGL as fallback.
 *  - Mobile / DroidBridge: OpenGL first (GL ES translation layers are the most
 *    reliable there), Vulkan as fallback.
 * If a Vulkan start ever crashes before the game finished loading, Auto
 * remembers it and uses OpenGL from then on.
 */
public final class RendererManager {
	public enum Mode {
		AUTO("Auto (Smart)"),
		VULKAN("Vulkan"),
		OPENGL("OpenGL"),
		VANILLA("Vanilla Default");

		public final String label;

		Mode(String label) {
			this.label = label;
		}
	}

	private static boolean triedVulkanFirst;

	private RendererManager() {}

	public static Mode mode() {
		PreferredGraphicsApi api = Minecraft.getInstance().options.preferredGraphicsBackend().get();
		if (api == PreferredGraphicsApi.VULKAN) return Mode.VULKAN;
		if (api == PreferredGraphicsApi.OPENGL) return Mode.OPENGL;
		return "vanilla".equals(MonolithConfig.get().renderer) ? Mode.VANILLA : Mode.AUTO;
	}

	/** Takes effect on the next restart, like the vanilla option. */
	public static void setMode(Mode mode) {
		Minecraft mc = Minecraft.getInstance();
		MonolithConfig cfg = MonolithConfig.get();
		switch (mode) {
			case VULKAN -> {
				mc.options.preferredGraphicsBackend().set(PreferredGraphicsApi.VULKAN);
				cfg.vulkanCrashed = false;
			}
			case OPENGL -> mc.options.preferredGraphicsBackend().set(PreferredGraphicsApi.OPENGL);
			case AUTO -> {
				mc.options.preferredGraphicsBackend().set(PreferredGraphicsApi.DEFAULT);
				cfg.renderer = "auto";
			}
			case VANILLA -> {
				mc.options.preferredGraphicsBackend().set(PreferredGraphicsApi.DEFAULT);
				cfg.renderer = "vanilla";
			}
		}
		mc.options.save();
		MonolithConfig.save();
	}

	public static boolean needsRestart() {
		return Minecraft.getInstance().options.isRestartRequiredToApplyVideoSettings();
	}

	/** Called from MinecraftMixin with the backends vanilla is about to try, in order. */
	public static GpuBackend[] orderBackends(GpuBackend[] vanillaOrder, PreferredGraphicsApi chosen) {
		MonolithConfig cfg = MonolithConfig.get();
		if (cfg.rendererStartupPending && cfg.lastStartTriedVulkan) {
			MonolithClient.LOGGER.warn("[Monolith] Last start with Vulkan never finished loading; Auto mode will use OpenGL from now on.");
			cfg.vulkanCrashed = true;
		}

		GpuBackend[] result = vanillaOrder;
		if (chosen == PreferredGraphicsApi.DEFAULT && !"vanilla".equals(cfg.renderer)) {
			boolean vulkanFirst = !Platform.isMobile() && !cfg.vulkanCrashed;
			result = Arrays.copyOf(vanillaOrder, vanillaOrder.length);
			Arrays.sort(result, Comparator.comparingInt(b -> (b instanceof VulkanBackend) == vulkanFirst ? 0 : 1));
			MonolithClient.LOGGER.info("[Monolith] Auto renderer on {}: trying {}", Platform.describe(),
				Arrays.stream(result).map(GpuBackend::getName).toList());
		}

		triedVulkanFirst = result.length > 0 && result[0] instanceof VulkanBackend;
		cfg.lastStartTriedVulkan = triedVulkanFirst;
		cfg.rendererStartupPending = true;
		MonolithConfig.save();
		return result;
	}

	/** The game finished loading: the chosen backend works. */
	public static void onStarted() {
		MonolithConfig cfg = MonolithConfig.get();
		cfg.rendererStartupPending = false;
		MonolithConfig.save();
		MonolithClient.LOGGER.info("[Monolith] Running on {}", activeDescription());
	}

	public static String activeShortName() {
		try {
			String name = RenderSystem.getDevice().getDeviceInfo().backendName();
			String lower = name.toLowerCase();
			if (lower.contains("vulkan")) return "Vulkan";
			if (lower.contains("gl")) return "OpenGL";
			return name;
		} catch (Throwable t) {
			return null;
		}
	}

	public static String activeDescription() {
		try {
			var info = RenderSystem.getDevice().getDeviceInfo();
			return info.backendName() + " on " + info.name();
		} catch (Throwable t) {
			return "unknown";
		}
	}
}
