package dev.monolith.gui;

import dev.monolith.util.Platform;

/**
 * Monochrome palette. Layout and proportions follow OneConfig's design language
 * (sidebar with sections, glass window, footer-toggle cards); colours are pure greys.
 */
public final class UiTheme {
	public static final int WINDOW = 0xFF0E0E10;
	public static final int SIDEBAR = 0xFF09090B;
	public static final int CARD = 0xFF151518;
	public static final int CARD_HOVER = 0xFF1B1B1F;
	public static final int FIELD = 0xFF131316;
	public static final int BORDER = 0xFF232327;
	public static final int BORDER_HI = 0xFF3A3A40;
	public static final int TEXT = 0xFFF2F2F3;
	public static final int MUTED = 0xFF8B8B92;
	public static final int FAINT = 0xFF55555C;
	public static final int CONTROL_OFF = 0xFF2A2A2F;
	/** "Accent" in a monochrome UI is white; text drawn on it is near-black. */
	public static final int ON = 0xFFFFFFFF;
	public static final int ON_TEXT = 0xFF0B0B0D;
	public static final int WARN = 0xFFE8C46A;
	public static final int DANGER = 0xFFE87A7A;
	public static final int GOOD = 0xFF9BE59B;

	public static final float R_WINDOW = 10f;
	public static final float R_CARD = 8f;
	public static final float R_CONTROL = 6f;

	private UiTheme() {}

	public static int accent() {
		return ON;
	}

	public static int accent(int alpha) {
		return Draw.withAlpha(0xFFFFFF, alpha);
	}

	/** Bigger touch targets on phones. */
	public static boolean touch() {
		return Platform.isMobile();
	}

	public static int rowHeight() {
		return touch() ? 26 : 20;
	}
}
