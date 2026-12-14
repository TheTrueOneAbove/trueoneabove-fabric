package dev.monolith.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.monolith.MonolithClient;
import dev.monolith.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Monochrome icon for each module (white shapes on transparent, 128x128 source PNGs).
 * Like the rounded corners, each icon is shrunk on the CPU to the exact number of real
 * pixels it is drawn at (area-averaged, so edges stay smooth) and blitted 1:1. That keeps
 * icons sharp at every GUI scale with no texture-filtering artifacts. Tinted when drawn.
 */
public final class ModuleIcons {
	private static final Map<String, float[]> SOURCE = new HashMap<>();
	private static final Map<String, Identifier> SCALED = new HashMap<>();
	private static final Map<String, Integer> SCALED_SIZE = new HashMap<>();
	private static final float[] MISSING = new float[0];
	private static int srcSize;

	private ModuleIcons() {}

	/** Alpha of the source icon, or MISSING. */
	private static float[] source(String id) {
		return SOURCE.computeIfAbsent(id, k -> {
			Identifier tex = Identifier.fromNamespaceAndPath("monolith", "textures/gui/module/" + k + ".png");
			var res = Minecraft.getInstance().getResourceManager().getResource(tex);
			if (res.isEmpty()) return MISSING;
			try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
				int n = img.getWidth();
				srcSize = n;
				float[] a = new float[n * n];
				for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) a[x + y * n] = ((img.getPixel(x, y) >>> 24) & 0xFF) / 255f;
				return a;
			} catch (Exception e) {
				MonolithClient.LOGGER.warn("[Monolith] Couldn't read icon {}", tex, e);
				return MISSING;
			}
		});
	}

	private static Identifier scaled(String id, float[] src, int px) {
		Integer have = SCALED_SIZE.get(id);
		Identifier tex = SCALED.get(id);
		if (have != null && have == px && tex != null) return tex;
		if (tex != null) Minecraft.getInstance().getTextureManager().release(tex);

		int n = (int) Math.round(Math.sqrt(src.length));
		NativeImage img = new NativeImage(px, px, true);
		float step = n / (float) px;
		for (int y = 0; y < px; y++) {
			float sy0 = y * step, sy1 = sy0 + step;
			for (int x = 0; x < px; x++) {
				float sx0 = x * step, sx1 = sx0 + step;
				float sum = 0;
				for (int yy = (int) sy0; yy < Math.min(n, (int) Math.ceil(sy1)); yy++) {
					float wy = Math.min(sy1, yy + 1) - Math.max(sy0, yy);
					for (int xx = (int) sx0; xx < Math.min(n, (int) Math.ceil(sx1)); xx++) {
						float wx = Math.min(sx1, xx + 1) - Math.max(sx0, xx);
						sum += src[xx + yy * n] * wx * wy;
					}
				}
				int a = Math.min(255, Math.round(sum / (step * step) * 255f));
				img.setPixel(x, y, (a << 24) | 0xFFFFFF);
			}
		}
		tex = Identifier.fromNamespaceAndPath("monolith", "dynamic/icon/" + id);
		Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(() -> "monolith icon " + id, img));
		SCALED.put(id, tex);
		SCALED_SIZE.put(id, px);
		return tex;
	}

	/** Draws the icon centred on (cx, cy), size in GUI units. Returns false if the module has no icon. */
	public static boolean draw(GuiGraphicsExtractor g, Module m, float cx, float cy, float size, int color) {
		float[] src = source(m.id);
		if (src == MISSING) return false;
		if (((color >>> 24) & 0xFF) < 4) return true;
		float s = Minecraft.getInstance().getWindow().getGuiScale();
		// Even pixel sizes only, so a 1px hover change doesn't rebuild every frame of the animation.
		int px = Math.max(8, Math.round(size * s / 2f) * 2);
		Identifier tex = scaled(m.id, src, px);
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		int x0 = Math.round(cx * s - px / 2f), y0 = Math.round(cy * s - px / 2f);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y0, 0, 0, px, px, px, px, px, px, color);
		g.pose().popMatrix();
		return true;
	}
}
