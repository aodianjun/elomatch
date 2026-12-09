package com.coldcoffee.elomatch.bukkit;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class EloUtil {
	private EloUtil() {
	}

	public static void msg(Player player, String text) {
		player.sendMessage(ChatColor.GOLD + "[ELO] " + ChatColor.GRAY + text);
	}

	public static Player nearestPlayer(Location location, double range) {
		Player best = null;
		double bestDistance = range * range;
		for (Player player : location.getWorld().getPlayers()) {
			double distance = player.getLocation().distanceSquared(location);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = player;
			}
		}
		return best;
	}
}
