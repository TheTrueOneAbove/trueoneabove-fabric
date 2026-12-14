package dev.monolith.gui;

import dev.monolith.module.ModuleManager;
import dev.monolith.module.hud.HudModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Drag HUD elements around with a mouse or a finger. Elements glide and snap to edges and centre. */
public class HudEditorScreen extends Screen {
	private static final int SNAP = 5;
	private final @Nullable Screen parent;
	private final Widgets w = new Widgets();
	private final Anim open = new Anim(0f, 12f);
	private final Anim guideX = new Anim(0f, 16f), guideY = new Anim(0f, 16f);
	private final Map<HudModule, float[]> shown = new HashMap<>();
	private @Nullable HudModule dragging;
	private double offX, offY;
	private boolean snapX, snapY;

	public HudEditorScreen(@Nullable Screen parent) {
		super(Component.literal("Edit HUD"));
		this.parent = parent;
	}

	private float btnW() { return UiTheme.touch() ? 84 : 70; }
	private float btnH() { return UiTheme.touch() ? 24 : 20; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (minecraft.level == null) super.extractBackground(g, mouseX, mouseY, a);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		float o = open.to(1f);
		g.fill(0, 0, width, height, Draw.withAlpha(0x000000, Math.round(110 * o)));

		// Centre guides (fade in while snapped)
		float gx = guideX.to(snapX), gy = guideY.to(snapY);
		if (gx > 0.01f) Draw.rect(g, width / 2f - 0.5f, 0, 1, height, 0, Draw.alpha(UiTheme.accent(), gx));
		if (gy > 0.01f) Draw.rect(g, 0, height / 2f - 0.5f, width, 1, 0, Draw.alpha(UiTheme.accent(), gy));

		for (HudModule m : ModuleManager.HUD) {
			if (!m.isEnabled()) continue;
			if (!m.isPlaced()) {
				// First frame decides the default spot (e.g. anchored to the right edge).
				m.render(g, true);
				shown.remove(m);
				continue;
			}
			// Draw at a smoothed position so snapping and resets glide instead of jumping.
			float[] pos = shown.computeIfAbsent(m, k -> new float[]{k.x, k.y});
			float k = m == dragging ? 0.6f : 0.25f;
			pos[0] += (m.x - pos[0]) * k;
			pos[1] += (m.y - pos[1]) * k;
			int realX = m.x, realY = m.y;
			m.x = Math.round(pos[0]);
			m.y = Math.round(pos[1]);
			m.render(g, true);
			boolean hov = m == dragging || Draw.inside(mouseX, mouseY, m.x, m.y, m.width(), m.height());
			float hv = w.hover("m" + m.id, hov);
			int outline = Draw.lerp(0x30FFFFFF, 0xE6FFFFFF, hv);
			outline(g, m.x - 2, m.y - 2, m.width() + 4, m.height() + 4, outline);
			m.x = realX;
			m.y = realY;
		}

		float cx = width / 2f, cy = height / 2f;
		float bw = btnW(), bh = btnH();
		float py = cy - 30 + (1 - o) * 8;
		Draw.card(g, cx - bw - 14, py - 6, bw * 2 + 28, bh + 34, UiTheme.R_WINDOW, Draw.alpha(UiTheme.WINDOW, o), Draw.alpha(UiTheme.BORDER, o));
		Draw.centered(g, Draw.ui("Drag elements to move them"), cx, py + 2, Draw.alpha(UiTheme.MUTED, o));
		float by = py + 16;
		w.button(g, "reset", Draw.ui("Reset"), cx - bw - 4, by, bw, bh, Draw.inside(mouseX, mouseY, cx - bw - 4, by, bw, bh), false, o);
		w.button(g, "done", Draw.ui("Done"), cx + 4, by, bw, bh, Draw.inside(mouseX, mouseY, cx + 4, by, bw, bh), true, o);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private static void outline(GuiGraphicsExtractor g, float x, float y, float w, float h, int color) {
		float t = 1f;
		Draw.rect(g, x, y, w, t, 0, color);
		Draw.rect(g, x, y + h - t, w, t, 0, color);
		Draw.rect(g, x, y + t, t, h - 2 * t, 0, color);
		Draw.rect(g, x + w - t, y + t, t, h - 2 * t, 0, color);
	}

	private float buttonsY() {
		return height / 2f - 30 + 16;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		float cx = width / 2f, bw = btnW(), bh = btnH(), by = buttonsY();
		if (Draw.inside(mx, my, cx - bw - 4, by, bw, bh)) {
			for (HudModule m : ModuleManager.HUD) m.resetPosition();
			ModuleManager.save();
			return true;
		}
		if (Draw.inside(mx, my, cx + 4, by, bw, bh)) {
			onClose();
			return true;
		}
		for (int i = ModuleManager.HUD.size() - 1; i >= 0; i--) {
			HudModule m = ModuleManager.HUD.get(i);
			if (m.isEnabled() && Draw.inside(mx, my, m.x, m.y, m.width(), m.height())) {
				dragging = m;
				offX = mx - m.x;
				offY = my - m.y;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(event, dx, dy);
		int nx = (int) Math.round(event.x() - offX);
		int ny = (int) Math.round(event.y() - offY);
		int mw = dragging.width(), mh = dragging.height();
		snapX = snapY = false;
		if (Math.abs(nx - 2) < SNAP) nx = 2;
		if (Math.abs(nx + mw - width + 2) < SNAP) nx = width - mw - 2;
		if (Math.abs(nx + mw / 2 - width / 2) < SNAP) { nx = width / 2 - mw / 2; snapX = true; }
		if (Math.abs(ny - 2) < SNAP) ny = 2;
		if (Math.abs(ny + mh - height + 2) < SNAP) ny = height - mh - 2;
		if (Math.abs(ny + mh / 2 - height / 2) < SNAP) { ny = height / 2 - mh / 2; snapY = true; }
		dragging.x = nx;
		dragging.y = ny;
		dragging.clamp(width, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			snapX = snapY = false;
			ModuleManager.save();
			return true;
		}
		return super.mouseReleased(event);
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
