package com.coldcoffee.elomatch;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.Locale;

public final class EloCommands {
	private EloCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("elomatch")
				.executes(context -> status(context.getSource()))
				.then(Commands.literal("status").executes(context -> status(context.getSource())))
				.then(Commands.literal("help").executes(context -> help(context.getSource())))
				.then(Commands.literal("mode")
						.requires(EloCommands::isOp)
						.then(Commands.argument("mode", StringArgumentType.word()).executes(EloCommands::setMode)))
				.then(Commands.literal("set")
						.requires(EloCommands::isOp)
						.then(Commands.argument("target", EntityArgument.player())
								.then(Commands.argument("elo", IntegerArgumentType.integer(0, 3000))
										.executes(EloCommands::setElo))))
				.then(Commands.literal("reset")
						.requires(EloCommands::isOp)
						.executes(context -> reset(context.getSource(), context.getSource().getPlayerOrException()))
						.then(Commands.argument("target", EntityArgument.player())
								.executes(context -> reset(context.getSource(), EntityArgument.getPlayer(context, "target")))))
				.then(Commands.literal("reroll")
						.requires(EloCommands::isOp)
						.executes(context -> {
							EloEndController.reset();
							context.getSource().sendSuccess(() -> Component.literal("末地/凋零匹配已重置，下次进入末地重新抽取。"), true);
							return 1;
						}))
				.then(Commands.literal("unseal")
						.requires(EloCommands::isOp)
						.executes(context -> {
							EloEndController.unseal();
							context.getSource().sendSuccess(() -> Component.literal("末地祭坛封锁已解除。"), true);
							return 1;
						}));

		LiteralCommandNode<CommandSourceStack> node = dispatcher.register(root);
		dispatcher.register(Commands.literal("elo").redirect(node));
	}

	private static boolean isOp(CommandSourceStack source) {
		return source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR);
	}

	private static int status(CommandSourceStack source) {
		ServerPlayer player;
		try {
			player = source.getPlayerOrException();
		} catch (CommandSyntaxException e) {
			source.sendFailure(Component.literal("请在游戏内使用，或指定玩家。"));
			return 0;
		}
		EloProfile profile = EloStore.get(player);
		boolean chicken = EloChicken.isChicken(profile);
		boolean protect = !chicken && (profile.elo <= EloConfig.protectBelow || profile.deaths >= 3);
		String text = String.format("ELO %.0f [%s] | 模式 %s | 死亡 %d | 击杀 %d | 作用分 %.1f | 鸡爪值 %.2f | 判定 %s | 保护 %s",
				profile.elo, EloDifficulty.tier(profile.elo), EloConfig.mode, profile.deaths, profile.kills,
				profile.objectiveImpact, EloChicken.score(profile), EloChicken.label(profile), protect ? "开启" : "关闭");
		source.sendSuccess(() -> Component.literal(text).withStyle(ChatFormatting.GOLD), false);
		if (isOp(source)) {
			double d = EloDifficulty.factor(profile);
			String detail = String.format("有效ELO %.0f / 暗改倍率：玩家攻击 x%.2f，攻速 x%.2f，生命 %+.0f；惩罚值 %.1f",
					EloChicken.effectiveElo(profile), EloDifficulty.playerAttackMultiplier(d), EloDifficulty.playerAttackSpeedMultiplier(d),
					EloDifficulty.playerHealthDelta(d), profile.punish);
			source.sendSuccess(() -> Component.literal(detail).withStyle(ChatFormatting.DARK_GRAY), false);
		}
		return 1;
	}

	private static int setMode(com.mojang.brigadier.context.CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		String raw = StringArgumentType.getString(context, "mode");
		EloConfig.Mode mode;
		try {
			mode = EloConfig.Mode.valueOf(raw.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			source.sendFailure(Component.literal("模式只能是 visible / hidden / both / off"));
			return 0;
		}
		EloConfig.mode = mode;
		EloConfig.save();
		source.sendSuccess(() -> Component.literal("ELO 模式切换为 " + mode + "。").withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setElo(com.mojang.brigadier.context.CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer target = EntityArgument.getPlayer(context, "target");
		int value = IntegerArgumentType.getInteger(context, "elo");
		EloStore.get(target).elo = value;
		source.sendSuccess(() -> Component.literal(target.getScoreboardName() + " 的 ELO 已设为 " + value + "。"), true);
		return 1;
	}

	private static int reset(CommandSourceStack source, ServerPlayer target) {		EloStore.reset(target.getUUID());
		source.sendSuccess(() -> Component.literal(target.getScoreboardName() + " 的 ELO 已重置为 " + Math.round(EloConfig.startElo) + "。"), true);
		return 1;
	}

	private static int help(CommandSourceStack source) {
		source.sendSuccess(() -> Component.literal("/elomatch status - 查看自己的 ELO 与保护状态").withStyle(ChatFormatting.GOLD), false);
		source.sendSuccess(() -> Component.literal("/elomatch mode <visible|hidden|both|off> - 切换明改/暗改（需要权限）").withStyle(ChatFormatting.GRAY), false);
		source.sendSuccess(() -> Component.literal("/elomatch set <玩家> <ELO> - 修改玩家 ELO（需要权限）").withStyle(ChatFormatting.GRAY), false);
		source.sendSuccess(() -> Component.literal("/elomatch reset [玩家] - 重置 ELO（需要权限）").withStyle(ChatFormatting.GRAY), false);
		source.sendSuccess(() -> Component.literal("/elomatch reroll - 重抽末地与凋零结果（需要权限）").withStyle(ChatFormatting.GRAY), false);
		source.sendSuccess(() -> Component.literal("/elomatch unseal - 解除末地祭坛封锁（需要权限）").withStyle(ChatFormatting.GRAY), false);
		source.sendSuccess(() -> Component.literal("/elo - 快捷入口").withStyle(ChatFormatting.DARK_GRAY), false);
		return 1;
	}
}
