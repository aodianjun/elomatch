package com.coldcoffee.elomatch.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Spider;
import org.bukkit.entity.Witch;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class EloMatchPlugin extends JavaPlugin {
	private static final List<Class<? extends LivingEntity>> MOBS = List.of(
			Zombie.class, Skeleton.class, Spider.class, Creeper.class, Witch.class, Enderman.class
	);

	private EloListener listener;
	private int slowTick;

	@Override
	public void onEnable() {
		EloConfig.load(this);
		EloStore.load(this);
		listener = new EloListener(this);
		getServer().getPluginManager().registerEvents(listener, this);
		EloCommands commands = new EloCommands(this, listener);
		if (getCommand("elomatch") != null) {
			getCommand("elomatch").setExecutor(commands);
			getCommand("elomatch").setTabCompleter(commands);
		}
		Bukkit.getScheduler().runTaskTimer(this, this::tickPlayers, 20L, 20L);
		Bukkit.getScheduler().runTaskTimer(this, this::tickSpawn, 60L, Math.max(20, EloConfig.spawnIntervalTicks));
		Bukkit.getScheduler().runTaskTimer(this, () -> EloStore.save(this), 6000L, 6000L);
		getLogger().info("[ELO] Bukkit/Paper matchmaking loaded, mode=" + EloConfig.mode);
	}

	@Override
	public void onDisable() {
		EloStore.save(this);
	}

	private void tickPlayers() {
		if (EloConfig.isOff()) {
			return;
		}
		long now = System.currentTimeMillis();
		boolean growBabies = ++slowTick % 5 == 0;
		for (Player player : Bukkit.getOnlinePlayers()) {
			if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
				continue;
			}
			EloProfile profile = EloStore.get(player);
			EloHiddenBukkit.applyPlayerAttributes(this, player);
			EloChickenBukkit.trackDistance(player);
			if (growBabies) {
				growBabies(player);
				tickVillagers(player);
			}
			if (now - profile.lastDamageMs >= 300_000L && now - profile.lastRewardMs >= 300_000L) {
				profile.lastRewardMs = now;
				profile.elo = EloDifficulty.clamp(profile.elo + 8.0, 0.0, EloConfig.maxElo);
				if (EloConfig.isVisible()) {
					EloUtil.msg(player, "检测到高手：5 分钟没挨打，已为你匹配更高强度。");
				}
			}
		}
	}

	private void growBabies(Player player) {
		if (!EloHiddenBukkit.active()) {
			return;
		}
		double d = EloHiddenBukkit.d(player);
		if (d > -0.20 && d < 0.20) {
			return;
		}
		for (org.bukkit.entity.Entity entity : player.getWorld().getNearbyEntities(player.getLocation(), 32.0, 32.0, 32.0)) {
			if (entity instanceof Ageable ageable && ageable.getAge() < 0) {
				ageable.setAge(ageable.getAge() + (d >= 0.0 ? -1 : 1));
			}
		}
	}

	private void tickVillagers(Player player) {
		if (!EloHiddenBukkit.active()) {
			return;
		}
		double d = EloHiddenBukkit.d(player);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (org.bukkit.entity.Entity entity : player.getWorld().getNearbyEntities(player.getLocation(), 32.0, 32.0, 32.0)) {
			if (!(entity instanceof org.bukkit.entity.Villager villager)) {
				continue;
			}
			if (d >= 0.30) {
				// 高分：把今日补货次数顶到上限，村民基本不再补货
				villager.setRestocksToday(Math.max(villager.getRestocksToday(), 2));
			} else if (d <= -0.20 && villager.getRestocksToday() > 0 && random.nextDouble() < 0.35) {
				// 低分：偶尔直接补货，交易列表更快刷新
				villager.restock();
			}
		}
	}

	private void tickSpawn() {
		if (EloConfig.isOff()) {
			return;
		}
		for (Player player : Bukkit.getOnlinePlayers()) {
			if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
				continue;
			}
			EloProfile profile = EloStore.get(player);
			double d = EloDifficulty.factor(profile);
			if (EloConfig.isVisible()) {
				int attempts = Math.min(6, (int) Math.floor(Math.max(0.0, d) * 2.0 + 1.0 + Math.min(3.0, profile.punish * 0.2)));
				for (int i = 0; i < attempts; i++) {
					trySpawn(player, profile, d, false);
				}
			} else if (EloConfig.isHidden() && d >= 0.15) {
				int attempts = d >= 0.9 ? 2 : 1;
				for (int i = 0; i < attempts; i++) {
					trySpawn(player, profile, d, true);
				}
			}
		}
	}

	private void trySpawn(Player player, EloProfile profile, double d, boolean hidden) {
		World world = player.getWorld();
		if (world.getEnvironment() == World.Environment.THE_END) {
			return;
		}
		int nearby = 0;
		Collection<org.bukkit.entity.Entity> entities = world.getNearbyEntities(player.getLocation(), 48.0, 48.0, 48.0);
		for (org.bukkit.entity.Entity entity : entities) {
			if (entity instanceof Monster) {
				nearby++;
			}
		}
		if (nearby >= EloConfig.maxMobsPerPlayer) {
			return;
		}
		Location location = EloMobAttributes.findSpawnLocation(world, player, hidden);
		if (location == null) {
			return;
		}
		Class<? extends LivingEntity> clazz = MOBS.get(ThreadLocalRandom.current().nextInt(MOBS.size()));
		@SuppressWarnings("unchecked")
		Class<LivingEntity> type = (Class<LivingEntity>) clazz;
		LivingEntity spawned = world.spawn(location, type, CreatureSpawnEvent.SpawnReason.CUSTOM, false, null);
		if (spawned instanceof Mob mob) {
			mob.setTarget(player);
		}
	}
}
