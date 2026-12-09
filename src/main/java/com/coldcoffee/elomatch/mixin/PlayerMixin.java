package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloCombat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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
}
