package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloCombat;
import com.coldcoffee.elomatch.EloDifficulty;
import com.coldcoffee.elomatch.EloHidden;
import com.coldcoffee.elomatch.EloStore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public abstract class CreeperMixin {
	@Shadow
	@Mutable
	private int maxSwell;
	@Shadow
	@Mutable
	private int explosionRadius;
	@Unique
	private int elomatch$baseSwell = -1;
	@Unique
	private int elomatch$baseRadius = -1;

	@Inject(method = "setTarget", at = @At("TAIL"))
	private void elomatch$tuneCreeper(LivingEntity target, CallbackInfo ci) {
		Creeper self = (Creeper) (Object) this;
		if (!(self.level() instanceof ServerLevel level)) {
			return;
		}
		ServerPlayer near = EloCombat.nearestPlayer(level, self, 64.0);
		if (near == null || !EloHidden.active()) {
			return;
		}
		if (elomatch$baseSwell < 0) {
			elomatch$baseSwell = maxSwell;
			elomatch$baseRadius = explosionRadius;
		}
		int tuned = EloHidden.creeperFuseTicks(near, elomatch$baseSwell);
		int radius = EloHidden.creeperExplosionRadius(near, elomatch$baseRadius);
		if (tuned != maxSwell) {
			maxSwell = Math.max(8, tuned);
		}
		if (radius != explosionRadius) {
			explosionRadius = Math.max(1, radius);
		}
	}
}
