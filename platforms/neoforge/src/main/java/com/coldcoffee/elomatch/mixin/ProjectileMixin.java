package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloCombat;
import com.coldcoffee.elomatch.EloHidden;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Projectile.class)
public class ProjectileMixin {
	@ModifyVariable(method = "shoot", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float elomatch$spread(float uncertainty) {
		Projectile self = (Projectile) (Object) this;
		if (self.getOwner() instanceof ServerPlayer player) {
			return uncertainty * EloHidden.projectileUncertaintyMultiplier(player);
		}
		if (self.getOwner() instanceof Mob mob && self.level() instanceof ServerLevel level) {
			ServerPlayer near = EloCombat.nearestPlayer(level, mob, 64.0);
			if (near != null) {
				return uncertainty * EloHidden.mobProjectileUncertainty(near);
			}
		}
		return uncertainty;
	}
}
