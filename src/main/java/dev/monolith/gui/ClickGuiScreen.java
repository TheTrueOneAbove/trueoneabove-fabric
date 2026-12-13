package dev.monolith.gui;

import dev.monolith.MonolithClient;
import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.ModuleManager;
import dev.monolith.module.Setting;
import dev.monolith.render.FpsPresets;
import dev.monolith.render.RendererManager;
import dev.monolith.util.Platform;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The main Monolith menu. Opened with Right Shift, or the "Monolith" button on the
 * title and pause screens (for touch players who don't have a keyboard).
 * Everything is drawn by hand and hit-tested from the regions recorded while
 * drawing, so it works the same with a mouse or a finger.
 */
public class ClickGuiScreen extends Screen {
	private enum Tab { HUD, PERFORMANCE, UTILITY, GRAPHICS }

	private record Hit(int x, int y, int w, int h, Runnable action) {}

	private static Tab tab = Tab.HUD;
	private final @Nullable Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private final Set<String> expanded = new HashSet<>();
	private double scroll;
	private int contentHeight, viewHeight;
	private boolean dragScrolling;
	private double dragStartY, dragStartScroll;
	private boolean dragMoved;

	public ClickGuiScreen(@Nullable Screen parent) {
		super(Component.literal("Monolith Client"));
		this.parent = parent;
	}

	private int panelW() { return Math.min(Platform.isMobile() ? 460 : 420, width - 16); }
	private int panelH() { return Math.min(Platform.isMobile() ? 300 : 270, height - 16); }
	private int panelX() { return (width - panelW()) / 2; }
	private int panelY() { return (height - panelH()) / 2; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		hits.clear();
		int px = panelX(), py = panelY(), pw = panelW(), ph = panelH();
		int sideW = 92, headerH = 26;

		g.fill(px, py, px + pw, py + ph, UiTheme.PANEL);
		g.fill(px, py, px + sideW, py + ph, UiTheme.SIDEBAR);
		g.fill(px, py, px + pw, py + 2, UiTheme.accent());

		// Logo
		g.text(font, "MONOLITH", px + 10, py + 10, UiTheme.accent(), true);
		g.text(font, "client v" + MonolithClient.VERSION, px + 10, py + 20, UiTheme.MUTED, false);

		// Tabs
		int ty = py + 40;
		int rh = UiTheme.rowHeight();
		for (Tab t : Tab.values()) {
			boolean sel = t == tab;
			boolean hover = UiTheme.inside(mouseX, mouseY, px + 6, ty, sideW - 12, rh - 4);
			if (sel || hover) g.fill(px + 6, ty, px + sideW - 6, ty + rh - 4, sel ? (UiTheme.accent() & 0x00FFFFFF) | 0x40000000 : 0x20FFFFFF);
			if (sel) g.fill(px + 6, ty, px + 8, ty + rh - 4, UiTheme.accent());
			g.text(font, label(t), px + 14, ty + (rh - 12) / 2, sel ? UiTheme.TEXT : UiTheme.MUTED, false);
			hits.add(new Hit(px + 6, ty, sideW - 12, rh - 4, () -> { tab = t; scroll = 0; }));
			ty += rh;
		}

		// Bottom-left buttons
		int bw = sideW - 12, bh = Platform.isMobile() ? 22 : 18;
		int by = py + ph - 2 * (bh + 4) - 2;
		UiTheme.button(g, font, "Edit HUD", px + 6, by, bw, bh, UiTheme.inside(mouseX, mouseY, px + 6, by, bw, bh), false);
		hits.add(new Hit(px + 6, by, bw, bh, () -> minecraft.gui.setScreen(new HudEditorScreen(this))));
		by += bh + 4;
		UiTheme.button(g, font, "Done", px + 6, by, bw, bh, UiTheme.inside(mouseX, mouseY, px + 6, by, bw, bh), false);
		hits.add(new Hit(px + 6, by, bw, bh, this::onClose));

		// Header of content area
		int cx = px + sideW + 8, cw = pw - sideW - 16;
		g.text(font, label(tab), cx, py + 10, UiTheme.TEXT, true);
		String info = RendererManager.activeShortName() + " | " + minecraft.getFps() + " FPS";
		g.text(font, info, px + pw - 8 - font.width(info), py + 10, UiTheme.MUTED, false);

		// Scrollable content
		int top = py + headerH + 4, bottom = py + ph - 6;
		viewHeight = bottom - top;
		g.enableScissor(cx, top, cx + cw, bottom);
		int y = top - (int) scroll;
		if (tab == Tab.GRAPHICS) {
			y = drawGraphics(g, cx, y, cw, mouseX, mouseY, top, bottom);
		} else {
			Category cat = tab == Tab.HUD ? Category.HUD : tab == Tab.PERFORMANCE ? Category.PERFORMANCE : Category.UTILITY;
			for (Module m : ModuleManager.MODULES) {
				if (m.category == cat) y = drawModule(g, m, cx, y, cw, mouseX, mouseY, top, bottom);
			}
		}
		g.disableScissor();
		contentHeight = y + (int) scroll - top;
		clampScroll();

		// Scrollbar
		if (contentHeight > viewHeight) {
			int barH = Math.max(20, viewHeight * viewHeight / contentHeight);
			int barY = top + (int) ((viewHeight - barH) * (scroll / (contentHeight - viewHeight)));
			g.fill(px + pw - 4, barY, px + pw - 2, barY + barH, 0x80FFFFFF);
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private String label(Tab t) {
		return switch (t) {
			case HUD -> "HUD";
			case PERFORMANCE -> "Performance";
			case UTILITY -> "Utility";
			case GRAPHICS -> "Graphics";
		};
	}

	private void hit(int x, int y, int w, int h, int top, int bottom, Runnable r) {
		int y0 = Math.max(y, top), y1 = Math.min(y + h, bottom);
		if (y1 > y0) hits.add(new Hit(x, y0, w, y1 - y0, r));
	}

	private int drawModule(GuiGraphicsExtractor g, Module m, int x, int y, int w, int mx, int my, int top, int bottom) {
		int rh = UiTheme.rowHeight() + 6;
		boolean hover = UiTheme.inside(mx, my, x, y, w, rh) && my >= top && my < bottom;
		g.fill(x, y, x + w, y + rh, hover ? UiTheme.CARD_HOVER : UiTheme.CARD);
		g.text(font, m.name, x + 8, y + 5, UiTheme.TEXT, false);
		g.text(font, m.description, x + 8, y + 16, UiTheme.MUTED, false);
		UiTheme.toggle(g, x + w - 28, y + (rh - 10) / 2, m.isEnabled());
		boolean open = expanded.contains(m.id);
		if (!m.settings.isEmpty()) {
			g.text(font, open ? "v" : ">", x + w - 42, y + (rh - 8) / 2, UiTheme.MUTED, false);
			hit(x, y, w - 48, rh, top, bottom, () -> { if (!expanded.remove(m.id)) expanded.add(m.id); });
			hit(x + w - 48, y, 48, rh, top, bottom, () -> { m.toggle(); ModuleManager.save(); });
		} else {
			hit(x, y, w, rh, top, bottom, () -> { m.toggle(); ModuleManager.save(); });
		}
		y += rh + 2;
		if (open) {
			for (Setting s : m.settings) y = drawSetting(g, s, x + 10, y, w - 10, mx, my, top, bottom);
			y += 2;
		}
		return y;
	}

	private int drawSetting(GuiGraphicsExtractor g, Setting s, int x, int y, int w, int mx, int my, int top, int bottom) {
		int rh = UiTheme.rowHeight();
		g.fill(x, y, x + w, y + rh, 0xFF15151B);
		g.text(font, s.name, x + 8, y + (rh - 8) / 2, UiTheme.MUTED, false);
		if (s.isBoolean()) {
			UiTheme.toggle(g, x + w - 28, y + (rh - 10) / 2, s.on());
			hit(x, y, w, rh, top, bottom, () -> { s.set(s.on() ? 0 : 1); ModuleManager.save(); });
		} else {
			int bs = rh - 6;
			int valueW = 44;
			int rx = x + w - 6 - bs;
			int lx = rx - valueW - bs;
			UiTheme.button(g, font, "-", lx, y + 3, bs, bs, UiTheme.inside(mx, my, lx, y + 3, bs, bs), false);
			g.centeredText(font, s.display(), lx + bs + valueW / 2, y + (rh - 8) / 2, UiTheme.TEXT);
			UiTheme.button(g, font, "+", rx, y + 3, bs, bs, UiTheme.inside(mx, my, rx, y + 3, bs, bs), false);
			hit(lx, y + 3, bs, bs, top, bottom, () -> { s.set(s.get() - s.step); ModuleManager.save(); });
			hit(rx, y + 3, bs, bs, top, bottom, () -> { s.set(s.get() + s.step); ModuleManager.save(); });
		}
		return y + rh + 2;
	}

	private int drawGraphics(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, int top, int bottom) {
		int rh = UiTheme.rowHeight();

		g.text(font, "Graphics API", x, y + 2, UiTheme.TEXT, true);
		y += 14;
		RendererManager.Mode current = RendererManager.mode();
		RendererManager.Mode[] modes = RendererManager.Mode.values();
		int gap = 4, bw = (w - gap * (modes.length - 1)) / modes.length;
		for (int i = 0; i < modes.length; i++) {
			RendererManager.Mode mode = modes[i];
			int bx = x + i * (bw + gap);
			UiTheme.button(g, font, mode.label, bx, y, bw, rh - 4, UiTheme.inside(mx, my, bx, y, bw, rh - 4), mode == current);
			hit(bx, y, bw, rh - 4, top, bottom, () -> RendererManager.setMode(mode));
		}
		y += rh + 2;
		g.text(font, "Running: " + RendererManager.activeDescription(), x, y, UiTheme.MUTED, false);
		y += 11;
		g.text(font, "Device: " + Platform.describe(), x, y, UiTheme.MUTED, false);
		y += 11;
		if (RendererManager.needsRestart()) {
			g.text(font, "Restart the game to switch renderer.", x, y, 0xFFFFC34D, false);
			y += 11;
		}
		if (Platform.isMobile() && current == RendererManager.Mode.VULKAN) {
			g.text(font, "Vulkan on phones depends on your launcher/driver.", x, y, 0xFFFF7070, false);
			y += 11;
		}
		g.text(font, "Auto = Vulkan on PC, OpenGL on mobile, OpenGL fallback.", x, y, UiTheme.MUTED, false);
		y += 18;

		g.text(font, "FPS Boost Presets", x, y + 2, UiTheme.TEXT, true);
		y += 14;
		FpsPresets.Preset[] presets = FpsPresets.Preset.values();
		bw = (w - gap * (presets.length - 1)) / presets.length;
		for (int i = 0; i < presets.length; i++) {
			FpsPresets.Preset p = presets[i];
			int bx = x + i * (bw + gap);
			UiTheme.button(g, font, p.label, bx, y, bw, rh - 4, UiTheme.inside(mx, my, bx, y, bw, rh - 4), false);
			hit(bx, y, bw, rh - 4, top, bottom, () -> {
				FpsPresets.apply(p);
				MonolithClient.toast("Applied " + p.label + " preset");
			});
		}
		y += rh + 2;
		for (FpsPresets.Preset p : presets) {
			g.text(font, p.label + ": " + p.description, x, y, UiTheme.MUTED, false);
			y += 11;
		}
		y += 8;

		g.text(font, "Accent Colour", x, y + 2, UiTheme.TEXT, true);
		y += 14;
		int[] colors = {0x8A5CFF, 0x3D8BFF, 0x00C2A8, 0x4CD964, 0xFFB020, 0xFF4D6D, 0xFFFFFF};
		int sw = rh - 6;
		for (int i = 0; i < colors.length; i++) {
			int c = colors[i];
			int bx = x + i * (sw + 4);
			g.fill(bx, y, bx + sw, y + sw, 0xFF000000 | c);
			if (MonolithClient.accent() == c) g.outline(bx - 1, y - 1, sw + 2, sw + 2, 0xFFFFFFFF);
			hit(bx, y, sw, sw, top, bottom, () -> MonolithClient.setAccent(c));
		}
		y += sw + 6;
		return y;
	}

	private void clampScroll() {
		scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - viewHeight)));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		dragScrolling = true;
		dragMoved = false;
		dragStartY = event.y();
		dragStartScroll = scroll;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		// Touch-style drag scrolling (also works with a mouse).
		if (dragScrolling && Math.abs(event.y() - dragStartY) > 4) {
			dragMoved = true;
			scroll = dragStartScroll - (event.y() - dragStartY);
			clampScroll();
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean wasDrag = dragMoved;
		dragScrolling = false;
		dragMoved = false;
		if (wasDrag) return true;
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (UiTheme.inside(event.x(), event.y(), h.x, h.y, h.w, h.h)) {
				h.action.run();
				return true;
			}
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scroll -= scrollY * 20;
		clampScroll();
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		ModuleManager.save();
		minecraft.gui.setScreen(parent);
	}
}
