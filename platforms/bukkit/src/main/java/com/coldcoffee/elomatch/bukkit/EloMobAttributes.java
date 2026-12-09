package com.coldcoffee.elomatch.bukkit;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;

import java.util.concurrent.ThreadLocalRandom;

public final class EloMobAttributes {
	private EloMobAttributes() {
	}

	public static void applyVisible(LivingEntity mob, Player near, double d) {
		if (!(mob instanceof Monster)) {
			return;
		}
		double health = EloDifficulty.mobHealthMultiplier(d);
		double damage = EloDifficulty.mobDamageMultiplier(d);
		double armor = EloDifficulty.mobArmorBonus(d);
		double speed = EloDifficulty.mobSpeedMultiplier(d);

		AttributeInstance max = mob.getAttribute(Attribute.MAX_HEALTH);
		if (max != null) {
			max.setBaseValue(Math.max(1.0, max.getBaseValue() * health));
			mob.setHealth(max.getValue());
		}
		AttributeInstance attack = mob.getAttribute(Attribute.ATTACK_DAMAGE);
		if (attack != null) {
			attack.setBaseValue(Math.max(0.5, attack.getBaseValue() * damage));
		}
		AttributeInstance armorAttr = mob.getAttribute(Attribute.ARMOR);
		if (armorAttr != null) {
			armorAttr.setBaseValue(Math.max(0.0, armorAttr.getBaseValue() + armor));
		}
		AttributeInstance move = mob.getAttribute(Attribute.MOVEMENT_SPEED);
		if (move != null) {
			move.setBaseValue(Math.max(0.01, move.getBaseValue() * speed));
		}
	}

	public static Location findSpawnLocation(World world, Player player, boolean hidden) {
		Location base = player.getLocation();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Vector3 look = hidden ? behind(player) : null;

		for (int attempt = 0; attempt < 8; attempt++) {
			int dx;
			int dz;
			if (hidden) {
				double angle = Math.atan2(-look.z, -look.x) + (random.nextDouble() - 0.5) * 2.0;
				double dist = 20.0 + random.nextDouble() * 14.0;
				dx = (int) Math.round(Math.cos(angle) * dist);
				dz = (int) Math.round(Math.sin(angle) * dist);
			} else {
				dx = random.nextInt(33) - 16;
				dz = random.nextInt(33) - 16;
			}
			int x = base.getBlockX() + dx;
			int z = base.getBlockZ() + dz;
			int y = base.getBlockY() + random.nextInt(17) - 8;
			for (int i = 0; i < 16; i++) {
				Location loc = new Location(world, x + 0.5, y - i, z + 0.5);
				Material below = world.getBlockAt(loc).getRelative(org.bukkit.block.BlockFace.DOWN).getType();
				if (!below.isSolid()) {
					continue;
				}
				if (!world.getBlockAt(loc).isEmpty() || !world.getBlockAt(loc.clone().add(0, 1, 0)).isEmpty()) {
					continue;
				}
				if (hidden) {
					if (below.isOccluding() == false) {
						continue;
					}
					if (world.getBlockAt(loc).getLightLevel() > 7) {
						continue;
					}
					double dot = look.x * dx + look.z * dz;
					if (dot > -4.0) {
						continue;
					}
				}
				return loc;
			}
		}
		return null;
	}

	private static Vector3 behind(Player player) {
		org.bukkit.util.Vector direction = player.getLocation().getDirection();
		double x = direction.getX();
		double z = direction.getZ();
		double len = Math.sqrt(x * x + z * z);
		if (len < 1.0E-4) {
			return new Vector3(1.0, 0.0);
		}
		return new Vector3(x / len, z / len);
	}

	private record Vector3(double x, double z) {
	}
}
