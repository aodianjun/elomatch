package com.coldcoffee.elomatch.bukkit;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectTypeCategory;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class EloHiddenBukkit {
	private EloHiddenBukkit() {
	}

	public static boolean active() {
		return EloConfig.isHidden() && !EloConfig.isOff();
	}

	public static double d(Player player) {
		return EloDifficulty.factor(EloStore.get(player));
	}

	public static void applyPlayerAttributes(JavaPlugin plugin, Player player) {
		if (!active()) {
			clearPlayerAttributes(plugin, player);
			return;
		}
		double d = d(player);
		set(plugin, player, Attribute.ENTITY_INTERACTION_RANGE, "p_reach",
				d >= 0.0 ? -0.15 * d : 0.15 * (-d), AttributeModifier.Operation.ADD_NUMBER);
		set(plugin, player, Attribute.BLOCK_INTERACTION_RANGE, "p_block_reach",
				d >= 0.0 ? -0.10 * d : 0.10 * (-d), AttributeModifier.Operation.ADD_NUMBER);
		set(plugin, player, Attribute.GRAVITY, "p_gravity",
				d >= 0.0 ? 0.03 * d : -0.02 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.JUMP_STRENGTH, "p_jump",
				d >= 0.0 ? -0.04 * d : 0.05 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.FALL_DAMAGE_MULTIPLIER, "p_fall",
				d >= 0.0 ? 0.08 * d : -0.10 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.SAFE_FALL_DISTANCE, "p_safe_fall",
				d >= 0.0 ? -0.20 * d : 0.30 * (-d), AttributeModifier.Operation.ADD_NUMBER);
		set(plugin, player, Attribute.ATTACK_KNOCKBACK, "p_attack_kb",
				d >= 0.0 ? -0.10 * d : 0.10 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.KNOCKBACK_RESISTANCE, "p_kb_resist",
				d >= 0.0 ? -0.02 * d : 0.05 * (-d), AttributeModifier.Operation.ADD_NUMBER);
		set(plugin, player, Attribute.SWEEPING_DAMAGE_RATIO, "p_sweep",
				d >= 0.0 ? -0.12 * d : 0.12 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.SNEAKING_SPEED, "p_sneak",
				d >= 0.0 ? -0.05 * d : 0.05 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.BURNING_TIME, "p_burn",
				d >= 0.0 ? 0.08 * d : -0.10 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.OXYGEN_BONUS, "p_oxygen",
				d >= 0.0 ? -0.20 * d : 0.20 * (-d), AttributeModifier.Operation.ADD_NUMBER);
		set(plugin, player, Attribute.WATER_MOVEMENT_EFFICIENCY, "p_water",
				d >= 0.0 ? -0.08 * d : 0.08 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.MINING_EFFICIENCY, "p_mining",
				d >= 0.0 ? -0.05 * d : 0.08 * (-d), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, player, Attribute.BLOCK_BREAK_SPEED, "p_break",
				d >= 0.0 ? -0.05 * d : 0.08 * (-d), AttributeModifier.Operation.ADD_SCALAR);
	}

	private static void clearPlayerAttributes(JavaPlugin plugin, Player player) {
		for (String key : List.of("p_reach", "p_block_reach", "p_gravity", "p_jump", "p_fall",
				"p_safe_fall", "p_attack_kb", "p_kb_resist", "p_sweep", "p_sneak",
				"p_burn", "p_oxygen", "p_water", "p_mining", "p_break")) {
			remove(plugin, player, key);
		}
	}

	public static void applyHiddenMobAttributes(JavaPlugin plugin, LivingEntity mob, Player near) {
		if (!(mob instanceof Monster)) {
			return;
		}
		double d = d(near);
		set(plugin, mob, Attribute.FOLLOW_RANGE, "m_follow",
				d >= 0.0 ? Math.min(0.18, 0.09 * d) : -Math.min(0.12, 0.10 * (-d)), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, mob, Attribute.SPAWN_REINFORCEMENTS, "m_reinforce",
				d >= 0.0 ? Math.min(0.12, 0.06 * d) : 0.0, AttributeModifier.Operation.ADD_NUMBER);
		set(plugin, mob, Attribute.MOVEMENT_SPEED, "m_speed_hidden",
				d >= 0.0 ? Math.min(0.16, 0.08 * d) : -Math.min(0.12, 0.10 * (-d)), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, mob, Attribute.ATTACK_SPEED, "m_atkspeed_hidden",
				d >= 0.0 ? Math.min(0.24, 0.12 * d) : -Math.min(0.15, 0.12 * (-d)), AttributeModifier.Operation.ADD_SCALAR);
		set(plugin, mob, Attribute.KNOCKBACK_RESISTANCE, "m_kb_hidden",
				d >= 0.0 ? Math.min(0.42, 0.20 * d) : 0.0, AttributeModifier.Operation.ADD_NUMBER);
	}

	public static void applyCreeper(Creeper creeper, Player near) {
		if (!active()) {
			return;
		}
		double d = d(near);
		int baseFuse = Math.max(8, creeper.getMaxFuseTicks());
		int baseRadius = Math.max(1, creeper.getExplosionRadius());
		double fuseFactor = d >= 0.0 ? 1.0 - Math.min(0.30, 0.15 * d) : 1.0 + Math.min(0.35, 0.15 * (-d));
		creeper.setMaxFuseTicks(Math.max(8, (int) Math.round(baseFuse * fuseFactor)));
		creeper.setExplosionRadius(Math.max(1, baseRadius + (int) Math.round(0.8 * d)));
	}

	public static int durability(Player player, int original) {
		if (!active()) {
			return original;
		}
		double d = d(player);
		double factor = d >= 0.0 ? 1.0 + Math.min(0.35, 0.15 * d) : 1.0 - Math.min(0.25, 0.12 * (-d));
		return Math.max(1, (int) Math.round(original * factor));
	}

	public static double meleeDamage(Player player, double damage) {
		if (!active()) {
			return damage;
		}
		double d = d(player);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (d >= 0.25 && random.nextDouble() < Math.min(0.35, 0.12 + 0.10 * d)) {
			return damage * 0.75;
		}
		if (d <= -0.20 && random.nextDouble() < 0.20) {
			return damage * 1.20;
		}
		return damage;
	}

	public static double shieldDamage(Player player, double damage) {
		if (!active()) {
			return damage;
		}
		double d = d(player);
		return d >= 0.0 ? damage * (1.0 + 0.15 * d) : damage * (1.0 - 0.15 * (-d));
	}

	public static int effectDuration(Player player, org.bukkit.potion.PotionEffect effect) {
		if (!active() || effect.getDuration() <= 0) {
			return effect.getDuration();
		}
		double d = d(player);
		boolean beneficial = effect.getType().getCategory() == PotionEffectTypeCategory.BENEFICIAL;
		double factor;
		if (d >= 0.0) {
			factor = beneficial ? 1.0 - Math.min(0.25, 0.10 * d) : 1.0 + Math.min(0.30, 0.12 * d);
		} else {
			factor = beneficial ? 1.0 + Math.min(0.20, 0.10 * (-d)) : 1.0 - Math.min(0.20, 0.10 * (-d));
		}
		return Math.max(20, (int) Math.round(effect.getDuration() * factor));
	}

	public static int anvilCost(Player player, int original) {
		if (!active()) {
			return original;
		}
		double d = d(player);
		double factor = d >= 0.0 ? 1.0 + Math.min(0.35, 0.18 * d) : 1.0 - Math.min(0.25, 0.15 * (-d));
		return Math.max(1, (int) Math.round(original * factor));
	}

	public static float projectileSpread(Player player) {
		if (!active()) {
			return 1.0F;
		}
		double d = d(player);
		return (float) (d >= 0.0 ? 1.0 + 0.35 * d : 1.0 - 0.25 * (-d));
	}

	public static void jitterProjectile(org.bukkit.entity.Projectile projectile, Player player) {
		if (!active() || player == null) {
			return;
		}
		double scale = 0.035 * projectileSpread(player);
		Vector velocity = projectile.getVelocity();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		velocity.add(new Vector(
				(random.nextDouble() * 2.0 - 1.0) * scale,
				(random.nextDouble() * 2.0 - 1.0) * scale,
				(random.nextDouble() * 2.0 - 1.0) * scale
		));
		projectile.setVelocity(velocity);
	}

	public static void jitterMobProjectile(org.bukkit.entity.Projectile projectile, Player player) {
		if (!active() || player == null) {
			return;
		}
		double d = d(player);
		double factor = d >= 0.0 ? 1.0 - 0.35 * d : 1.0 + 0.30 * (-d);
		double scale = 0.035 * factor;
		Vector velocity = projectile.getVelocity();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		velocity.add(new Vector(
				(random.nextDouble() * 2.0 - 1.0) * scale,
				(random.nextDouble() * 2.0 - 1.0) * scale,
				(random.nextDouble() * 2.0 - 1.0) * scale
		));
		projectile.setVelocity(velocity);
	}

	public static double lootMultiplier(Player player) {
		if (!active()) {
			return 1.0;
		}
		double d = d(player);
		return d >= 0.0 ? 1.0 / (1.0 + 0.7 * d) : 1.0 + 0.35 * (-d);
	}

	public static void adjustItem(ItemStack stack, Player player) {
		if (!active() || stack == null || stack.getType().isAir()) {
			return;
		}
		double multiplier = lootMultiplier(player);
		int count = (int) Math.round(stack.getAmount() * multiplier);
		stack.setAmount(Math.max(0, Math.min(stack.getType().getMaxStackSize(), count)));
	}

	private static void set(JavaPlugin plugin, LivingEntity entity, Attribute attribute, String key, double value, AttributeModifier.Operation operation) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		NamespacedKey namespacedKey = new NamespacedKey(plugin, key);
		instance.removeModifier(namespacedKey);
		if (Math.abs(value) > 1.0E-4) {
			instance.addTransientModifier(new AttributeModifier(namespacedKey, value, operation));
		}
	}

	private static void remove(JavaPlugin plugin, LivingEntity entity, String key) {
		AttributeInstance instance = entity.getAttribute(attributeFor(key));
		if (instance != null) {
			instance.removeModifier(new NamespacedKey(plugin, key));
		}
	}

	private static Attribute attributeFor(String key) {
		return switch (key) {
			case "p_reach" -> Attribute.ENTITY_INTERACTION_RANGE;
			case "p_block_reach" -> Attribute.BLOCK_INTERACTION_RANGE;
			case "p_gravity" -> Attribute.GRAVITY;
			case "p_jump" -> Attribute.JUMP_STRENGTH;
			case "p_fall" -> Attribute.FALL_DAMAGE_MULTIPLIER;
			case "p_safe_fall" -> Attribute.SAFE_FALL_DISTANCE;
			case "p_attack_kb" -> Attribute.ATTACK_KNOCKBACK;
			case "p_kb_resist" -> Attribute.KNOCKBACK_RESISTANCE;
			case "p_sweep" -> Attribute.SWEEPING_DAMAGE_RATIO;
			case "p_sneak" -> Attribute.SNEAKING_SPEED;
			case "p_burn" -> Attribute.BURNING_TIME;
			case "p_oxygen" -> Attribute.OXYGEN_BONUS;
			case "p_water" -> Attribute.WATER_MOVEMENT_EFFICIENCY;
			case "p_mining" -> Attribute.MINING_EFFICIENCY;
			case "p_break" -> Attribute.BLOCK_BREAK_SPEED;
			default -> Attribute.MAX_HEALTH;
		};
	}
}
