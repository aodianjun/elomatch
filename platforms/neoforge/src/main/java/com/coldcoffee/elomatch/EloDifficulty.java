package com.coldcoffee.elomatch;

public final class EloDifficulty {
	private EloDifficulty() {
	}

	public static double factor(EloProfile profile) {
		double elo = EloChicken.effectiveElo(profile);
		return clamp((elo - EloConfig.startElo) / 1000.0, -1.0, 2.0);
	}

	public static String tier(double elo) {
		if (elo < 800) {
			return "青铜鸡爪";
		}
		if (elo < 1100) {
			return "白银";
		}
		if (elo < 1400) {
			return "黄金";
		}
		if (elo < 1700) {
			return "铂金";
		}
		if (elo < 2000) {
			return "钻石";
		}
		if (elo < 2400) {
			return "大师";
		}
		return "王者";
	}

	public static double visibleDamageMultiplier(EloProfile profile, boolean mobSource) {
		if (!EloConfig.isVisible()) {
			return 1.0;
		}
		double d = Math.max(0.0, factor(profile));
		double punish = Math.max(0.0, profile.punish);
		if (mobSource) {
			return clamp(1.0 + d * d * d * EloConfig.visiblePower + punish * 1.5, 0.5, 5000.0);
		}
		return clamp(1.0 + d * 2.0 + punish * 0.2, 0.5, 50.0);
	}

	public static double hiddenDamageMultiplier(EloProfile profile, boolean mobSource) {
		if (!EloConfig.isHidden()) {
			return 1.0;
		}
		double d = factor(profile);
		double value;
		if (d >= 0.0) {
			value = 1.0 + d * EloConfig.hiddenPower;
		} else {
			value = 1.0 - Math.min(0.5, -d * 0.3);
		}
		if (!mobSource) {
			value = 1.0 + (value - 1.0) * 0.3;
		}
		return clamp(value, 0.25, 4.0);
	}

	public static double playerAttackMultiplier(double d) {
		if (d >= 0.0) {
			return 1.0 / (1.0 + 0.6 * d);
		}
		return 1.0 + 0.5 * (-d);
	}

	public static double playerAttackSpeedMultiplier(double d) {
		if (d >= 0.0) {
			return 1.0 / (1.0 + 0.5 * d);
		}
		return 1.0 + 0.35 * (-d);
	}

	public static double playerHealthDelta(double d) {
		if (d >= 0.0) {
			return -4.0 * d;
		}
		return 2.0 * (-d);
	}

	public static double mobHealthMultiplier(double d) {
		if (d >= 0.0) {
			return 1.0 + 1.15 * d;
		}
		return 1.0 - 0.3 * (-d);
	}

	public static double mobDamageMultiplier(double d) {
		if (d >= 0.0) {
			return 1.0 + 0.9 * d;
		}
		return 1.0 - 0.35 * (-d);
	}

	public static double mobArmorBonus(double d) {
		if (d >= 0.0) {
			return 6.0 * d;
		}
		return -4.0 * (-d);
	}

	public static double mobAttackSpeedMultiplier(double d) {
		if (d >= 0.0) {
			return 1.0 + 0.45 * d;
		}
		return 1.0 - 0.2 * (-d);
	}

	public static double mobSpeedMultiplier(double d) {
		if (d >= 0.0) {
			return 1.0 + 0.15 * d;
		}
		return 1.0 - 0.1 * (-d);
	}

	public static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}
}
