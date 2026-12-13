package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;

/** Keeps the sprint key held so you always sprint while walking forward. */
public class ToggleSprintModule extends Module {
	private boolean held;

	public ToggleSprintModule() {
		super("togglesprint", "Toggle Sprint", "Always sprint when walking forward", Category.UTILITY, false);
	}

	@Override
	public void tick() {
		if (mc.player == null) return;
		boolean want = mc.gui.screen() == null && mc.options.keyUp.isDown();
		if (want) {
			mc.options.keySprint.setDown(true);
			held = true;
		} else if (held) {
			mc.options.keySprint.setDown(false);
			held = false;
		}
	}

	@Override
	protected void onDisable() {
		if (held) mc.options.keySprint.setDown(false);
		held = false;
	}
}
