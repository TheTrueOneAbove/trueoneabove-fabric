package dev.monolith.util;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Detects whether the game is running on a phone/tablet through an Android Java
 * launcher (DroidBridge, Pojav-style launchers, etc.) or on a normal PC.
 *
 * Override with the JVM flag -Dmonolith.platform=mobile or -Dmonolith.platform=pc
 * if auto-detection guesses wrong on your launcher.
 */
public final class Platform {
	private static final boolean MOBILE = detect();

	private Platform() {}

	public static boolean isMobile() {
		return MOBILE;
	}

	public static String describe() {
		return MOBILE ? "Mobile (Android / DroidBridge)" : "PC (" + System.getProperty("os.name", "?") + ")";
	}

	private static boolean detect() {
		String forced = System.getProperty("monolith.platform", "").trim().toLowerCase();
		if (forced.equals("mobile") || forced.equals("android")) return true;
		if (forced.equals("pc") || forced.equals("desktop")) return false;

		// Android processes always inherit these from zygote.
		if (System.getenv("ANDROID_ROOT") != null || System.getenv("ANDROID_DATA") != null) return true;
		// Common env vars set by Android Java launchers.
		for (String key : new String[]{"POJAV_RENDERER", "POJAV_NATIVEDIR", "DROIDBRIDGE", "DROIDBRIDGE_HOME", "LIBGL_ES"}) {
			if (System.getenv(key) != null) return true;
		}
		String vendor = (System.getProperty("java.vendor", "") + System.getProperty("java.vm.vendor", "")).toLowerCase();
		if (vendor.contains("android")) return true;
		try {
			return Files.exists(Path.of("/system/build.prop"));
		} catch (Throwable t) {
			return false;
		}
	}
}
