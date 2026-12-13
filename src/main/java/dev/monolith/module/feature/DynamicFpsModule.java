package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;

/** Caps FPS while the window isn't focused: saves battery, heat and GPU. */
public class DynamicFpsModule extends Module {
	private final Setting unfocused = add(new Setting("unfocused", "Unfocused FPS", 15, 1, 60, 1));

	public DynamicFpsModule() {
		super("dynamicfps", "Dynamic FPS", "Lower FPS when the game is in the background", Category.PERFORMANCE, true);
	}

	public int limit(int vanilla) {
		if (!isEnabled() || mc.isWindowActive()) return vanilla;
		return Math.min(vanilla, unfocused.getInt());
	}
}
