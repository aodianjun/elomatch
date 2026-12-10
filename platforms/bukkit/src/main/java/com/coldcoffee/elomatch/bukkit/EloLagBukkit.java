package com.coldcoffee.elomatch.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class EloLagBukkit {
	private static final Map<UUID, Location> STATES = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> LAST_TRIGGER = new ConcurrentHashMap<>();

	private EloLagBukkit() {
	}

	public static void onMobHit(JavaPlugin plugin, Player player) {
		if (EloConfig.isOff() || !EloConfig.isHidden()
				|| player.getGameMode() == GameMode.SPECTATOR || player.getGameMode() == GameMode.CREATIVE) {
			return;
		}
		if (STATES.containsKey(player.getUniqueId())) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - LAST_TRIGGER.getOrDefault(player.getUniqueId(), 0L) < 8_000L) {
			return;
		}
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		if (d < 0.30 && profile.punish < 5.0) {
			return;
		}
		double chance = Math.min(0.35, 0.08 + 0.12 * Math.max(0.0, d) + Math.min(0.12, profile.punish * 0.01));
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (random.nextDouble() >= chance) {
			return;
		}
		LAST_TRIGGER.put(player.getUniqueId(), now);
		trigger(plugin, player, 500L + random.nextInt(400));
	}

	public static void trigger(JavaPlugin plugin, Player player, long durationMs) {
		if (EloConfig.isOff() || player.getGameMode() == GameMode.SPECTATOR || player.getGameMode() == GameMode.CREATIVE) {
			return;
		}
		if (STATES.containsKey(player.getUniqueId())) {
			return;
		}
		Location location = player.getLocation().clone();
		STATES.put(player.getUniqueId(), location);
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			if (STATES.remove(player.getUniqueId()) != null && player.isOnline()) {
				player.teleport(location);
			}
		}, Math.max(10L, durationMs / 50L));
	}

	public static void clear(UUID uuid) {
		STATES.remove(uuid);
		LAST_TRIGGER.remove(uuid);
	}
}
