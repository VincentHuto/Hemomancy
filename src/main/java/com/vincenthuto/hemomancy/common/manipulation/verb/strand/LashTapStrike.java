package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A lash's tap as the weapon grip's light strike (blood moveset, stage 1): the same tap {@link StrandService#tap}
 * strikes, with the lash its kit holds and paid through {@code ownerId}. Built beside the lash's heavy in
 * {@code ManipulationInit}, so the tap and the charged whip are one strand.
 */
public record LashTapStrike(String ownerId, VerbSculpting lash) implements LightStrike {
	@Override
	public boolean wants(Player player) {
		return !player.isUsingItem() && lash instanceof StrandSculpting strand && strand.form() == StrandForm.LASH;
	}

	@Override
	public boolean strike(ServerPlayer player) {
		if (!wants(player)) return false;
		BloodManipulation owner = ManipulationInit.getByName(ownerId);
		return owner != null && StrandService.tap(player, new StrandService.Tap(owner, (StrandSculpting) lash));
	}
}
