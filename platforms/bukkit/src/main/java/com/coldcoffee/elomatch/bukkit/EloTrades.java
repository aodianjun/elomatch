package com.coldcoffee.elomatch.bukkit;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class EloTrades {
	private static final Enchantment[] GOD = {
			Enchantment.MENDING, Enchantment.PROTECTION, Enchantment.SHARPNESS,
			Enchantment.EFFICIENCY, Enchantment.UNBREAKING, Enchantment.FORTUNE,
			Enchantment.LOOTING, Enchantment.POWER, Enchantment.FEATHER_FALLING,
			Enchantment.INFINITY
	};
	private static final Enchantment[] TRASH = {
			Enchantment.BANE_OF_ARTHROPODS, Enchantment.BLAST_PROTECTION,
			Enchantment.PROJECTILE_PROTECTION, Enchantment.FIRE_PROTECTION,
			Enchantment.BINDING_CURSE, Enchantment.VANISHING_CURSE,
			Enchantment.LURE, Enchantment.PUNCH, Enchantment.KNOCKBACK
	};

	private EloTrades() {
	}

	public static void manipulate(Villager villager, Player player) {
		if (EloConfig.isOff() || player == null) {
			return;
		}
		Merchant merchant = villager;
		List<MerchantRecipe> recipes = new ArrayList<>(merchant.getRecipes());
		EloProfile profile = EloStore.get(player);
		double d = EloDifficulty.factor(profile);
		ThreadLocalRandom random = ThreadLocalRandom.current();

		if (EloConfig.isHidden() && !EloConfig.isVisible()) {
			for (int i = 0; i < recipes.size(); i++) {
				MerchantRecipe recipe = recipes.get(i);
				if (recipe.getResult().getType() != Material.ENCHANTED_BOOK) {
					continue;
				}
				if (d >= 0.15 && random.nextDouble() < Math.min(0.88, 0.45 + 0.25 * d)) {
					Enchantment ench = TRASH[random.nextInt(TRASH.length)];
					int level = random.nextDouble() < 0.25 ? 2 : 1;
					int cost = Math.min(64, 26 + random.nextInt(25) + (int) (d * 6.0));
					recipes.set(i, book(ench, level, cost, recipe));
				} else if ((d <= -0.10 || profile.deaths >= 2) && random.nextDouble() < 0.70) {
					Enchantment ench = GOD[random.nextInt(GOD.length)];
					int level = Math.max(1, Math.min(5, ench.getMaxLevel()));
					int cost = 7 + random.nextInt(9);
					recipes.set(i, book(ench, level, cost, recipe));
				}
			}
			applyBookPrice(recipes, d);
			merchant.setRecipes(recipes);
			return;
		}

		if (EloConfig.isVisible()) {
			int existing = 0;
			for (MerchantRecipe recipe : recipes) {
				if (recipe.getResult().getType() == Material.ENCHANTED_BOOK) {
					existing++;
				}
			}
			if (existing < 2 && recipes.size() < 20 && random.nextDouble() < Math.min(0.85, 0.15 + 0.30 * Math.max(0.0, d))) {
				Enchantment ench = (d >= 0.3 ? TRASH : GOD)[random.nextInt(d >= 0.3 ? TRASH.length : GOD.length)];
				int level = d >= 0.3 ? 1 : Math.max(1, Math.min(5, ench.getMaxLevel()));
				int cost = d >= 0.3 ? 32 + random.nextInt(30) : 8 + random.nextInt(10);
				recipes.add(book(ench, level, Math.min(64, cost), 8, 5, 0.2F));
				applyBookPrice(recipes, d);
				merchant.setRecipes(recipes);
			}
		}
	}

	private static void applyBookPrice(List<MerchantRecipe> recipes, double d) {
		if (!EloConfig.isHidden()) {
			return;
		}
		float factor = (float) (d >= 0.0 ? 1.25 : 0.80);
		for (MerchantRecipe recipe : recipes) {
			if (recipe.getResult().getType() == Material.ENCHANTED_BOOK) {
				recipe.setPriceMultiplier(0.2F * factor);
			}
		}
	}

	private static MerchantRecipe book(Enchantment ench, int level, int cost, MerchantRecipe original) {		return book(ench, level, cost, original.getMaxUses(), original.getVillagerExperience(), original.getPriceMultiplier());
	}

	private static MerchantRecipe book(Enchantment ench, int level, int cost, int maxUses, int xp, float priceMultiplier) {
		ItemStack result = new ItemStack(Material.ENCHANTED_BOOK);
		result.addUnsafeEnchantment(ench, Math.max(1, Math.min(level, ench.getMaxLevel())));
		MerchantRecipe recipe = new MerchantRecipe(result, maxUses);
		recipe.addIngredient(new ItemStack(Material.EMERALD, Math.max(1, Math.min(64, cost))));
		recipe.addIngredient(new ItemStack(Material.BOOK, 1));
		recipe.setVillagerExperience(xp);
		recipe.setPriceMultiplier(priceMultiplier);
		return recipe;
	}
}
