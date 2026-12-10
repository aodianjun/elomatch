package com.coldcoffee.elomatch;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EloMatchMod implements ModInitializer {
	public static final String MOD_ID = "elomatch";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		EloConfig.load();

		ServerLifecycleEvents.SERVER_STARTED.register(EloStore::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(EloStore::save);
		ServerPlayerEvents.JOIN.register(EloManager::onJoin);
		ServerPlayerEvents.LEAVE.register(EloManager::onLeave);
		ServerPlayerEvents.ALLOW_DEATH.register(EloProtection::allowPlayerDeath);
		ServerLivingEntityEvents.ALLOW_DEATH.register(EloProtection::allowMobDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(EloManager::afterDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(EloManager::afterDeath);
		ServerEntityEvents.ENTITY_LOAD.register(EloManager::onEntityLoad);
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(EloEndController::onPlayerChange);
		ServerTickEvents.END_SERVER_TICK.register(EloManager::onServerTick);
		LootTableEvents.MODIFY_DROPS.register(EloLoot::modifyDrops);
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				EloChicken.addObjective(serverPlayer, EloChicken.BLOCK_IMPACT);
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> EloCommands.register(dispatcher));

		LOGGER.info("[ELO] matchmaking loaded, mode={}", EloConfig.mode);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
