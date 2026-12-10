package com.coldcoffee.elomatch;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 隐蔽网络波动：只会在玩家被怪物打中时概率触发，不发送任何提示；
 * 玩家死亡时立刻清除，不会在死亡后继续回拉。
 */
public final class EloLag {
	private static final Map<UUID, LagState> STATES = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> LAST_TRIGGER = new ConcurrentHashMap<>();

	private EloLag() {
	}

	public static void onMobHit(ServerPlayer player, EloProfile profile) {
		if (EloConfig.isOff() || !EloConfig.isHidden() || player.isSpectator() || player.isCreative()) {
			return;
		}
		if (STATES.containsKey(player.getUUID())) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - LAST_TRIGGER.getOrDefault(player.getUUID(), 0L) < 8_000L) {
			return;
		}
		double d = EloDifficulty.factor(profile);
		if (d < 0.30 && profile.punish < 5.0) {
			return;
		}
		double chance = Math.min(0.35, 0.08 + 0.12 * Math.max(0.0, d) + Math.min(0.12, profile.punish * 0.01));
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (random.nextDouble() >= chance) {
			return;
		}
		LAST_TRIGGER.put(player.getUUID(), now);
		trigger(player, 500L + random.nextInt(400));
	}

	public static void trigger(ServerPlayer player, long durationMs) {
		if (EloConfig.isOff() || player.isSpectator() || player.isCreative()) {
			return;
		}
		if (STATES.containsKey(player.getUUID())) {
			return;
		}
		ServerLevel level = player.level();
		STATES.put(player.getUUID(), new LagState(level, player.getX(), player.getY(), player.getZ(),
				System.currentTimeMillis() + Math.max(200L, durationMs)));
	}

	public static void clear(UUID uuid) {
		STATES.remove(uuid);
		LAST_TRIGGER.remove(uuid);
	}

	public static void tick(MinecraftServer server) {
		if (EloConfig.isOff()) {
			STATES.clear();
			LAST_TRIGGER.clear();
			return;
		}
		long now = System.currentTimeMillis();
		for (Map.Entry<UUID, LagState> entry : STATES.entrySet()) {
			if (now < entry.getValue().endMs) {
				continue;
			}
			UUID id = entry.getKey();
			LagState state = entry.getValue();
			STATES.remove(id);
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null && player.level() == state.level) {
				player.teleportTo(state.x, state.y, state.z);
			}
		}
	}

	private record LagState(ServerLevel level, double x, double y, double z, long endMs) {
	}
}
