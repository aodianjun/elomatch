package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloHidden;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
public class ItemStackMixin {
	@ModifyVariable(
			method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V",
			at = @At("HEAD"),
			argsOnly = true,
			ordinal = 0
	)
	private int elomatch$durability(int amount, @Local(argsOnly = true) LivingEntity holder) {
		if (holder instanceof ServerPlayer player) {
			return EloHidden.durabilityDamage(player, amount);
		}
		return amount;
	}
}
