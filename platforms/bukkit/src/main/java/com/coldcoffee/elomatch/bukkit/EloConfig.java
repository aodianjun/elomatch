package com.coldcoffee.elomatch.bukkit;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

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

	public static void load(JavaPlugin plugin) {
		plugin.saveDefaultConfig();
		FileConfiguration c = plugin.getConfig();
		try {
			mode = Mode.valueOf(c.getString("mode", "BOTH").toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			mode = Mode.BOTH;
		}
		startElo = c.getDouble("startElo", 1000.0);
		maxElo = c.getDouble("maxElo", 3000.0);
		protectBelow = c.getDouble("protectBelow", 1150.0);
		protectCooldownMs = Math.max(0L, c.getLong("protectCooldownSeconds", 90L) * 1000L);
		spawnIntervalTicks = Math.max(20, c.getInt("spawnIntervalTicks", 60));
		maxMobsPerPlayer = Math.max(8, c.getInt("maxMobsPerPlayer", 55));
		visiblePower = c.getDouble("visiblePower", 120.0);
		hiddenPower = c.getDouble("hiddenPower", 0.7);
	}

	public static void save(JavaPlugin plugin) {
		FileConfiguration c = plugin.getConfig();
		c.set("mode", mode.name());
		c.set("startElo", startElo);
		c.set("maxElo", maxElo);
		c.set("protectBelow", protectBelow);
		c.set("protectCooldownSeconds", protectCooldownMs / 1000L);
		c.set("spawnIntervalTicks", spawnIntervalTicks);
		c.set("maxMobsPerPlayer", maxMobsPerPlayer);
		c.set("visiblePower", visiblePower);
		c.set("hiddenPower", hiddenPower);
		plugin.saveConfig();
	}
}
