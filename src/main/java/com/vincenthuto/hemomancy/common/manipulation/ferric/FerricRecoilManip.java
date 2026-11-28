package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Ferric Recoil (Mediocritas, blood moveset stage 3): Ferric's school movement. Known, it answers the movement key's
 * press for every Ferric family ({@link FerricRecoilMove}). Pinned, its R cast is the same push, read and pushed the same
 * way through the movement service, so it works with the Staff planted in a rite; with nothing to push off it refuses
 * and says so.
 */
public class FerricRecoilManip extends BloodManipulation {
	public FerricRecoilManip(String name, double cost, double alignLevel, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		// Both sides read a shove here: this only gates the cast (a client that refused a needled body would never send
		// it), and the server reads again before it pushes.
		if (FerricRecoilMove.read(player, true).kind() == FerricRecoilRules.Kind.NONE) {
			player.displayClientMessage(Component.translatable("message.hemomancy.ferric_recoil.nothing"), true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
		try (var schoolCast = com.vincenthuto.hemomancy.common.damage.SchoolDamage.cast(this, player, 1)) {
			if (!(player instanceof ServerPlayer server)) return;
			FerricRecoilMove.Read read = FerricRecoilMove.read(server, true);
			if (read.kind() != FerricRecoilRules.Kind.NONE) FerricRecoilMove.apply(server, read, 1.0D, true);
		}
	}
}
