package com.coldcoffee.elomatch;

import net.minecraft.server.level.ServerPlayer;

/**
 * 鸡爪流判定：低评分/低 KDA，但推进、采集、探索、首领进度等实际作用高。
 * 不是“送头流”，也不是“死得多就是鸡爪”。
 */
public final class EloChicken {
	public static final double BLOCK_IMPACT = 0.05;
	public static final double DISTANCE_IMPACT_PER_BLOCK = 0.01;
	public static final double BOSS_IMPACT = 25.0;

	private EloChicken() {
	}

	public static double score(EloProfile profile) {
		return profile.objectiveImpact / Math.max(1.0, profile.kills + profile.deaths + 1.0);
	}

	public static boolean isChicken(EloProfile profile) {
		return profile.elo <= EloConfig.protectBelow
				&& profile.objectiveImpact >= 30.0
				&& score(profile) >= 1.5;
	}

	public static double effectiveElo(EloProfile profile) {
		if (!isChicken(profile)) {
			return profile.elo;
		}
		double bonus = Math.min(700.0, score(profile) * 80.0);
		return Math.min(EloConfig.maxElo, profile.elo + bonus);
	}

	public static void addObjective(ServerPlayer player, double amount) {
		if (amount <= 0.0) {
			return;
		}
		EloProfile profile = EloStore.get(player);
		profile.objectiveImpact += amount;
		announce(player, profile);
	}

	public static void trackDistance(ServerPlayer player) {
		EloProfile profile = EloStore.get(player);
		double x = player.getX();
		double y = player.getY();
		double z = player.getZ();
		if (profile.lastX == 0.0 && profile.lastY == 0.0 && profile.lastZ == 0.0) {
			profile.lastX = x;
			profile.lastY = y;
			profile.lastZ = z;
			return;
		}
		double dx = x - profile.lastX;
		double dz = z - profile.lastZ;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		// 忽略传送/传送门造成的异常位移
		if (horizontal > 0.0 && horizontal < 64.0) {
			profile.objectiveImpact += horizontal * DISTANCE_IMPACT_PER_BLOCK;
		}
		profile.lastX = x;
		profile.lastY = y;
		profile.lastZ = z;
		announce(player, profile);
	}

	private static void announce(ServerPlayer player, EloProfile profile) {
		if (!EloConfig.isVisible() || !isChicken(profile)) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - profile.lastChickenMsgMs < 60_000L) {
			return;
		}
		profile.lastChickenMsgMs = now;
		EloManager.message(player, "检测到鸡爪流：低评分高作用，已按高手匹配。", false);
	}

	public static String label(EloProfile profile) {
		if (isChicken(profile)) {
			return "鸡爪流";
		}
		if (profile.elo <= EloConfig.protectBelow) {
			return "中游偏下";
		}
		return "普通";
	}
}
