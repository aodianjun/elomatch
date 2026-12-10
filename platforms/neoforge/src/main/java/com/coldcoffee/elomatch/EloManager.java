package com.coldcoffee.elomatch;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;

public final class EloManager {
	private static long tickCounter;

	private EloManager() {
	}

	public static void onJoin(ServerPlayer player) {
		EloProfile profile = EloStore.get(player);
		long now = System.currentTimeMillis();
		if (profile.lastDamageMs == 0L) {
			profile.lastDamageMs = now;
		}
		if (profile.lastRewardMs == 0L) {
			profile.lastRewardMs = now;
		}
		if (EloConfig.isVisible()) {
			message(player, "当前 ELO " + Math.round(profile.elo) + " [" + EloDifficulty.tier(profile.elo) + "] · 模式 " + EloConfig.mode, false);
		}
	}

	public static void onLeave(ServerPlayer player) {
		EloLag.clear(player.getUUID());
		EloCombat.applyPlayerAttributes(player);
	}

	public static void afterDamage(LivingEntity entity, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (EloConfig.isOff()) {
			return;
		}
		if (!(entity instanceof ServerPlayer player) || damageTaken <= 0.0F) {
			return;
		}
		EloProfile profile = EloStore.get(player);
		long now = System.currentTimeMillis();
		profile.lastDamageMs = now;
		profile.punish += Math.min(2.0, damageTaken * 0.03);
		profile.elo = EloDifficulty.clamp(profile.elo - Math.min(1.5, damageTaken * 0.06), 0.0, EloConfig.maxElo);
		if (source.getEntity() instanceof Enemy) {
			EloLag.onMobHit(player, profile);
		}

		if (EloConfig.isVisible() && damageTaken >= 4.0F && now - profile.lastMessageMs > 20_000L) {
			profile.lastMessageMs = now;
			message(player, "受到 " + Math.round(damageTaken) + " 点伤害。你故意的吧？惩罚难度 +" + String.format("%.1f", damageTaken * 0.03), true);
		}
	}

	public static void afterDeath(LivingEntity entity, DamageSource source) {
		if (EloConfig.isOff()) {
			return;
		}
		if (entity instanceof ServerPlayer player) {
			EloLag.clear(player.getUUID());
			EloProfile profile = EloStore.get(player);
			profile.deaths++;
			profile.punish += 4.0;
			addElo(player, -20.0, "养号/送头", true);
			if (EloConfig.isVisible()) {
				message(player, "已记录：ELO -20，惩罚难度 +4。养号/送头会压评分，但鸡爪流看的是低评分高作用。", false);
			}
			return;
		}
		Entity attacker = source.getEntity();
		if (attacker instanceof ServerPlayer player) {
			EloProfile profile = EloStore.get(player);
			profile.kills++;
			boolean boss = entity instanceof EnderDragon || entity instanceof WitherBoss;
			double reward = boss ? 40.0 : 6.0;
			if (boss) {
				EloChicken.addObjective(player, EloChicken.BOSS_IMPACT);
			}
			addElo(player, reward, boss ? "击杀首领" : "击杀", false);
			if (EloConfig.isVisible() && profile.kills % 5 == 0) {
				message(player, "击杀数 " + profile.kills + "，ELO " + Math.round(profile.elo) + "。匹配强度继续上升。", true);
			}
		}
	}

	public static void onEntityLoad(Entity entity, ServerLevel level) {
		if (entity instanceof Mob mob) {
			EloCombat.applyMobAttributes(mob, level);
			EloEndController.onBossOrEliteLoad(level, mob);
		}
		if (entity instanceof EnderDragon dragon) {
			EloEndController.onDragonLoad(level, dragon);
		}
	}

	public static void onServerTick(MinecraftServer server) {
		EloLag.tick(server);
		tickCounter++;
		if (tickCounter % 20L == 0L) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				EloCombat.applyPlayerAttributes(player);
				EloChicken.trackDistance(player);
				checkNoDamage(player);
			}
		}
		if (tickCounter % 100L == 0L) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (!(player.level() instanceof ServerLevel level)) {
					continue;
				}
				for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0))) {
					EloCombat.applyMobAttributes(mob, level);
				}
			}
			EloEndController.tick(server);
		}
		if (tickCounter % Math.max(20, EloConfig.spawnIntervalTicks) == 0L) {
			EloSpawner.tick(server);
		}
		if (tickCounter % 6000L == 0L) {
			EloStore.save(server);
		}
	}

	private static void checkNoDamage(ServerPlayer player) {
		if (EloConfig.isOff() || player.isCreative() || player.isSpectator()) {
			return;
		}
		EloProfile profile = EloStore.get(player);
		long now = System.currentTimeMillis();
		if (now - profile.lastDamageMs >= 300_000L && now - profile.lastRewardMs >= 300_000L) {
			profile.lastRewardMs = now;
			addElo(player, 8.0, "长时间未受伤", true);
			if (EloConfig.isVisible()) {
				message(player, "检测到高手：5 分钟没挨打，已为你匹配更高强度。", true);
			}
		}
	}

	public static void addElo(ServerPlayer player, double delta, String reason, boolean announce) {
		EloProfile profile = EloStore.get(player);
		profile.elo = EloDifficulty.clamp(profile.elo + delta, 0.0, EloConfig.maxElo);
		if (announce && EloConfig.isVisible()) {
			long now = System.currentTimeMillis();
			if (now - profile.lastMessageMs > 2_500L) {
				profile.lastMessageMs = now;
				message(player, String.format("%s：ELO %+.0f → %.0f [%s]", reason, delta, profile.elo, EloDifficulty.tier(profile.elo)), true);
			}
		}
	}

	public static void message(ServerPlayer player, String text, boolean actionBar) {
		MutableComponent message = Component.literal("[ELO] ").withStyle(ChatFormatting.GOLD)
				.append(Component.literal(text).withStyle(ChatFormatting.GRAY));
		player.sendSystemMessage(message, actionBar);
	}

	public static void broadcast(ServerLevel level, String text) {
		if (!EloConfig.isVisible()) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			message(player, text, false);
		}
	}

	public static void broadcastNear(ServerLevel level, Entity center, String text, double range) {
		if (!EloConfig.isVisible()) {
			return;
		}
		double maxDistance = range * range;
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(center) <= maxDistance) {
				message(player, text, true);
			}
		}
	}
}
