package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;

/** Coloured, thicker outline on the block you're looking at. */
public class BlockOutlineModule extends Module {
	private final Setting width = add(new Setting("width", "Thickness", 2, 1, 5, 0.5));
	private final Setting opacity = add(new Setting("opacity", "Opacity %", 80, 10, 100, 5));

	public BlockOutlineModule() {
		super("blockoutline", "Block Outline", "Crisp outline on the targeted block", Category.VISUAL, false);
	}

	public int color() {
		int rgb = 0xFFFFFF;
		return ((int) Math.round(opacity.get() * 2.55) << 24) | rgb;
	}

	public float widthMultiplier() {
		return (float) width.get();
	}
}
