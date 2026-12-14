package dev.monolith.gui;

import com.mojang.blaze3d.platform.InputConstants;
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
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;

/**
 * The main Monolith menu (Right Shift, or the Monolith button on the title and pause screens).
 * Layout follows OneConfig's design language: a glass window with a sidebar (wordmark, search,
 * sectioned navigation) and a grid of module cards whose footer is the on/off switch.
 * Everything is monochrome and drawn by hand with eased animations; hit regions are recorded
 * while drawing, so mouse and touch behave the same.
 */
public class ClickGuiScreen extends Screen {
	private enum Tab {
		HUD("HUD", "On-screen info you can drag around", Category.HUD),
		VISUAL("Visual", "Motion blur, crosshair and more", Category.VISUAL),
		PERFORMANCE("Performance", "Squeeze out more FPS", Category.PERFORMANCE),
		UTILITY("Utility", "Handy quality-of-life tools", Category.UTILITY),
		GRAPHICS("Graphics", "Renderer and FPS presets", null);

		final String title, subtitle;
		final @Nullable Category category;

		Tab(String title, String subtitle, @Nullable Category category) {
			this.title = title;
			this.subtitle = subtitle;
			this.category = category;
		}
	}

	/** A clickable region. If drag is set it's a slider that reacts to press and drag (x in GUI units). */
	private record Hit(float x, float y, float w, float h, @Nullable Runnable click, @Nullable DoubleConsumer drag, String key) {
	}

	private static Tab tab = Tab.HUD;
	private static final float SIDE = 132;

	private final @Nullable Screen parent;
	private final Widgets w = new Widgets();
	private final List<Hit> hits = new ArrayList<>();

	private final Anim open = new Anim(0f, 12f);
	private final Anim navY = new Anim(-1f, 16f);
	private final Anim content = new Anim(0f, 12f);
	private final Anim page = new Anim(0f, 14f);
	private final Anim scroll = new Anim(0f, 18f);
	private boolean closing;

	private @Nullable Module settingsFor;
	private @Nullable Module lastSettingsFor;
	private String query = "";
	private boolean searchFocused;

	private float contentHeight, viewHeight;
	private boolean pressed, dragMoved;
	private double pressY, pressScroll, lastDragY;
	private long lastDragTime;
	private double flickVelocity;
	private @Nullable Hit activeSlider;

