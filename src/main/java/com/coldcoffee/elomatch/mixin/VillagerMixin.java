package com.coldcoffee.elomatch.mixin;

import com.coldcoffee.elomatch.EloVillagerTrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public class VillagerMixin {
	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void elomatch$onUpdateTrades(ServerLevel level, CallbackInfo ci) {
		Villager self = (Villager) (Object) this;
		EloVillagerTrades.manipulateOffers(self, self.getOffers());
	}

	@Inject(method = "setOffers", at = @At("TAIL"))
	private void elomatch$onSetOffers(MerchantOffers offers, CallbackInfo ci) {
		Villager self = (Villager) (Object) this;
		EloVillagerTrades.manipulateOffers(self, offers);
	}
}
