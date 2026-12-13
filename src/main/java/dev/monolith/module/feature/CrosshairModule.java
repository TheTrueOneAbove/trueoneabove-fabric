package dev.monolith.module.feature;

import dev.monolith.gui.Draw;
import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Clean customizable crosshair (replaces the vanilla one while enabled). */
public class CrosshairModule extends Module {
	private final Setting length = add(new Setting("length", "Length", 4, 1, 10, 0.5));
	private final Setting gap = add(new Setting("gap", "Gap", 2, 0, 8, 0.5));
	private final Setting thickness = add(new Setting("thickness", "Thickness", 1, 0.5, 3, 0.5));
	private final Setting dot = add(Setting.bool("dot", "Centre dot", false));
	private final Setting outline = add(Setting.bool("outline", "Dark outline", true));

	public CrosshairModule() {
		super("crosshair", "Crosshair", "Custom crosshair: size, gap, colour", Category.VISUAL, false);
	}

	public void draw(GuiGraphicsExtractor g) {
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		float len = (float) length.get(), gp = (float) gap.get(), t = (float) thickness.get();
		int color = 0xFFFFFFFF;
		if (outline.on()) arms(g, cx, cy, len + 1, gp - 0.5f, t + 1, 0x99000000);
		arms(g, cx, cy, len, gp, t, color);
		if (dot.on()) {
			if (outline.on()) Draw.rect(g, cx - t / 2 - 0.5f, cy - t / 2 - 0.5f, t + 1, t + 1, 0, 0x99000000);
			Draw.rect(g, cx - t / 2, cy - t / 2, t, t, 0, color);
		}
	}

	private static void arms(GuiGraphicsExtractor g, float cx, float cy, float len, float gap, float t, int color) {
		Draw.rect(g, cx - t / 2, cy - gap - len, t, len, 0, color);
		Draw.rect(g, cx - t / 2, cy + gap, t, len, 0, color);
		Draw.rect(g, cx - gap - len, cy - t / 2, len, t, 0, color);
		Draw.rect(g, cx + gap, cy - t / 2, len, t, 0, color);
	}
}
