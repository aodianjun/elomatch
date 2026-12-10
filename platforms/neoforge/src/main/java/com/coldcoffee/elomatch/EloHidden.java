package com.coldcoffee.elomatch;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 暗改数值库：所有方法只在 HIDDEN 开启时生效，且只在客户端无面板/无提示的层面做小幅偏置。
 */
public final class EloHidden {
	private EloHidden() {
	}

	public static boolean active() {
		return EloConfig.isHidden() && !EloConfig.isOff();
	}

	private static double d(ServerPlayer player) {
		return EloDifficulty.factor(EloStore.get(player));
	}

	private static double jitter(double base, double spread) {
		return base * (1.0 + (ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0) * spread);
	}

	public static double enchantProtectionMultiplier(ServerPlayer player) {
		if (!active()) return 1.0;
		double d = d(player);
		double m = d >= 0.0 ? 1.0 - Math.min(0.35, 0.12 * d) : 1.0 + Math.min(0.25, 0.12 * (-d));
		return jitter(m, 0.04);
	}

	public static double enchantDamageMultiplier(ServerPlayer player) {
		if (!active()) return 1.0;
		double d = d(player);
		double m = d >= 0.0 ? 1.0 - Math.min(0.25, 0.08 * d) : 1.0 + Math.min(0.20, 0.08 * (-d));
		return jitter(m, 0.04);
	}

	public static double crossbowChargeMultiplier(ServerPlayer player) {
		if (!active()) return 1.0;
		double d = d(player);
		return d >= 0.0 ? 1.0 + 0.12 * d : 1.0 - 0.12 * (-d);
	}

	public static double knockbackMultiplier(ServerPlayer player) {
		if (!active()) return 1.0;
		double d = d(player);
		return d >= 0.0 ? 1.0 - 0.10 * d : 1.0 + 0.10 * (-d);
	}

	public static double armorEffectivenessMultiplier(ServerPlayer player) {
		if (!active()) return 1.0;
		double d = d(player);
		double m = d >= 0.0 ? 1.0 - 0.10 * d : 1.0 + 0.08 * (-d);
		return jitter(m, 0.03);
	}

	public static boolean adjustCrit(ServerPlayer player, boolean original) {
		if (!active()) return original;
		double d = d(player);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (d >= 0.25 && original && random.nextDouble() < Math.min(0.35, 0.12 + 0.10 * d)) {
			return false;
		}
		if (d <= -0.20 && !original && random.nextDouble() < 0.20) {
			return true;
		}
		return original;
	}

	public static float shieldDamageMultiplier(ServerPlayer player) {
		if (!active()) return 1.0F;
		double d = d(player);
		return (float) (d >= 0.0 ? 1.0 + 0.15 * d : 1.0 - 0.15 * (-d));
	}

	public static MobEffectInstance adjustEffectDuration(ServerPlayer player, MobEffectInstance instance) {
		if (!active()) return instance;
		double d = d(player);
		boolean beneficial = instance.getEffect().value().isBeneficial();
		double multiplier;
		if (d >= 0.0) {
			multiplier = beneficial ? 1.0 - Math.min(0.25, 0.10 * d) : 1.0 + Math.min(0.30, 0.12 * d);
		} else {
			multiplier = beneficial ? 1.0 + Math.min(0.20, 0.10 * (-d)) : 1.0 - Math.min(0.20, 0.10 * (-d));
		}
		return instance.withScaledDuration((float) multiplier);
	}

	public static float exhaustionMultiplier(ServerPlayer player) {
		if (!active()) return 1.0F;
		double d = d(player);
		return (float) (d >= 0.0 ? 1.0 + 0.18 * d : 1.0 - 0.15 * (-d));
	}

	public static float projectileUncertaintyMultiplier(ServerPlayer player) {
		if (!active()) return 1.0F;
		double d = d(player);
		return (float) (d >= 0.0 ? 1.0 + 0.35 * d : 1.0 - 0.25 * (-d));
	}

	public static int creeperFuseTicks(ServerPlayer player, int original) {
		if (!active()) return original;
		double d = d(player);
		double factor = d >= 0.0 ? 1.0 - Math.min(0.30, 0.15 * d) : 1.0 + Math.min(0.35, 0.15 * (-d));
		return Math.max(8, (int) Math.round(original * factor));
	}

	public static int creeperExplosionRadius(ServerPlayer player, int original) {
		if (!active()) return original;
		double d = d(player);
		return Math.max(1, original + (int) Math.round(0.8 * d));
	}

	public static boolean villagerRestock(ServerPlayer player, boolean original) {
		if (!active()) return original;
		double d = d(player);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (d >= 0.30 && original && random.nextDouble() < Math.min(0.55, 0.25 + 0.12 * d)) {
			return false;
		}
		if (d <= -0.20 && !original && random.nextDouble() < 0.30) {
			return true;
		}
		return original;
	}

	public static int villagerPriceDiff(ServerPlayer player) {
		if (!active()) return 0;
		double d = d(player);
		if (d >= 0.30) return (int) Math.min(4, 1 + Math.round(d));
		if (d <= -0.20) return -(int) Math.min(4, 1 + Math.round(-d));
		return 0;
	}

	public static int durabilityDamage(ServerPlayer player, int original) {
		if (!active()) return original;
		double d = d(player);
		double factor = d >= 0.0 ? 1.0 + Math.min(0.35, 0.15 * d) : 1.0 - Math.min(0.25, 0.12 * (-d));
		return Math.max(1, (int) Math.round(original * factor));
	}

	public static int anvilCost(ServerPlayer player, int original) {
		if (!active()) return original;
		double d = d(player);
		double factor = d >= 0.0 ? 1.0 + Math.min(0.40, 0.18 * d) : 1.0 - Math.min(0.30, 0.15 * (-d));
		return Math.max(1, (int) Math.round(original * factor));
	}

	public static int adjustAge(ServerPlayer player, int original) {
		if (!active()) return original;
		double d = d(player);
		double factor = d >= 0.0 ? 1.0 - Math.min(0.25, 0.12 * d) : 1.0 + Math.min(0.25, 0.12 * (-d));
		return (int) Math.round(original * factor);
	}

	public static float mobProjectileUncertainty(ServerPlayer player) {
		if (!active()) return 1.0F;
		double d = d(player);
		return (float) (d >= 0.0 ? 1.0 - 0.35 * d : 1.0 + 0.30 * (-d));
	}
}
