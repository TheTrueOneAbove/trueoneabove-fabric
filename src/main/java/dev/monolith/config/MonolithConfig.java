package dev.monolith.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.monolith.MonolithClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Plain JSON config stored at .minecraft/config/monolith.json. */
public class MonolithConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("monolith.json");
	private static MonolithConfig instance;

	/** auto | vulkan | opengl | vanilla. See RendererManager. */
	public String renderer = "auto";
	/** Set right before the GPU device is created and cleared once the game finished loading. */
	public boolean rendererStartupPending = false;
	public boolean lastStartTriedVulkan = false;
	/** Set when a Vulkan start crashed, so the next start uses OpenGL. */
	public boolean vulkanCrashed = false;
	public boolean firstRunDone = false;
	/** Accent colour of the UI (RGB). */
	public int accent = 0x4C6FFF;
	public Map<String, ModuleData> modules = new LinkedHashMap<>();

	public static class ModuleData {
		public boolean enabled;
		public int x = -1;
		public int y = -1;
		public Map<String, Double> settings = new LinkedHashMap<>();
	}

	public static MonolithConfig get() {
		if (instance == null) load();
		return instance;
	}

	public static synchronized void load() {
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE)) {
				instance = GSON.fromJson(r, MonolithConfig.class);
			} catch (Exception e) {
				MonolithClient.LOGGER.warn("Could not read monolith.json, using defaults", e);
			}
		}
		if (instance == null) instance = new MonolithConfig();
		if (instance.modules == null) instance.modules = new LinkedHashMap<>();
	}

	public static synchronized void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(get(), w);
			}
		} catch (Exception e) {
			MonolithClient.LOGGER.warn("Could not save monolith.json", e);
		}
	}
}
