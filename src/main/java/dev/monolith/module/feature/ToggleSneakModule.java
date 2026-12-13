package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;

/** Tap sneak to start sneaking, tap again to stop (uses the game's own toggle so it never desyncs). */
public class ToggleSneakModule extends Module {
	public ToggleSneakModule() {
		super("togglesneak", "Toggle Sneak", "Tap sneak instead of holding it", Category.UTILITY, false);
	}

	@Override
	protected void onEnable() {
		mc.options.toggleCrouch().set(true);
		mc.options.save();
	}

	@Override
	protected void onDisable() {
		mc.options.toggleCrouch().set(false);
		mc.options.save();
	}
}
