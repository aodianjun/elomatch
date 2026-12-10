package com.coldcoffee.elomatch.bukkit;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class EloStore {
	private static final Map<UUID, EloProfile> PROFILES = new ConcurrentHashMap<>();

	private EloStore() {
	}

	public static void load(JavaPlugin plugin) {
		PROFILES.clear();
		File file = new File(plugin.getDataFolder(), "data.yml");
		if (!file.exists()) {
			return;
		}
		YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
		ConfigurationSection players = yaml.getConfigurationSection("players");
		if (players == null) {
			return;
		}
		for (String key : players.getKeys(false)) {
			try {
				UUID id = UUID.fromString(key);
				ConfigurationSection s = players.getConfigurationSection(key);
				if (s == null) {
					continue;
				}
				EloProfile p = new EloProfile(id);
				p.elo = s.getDouble("elo", EloConfig.startElo);
				p.deaths = s.getInt("deaths", 0);
				p.kills = s.getInt("kills", 0);
				p.saved = s.getInt("saved", 0);
				p.punish = s.getDouble("punish", 0.0);
				p.objectiveImpact = s.getDouble("objectiveImpact", 0.0);
				p.lastX = s.getDouble("lastX", 0.0);
				p.lastY = s.getDouble("lastY", 0.0);
				p.lastZ = s.getDouble("lastZ", 0.0);
				p.lastDamageMs = s.getLong("lastDamageMs", 0L);
				p.lastTotemMs = s.getLong("lastTotemMs", 0L);
				p.lastHiddenSaveMs = s.getLong("lastHiddenSaveMs", 0L);
				p.lastMessageMs = s.getLong("lastMessageMs", 0L);
				p.lastRewardMs = s.getLong("lastRewardMs", 0L);
				p.lastChickenMsgMs = s.getLong("lastChickenMsgMs", 0L);
				PROFILES.put(id, p);
			} catch (IllegalArgumentException ignored) {
			}
		}
	}

	public static void save(JavaPlugin plugin) {
		YamlConfiguration yaml = new YamlConfiguration();
		for (Map.Entry<UUID, EloProfile> entry : PROFILES.entrySet()) {
			EloProfile p = entry.getValue();
			String base = "players." + entry.getKey();
			yaml.set(base + ".elo", p.elo);
			yaml.set(base + ".deaths", p.deaths);
			yaml.set(base + ".kills", p.kills);
			yaml.set(base + ".saved", p.saved);
			yaml.set(base + ".punish", p.punish);
			yaml.set(base + ".objectiveImpact", p.objectiveImpact);
			yaml.set(base + ".lastX", p.lastX);
			yaml.set(base + ".lastY", p.lastY);
			yaml.set(base + ".lastZ", p.lastZ);
			yaml.set(base + ".lastDamageMs", p.lastDamageMs);
			yaml.set(base + ".lastTotemMs", p.lastTotemMs);
			yaml.set(base + ".lastHiddenSaveMs", p.lastHiddenSaveMs);
			yaml.set(base + ".lastMessageMs", p.lastMessageMs);
			yaml.set(base + ".lastRewardMs", p.lastRewardMs);
			yaml.set(base + ".lastChickenMsgMs", p.lastChickenMsgMs);
		}
		try {
			if (!plugin.getDataFolder().exists()) {
				plugin.getDataFolder().mkdirs();
			}
			yaml.save(new File(plugin.getDataFolder(), "data.yml"));
		} catch (Exception e) {
			plugin.getLogger().warning("[ELO] failed to save data: " + e.getMessage());
		}
	}

	public static EloProfile get(Player player) {
		return get(player.getUniqueId());
	}

	public static EloProfile get(UUID id) {
		return PROFILES.computeIfAbsent(id, key -> {
			EloProfile p = new EloProfile(key);
			p.elo = EloConfig.startElo;
			return p;
		});
	}

	public static EloProfile reset(UUID id) {
		EloProfile p = new EloProfile(id);
		p.elo = EloConfig.startElo;
		PROFILES.put(id, p);
		return p;
	}
}
