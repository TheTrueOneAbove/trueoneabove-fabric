package dev.monolith.module.hud;

import dev.monolith.gui.Anim;
import dev.monolith.gui.Draw;
import dev.monolith.module.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashMap;
import java.util.Map;

/** WASD + mouse buttons + space bar. Keys fill white while held. */
public class KeystrokesHud extends HudModule {
	private final Setting showMouse = add(Setting.bool("mouse", "Mouse buttons", true));
	private final Setting showSpace = add(Setting.bool("space", "Space bar", true));
	private final Setting showCps = add(Setting.bool("cps", "CPS on buttons", true));
	private final Map<String, Anim> press = new HashMap<>();

	public KeystrokesHud() {
		super("keystrokes", "Keystrokes", "Shows WASD, mouse and jump presses", true, 4, 116);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, Font font, boolean preview) {
		int k = 22, gap = 2;
		var o = mc.options;
		key(g, font, o.keyUp, "W", null, x + k + gap, y, k, k);
		key(g, font, o.keyLeft, "A", null, x, y + k + gap, k, k);
		key(g, font, o.keyDown, "S", null, x + k + gap, y + k + gap, k, k);
		key(g, font, o.keyRight, "D", null, x + 2 * (k + gap), y + k + gap, k, k);
		int row = y + 2 * (k + gap);
		int full = 3 * k + 2 * gap;
		if (showMouse.on()) {
			int half = (full - gap) / 2;
			int mh = showCps.on() ? 26 : k;
			key(g, font, o.keyAttack, "LMB", showCps.on() ? CpsCounter.left() + " CPS" : null, x, row, half, mh);
			key(g, font, o.keyUse, "RMB", showCps.on() ? CpsCounter.right() + " CPS" : null, x + half + gap, row, full - half - gap, mh);
			row += mh + gap;
		}
		if (showSpace.on()) {
			key(g, font, o.keyJump, null, null, x, row, full, 13);
			row += 13 + gap;
		}
		width = full;
		height = row - y - gap;
	}

	private void key(GuiGraphicsExtractor g, Font font, KeyMapping key, String label, String sub, int kx, int ky, int w, int h) {
		// Fast in (feels instant when you press), softer fade out.
		Anim a = press.computeIfAbsent(key.getName(), n -> new Anim(0, 30));
		float t = a.to(key.isDown());
		boolean bg = background.on();
		if (bg) Draw.card(g, kx, ky, w, h, 5f, Draw.lerp(GLASS, 0xF2FFFFFF, t), Draw.lerp(HAIRLINE, 0xFFFFFFFF, t));
		else if (t > 0.01f) Draw.rect(g, kx, ky, w, h, 5f, Draw.withAlpha(0xFFFFFF, Math.round(0xF2 * t)));
		int fg = Draw.lerp(VALUE, 0xFF0B0B0D, t);
		if (label == null) {
			Draw.rect(g, kx + w / 2f - 12, ky + h / 2f - 0.75f, 24, 1.5f, 0.75f, Draw.lerp(LABEL, 0xFF0B0B0D, t));
		} else if (sub == null) {
			Draw.centered(g, Draw.bold(label), kx + w / 2f, ky + (h - 9) / 2f + 1, fg);
		} else {
			Draw.centered(g, Draw.bold(label), kx + w / 2f, ky + 4, fg);
			Draw.centered(g, Draw.ui(sub), kx + w / 2f, ky + 14, Draw.lerp(LABEL, 0xFF3A3A40, t));
		}
	}
}
