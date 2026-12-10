package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloHidden;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {
	@Inject(method = "getDamageProtection", at = @At("RETURN"), cancellable = true)
	private static void elomatch$protection(ServerLevel level, LivingEntity entity, DamageSource source, CallbackInfoReturnable<Float> cir) {
		if (entity instanceof ServerPlayer player) {
			cir.setReturnValue(cir.getReturnValue() * (float) EloHidden.enchantProtectionMultiplier(player));
		}
	}

	@Inject(method = "modifyDamage", at = @At("RETURN"), cancellable = true)
	private static void elomatch$damage(ServerLevel level, ItemStack stack, Entity entity, DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		ServerPlayer player = playerFrom(entity, source);
		if (player != null) {
			cir.setReturnValue(cir.getReturnValue() * (float) EloHidden.enchantDamageMultiplier(player));
		}
	}

	@Inject(method = "modifyCrossbowChargingTime", at = @At("RETURN"), cancellable = true)
	private static void elomatch$crossbow(ItemStack stack, LivingEntity entity, float time, CallbackInfoReturnable<Float> cir) {
		if (entity instanceof ServerPlayer player) {
			cir.setReturnValue(cir.getReturnValue() * (float) EloHidden.crossbowChargeMultiplier(player));
		}
	}

	@Inject(method = "modifyKnockback", at = @At("RETURN"), cancellable = true)
	private static void elomatch$knockback(ServerLevel level, ItemStack stack, Entity entity, DamageSource source, float knockback, CallbackInfoReturnable<Float> cir) {
		ServerPlayer player = playerFrom(entity, source);
		if (player != null) {
			cir.setReturnValue(cir.getReturnValue() * (float) EloHidden.knockbackMultiplier(player));
		}
	}

	@Inject(method = "modifyArmorEffectiveness", at = @At("RETURN"), cancellable = true)
	private static void elomatch$armor(ServerLevel level, ItemStack stack, Entity entity, DamageSource source, float effectiveness, CallbackInfoReturnable<Float> cir) {
		if (entity instanceof ServerPlayer player) {
			cir.setReturnValue(cir.getReturnValue() * (float) EloHidden.armorEffectivenessMultiplier(player));
		}
	}

	private static ServerPlayer playerFrom(Entity entity, DamageSource source) {
		if (entity instanceof ServerPlayer player) {
			return player;
		}
		if (source.getEntity() instanceof ServerPlayer player) {
			return player;
		}
		return null;
	}
}
