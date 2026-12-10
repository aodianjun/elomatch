package com.coldcoffee.elomatch.bukkit;

import java.util.UUID;

public class EloProfile {
	public final UUID uuid;
	public double elo = 1000.0;
	public int deaths;
	public int kills;
	public int saved;
	public double punish;
	public double objectiveImpact;
	public double lastX;
	public double lastY;
	public double lastZ;
	public long lastDamageMs;
	public long lastTotemMs;
	public long lastHiddenSaveMs;
	public long lastMessageMs;
	public long lastRewardMs;
	public long lastChickenMsgMs;

	public EloProfile(UUID uuid) {
		this.uuid = uuid;
	}
}
