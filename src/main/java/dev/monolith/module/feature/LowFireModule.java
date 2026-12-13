package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;

/** Pushes the first-person fire overlay down so you can see while burning. */
public class LowFireModule extends Module {
	private final Setting height = add(new Setting("height", "Lowered by %", 40, 0, 80, 5));

	public LowFireModule() {
		super("lowfire", "Low Fire", "Smaller fire overlay when burning", Category.VISUAL, true);
	}

	public float offset() {
		return (float) (-height.get() / 100.0);
	}
}
