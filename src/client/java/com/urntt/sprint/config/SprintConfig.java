package com.urntt.sprint.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.urntt.sprint.SprintClient;
import com.urntt.sprint.compat.OneConfigBridge;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The mod's own settings and the configuration mode, persisted as JSON. Every change is written to disk immediately.
 */
public final class SprintConfig implements EditableSettings {
	private static final Logger LOGGER = LoggerFactory.getLogger(SprintClient.MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path path;
	private final Settings settings;

	private SprintConfig(final Path path, final Settings settings) {
		this.path = path;
		this.settings = settings;
	}

	/**
	 * Returns the location of the config file in the Fabric config directory.
	 */
	public static Path defaultPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(SprintClient.MOD_ID + ".json");
	}

	/**
	 * Loads the configuration from {@code path}. A missing file is created with the defaults. A readable file is
	 * rewritten with any settings it lacks. An unreadable file falls back to the defaults and is left untouched
	 * until the next change is saved.
	 */
	public static SprintConfig load(final Path path) {
		if (Files.notExists(path)) {
			SprintConfig config = new SprintConfig(path, Settings.defaults());
			config.save();
			return config;
		}

		Settings settings;
		try {
			settings = GSON.fromJson(Files.readString(path), Settings.class);
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Failed to read config file {}, using defaults", path, e);
			return new SprintConfig(path, Settings.defaults());
		}

		if (settings == null) {
			settings = Settings.defaults();
		}
		settings.normalize();
		SprintConfig config = new SprintConfig(path, settings);
		config.save();
		return config;
	}

	/**
	 * The mode the player chose, which may name OneConfig even while OneConfig is not installed, or {@code null} until
	 * the player chooses one.
	 */
	public @Nullable ConfigMode storedMode() {
		return this.settings.mode;
	}

	/**
	 * The mode that applies. Until the player chooses one, OneConfig manages the mod while it is available. OneConfig
	 * mode falls back to the custom settings while OneConfig is not available.
	 */
	public ConfigMode effectiveMode() {
		boolean oneConfig = OneConfigBridge.isAvailable();
		ConfigMode mode = this.settings.mode;
		if (mode == null) {
			return oneConfig ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		}
		return mode == ConfigMode.ONECONFIG && !oneConfig ? ConfigMode.CUSTOM : mode;
	}

	public void setMode(final ConfigMode mode) {
		this.settings.mode = mode;
		this.save();
	}

	/** The settings that apply in the {@linkplain #effectiveMode() effective mode}. */
	public SprintSettings effective() {
		return switch (this.effectiveMode()) {
			case DISABLED -> SprintValues.DISABLED;
			case CUSTOM -> this;
			case ONECONFIG -> OneConfigBridge.settings().orElse(this);
		};
	}

	/**
	 * The settings the toggle key bindings and the reset rules change in the effective mode: none in disabled mode,
	 * OneConfig's in OneConfig mode, and the mod's own otherwise.
	 */
	public Optional<EditableSettings> editable() {
		return switch (this.effectiveMode()) {
			case DISABLED -> Optional.empty();
			case CUSTOM -> Optional.of(this);
			case ONECONFIG -> Optional.of(OneConfigBridge.settings().orElse(this));
		};
	}

	@Override
	public boolean get(final Toggle toggle) {
		if (toggle == Toggle.ENABLED) {
			return Boolean.TRUE.equals(this.settings.enabled);
		}
		return Boolean.TRUE.equals(this.settings.features.get(toggle.id()).enabled);
	}

	@Override
	public void set(final Toggle toggle, final boolean value) {
		if (toggle == Toggle.ENABLED) {
			this.settings.enabled = value;
		} else {
			this.settings.features.get(toggle.id()).enabled = value;
		}
		this.save();
	}

	@Override
	public SprintSpeed sprintSpeed() {
		return new SprintSpeed(this.settings.sprintSpeed);
	}

	@Override
	public void setSprintSpeed(final SprintSpeed sprintSpeed) {
		this.settings.sprintSpeed = sprintSpeed.percent();
		this.save();
	}

	@Override
	public SceneRules sceneRules() {
		Settings s = this.settings;
		return new SceneRules(s.singleplayerDefault, s.multiplayerDefault, s.resetOnWorldExit, s.resetOnGameExit,
				s.multiplayerMode, s.servers);
	}

	public void setSingleplayerDefault(final boolean singleplayerDefault) {
		this.settings.singleplayerDefault = singleplayerDefault;
		this.save();
	}

