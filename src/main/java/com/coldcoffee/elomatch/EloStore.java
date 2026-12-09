package com.coldcoffee.elomatch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class EloStore {
	private static final Map<UUID, EloProfile> PROFILES = new ConcurrentHashMap<>();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private EloStore() {
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("elomatch-data.json");
	}

	public static void load(MinecraftServer server) {
		PROFILES.clear();
		Path file = path();
		if (!Files.exists(file)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(file)) {
			DataFile data = GSON.fromJson(reader, DataFile.class);
			if (data == null || data.profiles == null) {
				return;
			}
			for (Map.Entry<String, EloProfile> entry : data.profiles.entrySet()) {
				try {
					UUID id = UUID.fromString(entry.getKey());
					EloProfile profile = entry.getValue();
					if (profile != null) {
						PROFILES.put(id, profile);
					}
				} catch (IllegalArgumentException ignored) {
				}
			}
		} catch (Exception e) {
			EloMatchMod.LOGGER.warn("[ELO] failed to read player data", e);
		}
	}

	public static void save(MinecraftServer server) {
		DataFile data = new DataFile();
		for (Map.Entry<UUID, EloProfile> entry : PROFILES.entrySet()) {
			data.profiles.put(entry.getKey().toString(), entry.getValue());
		}
		try {
			Path file = path();
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(data, writer);
			}
		} catch (Exception e) {
			EloMatchMod.LOGGER.warn("[ELO] failed to save player data", e);
		}
	}

	public static EloProfile get(UUID id) {
		return PROFILES.computeIfAbsent(id, key -> {
			EloProfile profile = new EloProfile();
			profile.elo = EloConfig.startElo;
			return profile;
		});
	}

	public static EloProfile get(ServerPlayer player) {
		return get(player.getUUID());
	}

	public static EloProfile reset(UUID id) {
		EloProfile profile = new EloProfile();
		profile.elo = EloConfig.startElo;
		PROFILES.put(id, profile);
		return profile;
	}

	public static Map<UUID, EloProfile> all() {
		return PROFILES;
	}

	private static final class DataFile {
		Map<String, EloProfile> profiles = new HashMap<>();
	}
}
