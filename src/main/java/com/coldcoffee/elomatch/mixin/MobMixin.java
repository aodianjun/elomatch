package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloCombat;
import com.coldcoffee.elomatch.EloDifficulty;
import com.coldcoffee.elomatch.EloHidden;
import com.coldcoffee.elomatch.EloStore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {
	@Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
	private void elomatch$holdAggro(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (!EloHidden.active() || !(self.level() instanceof ServerLevel level)) {
			return;
		}
		ServerPlayer near = EloCombat.nearestPlayer(level, self, 64.0);
		if (near != null && EloDifficulty.factor(EloStore.get(near)) >= 0.5) {
			ci.cancel();
		}
	}
}
