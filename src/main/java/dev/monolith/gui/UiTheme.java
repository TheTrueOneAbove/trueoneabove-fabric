package dev.monolith.gui;

import dev.monolith.MonolithClient;
import dev.monolith.util.Platform;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared look of the Monolith menus: dark glass panels with one accent colour. */
public final class UiTheme {
	public static final int PANEL = 0xE0101014;
	public static final int SIDEBAR = 0xF00B0B0E;
	public static final int CARD = 0xFF1A1A21;
	public static final int CARD_HOVER = 0xFF23232C;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int MUTED = 0xFF9A9AA8;
	public static final int OFF = 0xFF3A3A46;

	private UiTheme() {}

	public static int accent() {
		return 0xFF000000 | MonolithClient.accent();
	}

	/** Rows are taller on touch screens so they're easy to hit with a finger. */
	public static int rowHeight() {
		return Platform.isMobile() ? 30 : 24;
	}

	public static void button(GuiGraphicsExtractor g, Font font, String label, int x, int y, int w, int h, boolean hover, boolean active) {
		g.fill(x, y, x + w, y + h, active ? accent() : hover ? CARD_HOVER : CARD);
		g.outline(x, y, w, h, active ? accent() : 0xFF2E2E38);
		g.centeredText(font, label, x + w / 2, y + (h - 8) / 2, TEXT);
	}

	public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		int w = 20, h = 10;
		g.fill(x, y, x + w, y + h, on ? accent() : OFF);
		int knob = on ? x + w - h + 1 : x + 1;
		g.fill(knob, y + 1, knob + h - 2, y + h - 1, 0xFFFFFFFF);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
