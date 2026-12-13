package dev.monolith.render;

import dev.monolith.module.ModuleManager;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/** One-click FPS boost presets built on top of vanilla's graphics presets. */
public final class FpsPresets {
	public enum Preset {
		POTATO("Potato", "Max FPS. For phones and weak PCs"),
		BALANCED("Balanced", "Good FPS, still looks fine"),
		QUALITY("Quality", "Vanilla Fancy, Monolith boosts stay on");

		public final String label, description;

		Preset(String label, String description) {
			this.label = label;
			this.description = description;
		}
	}

	private FpsPresets() {}

	public static void apply(Preset preset) {
		Minecraft mc = Minecraft.getInstance();
		Options o = mc.options;
		switch (preset) {
			case POTATO -> {
				o.graphicsPreset().set(GraphicsPreset.FAST);
				o.renderDistance().set(6);
				o.simulationDistance().set(5);
				o.entityDistanceScaling().set(0.5);
				o.particles().set(ParticleStatus.MINIMAL);
				o.cloudStatus().set(CloudStatus.OFF);
				o.biomeBlendRadius().set(0);
				o.mipmapLevels().set(0);
				o.chunkSectionFadeInTime().set(0.0);
				o.weatherRadius().set(3);
				o.menuBackgroundBlurriness().set(0);
				o.enableVsync().set(false);
				ModuleManager.particles.setEnabled(true);
			}
			case BALANCED -> {
				o.graphicsPreset().set(GraphicsPreset.FAST);
				o.renderDistance().set(10);
				o.simulationDistance().set(8);
				o.cloudStatus().set(CloudStatus.OFF);
				o.ambientOcclusion().set(true);
				o.chunkSectionFadeInTime().set(0.0);
				o.enableVsync().set(false);
				ModuleManager.particles.setEnabled(false);
			}
			case QUALITY -> {
				o.graphicsPreset().set(GraphicsPreset.FANCY);
				ModuleManager.particles.setEnabled(false);
			}
		}
		ModuleManager.entityCulling.setEnabled(true);
		ModuleManager.dynamicFps.setEnabled(true);
		o.save();
		ModuleManager.save();
	}
}
