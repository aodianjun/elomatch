package com.coldcoffee.elomatch.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Evoker;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Ravager;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class EloListener implements Listener {
	private final EloMatchPlugin plugin;
	private final Set<UUID> reapplyingEffects = ConcurrentHashMap.newKeySet();
	private boolean spawningExtra;
	private boolean endRolled;
	private int dragonCount;

	public EloListener(EloMatchPlugin plugin) {
		this.plugin = plugin;
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		Player player = event.getPlayer();
		EloProfile profile = EloStore.get(player);
		long now = System.currentTimeMillis();
		if (profile.lastDamageMs == 0L) {
			profile.lastDamageMs = now;
		}
		if (profile.lastRewardMs == 0L) {
			profile.lastRewardMs = now;
		}
		if (EloConfig.isVisible()) {
			EloUtil.msg(player, "当前 ELO " + Math.round(profile.elo) + " [" + EloDifficulty.tier(profile.elo) + "] · 模式 " + EloConfig.mode);
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onDamage(EntityDamageEvent event) {
		if (EloConfig.isOff()) {
			return;
		}
		Entity entity = event.getEntity();
		if (entity instanceof Player player) {
			adjustPlayerDamage(event, player);
			return;
		}
		if (!(entity instanceof LivingEntity mob)) {
			return;
		}
		if (!(event instanceof EntityDamageByEntityEvent by) || !(by.getDamager() instanceof Player attacker)) {
			return;
		}
		if (!EloConfig.isHidden()) {
			return;
		}
		EloProfile profile = EloStore.get(attacker);
		double d = EloDifficulty.factor(profile);
		double cut = d >= 0.0 ? 1.0 / (1.0 + 0.75 * d) : 1.0 + 0.45 * (-d);
		event.setDamage(event.getDamage() * cut);
		event.setDamage(EloHiddenBukkit.meleeDamage(attacker, event.getDamage()));

		if (d <= -0.10) {
			double finalDamage = event.getFinalDamage();
			if (mob.getHealth() > finalDamage && mob.getHealth() - finalDamage <= 2.0) {
				event.setDamage(event.getDamage() + 2.0);
			}
		}
	}

	private void adjustPlayerDamage(EntityDamageEvent event, Player player) {
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		boolean mobSource = event instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof LivingEntity damager && !(damager instanceof Player);
		double visible = EloDifficulty.visibleDamageMultiplier(profile, mobSource);
		double hidden = EloDifficulty.hiddenDamageMultiplier(profile, mobSource);
		event.setDamage(event.getDamage() * EloDifficulty.clamp(visible * hidden, 0.05, 5000.0));
		ItemStack active = player.getActiveItem();
		if (active != null && active.getType() == Material.SHIELD) {
			event.setDamage(EloHiddenBukkit.shieldDamage(player, event.getDamage()));
		}

		long now = System.currentTimeMillis();
		double health = player.getHealth();
		double finalDamage = event.getFinalDamage();
		boolean chicken = EloChickenBukkit.isChicken(profile);
		boolean midLow = !chicken && (profile.elo <= EloConfig.protectBelow || profile.deaths >= 3);

		if (midLow && finalDamage >= health) {
			if (EloConfig.isHidden() && !EloConfig.isVisible()) {
				if (now - profile.lastHiddenSaveMs >= 45_000L) {
					profile.lastHiddenSaveMs = now;
					profile.saved++;
					event.setCancelled(true);
					player.setHealth(0.5);
					return;
				}
			} else if (EloConfig.isVisible() && now - profile.lastTotemMs >= EloConfig.protectCooldownMs) {
				profile.lastTotemMs = now;
				profile.saved++;
				event.setCancelled(true);
				player.setHealth(1.0);
				for (PotionEffect effect : player.getActivePotionEffects()) {
					player.removePotionEffect(effect.getType());
				}
				player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 240, 1));
				player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 120, 1));
				player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 120, 1));
				ItemStack totem = new ItemStack(Material.TOTEM_OF_UNDYING);
				if (!player.getInventory().addItem(totem).isEmpty()) {
					player.getWorld().dropItemNaturally(player.getLocation(), totem);
				}
				EloUtil.msg(player, "检测到中游偏下玩家：本次死亡已取消，已补发不死图腾，物品不掉落。");
				return;
			}
		}

		if (EloConfig.isHidden() && d >= 0.35 && mobSource && health <= 7.0 && finalDamage < health && health - finalDamage <= 1.8) {
			if (ThreadLocalRandom.current().nextDouble() < 0.55) {
				event.setDamage(event.getDamage() + 3.0);
			}
		}

		if (event instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof Monster) {
			EloLagBukkit.onMobHit(plugin, player);
		}

		profile.lastDamageMs = now;
		profile.punish += Math.min(2.0, finalDamage * 0.03);
		profile.elo = EloDifficulty.clamp(profile.elo - Math.min(1.5, finalDamage * 0.06), 0.0, EloConfig.maxElo);
		if (EloConfig.isVisible() && finalDamage >= 4.0 && now - profile.lastMessageMs > 20_000L) {
			profile.lastMessageMs = now;
			EloUtil.msg(player, "受到 " + Math.round(finalDamage) + " 点伤害。你故意的吧？惩罚难度 +" + String.format("%.1f", finalDamage * 0.03));
		}
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onDeath(EntityDeathEvent event) {
		if (EloConfig.isOff()) {
			return;
		}
		Entity entity = event.getEntity();
		if (entity instanceof Player player) {
			EloLagBukkit.clear(player.getUniqueId());
			EloProfile profile = EloStore.get(player);
			profile.deaths++;
			profile.punish += 4.0;
			profile.elo = EloDifficulty.clamp(profile.elo - 20.0, 0.0, EloConfig.maxElo);
			if (EloConfig.isVisible()) {
				EloUtil.msg(player, "已记录：ELO -20，惩罚难度 +4。养号/送头会压评分，但鸡爪流看的是低评分高作用。");
			}
			return;
		}

		Player killer = event.getEntity().getKiller();
		if (killer == null) {
			return;
		}
		EloProfile profile = EloStore.get(killer);
		profile.kills++;
		boolean boss = entity.getType() == EntityType.ENDER_DRAGON
				|| entity.getType() == EntityType.WITHER
				|| entity.getType() == EntityType.WARDEN
				|| entity.getType() == EntityType.ELDER_GUARDIAN
				|| entity.getType() == EntityType.EVOKER
				|| entity.getType() == EntityType.RAVAGER;
		profile.elo = EloDifficulty.clamp(profile.elo + (boss ? 40.0 : 6.0), 0.0, EloConfig.maxElo);
		if (boss) {
			EloChickenBukkit.addObjective(killer, EloChickenBukkit.BOSS_IMPACT);
		}
		adjustDrops(event, killer, profile);
		if (EloConfig.isVisible() && profile.kills % 5 == 0) {
			EloUtil.msg(killer, "击杀数 " + profile.kills + "，ELO " + Math.round(profile.elo) + "。匹配强度继续上升。");
		}
	}

	private void adjustDrops(EntityDeathEvent event, Player killer, EloProfile profile) {
		double d = EloDifficulty.factor(profile);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		List<ItemStack> drops = event.getDrops();

		if (EloConfig.isHidden() && !EloConfig.isVisible()) {
			for (int i = drops.size() - 1; i >= 0; i--) {
				ItemStack stack = drops.get(i);
				int count = stack.getAmount();
				int max = Math.max(1, stack.getType().getMaxStackSize());
				if (d >= 0.15) {
					double zeroChance = Math.min(0.75, 0.28 + 0.25 * d);
					if (count == 1) {
						if (random.nextDouble() < zeroChance) {
							drops.remove(i);
						}
					} else {
						int newCount = Math.max(0, count - (1 + (random.nextDouble() < zeroChance ? 1 : 0)));
						if (newCount == 0) {
							drops.remove(i);
						} else {
							stack.setAmount(Math.min(max, newCount));
						}
					}
				} else if ((d <= -0.10 || profile.deaths >= 2) && max > 1 && count < 3
						&& random.nextDouble() < Math.min(0.75, 0.35 + 0.30 * Math.max(0.2, -d))) {
					stack.setAmount(Math.min(max, count + 1));
				}
			}
			return;
		}

		double multiplier = 1.0;
		if (EloConfig.isVisible()) {
			multiplier *= 1.0 + 0.0015 * Math.max(0.0, profile.elo - 1000.0);
		}
		if (EloConfig.isHidden()) {
			multiplier *= d >= 0.0 ? 1.0 / (1.0 + 0.7 * d) : 1.0 + 0.35 * (-d);
		}
		multiplier = EloDifficulty.clamp(multiplier, 0.05, 10.0);
		for (int i = drops.size() - 1; i >= 0; i--) {
			ItemStack stack = drops.get(i);
			int count = (int) Math.round(stack.getAmount() * multiplier);
			if (count <= 0) {
				drops.remove(i);
			} else {
				stack.setAmount(Math.min(stack.getType().getMaxStackSize(), count));
			}
		}
		event.setDroppedExp((int) Math.round(event.getDroppedExp() * multiplier));
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void onCreatureSpawn(CreatureSpawnEvent event) {
		if (EloConfig.isOff() || spawningExtra) {
			return;
		}
		LivingEntity entity = event.getEntity();
		if (!(entity instanceof Monster)) {
			return;
		}
		Player near = EloUtil.nearestPlayer(entity.getLocation(), 64.0);
		if (near == null) {
			return;
		}
		double d = EloDifficulty.factor(EloStore.get(near));

		if (EloConfig.isVisible()) {
			if (isBoss(event.getEntityType()) && event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM) {
				int count = rollBossCount(d, EloStore.get(near), event.getEntityType());
				if (count == 0) {
					event.setCancelled(true);
					broadcast(entity.getWorld(), entity.getName() + " 匹配结果：0 只（放空炮）。");
					return;
				}
				if (count > 1) {
					spawningExtra = true;
					try {
						Class<? extends LivingEntity> clazz = bossClass(event.getEntityType());
						if (clazz != null) {
							for (int i = 1; i < count; i++) {
								Location loc = event.getLocation().clone().add(4.0 * i, 0.0, 4.0 * i);
								@SuppressWarnings("unchecked")
								Class<LivingEntity> type = (Class<LivingEntity>) clazz;
								entity.getWorld().spawn(loc, type, CreatureSpawnEvent.SpawnReason.CUSTOM, false, null);
							}
						}
					} finally {
						spawningExtra = false;
					}
					broadcast(entity.getWorld(), entity.getName() + " 匹配结果：" + count + " 只！");
				}
			}
			EloMobAttributes.applyVisible(entity, near, d);
		} else if (EloConfig.isHidden()) {
			EloHiddenBukkit.applyHiddenMobAttributes(plugin, entity, near);
			entity.setRemoveWhenFarAway(d < 0.50);
			if (entity instanceof Creeper creeper) {
				EloHiddenBukkit.applyCreeper(creeper, near);
			}
		}
	}

	private boolean isBoss(EntityType type) {
		return type == EntityType.WITHER || type == EntityType.WARDEN
				|| type == EntityType.ELDER_GUARDIAN || type == EntityType.EVOKER
				|| type == EntityType.RAVAGER;
	}

	private Class<? extends LivingEntity> bossClass(EntityType type) {
		if (type == EntityType.WITHER) return Wither.class;
		if (type == EntityType.WARDEN) return Warden.class;
		if (type == EntityType.ELDER_GUARDIAN) return ElderGuardian.class;
		if (type == EntityType.EVOKER) return Evoker.class;
		if (type == EntityType.RAVAGER) return Ravager.class;
		return null;
	}

	private int rollBossCount(double d, EloProfile profile, EntityType type) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (random.nextDouble() < 0.22) {
			return 0;
		}
		int max = type == EntityType.WITHER || type == EntityType.WARDEN ? 4 : 3;
		int base = 1 + (int) Math.round(Math.max(0.0, d) * 1.4 + Math.min(2.0, profile.punish * 0.15));
		return Math.max(1, Math.min(max, base + random.nextInt(3) - 1));
	}

	private void broadcast(World world, String text) {
		if (!EloConfig.isVisible()) {
			return;
		}
		for (Player player : world.getPlayers()) {
			EloUtil.msg(player, text);
		}
	}

	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		if (EloConfig.isOff() || !EloConfig.isVisible() || endRolled) {
			return;
		}
		World world = event.getPlayer().getWorld();
		if (world.getEnvironment() != World.Environment.THE_END) {
			return;
		}
		endRolled = true;
		dragonCount = ThreadLocalRandom.current().nextDouble() < 0.25 ? 0 : 3;
		if (dragonCount == 0) {
			for (EnderDragon dragon : world.getEntitiesByClass(EnderDragon.class)) {
				dragon.remove();
			}
			broadcast(world, "末地匹配结果：0 条龙。返回祭坛不会开启。");
			return;
		}
		for (int i = 0; i < dragonCount; i++) {
			Location loc = new Location(world, 24.0 * i, 80.0, 24.0 * i);
			world.spawn(loc, EnderDragon.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, null);
		}
		broadcast(world, "末地匹配结果：" + dragonCount + " 条末影龙同场。");
	}

	public void resetEnd() {
		endRolled = false;
		dragonCount = -1;
	}

	@EventHandler
	public void onInteract(PlayerInteractEntityEvent event) {
		if (event.getRightClicked() instanceof Villager villager) {
			EloTrades.manipulate(villager, event.getPlayer());
		}
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onBlockBreak(BlockBreakEvent event) {
		EloChickenBukkit.addObjective(event.getPlayer(), EloChickenBukkit.BLOCK_IMPACT);
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onItemDamage(PlayerItemDamageEvent event) {
		event.setDamage(EloHiddenBukkit.durability(event.getPlayer(), event.getDamage()));
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onFood(FoodLevelChangeEvent event) {
		if (!EloHiddenBukkit.active() || !(event.getEntity() instanceof Player player)) {
			return;
		}
		if (event.getFoodLevel() >= player.getFoodLevel()) {
			return;
		}
		double d = EloHiddenBukkit.d(player);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (d >= 0.30 && random.nextDouble() < 0.35) {
			event.setFoodLevel(Math.max(0, event.getFoodLevel() - 1));
		} else if (d <= -0.20 && random.nextDouble() < 0.35) {
			event.setCancelled(true);
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onProjectile(ProjectileLaunchEvent event) {
		if (!EloHiddenBukkit.active()) {
			return;
		}
		Projectile projectile = event.getEntity();
		if (projectile.getShooter() instanceof Player player) {
			EloHiddenBukkit.jitterProjectile(projectile, player);
		} else if (projectile.getShooter() instanceof LivingEntity shooter) {
			Player near = EloUtil.nearestPlayer(shooter.getLocation(), 64.0);
			if (near != null) {
				EloHiddenBukkit.jitterMobProjectile(projectile, near);
			}
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onEnchant(EnchantItemEvent event) {
		if (!EloHiddenBukkit.active()) {
			return;
		}
		Player player = event.getEnchanter();
		double d = EloHiddenBukkit.d(player);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Map<Enchantment, Integer> enchants = event.getEnchantsToAdd();
		if (d >= 0.30 && random.nextDouble() < Math.min(0.85, 0.45 + 0.20 * d)) {
			enchants.clear();
			Enchantment[] trash = {Enchantment.BANE_OF_ARTHROPODS, Enchantment.BLAST_PROTECTION,
					Enchantment.PROJECTILE_PROTECTION, Enchantment.FIRE_PROTECTION};
			enchants.put(trash[random.nextInt(trash.length)], 1);
		} else if (d <= -0.20 && random.nextDouble() < 0.60) {
			enchants.clear();
			Enchantment[] god = {Enchantment.MENDING, Enchantment.PROTECTION,
					Enchantment.SHARPNESS, Enchantment.EFFICIENCY, Enchantment.FORTUNE, Enchantment.LOOTING};
			Enchantment chosen = god[random.nextInt(god.length)];
			enchants.put(chosen, Math.max(1, Math.min(5, chosen.getMaxLevel())));
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onLootGenerate(LootGenerateEvent event) {
		if (!EloHiddenBukkit.active() || !(event.getEntity() instanceof Player player)) {
			return;
		}
		List<ItemStack> loot = new ArrayList<>(event.getLoot());
		loot.removeIf(stack -> {
			EloHiddenBukkit.adjustItem(stack, player);
			return stack.getAmount() <= 0;
		});
		event.setLoot(loot);
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onBlockDrop(BlockDropItemEvent event) {
		if (!EloHiddenBukkit.active()) {
			return;
		}
		for (Item item : event.getItems()) {
			EloHiddenBukkit.adjustItem(item.getItemStack(), event.getPlayer());
			if (item.getItemStack().getAmount() <= 0) {
				item.remove();
			}
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onFish(PlayerFishEvent event) {
		if (!EloHiddenBukkit.active() || !(event.getCaught() instanceof Item item)) {
			return;
		}
		EloHiddenBukkit.adjustItem(item.getItemStack(), event.getPlayer());
		if (item.getItemStack().getAmount() <= 0) {
			item.remove();
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onPotion(EntityPotionEffectEvent event) {
		if (!EloHiddenBukkit.active() || !(event.getEntity() instanceof Player player)) {
			return;
		}
		if (event.getAction() != EntityPotionEffectEvent.Action.ADDED
				&& event.getAction() != EntityPotionEffectEvent.Action.CHANGED) {
			return;
		}
		PotionEffect effect = event.getNewEffect();
		if (effect == null) {
			return;
		}
		if (!reapplyingEffects.add(player.getUniqueId())) {
			return;
		}
		try {
			int duration = EloHiddenBukkit.effectDuration(player, effect);
			if (duration != effect.getDuration()) {
				event.setCancelled(true);
				player.addPotionEffect(new PotionEffect(effect.getType(), duration, effect.getAmplifier(),
						effect.isAmbient(), effect.hasParticles(), effect.hasIcon()));
			}
		} finally {
			reapplyingEffects.remove(player.getUniqueId());
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onPrepareAnvil(PrepareAnvilEvent event) {
		if (!EloHiddenBukkit.active()) {
			return;
		}
		AnvilView view = event.getView();
		if (!(view.getPlayer() instanceof Player player)) {
			return;
		}
		int cost = view.getRepairCost();
		int adjusted = EloHiddenBukkit.anvilCost(player, cost);
		if (adjusted != cost) {
			view.setRepairCost(adjusted);
		}
	}
}