	public ClickGuiScreen(@Nullable Screen parent) {
		super(Component.literal("Monolith Client"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		// SDL3 only delivers typed characters while text input is on. On phones that also
		// raises the on-screen keyboard, so there it waits until the search box is tapped.
		if (!Platform.isMobile()) minecraft.textInputManager().startTextInput(this);
	}

	@Override
	public void removed() {
		minecraft.textInputManager().stopTextInput(this);
	}

	private void focusSearch(boolean focus) {
		if (searchFocused == focus) return;
		searchFocused = focus;
		if (Platform.isMobile()) {
			if (focus) minecraft.textInputManager().startTextInput(this);
			else minecraft.textInputManager().stopTextInput(this);
		}
	}

	// ------------------------------------------------------------------ layout

	private float panelW() { return Math.min(UiTheme.touch() ? 600 : 560, width - 16); }
	private float panelH() { return Math.min(UiTheme.touch() ? 340 : 320, height - 16); }
	private float panelX() { return (width - panelW()) / 2f; }
	private float panelY() { return (height - panelH()) / 2f; }

	// ------------------------------------------------------------------ render

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (minecraft.level == null) {
			super.extractBackground(g, mouseX, mouseY, a);
			return;
		}
		float o = open.get();
		extractBlurredBackground(g);
		g.fill(0, 0, width, height, Draw.withAlpha(0x000000, Math.round(120 * o)));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		hits.clear();
		float o = open.to(closing ? 0f : 1f);
		if (closing && o < 0.03f) {
			minecraft.gui.setScreen(parent);
			return;
		}

		float px = panelX(), py = panelY(), pw = panelW(), ph = panelH();
		float scale = 0.96f + 0.04f * o;
		float cx = px + pw / 2, cy = py + ph / 2;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(scale, scale);
		g.pose().translate(-cx, -cy + (1 - o) * 8);

		// Window: glass body, darker sidebar, hairline divider.
		Draw.card(g, px, py, pw, ph, UiTheme.R_WINDOW, Draw.alpha(UiTheme.WINDOW, o * 0.97f), Draw.alpha(UiTheme.BORDER, o));
		float hp = 1f / minecraft.getWindow().getGuiScale();
		Draw.rect(g, px + hp, py + hp, SIDE, ph - 2 * hp, UiTheme.R_WINDOW - hp, Draw.alpha(UiTheme.SIDEBAR, o * 0.97f));
		Draw.rect(g, px + SIDE, py + hp, hp, ph - 2 * hp, 0, Draw.alpha(UiTheme.BORDER, o));

		drawSidebar(g, px, py, ph, mouseX, mouseY, o);
		drawContent(g, px + SIDE + 16, py, pw - SIDE - 32, ph, mouseX, mouseY, o);

		g.pose().popMatrix();
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	// ------------------------------------------------------------------ sidebar

	private void drawSidebar(GuiGraphicsExtractor g, float px, float py, float ph, int mx, int my, float o) {
		boolean compact = ph < 280;
		float lx = px + 14, ly = py + (compact ? 11 : 15);
		// Wordmark: white tile with a black M, name and version.
		Draw.rect(g, lx, ly, 18, 18, 5, Draw.alpha(UiTheme.ON, o));
		Draw.centered(g, Draw.bold("M"), lx + 9, ly + 5, Draw.alpha(UiTheme.ON_TEXT, o));
		Draw.text(g, Draw.bold("Monolith"), lx + 25, ly + 1, Draw.alpha(UiTheme.TEXT, o));
		Draw.text(g, Draw.ui("Client  " + MonolithClient.VERSION), lx + 25, ly + 11, Draw.alpha(UiTheme.FAINT, o));

		// Search field
		float sx = px + 10, sy = ly + (compact ? 27 : 31), sw = SIDE - 20, sh = UiTheme.touch() ? 22 : compact ? 16 : 18;
		boolean hs = Draw.inside(mx, my, sx, sy, sw, sh);
		float focus = w.anim("searchFocus", 0).to(searchFocused || !query.isEmpty());
		float hv = w.hover("search", hs);
		Draw.card(g, sx, sy, sw, sh, UiTheme.R_CONTROL, Draw.alpha(UiTheme.FIELD, o),
			Draw.alpha(Draw.lerp(UiTheme.BORDER, UiTheme.BORDER_HI, Math.max(hv, focus)), o));
		float ix = sx + 9, iy = sy + sh / 2f - 0.5f;
		Draw.circle(g, ix, iy, 3.2f, Draw.alpha(UiTheme.MUTED, o));
		Draw.circle(g, ix, iy, 2.1f, Draw.alpha(UiTheme.FIELD, o));
		line(g, ix + 2.6f, iy + 2.6f, 2.6f, (float) Math.PI / 4, 1.1f, Draw.alpha(UiTheme.MUTED, o));
		float tx = sx + 17, ty = sy + (sh - 9) / 2f + 1;
		if (query.isEmpty()) {
			Draw.text(g, Draw.ui("Search"), tx, ty, Draw.alpha(UiTheme.FAINT, o));
		} else {
			Component q = Draw.fit(query, (int) (sw - 26), false);
			Draw.text(g, q, tx, ty, Draw.alpha(UiTheme.TEXT, o));
			tx += Draw.width(q);
		}
		if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
			Draw.rect(g, tx + 1, sy + 4, 1, sh - 8, 0, Draw.alpha(UiTheme.TEXT, o));
		}
		hits.add(new Hit(sx, sy, sw, sh, () -> focusSearch(true), null, ""));

		// Navigation
		float rh = UiTheme.touch() ? 22 : compact ? 16 : 19;
		float sectionGap = compact ? 11 : 13;
		float y = sy + sh + (compact ? 10 : 16);
		Draw.text(g, Draw.bold("MODULES"), px + 14, y, Draw.alpha(UiTheme.FAINT, o));
		y += sectionGap;
		float[] rowY = new float[Tab.values().length];
		for (Tab t : Tab.values()) {
			if (t == Tab.GRAPHICS) {
				y += compact ? 5 : 8;
				Draw.text(g, Draw.bold("CLIENT"), px + 14, y, Draw.alpha(UiTheme.FAINT, o));
				y += sectionGap;
			}
			rowY[t.ordinal()] = y;
			y += rh + (compact ? 1 : 2);
		}
		float hudEditorY = y;

		// Sliding selection pill (white, like OneConfig's accent-filled entry).
		boolean searching = !query.isEmpty();
		float selY = rowY[tab.ordinal()];
		if (navY.target() < 0) navY.snap(selY);
		float iyPill = navY.to(selY);
		float selA = w.anim("navSel", 1).to(!searching);
		Draw.rect(g, px + 8, iyPill, SIDE - 16, rh, UiTheme.R_CONTROL, Draw.alpha(UiTheme.ON, o * selA));

		for (Tab t : Tab.values()) {
			float ty2 = rowY[t.ordinal()];
			boolean sel = t == tab && !searching;
			boolean hov = Draw.inside(mx, my, px + 8, ty2, SIDE - 16, rh);
			float h = w.hover("nav" + t, hov && !sel);
			if (h > 0.01f) Draw.rect(g, px + 8, ty2, SIDE - 16, rh, UiTheme.R_CONTROL, Draw.alpha(0x0FFFFFFF, o * h));
			float s = w.anim("navT" + t, sel ? 1 : 0).to(sel);
			int col = Draw.lerp(Draw.lerp(UiTheme.MUTED, UiTheme.TEXT, h), UiTheme.ON_TEXT, s);
			float textY = ty2 + (rh - 9) / 2f + 1;
			Draw.text(g, Draw.ui(t.title), px + 16, textY, Draw.alpha(col, o));
			if (t.category != null) {
				int on = 0, all = 0;
				for (Module m : ModuleManager.MODULES) if (m.category == t.category) { all++; if (m.isEnabled()) on++; }
				Component c = Draw.ui(on + "/" + all);
				Draw.text(g, c, px + SIDE - 16 - Draw.width(c), textY, Draw.alpha(Draw.lerp(UiTheme.FAINT, 0xFF6A6A70, s), o));
			}
			hits.add(new Hit(px + 8, ty2, SIDE - 16, rh, () -> selectTab(t), null, ""));
		}
		// HUD editor entry
		boolean hovEd = Draw.inside(mx, my, px + 8, hudEditorY, SIDE - 16, rh);
		float he = w.hover("navEd", hovEd);
		if (he > 0.01f) Draw.rect(g, px + 8, hudEditorY, SIDE - 16, rh, UiTheme.R_CONTROL, Draw.alpha(0x0FFFFFFF, o * he));
		Draw.text(g, Draw.ui("Edit HUD Layout"), px + 16, hudEditorY + (rh - 9) / 2f + 1, Draw.alpha(Draw.lerp(UiTheme.MUTED, UiTheme.TEXT, he), o));
		chevron(g, px + SIDE - 20, hudEditorY + rh / 2f, false, Draw.alpha(Draw.lerp(UiTheme.FAINT, UiTheme.TEXT, he), o));
		hits.add(new Hit(px + 8, hudEditorY, SIDE - 16, rh, () -> minecraft.gui.setScreen(new HudEditorScreen(this)), null, ""));

		// Status at the bottom: renderer and live FPS (only when there's room).
		String api = RendererManager.activeShortName();
		float by = py + ph - (compact ? 17 : 22);
		if (by - 8 < hudEditorY + rh + 2) return;
		Draw.rect(g, px + 10, by - 8, SIDE - 20, 1f / minecraft.getWindow().getGuiScale(), 0, Draw.alpha(UiTheme.BORDER, o));
		Draw.circle(g, px + 17, by + 4.5f, 2.5f, Draw.alpha(UiTheme.ON, o));
		Draw.text(g, Draw.ui(api == null ? "Starting" : api), px + 25, by + 1, Draw.alpha(UiTheme.MUTED, o));
		Component fps = Draw.bold(minecraft.getFps() + " FPS");
		Draw.text(g, fps, px + SIDE - 12 - Draw.width(fps), by + 1, Draw.alpha(UiTheme.TEXT, o));
	}

	private void selectTab(Tab t) {
		focusSearch(false);
		boolean wasSearching = !query.isEmpty();
		query = "";
		if (t == tab && settingsFor == null && !wasSearching) return;
		tab = t;
		settingsFor = null;
		scroll.snap(0);
		content.snap(0);
	}

	// ------------------------------------------------------------------ content

	private void drawContent(GuiGraphicsExtractor g, float x, float py, float cw, float ph, int mx, int my, float o) {
		float c = content.to(1f);
		float pg = page.to(settingsFor != null ? 1f : 0f);
		if (settingsFor != null) lastSettingsFor = settingsFor;

		float top = py + (ph < 280 ? 46 : 52), bottom = py + ph - 10;
		viewHeight = bottom - top;
		boolean searching = !query.isEmpty();

		// Header (cross-fades between page title and settings title)
		float headerY = py + (ph < 280 ? 12 : 16);
		String title = searching ? "Search" : tab.title;
		String subtitle = searching ? "Results for \"" + query + "\"" : tab.subtitle;
		g.pose().pushMatrix();
		g.pose().translate(x - pg * 20, headerY);
		g.pose().scale(1.3f, 1.3f);
		Draw.text(g, Draw.bold(title), 0, 0, Draw.alpha(UiTheme.TEXT, o * (1 - pg)));
		g.pose().popMatrix();
		Draw.text(g, Draw.fit(subtitle, (int) cw - 40, false), x - pg * 20, headerY + 15, Draw.alpha(UiTheme.MUTED, o * (1 - pg)));
		if (lastSettingsFor != null && pg > 0.01f) {
			float hx = x + (1 - pg) * 20;
			boolean hb = Draw.inside(mx, my, hx, headerY, 22, 22);
			float hv = w.hover("back", hb);
			Draw.card(g, hx, headerY, 22, 22, UiTheme.R_CONTROL, Draw.alpha(Draw.lerp(UiTheme.CARD, UiTheme.CARD_HOVER, hv), o * pg),
				Draw.alpha(Draw.lerp(UiTheme.BORDER, UiTheme.BORDER_HI, hv), o * pg));
			chevron(g, hx + 11, headerY + 11, true, Draw.alpha(UiTheme.TEXT, o * pg));
			Draw.text(g, Draw.bold(lastSettingsFor.name), hx + 30, headerY + 2, Draw.alpha(UiTheme.TEXT, o * pg));
			Draw.text(g, Draw.fit(lastSettingsFor.description, (int) (cw - 60), false), hx + 30, headerY + 12, Draw.alpha(UiTheme.MUTED, o * pg));
			if (settingsFor != null) hits.add(new Hit(hx, headerY, 22, 22, () -> settingsFor = null, null, ""));
		}

		// Close button
		float bx = x + cw - 20, byy = headerY;
		boolean hc = Draw.inside(mx, my, bx, byy, 20, 20);
		float hcv = w.hover("close", hc);
		if (hcv > 0.01f) Draw.rect(g, bx, byy, 20, 20, UiTheme.R_CONTROL, Draw.alpha(0x14FFFFFF, o * hcv));
		int xc = Draw.alpha(Draw.lerp(UiTheme.MUTED, UiTheme.TEXT, hcv), o);
		line(g, bx + 10, byy + 10, 9, (float) Math.PI / 4, 1.2f, xc);
		line(g, bx + 10, byy + 10, 9, (float) -Math.PI / 4, 1.2f, xc);
		hits.add(new Hit(bx, byy, 20, 20, this::onClose, null, ""));

		// Scrolling body
		g.enableScissor(Math.round(x - 6), Math.round(top), Math.round(x + cw + 6), Math.round(bottom));
		float sc = scroll.get();
		float ofs = (1 - c) * 8;
		float y = top + 2 - sc + ofs;
		float end;
		if (pg < 0.999f) {
			float shift = -pg * cw * 0.3f;
			float alpha = o * c * (1 - pg);
			boolean interactive = settingsFor == null;
			if (searching) end = drawModules(g, search(), x + shift, y, cw, mx, my, top, bottom, alpha, interactive);
			else if (tab == Tab.GRAPHICS) end = drawGraphics(g, x + shift, y, cw, mx, my, top, bottom, alpha, interactive);
			else end = drawModules(g, byCategory(tab.category), x + shift, y, cw, mx, my, top, bottom, alpha, interactive);
		} else {
			end = y;
		}
		if (pg > 0.001f && lastSettingsFor != null) {
			float shift = (1 - pg) * cw * 0.3f;
			float end2 = drawSettings(g, lastSettingsFor, x + shift, top + 2 - sc, cw, mx, my, top, bottom, o * pg, settingsFor != null);
			if (settingsFor != null) end = end2;
		}
		g.disableScissor();

		contentHeight = end + sc - ofs - top + 6;
		clampScroll();

		// Scrollbar
		if (contentHeight > viewHeight + 1) {
			float barH = Math.max(18, viewHeight * viewHeight / contentHeight);
			float barY = top + (viewHeight - barH) * (sc / (contentHeight - viewHeight));
			Draw.rect(g, x + cw + 9, barY, 2.5f, barH, 1.25f, Draw.alpha(0x38FFFFFF, o));
		}
	}

	private static List<Module> byCategory(@Nullable Category cat) {
		List<Module> list = new ArrayList<>();
		for (Module m : ModuleManager.MODULES) if (m.category == cat) list.add(m);
		return list;
	}

	private List<Module> search() {
		String q = query.toLowerCase(Locale.ROOT).trim();
		List<Module> list = new ArrayList<>();
		for (Module m : ModuleManager.MODULES) {
			if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)
				|| m.category.name().toLowerCase(Locale.ROOT).contains(q)) list.add(m);
		}
		return list;
	}

	/** Adds a hit region clipped to the visible scroll area. */
	private void hit(float x, float y, float hw, float hh, float top, float bottom, @Nullable Runnable click, @Nullable DoubleConsumer drag, String key) {
		float y0 = Math.max(y, top), y1 = Math.min(y + hh, bottom);
		if (y1 > y0) hits.add(new Hit(x, y0, hw, y1 - y0, click, drag, key));
	}

	private float drawModules(GuiGraphicsExtractor g, List<Module> list, float x, float y, float cw, int mx, int my,
	                          float top, float bottom, float alpha, boolean interactive) {
		if (list.isEmpty()) {
			Draw.centered(g, Draw.ui("Nothing matches \"" + query + "\""), x + cw / 2, y + 40, Draw.alpha(UiTheme.MUTED, alpha));
			return y + 80;
		}
		float gap = 8;
		int cols = Math.max(2, (int) ((cw + gap) / (112 + gap)));
		float cardW = (cw - gap * (cols - 1)) / cols;
		float cardH = UiTheme.touch() ? 96 : viewHeight < 200 ? 76 : 86;
		for (int i = 0; i < list.size(); i++) {
			float cx = x + (i % cols) * (cardW + gap);
			float cy = y + (i / cols) * (cardH + gap);
			if (cy > bottom || cy + cardH < top) continue;
			drawModuleCard(g, list.get(i), cx, cy, cardW, cardH, mx, my, top, bottom, alpha, interactive);
		}
		int rows = (list.size() + cols - 1) / cols;
		return y + rows * (cardH + gap) - gap;
	}

	private void drawModuleCard(GuiGraphicsExtractor g, Module m, float x, float y, float cw, float ch, int mx, int my,
	                            float top, float bottom, float alpha, boolean interactive) {
		boolean visible = my >= top && my < bottom;
		boolean hov = interactive && visible && Draw.inside(mx, my, x, y, cw, ch);
		float hv = w.hover("card" + m.id, hov);
		float on = w.anim("on" + m.id, m.isEnabled() ? 1 : 0).to(m.isEnabled());

		int border = Draw.lerp(Draw.lerp(UiTheme.BORDER, UiTheme.BORDER_HI, hv), 0xFF5A5A62, on * 0.6f);
		Draw.card(g, x, y, cw, ch, UiTheme.R_CARD, Draw.alpha(Draw.lerp(UiTheme.CARD, UiTheme.CARD_HOVER, hv), alpha), Draw.alpha(border, alpha));

		float footer = UiTheme.touch() ? 24 : 20, inset = 4;
		float iconH = ch - footer - inset;
		// Icon on a flat tile; brightens when the module is on, grows a touch on hover.
		float icx = x + cw / 2, icy = y + iconH / 2 + 3;
		float baseTile = UiTheme.touch() ? 44 : 40;
		float tile = baseTile + hv * 2;
		Draw.card(g, icx - tile / 2, icy - tile / 2, tile, tile, 10,
			Draw.alpha(Draw.lerp(0xFF1C1C20, 0xFF26262B, Math.max(hv, on * 0.6f)), alpha),
			Draw.alpha(Draw.lerp(UiTheme.BORDER_HI, 0xFF6E6E76, on), alpha));
		int iconColor = Draw.alpha(Draw.lerp(Draw.lerp(0xFF66666D, 0xFF9A9AA1, hv), 0xFFFFFFFF, on), alpha);
		if (!ModuleIcons.draw(g, m, icx, icy, baseTile * 0.62f, iconColor)) {
			Component icon = Draw.bold(m.icon);
			Draw.centered(g, icon, icx, icy - 4, iconColor);
		}

		// Settings dots, top-right.
		if (!m.settings.isEmpty()) {
			float dx = x + cw - 18, dy = y + 6;
			boolean hd = hov && Draw.inside(mx, my, dx - 2, dy - 2, 16, 12);
			float hdv = w.hover("dots" + m.id, hd);
			if (hdv > 0.01f) Draw.rect(g, dx - 2, dy - 2, 16, 12, 4, Draw.alpha(0x18FFFFFF, alpha * hdv));
			for (int d = 0; d < 3; d++) Draw.circle(g, dx + 2.5f + d * 4, dy + 4, 1f, Draw.alpha(Draw.lerp(UiTheme.FAINT, UiTheme.TEXT, Math.max(hv * 0.6f, hdv)), alpha));
		}

		// Footer = the toggle. White when on, faint when off.
		float fx = x + inset, fy = y + ch - footer - inset, fw = cw - inset * 2;
		boolean hf = hov && Draw.inside(mx, my, fx, fy, fw, footer);
		float hfv = w.hover("foot" + m.id, hf);
		int fill = Draw.lerp(Draw.lerp(0x0DFFFFFF, 0x1CFFFFFF, hfv), Draw.lerp(UiTheme.ON, 0xFFE4E4E7, hfv), on);
		Draw.rect(g, fx, fy, fw, footer, UiTheme.R_CARD - inset + 1, Draw.alpha(fill, alpha));
		Draw.centered(g, Draw.fit(m.name, (int) fw - 10, true), fx + fw / 2, fy + (footer - 9) / 2f + 1,
			Draw.alpha(Draw.lerp(UiTheme.TEXT, UiTheme.ON_TEXT, on), alpha));

		if (interactive) {
			Runnable toggle = () -> { m.toggle(); ModuleManager.save(); };
			hit(x, y, cw, ch, top, bottom, m.settings.isEmpty() ? toggle : () -> openSettings(m), null, "");
			hit(fx, fy, fw, footer, top, bottom, toggle, null, "");
		}
	}

	private void openSettings(Module m) {
		settingsFor = m;
		focusSearch(false);
		scroll.snap(0);
	}

	private float drawSettings(GuiGraphicsExtractor g, Module m, float x, float y, float cw, int mx, int my, float top, float bottom, float alpha, boolean interactive) {
		float rh = UiTheme.touch() ? 34 : 30;
		y = settingRowToggle(g, "enable" + m.id, "Enabled", m.isEnabled(), x, y, cw, rh, mx, my, top, bottom, alpha, interactive,
			() -> { m.toggle(); ModuleManager.save(); });
		if (!m.settings.isEmpty()) {
			y += 6;
			Draw.text(g, Draw.bold("OPTIONS"), x + 2, y, Draw.alpha(UiTheme.FAINT, alpha));
			y += 14;
		}
		for (Setting s : m.settings) {
			if (s.isBoolean()) {
				y = settingRowToggle(g, m.id + s.id, s.name, s.on(), x, y, cw, rh, mx, my, top, bottom, alpha, interactive,
					() -> { s.set(s.on() ? 0 : 1); ModuleManager.save(); });
			} else {
				y = settingRowSlider(g, m.id + s.id, s, x, y, cw, rh, mx, my, top, bottom, alpha, interactive);
			}
		}
		return y;
	}

	private float settingRowToggle(GuiGraphicsExtractor g, String key, String label, boolean on, float x, float y, float cw, float rh,
	                               int mx, int my, float top, float bottom, float alpha, boolean interactive, Runnable click) {
		boolean hov = interactive && my >= top && my < bottom && Draw.inside(mx, my, x, y, cw, rh);
		float hv = w.hover("row" + key, hov);
		Draw.card(g, x, y, cw, rh, UiTheme.R_CARD, Draw.alpha(Draw.lerp(UiTheme.CARD, UiTheme.CARD_HOVER, hv), alpha),
			Draw.alpha(Draw.lerp(UiTheme.BORDER, UiTheme.BORDER_HI, hv), alpha));
		Draw.text(g, Draw.ui(label), x + 12, y + (rh - 9) / 2f + 1, Draw.alpha(UiTheme.TEXT, alpha));
		w.toggle(g, key, x + cw - 32, y + (rh - 11) / 2f, on, alpha);
		if (interactive) hit(x, y, cw, rh, top, bottom, click, null, "");
		return y + rh + 5;
	}

	private float settingRowSlider(GuiGraphicsExtractor g, String key, Setting s, float x, float y, float cw, float rh,
	                               int mx, int my, float top, float bottom, float alpha, boolean interactive) {
		Draw.card(g, x, y, cw, rh, UiTheme.R_CARD, Draw.alpha(UiTheme.CARD, alpha), Draw.alpha(UiTheme.BORDER, alpha));
		Draw.text(g, Draw.ui(s.name), x + 12, y + (rh - 9) / 2f + 1, Draw.alpha(UiTheme.TEXT, alpha));
		// Value in a small pill on the right.
		Component val = Draw.bold(s.display());
		float vw = Math.max(30, Draw.width(val) + 12);
		float vx = x + cw - 10 - vw;
		Draw.rect(g, vx, y + (rh - 16) / 2f, vw, 16, 5, Draw.alpha(UiTheme.FIELD, alpha));
		Draw.centered(g, val, vx + vw / 2, y + (rh - 9) / 2f + 1, Draw.alpha(UiTheme.TEXT, alpha));

		float sx = x + cw * 0.42f, sw = vx - 14 - sx, sy = y + rh / 2f;
		double v01 = (s.get() - s.min) / (s.max - s.min);
		boolean hov = interactive && Draw.inside(mx, my, sx - 6, y, sw + 12, rh);
		boolean active = activeSlider != null && activeSlider.key.equals(key);
		w.slider(g, key, sx, sy, sw, (float) v01, active, hov, alpha);
		if (interactive) {
			hit(sx - 6, y, sw + 12, rh, top, bottom, null, mouseX -> {
				double t = Math.max(0, Math.min(1, (mouseX - sx) / sw));
				s.set(s.min + t * (s.max - s.min));
			}, key);
		}
		return y + rh + 5;
	}

	private float drawGraphics(GuiGraphicsExtractor g, float x, float y, float cw, int mx, int my, float top, float bottom, float alpha, boolean interactive) {
		float pad = 12;

		// --- Renderer card
		float rh = UiTheme.touch() ? 26 : 22;
		float cardH = 44 + rh + 50;
		boolean restart = RendererManager.needsRestart();
		boolean mobileVk = Platform.isMobile() && RendererManager.mode() == RendererManager.Mode.VULKAN;
		if (restart) cardH += 12;
		if (mobileVk) cardH += 12;
		Draw.card(g, x, y, cw, cardH, UiTheme.R_CARD, Draw.alpha(UiTheme.CARD, alpha), Draw.alpha(UiTheme.BORDER, alpha));
		float iy = y + pad;
		Draw.text(g, Draw.bold("Graphics API"), x + pad, iy, Draw.alpha(UiTheme.TEXT, alpha));
		Draw.text(g, Draw.ui("Vulkan or OpenGL. Applies after a restart."), x + pad, iy + 11, Draw.alpha(UiTheme.MUTED, alpha));
		iy += 28;

		// Segmented control with a sliding white thumb
		RendererManager.Mode[] modes = RendererManager.Mode.values();
		RendererManager.Mode current = RendererManager.mode();
		float segW = (cw - pad * 2) / modes.length;
		float sx = x + pad;
		Draw.card(g, sx, iy, cw - pad * 2, rh, UiTheme.R_CONTROL, Draw.alpha(UiTheme.FIELD, alpha), Draw.alpha(UiTheme.BORDER, alpha));
		float thumb = w.anim("seg", current.ordinal()).to(current.ordinal());
		Draw.rect(g, sx + 2 + thumb * segW, iy + 2, segW - 4, rh - 4, UiTheme.R_CONTROL - 1, Draw.alpha(UiTheme.ON, alpha));
		for (RendererManager.Mode mode : modes) {
			float bx = sx + mode.ordinal() * segW;
			boolean hov = interactive && Draw.inside(mx, my, bx, iy, segW, rh);
			float hv = w.hover("seg" + mode, hov && mode != current);
			float sel = w.anim("segT" + mode, mode == current ? 1 : 0).to(mode == current);
			int col = Draw.lerp(Draw.lerp(UiTheme.MUTED, UiTheme.TEXT, hv), UiTheme.ON_TEXT, sel);
			String label = mode.label.replace(" (Smart)", "").replace("Vanilla Default", "Vanilla");
			Draw.centered(g, mode == current ? Draw.bold(label) : Draw.ui(label), bx + segW / 2, iy + (rh - 9) / 2f + 1, Draw.alpha(col, alpha));
			if (interactive) hit(bx, iy, segW, rh, top, bottom, () -> RendererManager.setMode(mode), null, "");
		}
		iy += rh + 10;
		Draw.text(g, Draw.ui("Running"), x + pad, iy, Draw.alpha(UiTheme.MUTED, alpha));
		Draw.text(g, Draw.fit(RendererManager.activeDescription(), (int) (cw - pad * 2 - 60), false), x + pad + 60, iy, Draw.alpha(UiTheme.TEXT, alpha));
		iy += 12;
		Draw.text(g, Draw.ui("Device"), x + pad, iy, Draw.alpha(UiTheme.MUTED, alpha));
		Draw.text(g, Draw.ui(Platform.describe()), x + pad + 60, iy, Draw.alpha(UiTheme.TEXT, alpha));
		iy += 12;
		Draw.text(g, Draw.ui("Auto picks Vulkan on PC and OpenGL on mobile, with fallback."), x + pad, iy, Draw.alpha(UiTheme.FAINT, alpha));
		iy += 12;
		if (restart) {
			Draw.text(g, Draw.ui("Restart the game to switch renderer."), x + pad, iy, Draw.alpha(UiTheme.WARN, alpha));
			iy += 12;
		}
		if (mobileVk) {
			Draw.text(g, Draw.ui("Vulkan on phones depends on your launcher's driver."), x + pad, iy, Draw.alpha(UiTheme.DANGER, alpha));
		}
		y += cardH + 14;

		// --- FPS presets
		Draw.text(g, Draw.bold("FPS PRESETS"), x + 2, y, Draw.alpha(UiTheme.FAINT, alpha));
		y += 14;
		FpsPresets.Preset[] presets = FpsPresets.Preset.values();
		float gap = 8, pw = (cw - gap * (presets.length - 1)) / presets.length, ph = 50;
		for (int i = 0; i < presets.length; i++) {
			FpsPresets.Preset p = presets[i];
			float bx = x + i * (pw + gap);
			boolean hov = interactive && my >= top && my < bottom && Draw.inside(mx, my, bx, y, pw, ph);
			float hv = w.hover("preset" + p, hov);
			float flash = w.anim("flash" + p, 0).to(0f);
			Draw.card(g, bx, y, pw, ph, UiTheme.R_CARD,
				Draw.alpha(Draw.lerp(Draw.lerp(UiTheme.CARD, UiTheme.CARD_HOVER, hv), UiTheme.ON, flash), alpha),
				Draw.alpha(Draw.lerp(UiTheme.BORDER, UiTheme.BORDER_HI, hv), alpha));
			Draw.text(g, Draw.bold(p.label), bx + 10, y + 11, Draw.alpha(Draw.lerp(UiTheme.TEXT, UiTheme.ON_TEXT, flash), alpha));
			Draw.text(g, Draw.fit(p.description, (int) pw - 20, false), bx + 10, y + 26, Draw.alpha(Draw.lerp(UiTheme.MUTED, UiTheme.ON_TEXT, flash), alpha));
			if (interactive) hit(bx, y, pw, ph, top, bottom, () -> {
				FpsPresets.apply(p);
				w.anim("flash" + p, 0).snap(1f);
				MonolithClient.toast("Applied " + p.label + " preset");
			}, null, "");
		}
		y += ph;
		return y;
	}

	// ------------------------------------------------------------------ shapes

	/** A short rounded line through (cx, cy) at the given angle. */
	private static void line(GuiGraphicsExtractor g, float cx, float cy, float len, float angle, float thick, int color) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(angle);
		Draw.rect(g, -len / 2, -thick / 2, len, thick, thick / 2, color);
		g.pose().popMatrix();
	}

	private static void chevron(GuiGraphicsExtractor g, float cx, float cy, boolean left, int color) {
		float d = left ? 1 : -1;
		float a = (float) Math.PI / 4;
		line(g, cx + d * -1f, cy - 2f, 5.5f, d * -a, 1.3f, color);
		line(g, cx + d * -1f, cy + 2f, 5.5f, d * a, 1.3f, color);
	}

	// ------------------------------------------------------------------ input

	private void clampScroll() {
		float max = Math.max(0, contentHeight - viewHeight);
		float t = scroll.target();
		if (t < 0 || t > max) scroll.to(Math.max(0, Math.min(max, t)));
	}

	private @Nullable Hit hitAt(double x, double y) {
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (Draw.inside(x, y, h.x, h.y, h.w, h.h)) return h;
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (closing || open.get() < 0.6f) return true;
		Hit h = hitAt(event.x(), event.y());
		if (h != null && h.drag != null) {
			activeSlider = h;
			h.drag.accept(event.x());
			return true;
		}
		pressed = true;
		dragMoved = false;
		pressY = lastDragY = event.y();
		pressScroll = scroll.target();
		lastDragTime = System.nanoTime();
		flickVelocity = 0;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (activeSlider != null) {
			activeSlider.drag.accept(event.x());
			return true;
		}
		if (pressed && (dragMoved || Math.abs(event.y() - pressY) > 4)) {
			dragMoved = true;
			float target = (float) (pressScroll - (event.y() - pressY));
			scroll.snap(target);
			long now = System.nanoTime();
			double dt = Math.max(1e-3, (now - lastDragTime) / 1e9);
			flickVelocity = flickVelocity * 0.6 + ((lastDragY - event.y()) / dt) * 0.4;
			lastDragY = event.y();
			lastDragTime = now;
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (activeSlider != null) {
			activeSlider = null;
			ModuleManager.save();
			return true;
		}
		boolean wasDrag = dragMoved;
		pressed = false;
		dragMoved = false;
		if (wasDrag) {
			// Touch flick: keep gliding in the swipe direction.
			scroll.to(scroll.target() + (float) (flickVelocity * 0.18));
			clampScroll();
			return true;
		}
		Hit h = hitAt(event.x(), event.y());
		boolean wasFocused = searchFocused;
		focusSearch(false);
		if (h != null && h.click != null) {
			h.click.run();
			return true;
		}
		if (wasFocused) return true;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scroll.to(scroll.target() - (float) scrollY * 30);
		clampScroll();
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		// Typing anywhere searches, like OneConfig.
		if (settingsFor != null || !event.isAllowedChatCharacter() || query.length() >= 24) return false;
		String s = event.codepointAsString();
		if (query.isEmpty() && s.isBlank()) return false;
		setQuery(query + s);
		focusSearch(true);
		return true;
	}

	private void setQuery(String q) {
		if (q.equals(query)) return;
		query = q;
		scroll.snap(0);
		content.snap(0.4f);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_BACKSPACE && !query.isEmpty() && settingsFor == null) {
			setQuery(query.substring(0, query.length() - 1));
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE) {
			// Escape backs out one level at a time: settings page, then search, then the menu.
			if (settingsFor != null) {
				settingsFor = null;
				return true;
			}
			if (!query.isEmpty() || searchFocused) {
				setQuery("");
				focusSearch(false);
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		if (closing) return;
		ModuleManager.save();
		closing = true;
	}
}
