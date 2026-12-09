package com.coldcoffee.elomatch;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class NeoEvents {
	@SubscribeEvent
	public void onServerStarted(ServerStartedEvent event) {
		EloStore.load(event.getServer());
	}

	@SubscribeEvent
	public void onServerStopping(ServerStoppingEvent event) {
		EloStore.save(event.getServer());
	}

	@SubscribeEvent
	public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			EloManager.onJoin(player);
		}
	}

	@SubscribeEvent
	public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			EloManager.onLeave(player);
		}
	}

	@SubscribeEvent
	public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		ServerLevel from = server.getLevel(event.getFrom());
		ServerLevel to = server.getLevel(event.getTo());
		if (to != null) {
			EloEndController.onPlayerChange(player, from, to);
		}
	}

	@SubscribeEvent
	public void onDamagePre(LivingDamageEvent.Pre event) {
		if (EloConfig.isOff()) {
			return;
		}
		float original = event.getNewDamage();
		float adjusted = EloCombat.adjustIncomingDamage(event.getEntity(), event.getSource(), original);
		if (Math.abs(adjusted - original) > 1.0E-4F) {
			event.setNewDamage(adjusted);
		}
	}

	@SubscribeEvent
	public void onDamagePost(LivingDamageEvent.Post event) {
		EloManager.afterDamage(event.getEntity(), event.getSource(), event.getOriginalDamage(), event.getHealthDamage(), false);
	}

	@SubscribeEvent
	public void onHeal(LivingHealEvent event) {
		float original = event.getAmount();
		float adjusted = EloCombat.adjustHealing(event.getEntity(), original);
		if (Math.abs(adjusted - original) > 1.0E-4F) {
			event.setAmount(adjusted);
		}
	}

	@SubscribeEvent
	public void onDeath(LivingDeathEvent event) {
		if (EloConfig.isOff()) {
			return;
		}
		LivingEntity entity = event.getEntity();
		DamageSource source = event.getSource();
		if (entity instanceof ServerPlayer player) {
			if (!EloProtection.allowPlayerDeath(player, source, 0.0F)) {
				event.setCanceled(true);
				return;
			}
			EloManager.afterDeath(player, source);
			return;
		}
		if (entity instanceof Mob mob) {
			if (!EloProtection.allowMobDeath(mob, source, 0.0F)) {
				event.setCanceled(true);
			}
		}
	}

	@SubscribeEvent
	public void onEntityJoin(EntityJoinLevelEvent event) {
		if (event.getLevel() instanceof ServerLevel level) {
			EloManager.onEntityLoad(event.getEntity(), level);
		}
	}

	@SubscribeEvent
	public void onServerTick(ServerTickEvent.Post event) {
		EloManager.onServerTick(event.getServer());
	}

	@SubscribeEvent
	public void onRegisterCommands(RegisterCommandsEvent event) {
		EloCommands.register(event.getDispatcher());
	}

	@SubscribeEvent
	public void onDrops(LivingDropsEvent event) {
		if (EloConfig.isOff()) {
			return;
		}
		Entity attacker = event.getSource().getEntity();
		if (!(attacker instanceof ServerPlayer player) || event.getEntity() instanceof Player) {
			return;
		}
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		RandomSource random = player.level().getRandom();

		for (ItemEntity itemEntity : event.getDrops()) {
			ItemStack stack = itemEntity.getItem();
			int count = stack.getCount();
			int max = Math.max(1, stack.getItem().getDefaultMaxStackSize());

			if (EloConfig.isHidden() && !EloConfig.isVisible()) {
				if (d >= 0.15) {
					double zeroChance = Math.min(0.75, 0.28 + 0.25 * d);
					if (count == 1) {
						if (random.nextDouble() < zeroChance) {
							itemEntity.discard();
							continue;
						}
					} else {
						count = Math.max(0, count - (1 + (random.nextDouble() < zeroChance ? 1 : 0)));
						if (count == 0) {
							itemEntity.discard();
							continue;
						}
					}
				} else if (d <= -0.10 || profile.deaths >= 2) {
					if (max > 1 && count < 3 && random.nextDouble() < Math.min(0.75, 0.35 + 0.30 * Math.max(0.2, -d))) {
						count++;
					}
				}
			} else {
				double multiplier = 1.0;
				if (EloConfig.isVisible()) {
					multiplier *= 1.0 + 0.0015 * Math.max(0.0, profile.elo - 1000.0);
				}
				if (EloConfig.isHidden()) {
					multiplier *= d >= 0.0 ? 1.0 / (1.0 + 0.7 * d) : 1.0 + 0.35 * (-d);
				}
				multiplier = EloDifficulty.clamp(multiplier, 0.05, 10.0);
				count = (int) Math.round(count * multiplier);
				if (count <= 0) {
					itemEntity.discard();
					continue;
				}
			}
			stack.setCount(Math.min(max, count));
		}
	}

	@SubscribeEvent
	public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
		if (event.getTarget() instanceof Villager villager) {
			EloVillagerTrades.manipulateOffers(villager, villager.getOffers());
		}
	}
}
