package dev.monolith.module.hud;

import dev.monolith.MonolithClient;
import dev.monolith.module.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** WASD + mouse buttons + space bar, lighting up while pressed. */
public class KeystrokesHud extends HudModule {
	private final Setting showMouse = add(Setting.bool("mouse", "Mouse buttons", true));
	private final Setting showSpace = add(Setting.bool("space", "Space bar", true));
	private final Setting showCps = add(Setting.bool("cps", "CPS on buttons", true));

	public KeystrokesHud() {
		super("keystrokes", "Keystrokes", "Shows WASD, mouse and jump presses", true, 4, 60);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, Font font, boolean preview) {
		int k = 20, gap = 2;
		var o = mc.options;
		key(g, font, o.keyUp, "W", x + k + gap, y, k, k);
		key(g, font, o.keyLeft, "A", x, y + k + gap, k, k);
		key(g, font, o.keyDown, "S", x + k + gap, y + k + gap, k, k);
		key(g, font, o.keyRight, "D", x + 2 * (k + gap), y + k + gap, k, k);
		int row = y + 2 * (k + gap);
		int full = 3 * k + 2 * gap;
		if (showMouse.on()) {
			int half = (full - gap) / 2;
			key(g, font, o.keyAttack, showCps.on() ? CpsCounter.left() + " CPS" : "LMB", x, row, half, k);
			key(g, font, o.keyUse, showCps.on() ? CpsCounter.right() + " CPS" : "RMB", x + half + gap, row, full - half - gap, k);
			row += k + gap;
		}
		if (showSpace.on()) {
			key(g, font, o.keyJump, "-----", x, row, full, 12);
			row += 12 + gap;
		}
		width = full;
		height = row - y - gap;
	}

	private void key(GuiGraphicsExtractor g, Font font, KeyMapping key, String label, int kx, int ky, int w, int h) {
		boolean down = key.isDown();
		int bg = down ? (0xD0000000 | MonolithClient.accent()) : (background.on() ? 0x90000000 : 0x00000000);
		g.fill(kx, ky, kx + w, ky + h, bg);
		g.centeredText(font, label, kx + w / 2, ky + (h - 8) / 2, down ? 0xFF000000 | 0xFFFFFF : 0xFFFFFFFF);
	}
}
