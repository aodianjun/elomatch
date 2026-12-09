package com.coldcoffee.elomatch;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(EloMatchMod.MOD_ID)
public class EloMatchNeoForge {
	public EloMatchNeoForge() {
		EloConfig.load();
		NeoForge.EVENT_BUS.register(new NeoEvents());
		EloMatchMod.LOGGER.info("[ELO] NeoForge matchmaking loaded, mode={}", EloConfig.mode);
	}
}
