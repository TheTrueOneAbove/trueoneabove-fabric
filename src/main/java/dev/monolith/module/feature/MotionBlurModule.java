package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;
import dev.monolith.render.MotionBlur;

/** Smooth camera motion blur. Costs one full-screen blend + one texture copy per frame. */
public class MotionBlurModule extends Module {
	private final Setting strength = add(new Setting("strength", "Strength", 5, 1, 9, 1));

	public MotionBlurModule() {
		super("motionblur", "Motion Blur", "Smooth blur when you turn, light on FPS", Category.VISUAL, false);
	}

	public float strength() {
		return (float) (strength.get() / 10.0);
	}

	@Override
	protected void onEnable() {
		MotionBlur.reset();
	}
}
