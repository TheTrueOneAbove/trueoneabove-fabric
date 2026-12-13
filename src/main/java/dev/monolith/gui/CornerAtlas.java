package dev.monolith.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * One small texture holding an anti-aliased quarter circle for every radius from
 * 1 to MAX real pixels, side by side. Drawn 1:1 with no scaling, so corners are
 * smooth on any GUI scale and cost a single quad each.
 */
public final class CornerAtlas {
	public static final int MAX = 64;
	public static final int WIDTH = MAX * (MAX + 1) / 2;
	private static final Identifier ID = Identifier.fromNamespaceAndPath("monolith", "dynamic/corners");
	private static boolean ready;

	private CornerAtlas() {}

	/** X offset of the radius-r corner inside the atlas. */
	public static int offset(int r) {
		return (r - 1) * r / 2;
	}

	public static Identifier get() {
		if (!ready) {
			NativeImage img = new NativeImage(WIDTH, MAX, true);
			int ss = 4; // 4x4 supersampling per pixel
			for (int r = 1; r <= MAX; r++) {
				int ox = offset(r);
				for (int py = 0; py < r; py++) {
					for (int px = 0; px < r; px++) {
						int inside = 0;
						for (int sy = 0; sy < ss; sy++) {
							for (int sx = 0; sx < ss; sx++) {
								// Circle centre is the bottom-right of this top-left corner tile.
								float dx = r - (px + (sx + 0.5f) / ss);
								float dy = r - (py + (sy + 0.5f) / ss);
								if (dx * dx + dy * dy <= r * r) inside++;
							}
						}
						int a = Math.round(255f * inside / (ss * ss));
						img.setPixel(ox + px, py, (a << 24) | 0xFFFFFF);
					}
				}
			}
			Minecraft.getInstance().getTextureManager().register(ID, new DynamicTexture(() -> "monolith corners", img));
			ready = true;
		}
		return ID;
	}
}
