package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloCombat;
import com.coldcoffee.elomatch.EloHidden;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(AgeableMob.class)
public class AgeableMobMixin {
	@ModifyVariable(method = "ageUp(I)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int elomatch$ageUp(int amount) {
		AgeableMob self = (AgeableMob) (Object) this;
		if (!(self.level() instanceof ServerLevel level)) {
			return amount;
		}
		ServerPlayer near = EloCombat.nearestPlayer(level, self, 32.0);
		if (near == null) {
			return amount;
		}
		return EloHidden.adjustAge(near, amount);
	}
}