	public void setMultiplayerDefault(final boolean multiplayerDefault) {
		this.settings.multiplayerDefault = multiplayerDefault;
		this.save();
	}

	public void setResetOnWorldExit(final boolean resetOnWorldExit) {
		this.settings.resetOnWorldExit = resetOnWorldExit;
		this.save();
	}

	public void setResetOnGameExit(final boolean resetOnGameExit) {
		this.settings.resetOnGameExit = resetOnGameExit;
		this.save();
	}

	public MultiplayerMode multiplayerMode() {
		return this.settings.multiplayerMode;
	}

	public void setMultiplayerMode(final MultiplayerMode multiplayerMode) {
		this.settings.multiplayerMode = multiplayerMode;
		this.save();
	}

	/** The server list used by the whitelist and blacklist modes. */
	public List<String> servers() {
		return List.copyOf(this.settings.servers);
	}

	public void setServers(final List<String> servers) {
		this.settings.servers = new ArrayList<>(servers);
		this.settings.normalize();
		this.save();
	}

	private void save() {
		try {
			Files.createDirectories(this.path.getParent());
			Files.writeString(this.path, GSON.toJson(this.settings));
		} catch (IOException e) {
			LOGGER.error("Failed to write config file {}", this.path, e);
		}
	}

	/**
	 * The serialized form. Field initializers are the defaults, which also apply to keys missing from the file, except
	 * for the main toggle and the features, which {@link #normalize()} fills in. The features keep the layout of 1.0.0,
	 * one object per feature id, so that its files load as they are.
	 */
	private static final class Settings {
		/** The main toggle's state in a file from 1.0.0, which had no main toggle: on, to keep that file's behavior. */
		private static final boolean MAIN_TOGGLE_BEFORE_1_1_0 = true;

		/** The mode the player chose, or {@code null} until then; Gson leaves it out of the file while it is. */
		private @Nullable ConfigMode mode;
		/** The main toggle; {@code null} only in a file from 1.0.0. */
		private @Nullable Boolean enabled;
		private Map<String, FeatureSettings> features = new LinkedHashMap<>();
		/** The sprint speed in percent of vanilla sprinting. */
		private double sprintSpeed = SprintValues.DEFAULTS.sprintSpeed().percent();
		private boolean singleplayerDefault = SceneRules.DEFAULTS.singleplayerDefault();
		private boolean multiplayerDefault = SceneRules.DEFAULTS.multiplayerDefault();
		private boolean resetOnWorldExit = SceneRules.DEFAULTS.resetOnWorldExit();
		private boolean resetOnGameExit = SceneRules.DEFAULTS.resetOnGameExit();
		private MultiplayerMode multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
		private List<String> servers = new ArrayList<>(SceneRules.DEFAULTS.servers());

		/** The settings of a new installation. */
		private static Settings defaults() {
			Settings settings = new Settings();
			settings.enabled = SprintValues.DEFAULTS.get(Toggle.ENABLED);
			settings.normalize();
			return settings;
		}

		/**
		 * Fills in the main toggle and missing features, drops unknown features and the per-feature defaults of 1.0.0,
		 * applies the rules of {@link SprintSpeed} to the sprint speed, replaces values Gson could not map (unknown
		 * multiplayer mode names, missing objects), and tidies the server list. An unknown or missing configuration mode
		 * stays {@code null}, which counts as no choice.
		 */
		private void normalize() {
			if (this.enabled == null) {
				this.enabled = MAIN_TOGGLE_BEFORE_1_1_0;
			}

			Map<String, FeatureSettings> normalized = new LinkedHashMap<>();
			for (Toggle feature : Toggle.FEATURES) {
				FeatureSettings settings = this.features != null ? this.features.get(feature.id()) : null;
				if (settings == null) {
					settings = new FeatureSettings();
				}
				if (settings.enabled == null) {
					settings.enabled = SprintValues.DEFAULTS.get(feature);
				}
				normalized.put(feature.id(), settings);
			}
			this.features = normalized;
			this.sprintSpeed = new SprintSpeed(this.sprintSpeed).percent();

			if (this.multiplayerMode == null) {
				this.multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
			}
			List<String> entries = new ArrayList<>();
			if (this.servers != null) {
				for (String entry : this.servers) {
					if (entry != null && !entry.isBlank()) {
						entries.add(entry.trim());
					}
				}
			}
			this.servers = entries;
		}
	}

	/**
	 * The settings of one feature. 1.0.0 also stored per-feature defaults here; they are no longer read, so saving
	 * drops them.
	 */
	private static final class FeatureSettings {
		private @Nullable Boolean enabled;
	}
}
