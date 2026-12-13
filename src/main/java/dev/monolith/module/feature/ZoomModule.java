package dev.monolith.module.feature;

import dev.monolith.MonolithClient;
import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;
import net.minecraft.util.Mth;

/** Hold the zoom key (default C) to zoom in. Scroll while zooming to adjust. */
public class ZoomModule extends Module {
	private final Setting factor = add(new Setting("factor", "Zoom factor", 4, 2, 10, 0.5));
	private final Setting smooth = add(Setting.bool("smooth", "Smooth zoom", true));
	private final Setting cinematic = add(Setting.bool("cinematic", "Lower sensitivity", true));
	private float current = 1f, previous = 1f;
	private double scrollExtra = 0;
	private Boolean savedSmoothCamera;

	public ZoomModule() {
		super("zoom", "Zoom", "Hold C to zoom (scroll to adjust)", Category.UTILITY, true);
	}

	public boolean isZooming() {
		return isEnabled() && mc.gui.screen() == null && MonolithClient.zoomKey != null && MonolithClient.zoomKey.isDown();
	}

	@Override
	public void tick() {
		boolean zooming = isZooming();
		if (!zooming) scrollExtra = 0;
		float target = zooming ? (float) (1.0 / Math.max(1.0, factor.get() + scrollExtra)) : 1f;
		previous = current;
		current = smooth.on() ? current + (target - current) * 0.5f : target;

		if (cinematic.on()) {
			if (zooming && savedSmoothCamera == null) {
				savedSmoothCamera = mc.options.smoothCamera;
				mc.options.smoothCamera = true;
			} else if (!zooming && savedSmoothCamera != null) {
				mc.options.smoothCamera = savedSmoothCamera;
				savedSmoothCamera = null;
			}
		}
	}

	/** @return true if the scroll was consumed by zoom. */
	public boolean onScroll(double amount) {
		if (!isZooming()) return false;
		scrollExtra = Mth.clamp(scrollExtra + amount * 0.5, 1 - factor.get(), 40);
		return true;
	}

	public float fovMultiplier(float partialTicks) {
		if (!isEnabled()) return 1f;
		return Mth.lerp(partialTicks, previous, current);
	}

	@Override
	protected void onDisable() {
		current = previous = 1f;
		if (savedSmoothCamera != null) {
			mc.options.smoothCamera = savedSmoothCamera;
			savedSmoothCamera = null;
		}
	}
}
