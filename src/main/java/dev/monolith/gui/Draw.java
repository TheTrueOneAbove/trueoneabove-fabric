package dev.monolith.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;


/**
 * Drawing helpers: anti-aliased rounded rectangles and circles drawn at the
 * screen's real pixel resolution (not the blocky GUI-scale grid), plus text in
 * the Poppins UI font.
 */
public final class Draw {
	private static final Style UI = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("monolith", "ui")));
	private static final Style UI_BOLD = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("monolith", "ui_bold")));

	private Draw() {}

	public static Font font() {
		return Minecraft.getInstance().font;
	}

	// ---------------------------------------------------------------- colours

	public static int alpha(int argb, float mul) {
		int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, mul)));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	public static int withAlpha(int rgb, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
	}

	public static int lerp(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
			| (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
	}

	// ---------------------------------------------------------------- shapes

	/** Rounded rectangle. Coordinates are GUI units and may be fractional. */
	public static void rect(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int color) {
		if (w <= 0 || h <= 0 || ((color >>> 24) & 0xFF) == 0) return;
		float s = Minecraft.getInstance().getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		int x0 = Math.round(x * s), y0 = Math.round(y * s), x1 = Math.round((x + w) * s), y1 = Math.round((y + h) * s);
		int r = Math.round(Math.min(radius * s, Math.min(x1 - x0, y1 - y0) / 2f));
		r = Math.min(r, CornerAtlas.MAX);
		if (r <= 0) {
			g.fill(x0, y0, x1, y1, color);
		} else {
			// 4 anti-aliased corner sprites + 3 plain fills = 7 quads per shape.
			Identifier tex = CornerAtlas.get();
			int u = CornerAtlas.offset(r);
			int tw = CornerAtlas.WIDTH, th = CornerAtlas.MAX;
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y0, u, 0, r, r, r, r, tw, th, color);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x1 - r, y0, u + r, 0, r, r, -r, r, tw, th, color);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y1 - r, u, r, r, r, r, -r, tw, th, color);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x1 - r, y1 - r, u + r, r, r, r, -r, -r, tw, th, color);
			g.fill(x0 + r, y0, x1 - r, y0 + r, color);
			g.fill(x0, y0 + r, x1, y1 - r, color);
			g.fill(x0 + r, y1 - r, x1 - r, y1, color);
		}
		g.pose().popMatrix();
	}

	/** Rounded card with a 1px hairline border, like OneClient's cards. Fill should be opaque. */
	public static void card(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int fill, int border) {
		float px = 1f / Minecraft.getInstance().getWindow().getGuiScale();
		rect(g, x, y, w, h, radius, border);
		rect(g, x + px, y + px, w - 2 * px, h - 2 * px, Math.max(0, radius - px), fill);
	}

	public static void circle(GuiGraphicsExtractor g, float cx, float cy, float radius, int color) {
		rect(g, cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
	}

	/** Soft drop shadow made of a few stacked translucent rounded rects. */
	public static void shadow(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float strength) {
		for (int i = 3; i >= 1; i--) {
			float grow = i * 3f;
			rect(g, x - grow, y - grow + 2, w + grow * 2, h + grow * 2, radius + grow, withAlpha(0, Math.round(26 * strength / i)));
		}
	}

	// ---------------------------------------------------------------- text

	public static Component ui(String s) {
		return Component.literal(s).withStyle(UI);
	}

	public static Component bold(String s) {
		return Component.literal(s).withStyle(UI_BOLD);
	}

	public static int width(Component c) {
		return font().width(c);
	}

	public static void text(GuiGraphicsExtractor g, Component c, float x, float y, int color) {
		if (((color >>> 24) & 0xFF) < 8) return;
		g.text(font(), c, Math.round(x), Math.round(y), color, false);
	}

	public static void centered(GuiGraphicsExtractor g, Component c, float cx, float y, int color) {
		text(g, c, cx - width(c) / 2f, y, color);
	}

	/** Shortens text with "..." so it fits in maxWidth. */
	public static Component fit(String s, int maxWidth, boolean boldFont) {
		Component c = boldFont ? bold(s) : ui(s);
		if (width(c) <= maxWidth) return c;
		while (s.length() > 1) {
			s = s.substring(0, s.length() - 1);
			c = boldFont ? bold(s + "...") : ui(s + "...");
			if (width(c) <= maxWidth) return c;
		}
		return c;
	}

	public static boolean inside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
