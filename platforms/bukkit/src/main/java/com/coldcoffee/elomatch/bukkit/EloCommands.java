package com.coldcoffee.elomatch.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EloCommands implements CommandExecutor, TabCompleter {
	private final EloMatchPlugin plugin;
	private final EloListener listener;

	public EloCommands(EloMatchPlugin plugin, EloListener listener) {
		this.plugin = plugin;
		this.listener = listener;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
			help(sender);
			return true;
		}
		switch (args[0].toLowerCase(Locale.ROOT)) {
			case "status" -> {
				Player target = sender instanceof Player player ? player : null;
				if (args.length > 1) {
					target = Bukkit.getPlayerExact(args[1]);
				}
				if (target == null) {
					sender.sendMessage(ChatColor.RED + "用法: /elomatch status [玩家]");
					return true;
				}
				status(sender, target);
			}
			case "mode" -> {
				if (!admin(sender) || args.length < 2) {
					sender.sendMessage(ChatColor.RED + "用法: /elomatch mode <visible|hidden|both|off>（需要权限）");
					return true;
				}
				try {
					EloConfig.mode = EloConfig.Mode.valueOf(args[1].toUpperCase(Locale.ROOT));
					EloConfig.save(plugin);
					sender.sendMessage(ChatColor.GREEN + "ELO 模式切换为 " + EloConfig.mode + "。");
				} catch (IllegalArgumentException e) {
					sender.sendMessage(ChatColor.RED + "模式只能是 visible / hidden / both / off");
				}
			}
			case "set" -> {
				if (!admin(sender) || args.length < 3) {
					sender.sendMessage(ChatColor.RED + "用法: /elomatch set <玩家> <0-3000>（需要权限）");
					return true;
				}
				Player target = Bukkit.getPlayerExact(args[1]);
				if (target == null) {
					sender.sendMessage(ChatColor.RED + "玩家不在线: " + args[1]);
					return true;
				}
				try {
					double value = Double.parseDouble(args[2]);
					EloStore.get(target).elo = EloDifficulty.clamp(value, 0.0, EloConfig.maxElo);
					sender.sendMessage(ChatColor.GREEN + target.getName() + " 的 ELO 已设为 " + Math.round(value));
				} catch (NumberFormatException e) {
					sender.sendMessage(ChatColor.RED + "ELO 必须是数字");
				}
			}
			case "reset" -> {
				if (!admin(sender)) {
					sender.sendMessage(ChatColor.RED + "需要权限 elomatch.admin");
					return true;
				}
				Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player p ? p : null);
				if (target == null) {
					sender.sendMessage(ChatColor.RED + "用法: /elomatch reset [玩家]");
					return true;
				}
				EloStore.reset(target.getUniqueId());
				sender.sendMessage(ChatColor.GREEN + target.getName() + " 的 ELO 已重置。");
			}
			case "reroll" -> {
				if (!admin(sender)) {
					sender.sendMessage(ChatColor.RED + "需要权限 elomatch.admin");
					return true;
				}
				listener.resetEnd();
				sender.sendMessage(ChatColor.GREEN + "末地匹配已重置，下次进入末地重新抽取。");
			}
			case "unseal" -> sender.sendMessage(ChatColor.YELLOW + "Bukkit/Paper 版没有锁祭坛机制。");
			default -> help(sender);
		}
		return true;
	}

	private boolean admin(CommandSender sender) {
		return !(sender instanceof Player player) || player.hasPermission("elomatch.admin");
	}

	private void status(CommandSender sender, Player target) {
		EloProfile p = EloStore.get(target);
		boolean chicken = EloChickenBukkit.isChicken(p);
		boolean protect = !chicken && (p.elo <= EloConfig.protectBelow || p.deaths >= 3);
		sender.sendMessage(ChatColor.GOLD + target.getName() + " | ELO " + Math.round(p.elo)
				+ " [" + EloDifficulty.tier(p.elo) + "] | 模式 " + EloConfig.mode
				+ " | 死亡 " + p.deaths + " | 击杀 " + p.kills
				+ " | 作用分 " + String.format("%.1f", p.objectiveImpact)
				+ " | 鸡爪值 " + String.format("%.2f", EloChickenBukkit.score(p))
				+ " | 判定 " + EloChickenBukkit.label(p)
				+ " | 保护 " + (protect ? "开" : "关"));
	}

	private void help(CommandSender sender) {
		sender.sendMessage(ChatColor.GOLD + "ELO Matchmaking");
		sender.sendMessage(ChatColor.GRAY + "/elomatch status [玩家]");
		sender.sendMessage(ChatColor.GRAY + "/elomatch mode <visible|hidden|both|off>");
		sender.sendMessage(ChatColor.GRAY + "/elomatch set <玩家> <ELO>");
		sender.sendMessage(ChatColor.GRAY + "/elomatch reset [玩家]");
		sender.sendMessage(ChatColor.GRAY + "/elomatch reroll");
		sender.sendMessage(ChatColor.GRAY + "/elomatch unseal");
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		List<String> out = new ArrayList<>();
		if (args.length == 1) {
			for (String s : List.of("status", "mode", "set", "reset", "reroll", "unseal", "help")) {
				if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) {
					out.add(s);
				}
			}
		} else if (args.length == 2 && args[0].equalsIgnoreCase("mode")) {
			for (String s : List.of("visible", "hidden", "both", "off")) {
				if (s.startsWith(args[1].toLowerCase(Locale.ROOT))) {
					out.add(s);
				}
			}
		} else if (args.length == 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("status"))) {
			for (Player p : Bukkit.getOnlinePlayers()) {
				if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
					out.add(p.getName());
				}
			}
		}
		return out;
	}
}
