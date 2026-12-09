package com.coldcoffee.elomatch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class EloConfig {
	public enum Mode {
		VISIBLE,
		HIDDEN,
		BOTH,
		OFF
	}

	public static Mode mode = Mode.BOTH;
	public static double startElo = 1000.0;
	public static double maxElo = 3000.0;
	public static double protectBelow = 1150.0;
	public static long protectCooldownMs = 90_000L;
	public static int spawnIntervalTicks = 60;
	public static int maxMobsPerPlayer = 55;
	public static double visiblePower = 120.0;
	public static double hiddenPower = 0.7;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private EloConfig() {
	}

	public static boolean isVisible() {
		return mode == Mode.VISIBLE || mode == Mode.BOTH;
	}

	public static boolean isHidden() {
		return mode == Mode.HIDDEN || mode == Mode.BOTH;
	}

	public static boolean isOff() {
		return mode == Mode.OFF;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("elomatch.json");
	}

	public static void load() {
		Path file = path();
		if (!Files.exists(file)) {
			save();
			return;
		}
		try (Reader reader = Files.newBufferedReader(file)) {
			Data data = GSON.fromJson(reader, Data.class);
			if (data == null) {
				return;
			}
			mode = Mode.valueOf(data.mode.toUpperCase(Locale.ROOT));
			startElo = clamp(data.startElo, 0.0, 10000.0);
			maxElo = clamp(data.maxElo, 100.0, 10000.0);
			if (maxElo < startElo) {
				maxElo = startElo;
			}
			protectBelow = clamp(data.protectBelow, 0.0, maxElo);
			protectCooldownMs = Math.max(0L, data.protectCooldownMs);
			spawnIntervalTicks = Math.max(20, data.spawnIntervalTicks);
			maxMobsPerPlayer = Math.max(8, data.maxMobsPerPlayer);
			visiblePower = clamp(data.visiblePower, 0.0, 1000.0);
			hiddenPower = clamp(data.hiddenPower, 0.0, 5.0);
		} catch (Exception e) {
			EloMatchMod.LOGGER.warn("[ELO] failed to read config, using defaults", e);
		}
	}

	public static void save() {
		Data data = new Data();
		data.mode = mode.name();
		data.startElo = startElo;
		data.maxElo = maxElo;
		data.protectBelow = protectBelow;
		data.protectCooldownMs = protectCooldownMs;
		data.spawnIntervalTicks = spawnIntervalTicks;
		data.maxMobsPerPlayer = maxMobsPerPlayer;
		data.visiblePower = visiblePower;
		data.hiddenPower = hiddenPower;
		try {
			Path file = path();
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(data, writer);
			}
		} catch (Exception e) {
			EloMatchMod.LOGGER.warn("[ELO] failed to save config", e);
		}
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	private static final class Data {
		String mode = "BOTH";
		double startElo = 1000.0;
		double maxElo = 3000.0;
		double protectBelow = 1150.0;
		long protectCooldownMs = 90_000L;
		int spawnIntervalTicks = 60;
		int maxMobsPerPlayer = 55;
		double visiblePower = 120.0;
		double hiddenPower = 0.7;
	}
}
