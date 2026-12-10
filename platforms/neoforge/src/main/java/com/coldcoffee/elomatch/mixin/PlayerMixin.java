package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloCombat;
import com.coldcoffee.elomatch.EloHidden;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerMixin {
	@Inject(method = "getAttackStrengthScale", at = @At("RETURN"), cancellable = true)
	private void elomatch$adjustAttackStrength(float baseTime, CallbackInfoReturnable<Float> cir) {
		Player self = (Player) (Object) this;
		float original = cir.getReturnValue();
		float adjusted = EloCombat.adjustAttackStrength(self, original);
		if (Math.abs(adjusted - original) > 1.0E-4F) {
			cir.setReturnValue(adjusted);
		}
	}

	@Inject(method = "canCriticalAttack", at = @At("RETURN"), cancellable = true)
	private void elomatch$adjustCrit(Entity target, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer player) {
			boolean original = cir.getReturnValue();
			boolean adjusted = EloHidden.adjustCrit(player, original);
			if (adjusted != original) {
				cir.setReturnValue(adjusted);
			}
		}
	}

	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float elomatch$adjustExhaustion(float amount) {
		if ((Object) this instanceof ServerPlayer player) {
			return amount * EloHidden.exhaustionMultiplier(player);
		}
		return amount;
	}
}
