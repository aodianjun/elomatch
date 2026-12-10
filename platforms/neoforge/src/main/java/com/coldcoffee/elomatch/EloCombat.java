package com.coldcoffee.elomatch;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class EloCombat {
	private static final Set<UUID> BUFFED = ConcurrentHashMap.newKeySet();
	private static final Set<UUID> CHEATED = ConcurrentHashMap.newKeySet();
	private static final Set<UUID> HIDDEN_LOCKED = ConcurrentHashMap.newKeySet();

	private static final Identifier PLAYER_ATTACK = id("player_attack");
	private static final Identifier PLAYER_SPEED = id("player_speed");
	private static final Identifier PLAYER_HEALTH = id("player_health");
	private static final Identifier PLAYER_LUCK = id("player_luck");
	private static final Identifier PLAYER_REACH = id("player_reach");
	private static final Identifier PLAYER_BLOCK_REACH = id("player_block_reach");
	private static final Identifier PLAYER_GRAVITY = id("player_gravity");
	private static final Identifier PLAYER_JUMP = id("player_jump");
	private static final Identifier PLAYER_FALL_DAMAGE = id("player_fall_damage");
	private static final Identifier PLAYER_SAFE_FALL = id("player_safe_fall");
	private static final Identifier PLAYER_ATTACK_KB = id("player_attack_kb");
	private static final Identifier PLAYER_KB_RESIST = id("player_kb_resist");
	private static final Identifier PLAYER_SWEEP = id("player_sweep");
	private static final Identifier PLAYER_SNEAK = id("player_sneak");
	private static final Identifier PLAYER_BURN = id("player_burn");
	private static final Identifier PLAYER_OXYGEN = id("player_oxygen");
	private static final Identifier PLAYER_WATER = id("player_water");
	private static final Identifier PLAYER_MINING = id("player_mining");
	private static final Identifier PLAYER_BREAK = id("player_break");
	private static final Identifier MOB_HEALTH = id("mob_health");
	private static final Identifier MOB_DAMAGE = id("mob_damage");
	private static final Identifier MOB_ARMOR = id("mob_armor");
	private static final Identifier MOB_ATTACK_SPEED = id("mob_attack_speed");
	private static final Identifier MOB_MOVEMENT = id("mob_movement");
	private static final Identifier MOB_KNOCKBACK_RES = id("mob_knockback_res");
	private static final Identifier MOB_FOLLOW = id("mob_follow");
	private static final Identifier MOB_REINFORCE = id("mob_reinforce");

	private EloCombat() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(EloMatchMod.MOD_ID, path);
	}

	public static void applyPlayerAttributes(ServerPlayer player) {
		if (!EloConfig.isHidden() || EloConfig.isOff()) {
			removePlayerAttributes(player);
			if (player.getHealth() > player.getMaxHealth()) {
				player.setHealth(player.getMaxHealth());
			}
			return;
		}
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);

		// 暗改绝不改动玩家 MAX_HEALTH 和面板 ATTACK_DAMAGE（避免血条少心或面板数字露馅），
		// 伤害、肉度与血线封顶全部交由底层伤害/回血结算黑幕处理；
		// 这里只对攻速做人眼难以察觉读条变化的微调（-6%~-14% 或 +8%~+15%）以及隐形幸运值微调。
		remove(player, Attributes.ATTACK_DAMAGE, PLAYER_ATTACK);
		remove(player, Attributes.MAX_HEALTH, PLAYER_HEALTH);

		double subtleSpeed = d >= 0.0
				? -Math.min(0.14, 0.07 * d)
				: Math.min(0.15, 0.12 * (-d));
		double luck = d >= 0.0 ? -1.5 * d : 1.5 * (-d);

		setModifier(player, Attributes.ATTACK_SPEED, PLAYER_SPEED, subtleSpeed, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.LUCK, PLAYER_LUCK, luck, AttributeModifier.Operation.ADD_VALUE);

		// 以下全是 HUD 不可见属性：只做 5%~25% 的小幅偏置，玩家只会觉得“今天手感不对”
		setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, PLAYER_REACH,
				d >= 0.0 ? -0.15 * d : 0.15 * (-d), AttributeModifier.Operation.ADD_VALUE);
		setModifier(player, Attributes.BLOCK_INTERACTION_RANGE, PLAYER_BLOCK_REACH,
				d >= 0.0 ? -0.10 * d : 0.10 * (-d), AttributeModifier.Operation.ADD_VALUE);
		setModifier(player, Attributes.GRAVITY, PLAYER_GRAVITY,
				d >= 0.0 ? 0.03 * d : -0.02 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.JUMP_STRENGTH, PLAYER_JUMP,
				d >= 0.0 ? -0.04 * d : 0.05 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.FALL_DAMAGE_MULTIPLIER, PLAYER_FALL_DAMAGE,
				d >= 0.0 ? 0.08 * d : -0.10 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.SAFE_FALL_DISTANCE, PLAYER_SAFE_FALL,
				d >= 0.0 ? -0.20 * d : 0.30 * (-d), AttributeModifier.Operation.ADD_VALUE);
		setModifier(player, Attributes.ATTACK_KNOCKBACK, PLAYER_ATTACK_KB,
				d >= 0.0 ? -0.10 * d : 0.10 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.KNOCKBACK_RESISTANCE, PLAYER_KB_RESIST,
				d >= 0.0 ? -0.02 * d : 0.05 * (-d), AttributeModifier.Operation.ADD_VALUE);
		setModifier(player, Attributes.SWEEPING_DAMAGE_RATIO, PLAYER_SWEEP,
				d >= 0.0 ? -0.12 * d : 0.12 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.SNEAKING_SPEED, PLAYER_SNEAK,
				d >= 0.0 ? -0.05 * d : 0.05 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.BURNING_TIME, PLAYER_BURN,
				d >= 0.0 ? 0.08 * d : -0.10 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.OXYGEN_BONUS, PLAYER_OXYGEN,
				d >= 0.0 ? -0.20 * d : 0.20 * (-d), AttributeModifier.Operation.ADD_VALUE);
		setModifier(player, Attributes.WATER_MOVEMENT_EFFICIENCY, PLAYER_WATER,
				d >= 0.0 ? -0.08 * d : 0.08 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.MINING_EFFICIENCY, PLAYER_MINING,
				d >= 0.0 ? -0.05 * d : 0.08 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(player, Attributes.BLOCK_BREAK_SPEED, PLAYER_BREAK,
				d >= 0.0 ? -0.05 * d : 0.08 * (-d), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	private static void removePlayerAttributes(ServerPlayer player) {
		remove(player, Attributes.ATTACK_DAMAGE, PLAYER_ATTACK);
		remove(player, Attributes.ATTACK_SPEED, PLAYER_SPEED);
		remove(player, Attributes.MAX_HEALTH, PLAYER_HEALTH);
		remove(player, Attributes.LUCK, PLAYER_LUCK);
		remove(player, Attributes.ENTITY_INTERACTION_RANGE, PLAYER_REACH);
		remove(player, Attributes.BLOCK_INTERACTION_RANGE, PLAYER_BLOCK_REACH);
		remove(player, Attributes.GRAVITY, PLAYER_GRAVITY);
		remove(player, Attributes.JUMP_STRENGTH, PLAYER_JUMP);
		remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, PLAYER_FALL_DAMAGE);
		remove(player, Attributes.SAFE_FALL_DISTANCE, PLAYER_SAFE_FALL);
		remove(player, Attributes.ATTACK_KNOCKBACK, PLAYER_ATTACK_KB);
		remove(player, Attributes.KNOCKBACK_RESISTANCE, PLAYER_KB_RESIST);
		remove(player, Attributes.SWEEPING_DAMAGE_RATIO, PLAYER_SWEEP);
		remove(player, Attributes.SNEAKING_SPEED, PLAYER_SNEAK);
		remove(player, Attributes.BURNING_TIME, PLAYER_BURN);
		remove(player, Attributes.OXYGEN_BONUS, PLAYER_OXYGEN);
		remove(player, Attributes.WATER_MOVEMENT_EFFICIENCY, PLAYER_WATER);
		remove(player, Attributes.MINING_EFFICIENCY, PLAYER_MINING);
		remove(player, Attributes.BLOCK_BREAK_SPEED, PLAYER_BREAK);
	}

	private static void remove(LivingEntity entity, Holder<Attribute> attribute, Identifier id) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance != null) {
			instance.removeModifier(id);
		}
	}

	private static void setModifier(LivingEntity entity, Holder<Attribute> attribute, Identifier id, double value, AttributeModifier.Operation operation) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		instance.removeModifier(id);
		if (Math.abs(value) > 1.0E-4) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, value, operation));
		}
	}

	public static void applyMobAttributes(Mob mob, ServerLevel level) {
		if (!(mob instanceof Enemy) || mob.isRemoved()) {
			return;
		}
		if (EloConfig.isOff()) {
			removeMobAttributes(mob);
			if (mob.getHealth() > mob.getMaxHealth()) {
				mob.setHealth(mob.getMaxHealth());
			}
			return;
		}
		ServerPlayer near = nearestPlayer(level, mob, 64.0);
		if (near == null) {
			return;
		}
		double d = EloDifficulty.factor(EloStore.get(near));

		if (EloConfig.isVisible()) {
			// 明改：直接拉高面板最大生命、护甲、伤害，让血显 Mod 和体感都直观感受到数值膨胀
			double health = EloDifficulty.mobHealthMultiplier(d);
			double damage = EloDifficulty.mobDamageMultiplier(d);
			double armor = EloDifficulty.mobArmorBonus(d);
			double attackSpeed = EloDifficulty.mobAttackSpeedMultiplier(d);
			double movement = EloDifficulty.mobSpeedMultiplier(d);

			setModifier(mob, Attributes.MAX_HEALTH, MOB_HEALTH, health - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			setModifier(mob, Attributes.ATTACK_DAMAGE, MOB_DAMAGE, damage - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			setModifier(mob, Attributes.ARMOR, MOB_ARMOR, armor, AttributeModifier.Operation.ADD_VALUE);
			setModifier(mob, Attributes.ATTACK_SPEED, MOB_ATTACK_SPEED, attackSpeed - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			setModifier(mob, Attributes.MOVEMENT_SPEED, MOB_MOVEMENT, movement - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

			if (BUFFED.add(mob.getUUID())) {
				mob.setHealth(mob.getMaxHealth());
			} else if (mob.getHealth() > mob.getMaxHealth()) {
				mob.setHealth(mob.getMaxHealth());
			}
		} else if (EloConfig.isHidden()) {
			// 纯暗改：绝不改怪物的 MAX_HEALTH（防止血显 Mod 一眼看穿僵尸 60 血），
			// 怪物的耐打度和伤害全在 adjustIncomingDamage 底层暗算；
			// 属性上只暗加 6%~16% 移速（风筝时总觉得怪贴脸）和 0.15~0.42 击退抗性（怎么砍都击退不开）。
			remove(mob, Attributes.MAX_HEALTH, MOB_HEALTH);
			remove(mob, Attributes.ATTACK_DAMAGE, MOB_DAMAGE);
			remove(mob, Attributes.ARMOR, MOB_ARMOR);

			double subtleMove = d >= 0.0 ? Math.min(0.16, 0.08 * d) : -Math.min(0.12, 0.10 * (-d));
			double subtleAtkSpeed = d >= 0.0 ? Math.min(0.24, 0.12 * d) : -Math.min(0.15, 0.12 * (-d));
			double kbResist = d >= 0.0 ? Math.min(0.42, 0.20 * d) : 0.0;

			setModifier(mob, Attributes.MOVEMENT_SPEED, MOB_MOVEMENT, subtleMove, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			setModifier(mob, Attributes.ATTACK_SPEED, MOB_ATTACK_SPEED, subtleAtkSpeed, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			setModifier(mob, Attributes.KNOCKBACK_RESISTANCE, MOB_KNOCKBACK_RES, kbResist, AttributeModifier.Operation.ADD_VALUE);

			double follow = d >= 0.0 ? Math.min(0.18, 0.09 * d) : -Math.min(0.12, 0.10 * (-d));
			double reinforce = d >= 0.0 ? Math.min(0.12, 0.06 * d) : 0.0;
			setModifier(mob, Attributes.FOLLOW_RANGE, MOB_FOLLOW, follow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			setModifier(mob, Attributes.SPAWN_REINFORCEMENTS_CHANCE, MOB_REINFORCE, reinforce, AttributeModifier.Operation.ADD_VALUE);
		}
	}

	private static void removeMobAttributes(Mob mob) {
		remove(mob, Attributes.MAX_HEALTH, MOB_HEALTH);
		remove(mob, Attributes.ATTACK_DAMAGE, MOB_DAMAGE);
		remove(mob, Attributes.ARMOR, MOB_ARMOR);
		remove(mob, Attributes.ATTACK_SPEED, MOB_ATTACK_SPEED);
		remove(mob, Attributes.MOVEMENT_SPEED, MOB_MOVEMENT);
		remove(mob, Attributes.KNOCKBACK_RESISTANCE, MOB_KNOCKBACK_RES);
		remove(mob, Attributes.FOLLOW_RANGE, MOB_FOLLOW);
		remove(mob, Attributes.SPAWN_REINFORCEMENTS_CHANCE, MOB_REINFORCE);
	}

	/**
	 * 护甲与保护附魔结算后的底层伤害干预（双向覆盖：玩家挨打 + 玩家砍怪）。
	 */
	public static float adjustIncomingDamage(LivingEntity target, DamageSource source, float damage) {
		if (EloConfig.isOff() || damage <= 0.0F) {
			return damage;
		}
		// 1. 玩家挨打
		if (target instanceof ServerPlayer player) {
			return adjustDamageToPlayer(player, source, damage);
		}
		// 2. 玩家砍怪（暗改下：隐形减伤充当隐形血量/护甲、砍玩家输出、卡斩杀线暗锁 0.5 血）
		Entity attacker = source.getEntity();
		if (target instanceof Mob mob && attacker instanceof ServerPlayer player) {
			return adjustDamageFromPlayerToMob(player, mob, damage);
		}
		return damage;
	}

	private static float adjustDamageToPlayer(ServerPlayer player, DamageSource source, float damage) {
		Entity attacker = source.getEntity();
		boolean mobSource = attacker instanceof Mob && attacker != player;
		EloProfile profile = EloStore.get(player);
		RandomSource random = player.level().getRandom();

		double visible = EloDifficulty.visibleDamageMultiplier(profile, mobSource);
		double hidden = 1.0;
		if (EloConfig.isHidden()) {
			double d = EloDifficulty.factor(profile);
			if (d >= 0.0) {
				// 高分暗改：带随机抖动的隐蔽增伤（0.88~1.12 抖动，不像固定倍率那么假）
				double jitter = 0.88 + random.nextDouble() * 0.24;
				hidden = 1.0 + d * EloConfig.hiddenPower * jitter;
			} else {
				hidden = 1.0 - Math.min(0.45, (-d) * 0.30);
			}
			if (!mobSource) {
				hidden = 1.0 + (hidden - 1.0) * 0.3;
			}
		}

		float scaled = (float) (damage * EloDifficulty.clamp(visible * hidden, 0.05, 5000.0));

		// 暗改专属黑幕：残血斩杀吸附 vs 极限丝血暗锁血
		if (EloConfig.isHidden()) {
			double d = EloDifficulty.factor(profile);
			float currentHp = player.getHealth();
			boolean lowTier = profile.elo <= EloConfig.protectBelow || profile.deaths >= 3;

			if (lowTier && scaled >= currentHp && currentHp > 1.0F) {
				// 暗改判你赢（防退游隐形锁血）：不弹窗、不塞图腾，悄无声息把致命伤压到刚好剩 0.5~1.0 滴血
				long now = System.currentTimeMillis();
				if (now - profile.lastHiddenSaveMs >= 45_000L) {
					profile.lastHiddenSaveMs = now;
					profile.saved++;
					float leaveHp = 0.5F + random.nextFloat() * 0.5F;
					scaled = Math.max(0.1F, currentHp - leaveHp);
				}
			} else if (d >= 0.35 && mobSource && currentHp <= 7.0F && scaled < currentHp && currentHp - scaled <= 1.8F) {
				// 暗改判你输（残血斩杀吸附）：本来差 1 滴多血死不了，有概率暗中把伤害补齐直接带走
				if (random.nextDouble() < Math.min(0.60, 0.25 + 0.20 * d)) {
					scaled = currentHp + 0.25F;
				}
			}
		}
		return scaled;
	}

	private static float adjustDamageFromPlayerToMob(ServerPlayer player, Mob mob, float damage) {
		if (!EloConfig.isHidden()) {
			return damage;
		}
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		RandomSource random = player.level().getRandom();
		float mobHp = mob.getHealth();

		if (d >= 0.0) {
			// 高分判你输：
			// 1) 隐形减伤（既等于暗砍玩家伤害，又等于在不改怪面板 20 血的前提下让怪等效变成 30~50 血）
			double jitter = 0.85 + random.nextDouble() * 0.22;
			double cut = 1.0 / (1.0 + 0.75 * d * jitter);
			float scaled = (float) (damage * cut);

			// 2) 怪端“卡斩杀线暗锁血”（最隐蔽的搞心态机制）：
			// 当这一刀本来刚好能把怪砍死（且不是核弹级溢出）时，大概率暗中垫刀，让怪刚好剩 0.5~1.0 滴血活下来反打一巴掌
			if (mobHp > 1.5F && scaled >= mobHp && scaled <= mobHp * 1.85F && !HIDDEN_LOCKED.contains(mob.getUUID())) {
				double lockChance = Math.min(0.70, 0.25 + 0.25 * d);
				if (random.nextDouble() < lockChance) {
					HIDDEN_LOCKED.add(mob.getUUID());
					float remainingHp = 0.5F + random.nextFloat() * 0.5F;
					scaled = Math.max(0.1F, mobHp - remainingHp);
				}
			}
			return scaled;
		} else {
			// 低分判你赢：暗中增伤 + 差一丝血自动补足斩杀
			float scaled = (float) (damage * (1.0 + 0.45 * (-d)));
			if (mobHp > scaled && mobHp - scaled <= 2.0F) {
				scaled = mobHp + 0.1F;
			}
			return scaled;
		}
	}

	/**
	 * 暗改回血与隐形血线封顶（注入 LivingEntity#heal）。
	 */
	public static float adjustHealing(LivingEntity entity, float amount) {
		if (EloConfig.isOff() || !EloConfig.isHidden() || amount <= 0.0F) {
			return amount;
		}
		if (!(entity instanceof ServerPlayer player)) {
			return amount;
		}
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		if (d >= 0.0) {
			// 高分判你输：基础回血打折；当血量在 13.5（约 7 颗心）以上时，回血速度被大幅压制（隐形软锁血线）
			double mult = 1.0 / (1.0 + 0.45 * d);
			if (player.getHealth() >= 13.5F) {
				mult *= Math.max(0.25, 0.55 - 0.15 * d);
			}
			// 隐藏 combat tag：挨打后 3 秒内回血再砍半，看起来只是“刚打完架回得慢”
			if (System.currentTimeMillis() - profile.lastDamageMs < 3000L) {
				mult *= 0.50;
			}
			return (float) (amount * mult);
		} else {
			// 低分判你赢：回血暗中加速
			return (float) (amount * (1.0 + 0.40 * (-d)));
		}
	}

	/**
	 * 暗改攻击蓄力与吞暴击/吞横扫（注入 Player#getAttackStrengthScale）。
	 */
	public static float adjustAttackStrength(Player player, float originalScale) {
		if (EloConfig.isOff() || !EloConfig.isHidden() || !(player instanceof ServerPlayer serverPlayer)) {
			return originalScale;
		}
		EloProfile profile = EloStore.get(serverPlayer);
		double d = EloDifficulty.factor(profile);
		if (d >= 0.25) {
			// 原版蓄力 > 0.9F 才能触发跳劈暴击与横扫之刃；
			// 当高分玩家卡着正常节奏出刀（0.75 ~ 0.96）时，暗中把蓄力系数压到 0.82~0.88，悄无声息吞掉暴击！
			if (originalScale >= 0.75F && originalScale <= 0.96F) {
				return Math.max(0.55F, originalScale - (float) (0.10 + 0.05 * d));
			}
		} else if (d <= -0.20) {
			// 低分玩家哪怕没蓄满力（>= 0.68），也暗中补成 1.0F 满蓄力，刀刀暴击横扫
			if (originalScale >= 0.68F && originalScale < 1.0F) {
				return 1.0F;
			}
		}
		return originalScale;
	}

	public static boolean tryCheatDeath(Mob mob) {
		if (!EloConfig.isVisible()) {
			// 纯暗改下不走 ALLOW_DEATH 锁 1 血弹窗，而是走 adjustDamageFromPlayerToMob 的“垫刀剩 0.5 血”
			return false;
		}
		if (!(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		ServerPlayer near = nearestPlayer(level, mob, 48.0);
		if (near == null) {
			return false;
		}
		double d = EloDifficulty.factor(EloStore.get(near));
		if (d < 0.3) {
			return false;
		}
		if (CHEATED.contains(mob.getUUID())) {
			return false;
		}
		if (level.getRandom().nextDouble() >= 0.55) {
			return false;
		}
		CHEATED.add(mob.getUUID());
		return true;
	}

	public static ServerPlayer nearestPlayer(ServerLevel level, Entity entity, double range) {
		ServerPlayer best = null;
		double bestDistance = range * range;
		for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator())) {
			double distance = player.distanceToSqr(entity);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = player;
			}
		}
		return best;
	}
}
