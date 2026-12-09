package com.coldcoffee.elomatch;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class EloSpawner {
	private static final List<EntityType<?>> OVERWORLD_MOBS = List.of(
			EntityTypes.ZOMBIE,
			EntityTypes.SKELETON,
			EntityTypes.SPIDER,
			EntityTypes.CREEPER,
			EntityTypes.WITCH,
			EntityTypes.ENDERMAN
	);

	private static final List<EntityType<?>> VISIBLE_CHAOS_MOBS = List.of(
			EntityTypes.ZOMBIE,
			EntityTypes.SKELETON,
			EntityTypes.SPIDER,
			EntityTypes.CREEPER,
			EntityTypes.WITCH,
			EntityTypes.ENDERMAN,
			EntityTypes.HUSK,
			EntityTypes.STRAY,
			EntityTypes.DROWNED,
			EntityTypes.PHANTOM
	);

	private static final List<EntityType<?>> NETHER_MOBS = List.of(
			EntityTypes.BLAZE,
			EntityTypes.WITHER_SKELETON,
			EntityTypes.PIGLIN,
			EntityTypes.PIGLIN_BRUTE,
			EntityTypes.ZOMBIFIED_PIGLIN
	);

	private EloSpawner() {
	}

	public static void tick(MinecraftServer server) {
		if (EloConfig.isOff()) {
			return;
		}
		for (ServerLevel level : server.getAllLevels()) {
			if (level.getDifficulty() == Difficulty.PEACEFUL) {
				continue;
			}
			for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator() && !p.isCreative())) {
				EloProfile profile = EloStore.get(player);
				double d = EloDifficulty.factor(profile);

				int nearby = 0;
				List<Mob> mobsAround = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0));
				for (Mob mob : mobsAround) {
					if (mob instanceof Enemy) {
						nearby++;
					}
				}

				if (EloConfig.isVisible()) {
					// 1. 明改刷怪：无视亮度、在玻璃/树叶/半砖等透明或不完整方块上公然贴脸刷怪
					if (nearby >= EloConfig.maxMobsPerPlayer) {
						continue;
					}
					int attempts = Math.min(6, (int) Math.floor(Math.max(0.0, d) * 2.0 + 1.0 + Math.min(3.0, profile.punish * 0.2)));
					for (int i = 0; i < attempts; i++) {
						tryVisibleSpawn(level, player);
					}
				} else if (EloConfig.isHidden()) {
					// 2. 暗改刷怪：绝不在玻璃/亮处贴脸凭空变怪！
					// 高分判你输：只在玩家身后视线盲区（20~34格）、光照 <= 7 的实心暗处悄然补 1~2 只符合当前维度的原生怪；
					// 低分判你赢：暗中清掉玩家背后远处的怪或解除仇恨，让生存压力不知不觉变小。
					if (d >= 0.15) {
						if (nearby >= Math.min(32, EloConfig.maxMobsPerPlayer)) {
							continue;
						}
						int subtleAttempts = d >= 0.9 ? 2 : 1;
						for (int i = 0; i < subtleAttempts; i++) {
							tryHiddenBlindSpotSpawn(level, player);
						}
					} else if (d <= -0.15 || profile.deaths >= 3) {
						relieveLowEloPressure(player, mobsAround);
					}
				}
			}
		}
	}

	private static void tryVisibleSpawn(ServerLevel level, ServerPlayer player) {
		RandomSource random = level.getRandom();
		int x = player.getBlockX() + random.nextInt(33) - 16;
		int z = player.getBlockZ() + random.nextInt(33) - 16;
		int dx = x - player.getBlockX();
		int dz = z - player.getBlockZ();
		if (dx * dx + dz * dz < 64) {
			x += dx >= 0 ? 8 : -8;
		}
		int startY = player.getBlockY() + random.nextInt(17) - 8;
		BlockPos target = null;
		for (int i = 0; i < 24; i++) {
			BlockPos pos = new BlockPos(x, startY - i, z);
			if (!level.isInWorldBounds(pos)) {
				continue;
			}
			// 明改：只要脚下不是空气（玻璃、树叶、半砖、楼梯全都可以），且完全无视光照亮度
			if (level.getBlockState(pos).isAir()
					&& level.getBlockState(pos.above()).isAir()
					&& !level.getBlockState(pos.below()).isAir()) {
				target = pos;
				break;
			}
		}
		if (target == null) {
			return;
		}
		EntityType<?> type = VISIBLE_CHAOS_MOBS.get(random.nextInt(VISIBLE_CHAOS_MOBS.size()));
		Entity entity = type.spawn(level, target, EntitySpawnReason.EVENT);
		if (entity instanceof Mob mob) {
			mob.setPersistenceRequired();
			mob.setTarget(player);
			EloCombat.applyMobAttributes(mob, level);
		}
	}

	private static void tryHiddenBlindSpotSpawn(ServerLevel level, ServerPlayer player) {
		if (level.dimension().equals(Level.END)) {
			return;
		}
		RandomSource random = level.getRandom();
		Vec3 look = player.getLookAngle();
		Vec3 horizontalLook = new Vec3(look.x, 0.0, look.z).normalize();
		if (horizontalLook.lengthSqr() < 1.0E-4) {
			horizontalLook = new Vec3(1.0, 0.0, 0.0);
		}

		for (int tryIdx = 0; tryIdx < 6; tryIdx++) {
			// 在玩家背后夹角（与视线相反方向 ±70 度）且距离 20~34 格处取点
			double angle = Math.atan2(-horizontalLook.z, -horizontalLook.x) + (random.nextDouble() - 0.5) * 2.2;
			double dist = 20.0 + random.nextDouble() * 14.0;
			int x = player.getBlockX() + (int) Math.round(Math.cos(angle) * dist);
			int z = player.getBlockZ() + (int) Math.round(Math.sin(angle) * dist);
			int startY = player.getBlockY() + random.nextInt(13) - 4;

			for (int i = 0; i < 16; i++) {
				BlockPos pos = new BlockPos(x, startY - i, z);
				if (!level.isInWorldBounds(pos)) {
					continue;
				}
				BlockPos below = pos.below();
				if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
					continue;
				}
				// 暗改铁律：必须脚下是完整实心方块（绝不在玻璃/半砖/树叶上刷），且光照亮度 <= 7（真暗处）
				if (!level.getBlockState(below).isCollisionShapeFullBlock(level, below)) {
					continue;
				}
				if (level.getMaxLocalRawBrightness(pos) > 7) {
					continue;
				}
				// 二次确认在玩家视线盲区（dot < -0.1）
				Vec3 toSpawn = new Vec3(pos.getX() - player.getX(), 0.0, pos.getZ() - player.getZ()).normalize();
				if (horizontalLook.dot(toSpawn) > -0.10) {
					continue;
				}

				List<EntityType<?>> pool = level.dimension().equals(Level.NETHER) ? NETHER_MOBS : OVERWORLD_MOBS;
				EntityType<?> type = pool.get(random.nextInt(pool.size()));
				Entity entity = type.spawn(level, pos, EntitySpawnReason.NATURAL);
				if (entity instanceof Mob mob) {
					EloCombat.applyMobAttributes(mob, level);
				}
				return;
			}
		}
	}

	private static void relieveLowEloPressure(ServerPlayer player, List<Mob> mobsAround) {
		Vec3 look = player.getLookAngle();
		for (Mob mob : mobsAround) {
			if (!(mob instanceof Enemy) || mob.isRemoved()) {
				continue;
			}
			double distSqr = player.distanceToSqr(mob);
			if (distSqr < 18.0 * 18.0) {
				continue;
			}
			Vec3 toMob = new Vec3(mob.getX() - player.getX(), 0.0, mob.getZ() - player.getZ()).normalize();
			// 如果怪在玩家视线背后且距离 > 18 格，暗中清除它的仇恨甚至悄然刷走 1 只，减轻围殴压力
			if (look.dot(toMob) < -0.20) {
				if (mob.getTarget() == player) {
					mob.setTarget(null);
				}
				if (distSqr > 26.0 * 26.0 && player.level().getRandom().nextDouble() < 0.35) {
					mob.discard();
					break;
				}
			}
		}
	}
}
