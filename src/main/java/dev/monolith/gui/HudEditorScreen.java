package dev.monolith.gui;

import dev.monolith.module.ModuleManager;
import dev.monolith.module.hud.HudModule;
import dev.monolith.util.Platform;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Drag HUD elements around. Works with a mouse or touch. Snaps to edges and centre. */
public class HudEditorScreen extends Screen {
	private static final int SNAP = 4;
	private final @Nullable Screen parent;
	private @Nullable HudModule dragging;
	private double offX, offY;
	private int snapX = -1, snapY = -1;

	public HudEditorScreen(@Nullable Screen parent) {
		super(Component.literal("Edit HUD"));
		this.parent = parent;
	}

	private int btnW() { return Platform.isMobile() ? 80 : 64; }
	private int btnH() { return Platform.isMobile() ? 24 : 18; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(0, 0, width, height, 0x30000000);
		if (snapX >= 0) g.verticalLine(snapX, 0, height, UiTheme.accent());
		if (snapY >= 0) g.horizontalLine(0, width, snapY, UiTheme.accent());

		for (HudModule m : ModuleManager.HUD) {
			if (!m.isEnabled()) continue;
			m.render(g, true);
			boolean hover = m == dragging || UiTheme.inside(mouseX, mouseY, m.x, m.y, m.width(), m.height());
			g.outline(m.x - 1, m.y - 1, m.width() + 2, m.height() + 2, hover ? UiTheme.accent() : 0x80FFFFFF);
		}

		int cx = width / 2, cy = height / 2;
		g.centeredText(font, "Drag elements to move them", cx, cy - 30, UiTheme.TEXT);
		int bw = btnW(), bh = btnH();
		UiTheme.button(g, font, "Reset", cx - bw - 4, cy - 10, bw, bh, UiTheme.inside(mouseX, mouseY, cx - bw - 4, cy - 10, bw, bh), false);
		UiTheme.button(g, font, "Done", cx + 4, cy - 10, bw, bh, UiTheme.inside(mouseX, mouseY, cx + 4, cy - 10, bw, bh), true);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		int cx = width / 2, cy = height / 2, bw = btnW(), bh = btnH();
		if (UiTheme.inside(mx, my, cx - bw - 4, cy - 10, bw, bh)) {
			for (HudModule m : ModuleManager.HUD) m.resetPosition();
			ModuleManager.save();
			return true;
		}
		if (UiTheme.inside(mx, my, cx + 4, cy - 10, bw, bh)) {
			onClose();
			return true;
		}
		for (int i = ModuleManager.HUD.size() - 1; i >= 0; i--) {
			HudModule m = ModuleManager.HUD.get(i);
			if (m.isEnabled() && UiTheme.inside(mx, my, m.x, m.y, m.width(), m.height())) {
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
		int w = dragging.width(), h = dragging.height();
		snapX = snapY = -1;
		// Snap to screen edges and centre lines.
		if (Math.abs(nx) < SNAP) nx = 0;
		if (Math.abs(nx + w - width) < SNAP) nx = width - w;
		if (Math.abs(nx + w / 2 - width / 2) < SNAP) { nx = width / 2 - w / 2; snapX = width / 2; }
		if (Math.abs(ny) < SNAP) ny = 0;
		if (Math.abs(ny + h - height) < SNAP) ny = height - h;
		if (Math.abs(ny + h / 2 - height / 2) < SNAP) { ny = height / 2 - h / 2; snapY = height / 2; }
		dragging.x = nx;
		dragging.y = ny;
		dragging.clamp(width, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			snapX = snapY = -1;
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
