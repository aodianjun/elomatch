package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloHidden;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {
	@Inject(method = "getCost", at = @At("RETURN"), cancellable = true)
	private void elomatch$anvilCost(CallbackInfoReturnable<Integer> cir) {
		Player player = ((ItemCombinerMenuAccessor) (Object) this).elomatch$getPlayer();
		if (player instanceof ServerPlayer serverPlayer) {
			int original = cir.getReturnValue();
			int adjusted = EloHidden.anvilCost(serverPlayer, original);
			if (adjusted != original) {
				cir.setReturnValue(adjusted);
			}
		}
	}
}
