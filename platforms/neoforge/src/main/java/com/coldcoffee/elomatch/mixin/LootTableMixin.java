package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloLoot;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

@Mixin(LootTable.class)
public class LootTableMixin {
	@ModifyVariable(
			method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
			at = @At("HEAD"),
			argsOnly = true,
			ordinal = 0
	)
	private Consumer<ItemStack> elomatch$adjustLoot(Consumer<ItemStack> consumer, @Local(argsOnly = true) LootContext context) {
		return stack -> {
			if (EloLoot.adjustStack(context, stack)) {
				consumer.accept(stack);
			}
		};
	}
}
