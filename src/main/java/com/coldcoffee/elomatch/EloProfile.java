package com.coldcoffee.elomatch;

public class EloProfile {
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

	public EloProfile() {
	}
}
