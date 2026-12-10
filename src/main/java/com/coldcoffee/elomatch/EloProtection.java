package com.coldcoffee.elomatch;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class EloProtection {
	private EloProtection() {
	}

	public static boolean allowPlayerDeath(ServerPlayer player, DamageSource source, float damage) {
		if (EloConfig.isOff()) {
			return true;
		}
		EloProfile profile = EloStore.get(player);
		if (EloChicken.isChicken(profile)) {
			return true;
		}
		boolean midLow = profile.elo <= EloConfig.protectBelow || profile.deaths >= 3;
		if (!midLow) {
			return true;
		}
		long now = System.currentTimeMillis();
		if (now - profile.lastTotemMs < EloConfig.protectCooldownMs) {
			return true;
		}
		profile.lastTotemMs = now;
		profile.saved++;

		if (!EloConfig.isVisible() && EloConfig.isHidden()) {
			// 纯暗改兜底：如果超额伤害漏过了 adjustDamageToPlayer，这里只静默把血量锁在 0.5 血免死，
			// 绝不往背包塞不死图腾、不挂金苹果粒子特效、不弹任何聊天消息！
			player.setHealth(0.5F);
			return false;
		}

		// 明改防退游保姆：取消死亡（天然死亡不掉落）、清空负面状态、套满 Buff、当场塞一个不死图腾
		player.setHealth(1.0F);
		player.removeAllEffects();
		player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1));
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1));

		ItemStack totem = new ItemStack(Items.TOTEM_OF_UNDYING);
		if (!player.getInventory().add(totem)) {
			ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), totem);
			player.level().addFreshEntity(drop);
		}

		EloManager.message(player, "检测到中游偏下玩家：本次死亡已取消，已补发不死图腾，物品不掉落。", false);
		return false;
	}

	public static boolean allowMobDeath(LivingEntity entity, DamageSource source, float damage) {
		if (!(entity instanceof Mob mob)) {
			return true;
		}
		if (!EloCombat.tryCheatDeath(mob)) {
			return true;
		}
		mob.setHealth(1.0F);
		if (EloConfig.isVisible() && mob.level() instanceof ServerLevel level) {
			EloManager.broadcastNear(level, mob, "怪物触发锁血：这刀没死。", 48.0);
		}
		return false;
	}
}
