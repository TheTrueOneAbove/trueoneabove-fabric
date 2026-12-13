package dev.monolith.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;

/** Animated monochrome controls. Each screen keeps one instance to remember animation state by key. */
public final class Widgets {
	private final Map<String, Anim> anims = new HashMap<>();

	public Anim anim(String key, float initial) {
		return anims.computeIfAbsent(key, k -> new Anim(initial));
	}

	public float hover(String key, boolean hovered) {
		return anim("h:" + key, 0).to(hovered);
	}

	/** Pill switch: grey track turns white, knob slides and turns dark. */
	public void toggle(GuiGraphicsExtractor g, String key, float x, float y, boolean on, float alpha) {
		float t = anim("t:" + key, on ? 1 : 0).to(on);
		float w = 20, h = 11;
		Draw.rect(g, x, y, w, h, h / 2, Draw.alpha(Draw.lerp(UiTheme.CONTROL_OFF, UiTheme.ON, t), alpha));
		float knob = h - 4;
		float kx = x + 2 + (w - knob - 4) * t;
		Draw.circle(g, kx + knob / 2, y + h / 2, knob / 2, Draw.alpha(Draw.lerp(0xFFBDBDC2, UiTheme.ON_TEXT, t), alpha));
	}

	public void button(GuiGraphicsExtractor g, String key, Component label, float x, float y, float w, float h,
	                   boolean hovered, boolean primary, float alpha) {
		float hv = hover(key, hovered);
		int base = primary ? UiTheme.ON : UiTheme.CARD;
		int hi = primary ? 0xFFDCDCDF : UiTheme.CARD_HOVER;
		Draw.card(g, x, y, w, h, UiTheme.R_CONTROL, Draw.alpha(Draw.lerp(base, hi, hv), alpha),
			Draw.alpha(primary ? base : Draw.lerp(UiTheme.BORDER, UiTheme.BORDER_HI, hv), alpha));
		Draw.centered(g, label, x + w / 2, y + (h - 9) / 2f + 1, Draw.alpha(primary ? UiTheme.ON_TEXT : UiTheme.TEXT, alpha));
	}

	/** Horizontal slider. value01 in [0,1]. */
	public void slider(GuiGraphicsExtractor g, String key, float x, float y, float w, float value01, boolean active, boolean hovered, float alpha) {
		float v = anim("s:" + key, value01).to(value01);
		float hv = hover("s:" + key, hovered || active);
		float trackH = 3;
		float ty = y - trackH / 2;
		Draw.rect(g, x, ty, w, trackH, trackH / 2, Draw.alpha(UiTheme.CONTROL_OFF, alpha));
		Draw.rect(g, x, ty, Math.max(trackH, w * v), trackH, trackH / 2, Draw.alpha(0xFFE6E6E8, alpha));
		float r = 4f + hv;
		if (hv > 0.01f) Draw.circle(g, x + w * v, y, r + 3f * hv, Draw.alpha(Draw.withAlpha(0xFFFFFF, Math.round(28 * hv)), alpha));
		Draw.circle(g, x + w * v, y, r, Draw.alpha(UiTheme.ON, alpha));
	}
}
