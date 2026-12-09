package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloEndController;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonFight.class)
public class EnderDragonFightMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void elomatch$sealFight(CallbackInfo ci) {
		if (EloEndController.isSealed()) {
			ci.cancel();
		}
	}
}
