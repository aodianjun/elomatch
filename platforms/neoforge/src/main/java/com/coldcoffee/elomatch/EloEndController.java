package com.coldcoffee.elomatch;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EnderDragonFight;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class EloEndController {
	private static final Set<UUID> DRAGON_PROCESSED = ConcurrentHashMap.newKeySet();
	private static final Set<UUID> BOSS_PROCESSED = ConcurrentHashMap.newKeySet();

	private static int dragonCount = -1;
	private static boolean sealed;
	private static boolean extrasSpawned;

	private EloEndController() {
	}

	public static void onPlayerChange(ServerPlayer player, ServerLevel from, ServerLevel to) {
		// 首领数量翻倍或 0 龙锁祭坛属于显眼的【明改】机制；纯暗改（HIDDEN）下绝不触发，防止一眼露馅！
		if (EloConfig.isOff() || !EloConfig.isVisible()) {
			return;
		}
		if (!to.dimension().equals(Level.END)) {
			return;
		}
		if (dragonCount < 0) {
			EloProfile profile = EloStore.get(player);
			dragonCount = rollDynamicBossCount(to.getRandom(), profile, 5);
			if (dragonCount == 0) {
				sealed = true;
				for (EnderDragon dragon : to.getDragons()) {
					DRAGON_PROCESSED.add(dragon.getUUID());
					dragon.discard();
				}
				EloManager.broadcast(to, "末地 ELO 匹配结果：0 条龙，且返回祭坛已封锁。");
			} else {
				extrasSpawned = false;
				EloManager.broadcast(to, "末地 ELO 匹配结果：" + dragonCount + " 条末影龙同场。");
			}
		}
		for (EnderDragon dragon : to.getDragons()) {
			onDragonLoad(to, dragon);
		}
	}

	public static void onDragonLoad(ServerLevel level, EnderDragon dragon) {
		if (EloConfig.isOff() || !EloConfig.isVisible()) {
			return;
		}
		if (DRAGON_PROCESSED.contains(dragon.getUUID())) {
			return;
		}
		if (sealed) {
			DRAGON_PROCESSED.add(dragon.getUUID());
			dragon.discard();
			return;
		}
		if (dragonCount <= 1 || extrasSpawned) {
			DRAGON_PROCESSED.add(dragon.getUUID());
			return;
		}
		EnderDragonFight fight = dragon.getDragonFight();
		if (fight == null) {
			return;
		}
		DRAGON_PROCESSED.add(dragon.getUUID());
		extrasSpawned = true;
		BlockPos origin = dragon.getFightOrigin();
		if (origin == null) {
			origin = new BlockPos(0, 80, 0);
		}
		for (int i = 1; i < dragonCount; i++) {
			EnderDragon extra = new EnderDragon(EntityTypes.ENDER_DRAGON, level);
			extra.setDragonFight(fight);
			extra.setFightOrigin(origin);
			extra.setPos(origin.getX() + 24.0 * i, origin.getY() + 12.0 + 4.0 * i, origin.getZ() + 24.0 * i);
			DRAGON_PROCESSED.add(extra.getUUID());
			level.addFreshEntity(extra);
		}
	}

	/**
	 * 明改通用首领/精英怪盲盒（不局限于凋零，涵盖凋零、坚守者、远古守卫者、唤魔者、劫掠兽）：
	 * 根据周围玩家 ELO 与惩罚值动态抽取 0~4 只（0 只直接消失放空炮，多只则成群刷出）。
	 */
	public static void onBossOrEliteLoad(ServerLevel level, Mob boss) {
		if (EloConfig.isOff() || !EloConfig.isVisible()) {
			return;
		}
		if (!isMajorBossOrElite(boss)) {
			return;
		}
		if (!BOSS_PROCESSED.add(boss.getUUID())) {
			return;
		}
		ServerPlayer near = EloCombat.nearestPlayer(level, boss, 64.0);
		EloProfile profile = near != null ? EloStore.get(near) : new EloProfile();
		int maxCap = boss instanceof WitherBoss || boss instanceof Warden ? 4 : 3;
		int count = rollDynamicBossCount(level.getRandom(), profile, maxCap);
		String bossName = boss.getName().getString();

		if (count == 0) {
			boss.discard();
			EloManager.broadcast(level, bossName + " 匹配结果：0 只（当场放空炮）。");
			return;
		}
		if (count > 1) {
			EloManager.broadcast(level, bossName + " 匹配结果：" + count + " 只！");
			for (int i = 1; i < count; i++) {
				BlockPos offsetPos = boss.blockPosition().offset((i % 2 == 0 ? 4 : -4) * i, 0, (i % 2 == 0 ? -3 : 3) * i);
				Entity spawned = boss.getType().spawn(level, offsetPos, EntitySpawnReason.EVENT);
				if (spawned != null) {
					BOSS_PROCESSED.add(spawned.getUUID());
					if (spawned instanceof Mob extraMob && near != null) {
						extraMob.setTarget(near);
						EloCombat.applyMobAttributes(extraMob, level);
					}
				}
			}
		}
	}

	private static boolean isMajorBossOrElite(Mob mob) {
		return mob instanceof WitherBoss
				|| mob instanceof Warden
				|| mob instanceof ElderGuardian
				|| mob instanceof Evoker
				|| mob instanceof Ravager;
	}

	private static int rollDynamicBossCount(RandomSource random, EloProfile profile, int maxCap) {
		double d = EloDifficulty.factor(profile);
		// 22% 概率直接抽到 0 只（放空炮/不开祭坛）
		if (random.nextDouble() < 0.22) {
			return 0;
		}
		// 其余情况按 ELO 和惩罚值动态放大数量（1 ~ maxCap）
		int base = 1 + (int) Math.round(Math.max(0.0, d) * 1.4 + Math.min(2.0, profile.punish * 0.15));
		int jitter = random.nextInt(3) - 1;
		return Math.max(1, Math.min(maxCap, base + jitter));
	}

	public static boolean isSealed() {
		return EloConfig.isVisible() && !EloConfig.isOff() && sealed;
	}

	public static void tick(MinecraftServer server) {
		if (EloConfig.isOff() || !EloConfig.isVisible() || sealed || dragonCount < 2 || extrasSpawned) {
			return;
		}
		ServerLevel end = server.getLevel(Level.END);
		if (end == null) {
			return;
		}
		for (EnderDragon dragon : end.getDragons()) {
			onDragonLoad(end, dragon);
		}
	}

	public static void reset() {
		dragonCount = -1;
		sealed = false;
		extrasSpawned = false;
		DRAGON_PROCESSED.clear();
		BOSS_PROCESSED.clear();
	}

	public static void unseal() {
		sealed = false;
	}
}
