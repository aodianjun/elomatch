package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloCombat;
import com.coldcoffee.elomatch.EloHidden;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
	private void elomatch$scaleDamage(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		float original = cir.getReturnValue();
		float adjusted = EloCombat.adjustIncomingDamage(self, source, original);
		if (Math.abs(adjusted - original) > 1.0E-4F) {
			cir.setReturnValue(adjusted);
		}
	}

	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float elomatch$adjustHeal(float amount) {
		LivingEntity self = (LivingEntity) (Object) this;
		return EloCombat.adjustHealing(self, amount);
	}

	@Inject(method = "applyItemBlocking", at = @At("RETURN"), cancellable = true)
	private void elomatch$adjustShield(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ServerPlayer player) {
			float multiplier = EloHidden.shieldDamageMultiplier(player);
			if (Math.abs(multiplier - 1.0F) > 1.0E-4F) {
				cir.setReturnValue(cir.getReturnValue() * multiplier);
			}
		}
	}

	@ModifyVariable(
			method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
			at = @At("HEAD"),
			argsOnly = true,
			ordinal = 0
	)
	private MobEffectInstance elomatch$adjustEffectDuration(MobEffectInstance instance) {
		if ((Object) this instanceof ServerPlayer player) {
			return EloHidden.adjustEffectDuration(player, instance);
		}
		return instance;
	}
}
