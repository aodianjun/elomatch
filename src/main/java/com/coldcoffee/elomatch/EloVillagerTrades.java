package com.coldcoffee.elomatch;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.List;
import java.util.Optional;

public final class EloVillagerTrades {
	// 低 ELO 保姆毕业池（系统判你赢：一刷就出修补/保护4/锋利5/时运3/抢夺3/效率5/耐久3）
	private static final List<ResourceKey<Enchantment>> GOD_POOL = List.of(
			Enchantments.MENDING,
			Enchantments.PROTECTION,
			Enchantments.SHARPNESS,
			Enchantments.EFFICIENCY,
			Enchantments.UNBREAKING,
			Enchantments.FORTUNE,
			Enchantments.LOOTING,
			Enchantments.POWER,
			Enchantments.FEATHER_FALLING,
			Enchantments.INFINITY
	);

	// 高 ELO 制裁非酋池（系统判你输：刷半小时讲台全是节肢杀手/诅咒/低级偏门附魔，且死贵）
	private static final List<ResourceKey<Enchantment>> TRASH_POOL = List.of(
			Enchantments.BANE_OF_ARTHROPODS,
			Enchantments.BLAST_PROTECTION,
			Enchantments.PROJECTILE_PROTECTION,
			Enchantments.FIRE_PROTECTION,
			Enchantments.BINDING_CURSE,
			Enchantments.VANISHING_CURSE,
			Enchantments.LURE,
			Enchantments.PUNCH,
			Enchantments.KNOCKBACK
	);

	private EloVillagerTrades() {
	}

	public static void manipulateOffers(Villager villager, MerchantOffers offers) {
		if (EloConfig.isOff() || offers == null || offers.isEmpty() || villager.isBaby()) {
			return;
		}
		if (!(villager.level() instanceof ServerLevel level)) {
			return;
		}
		List<ServerPlayer> players = level.getPlayers(player -> player.distanceToSqr(villager) < 32.0 * 32.0);
		if (players.isEmpty()) {
			return;
		}
		ServerPlayer customer = players.get(0);
		EloProfile profile = EloStore.get(customer);
		double d = EloDifficulty.factor(profile);
		RandomSource random = level.getRandom();
		Registry<Enchantment> registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

		// 1. 暗改黑幕（偷梁换柱）：
		// 绝不给农民/铁匠凭空塞附魔书（防止露馅），只针对交易列表里【原本就有附魔书】（比如图书管理员刷讲台）的槽位进行原地替换！
		if (EloConfig.isHidden()) {
			for (int i = 0; i < offers.size(); i++) {
				MerchantOffer offer = offers.get(i);
				if (offer.getResult().getItem() != Items.ENCHANTED_BOOK) {
					continue;
				}
				if (d >= 0.15) {
					// 高分判你输：大概率把刷出来的附魔书暗中换成“节肢杀手 I / 诅咒 / 低级专项保护”，且绿宝石涨价到 26~56 颗
					double rigChance = Math.min(0.88, 0.45 + 0.25 * d);
					if (random.nextDouble() < rigChance) {
						Holder<Enchantment> trash = pickFromPool(registry, TRASH_POOL, random);
						if (trash != null) {
							int lowLevel = 1 + (trash.value().getMaxLevel() > 1 && random.nextDouble() < 0.25 ? 1 : 0);
							ItemStack riggedBook = new ItemStack(Items.ENCHANTED_BOOK);
							riggedBook.enchant(trash, lowLevel);
							int highEmeralds = Math.min(64, 26 + random.nextInt(25) + (int) (d * 6.0));
							offers.set(i, new MerchantOffer(
									new ItemCost(Items.EMERALD, highEmeralds),
									Optional.of(new ItemCost(Items.BOOK, 1)),
									riggedBook,
									offer.getMaxUses(),
									offer.getXp(),
									offer.getPriceMultiplier()
							));
						}
					}
				} else if (d <= -0.10 || profile.deaths >= 2) {
					// 低分判你赢：大概率把刷出来的附魔书暗中换成“经验修补 / 保护 IV / 锋利 V / 时运 III”，且绿宝石只要 7~15 颗
					double blessChance = Math.min(0.85, 0.45 + 0.35 * Math.max(0.2, -d));
					if (random.nextDouble() < blessChance) {
						Holder<Enchantment> god = pickFromPool(registry, GOD_POOL, random);
						if (god != null) {
							int maxLevel = Math.max(1, god.value().getMaxLevel());
							int highLevel = maxLevel > 1 ? Math.max(1, maxLevel - (random.nextDouble() < 0.25 ? 1 : 0)) : 1;
							ItemStack blessedBook = new ItemStack(Items.ENCHANTED_BOOK);
							blessedBook.enchant(god, highLevel);
							int cheapEmeralds = 7 + random.nextInt(9);
							offers.set(i, new MerchantOffer(
									new ItemCost(Items.EMERALD, cheapEmeralds),
									Optional.of(new ItemCost(Items.BOOK, 1)),
									blessedBook,
									offer.getMaxUses(),
									offer.getXp(),
									offer.getPriceMultiplier()
							));
						}
					}
				}
			}
		}

		// 3. 暗改价格偏移：高分暗中加价、低分暗中打折；用 specialPriceDiff，不刷提示
		if (EloConfig.isHidden()) {
			int priceDiff = EloHidden.villagerPriceDiff(customer);
			if (priceDiff != 0) {
				for (MerchantOffer offer : offers) {
					offer.setSpecialPriceDiff(priceDiff);
				}
			}
		}

		// 2. 明改整活：仅在 VISIBLE 开启时，按 ELO 概率给任意村民显式追加额外附魔书交易
		if (EloConfig.isVisible()) {
			int existing = 0;
			for (MerchantOffer offer : offers) {
				if (offer.getResult().getItem() == Items.ENCHANTED_BOOK) {
					existing++;
				}
			}
			if (existing >= 2 || offers.size() >= 20) {
				return;
			}
			double chance = EloDifficulty.clamp(0.15 + 0.30 * Math.max(0.0, d), 0.05, 0.85);
			if (random.nextDouble() < chance) {
				List<ResourceKey<Enchantment>> pool = d >= 0.3 ? TRASH_POOL : GOD_POOL;
				Holder<Enchantment> chosen = pickFromPool(registry, pool, random);
				if (chosen != null) {
					int lvl = d >= 0.3 ? 1 : Math.max(1, chosen.value().getMaxLevel());
					ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
					book.enchant(chosen, lvl);
					int cost = d >= 0.3 ? (32 + random.nextInt(30)) : (8 + random.nextInt(10));
					offers.add(new MerchantOffer(
							new ItemCost(Items.EMERALD, Math.min(64, cost)),
							Optional.of(new ItemCost(Items.BOOK, 1)),
							book,
							8,
							5,
							0.2F
					));
				}
			}
		}
	}

	private static Holder<Enchantment> pickFromPool(Registry<Enchantment> registry, List<ResourceKey<Enchantment>> pool, RandomSource random) {
		for (int attempt = 0; attempt < 4; attempt++) {
			ResourceKey<Enchantment> key = pool.get(random.nextInt(pool.size()));
			Optional<Holder.Reference<Enchantment>> holder = registry.get(key);
			if (holder.isPresent()) {
				return holder.get();
			}
		}
		return registry.getRandom(random).orElse(null);
	}
}
