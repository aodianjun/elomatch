package com.coldcoffee.elomatch;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.List;

public final class EloLoot {
	private EloLoot() {
	}

	public static void modifyDrops(Holder<LootTable> table, LootContext context, List<ItemStack> drops) {
		if (EloConfig.isOff() || drops.isEmpty()) {
			return;
		}
		ServerPlayer player = findPlayer(context);
		if (player == null) {
			return;
		}

		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		RandomSource random = context.getRandom();
		List<ItemStack> adjusted = new ArrayList<>(drops.size());

		if (!EloConfig.isVisible() && EloConfig.isHidden()) {
			// 纯暗改黑幕：绝不出现“一只怪爆两组物品”的夸张假象，只在原版正常掉落区间（0~2）内做“非酋空车 vs 欧皇双倍”偏置！
			for (ItemStack stack : drops) {
				int count = stack.getCount();
				int maxStack = Math.max(1, stack.getItem().getDefaultMaxStackSize());
				if (d >= 0.15) {
					// 高分判你输（脸黑卡材料）：单件掉落有大概率直接归零（杀末影人不掉珍珠、杀烈焰人不掉棒子），多件掉落暗扣 1~2 个
					double zeroChance = Math.min(0.75, 0.28 + 0.25 * d);
					if (count == 1) {
						if (random.nextDouble() < zeroChance) {
							continue;
						}
					} else {
						count = Math.max(0, count - (1 + (random.nextDouble() < zeroChance ? 1 : 0)));
						if (count == 0) {
							continue;
						}
					}
					ItemStack copy = stack.copy();
					copy.setCount(Math.min(maxStack, count));
					adjusted.add(copy);
				} else if (d <= -0.10 || profile.deaths >= 2) {
					// 低分判你赢（欧皇保底）：只要掉 1 个可堆叠战利品，大概率顺手变成 2 个（像带了抢夺 I，自然不露馅）
					if (maxStack > 1 && count >= 1 && count < 3 && random.nextDouble() < Math.min(0.75, 0.35 + 0.30 * Math.max(0.2, -d))) {
						count++;
					}
					ItemStack copy = stack.copy();
					copy.setCount(Math.min(maxStack, count));
					adjusted.add(copy);
				} else {
					adjusted.add(stack);
				}
			}
		} else {
			// 明改（或 BOTH）：按 ELO 显式缩放掉落倍率
			double multiplier = 1.0;
			if (EloConfig.isVisible()) {
				multiplier *= 1.0 + 0.0015 * Math.max(0.0, profile.elo - 1000.0);
			}
			if (EloConfig.isHidden()) {
				multiplier *= d >= 0.0 ? 1.0 / (1.0 + 0.7 * d) : 1.0 + 0.35 * (-d);
			}
			multiplier = EloDifficulty.clamp(multiplier, 0.05, 10.0);
			if (Math.abs(multiplier - 1.0) < 1.0E-4) {
				return;
			}
			for (ItemStack stack : drops) {
				int oldCount = stack.getCount();
				double exact = oldCount * multiplier;
				int newCount = (int) Math.floor(exact);
				if (random.nextDouble() < exact - newCount) {
					newCount++;
				}
				if (newCount <= 0) {
					continue;
				}
				int maxStack = Math.max(1, stack.getItem().getDefaultMaxStackSize());
				int remaining = newCount;
				while (remaining > 0) {
					ItemStack copy = stack.copy();
					copy.setCount(Math.min(maxStack, remaining));
					adjusted.add(copy);
					remaining -= copy.getCount();
				}
			}
		}

		try {
			drops.clear();
			drops.addAll(adjusted);
		} catch (UnsupportedOperationException ignored) {
		}
	}

	private static ServerPlayer findPlayer(LootContext context) {
		ServerPlayer player = playerParam(context, LootContextParams.THIS_ENTITY);
		if (player != null) return player;
		player = playerParam(context, LootContextParams.ATTACKING_ENTITY);
		if (player != null) return player;
		player = playerParam(context, LootContextParams.INTERACTING_ENTITY);
		if (player != null) return player;
		player = playerParam(context, LootContextParams.TARGET_ENTITY);
		if (player != null) return player;
		return playerParam(context, LootContextParams.DIRECT_ATTACKING_ENTITY);
	}

	public static boolean adjustStack(LootContext context, ItemStack stack) {
		if (EloConfig.isOff() || stack.isEmpty()) {
			return true;
		}
		ServerPlayer player = findPlayer(context);
		if (player == null) {
			return true;
		}
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		double multiplier = 1.0;
		if (EloConfig.isVisible()) {
			multiplier *= 1.0 + 0.0015 * Math.max(0.0, profile.elo - 1000.0);
		}
		if (EloConfig.isHidden()) {
			multiplier *= d >= 0.0 ? 1.0 / (1.0 + 0.7 * d) : 1.0 + 0.35 * (-d);
		}
		multiplier = EloDifficulty.clamp(multiplier, 0.05, 10.0);
		int count = (int) Math.round(stack.getCount() * multiplier);
		if (count <= 0) {
			return false;
		}
		stack.setCount(Math.min(stack.getItem().getDefaultMaxStackSize(), count));
		return true;
	}

	private static ServerPlayer playerParam(LootContext context, ContextKey<Entity> key) {
		if (!context.hasParameter(key)) {
			return null;
		}
		Entity entity = context.getOptional(key);
		return entity instanceof ServerPlayer player ? player : null;
	}
}
