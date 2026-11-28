package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import com.vincenthuto.hemomancy.common.manipulation.HematicCommandManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import javax.annotation.Nullable;

public class HematicCommandManip extends BloodManipulation {
	private final boolean impressment;

	public HematicCommandManip(String name, double cost, double alignLevel, double xpCost,
			EnumManipulationType type, EnumManipulationRank rank, EnumBloodTemper temper,
			EnumVeinSections section, boolean impressment) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
		this.impressment = impressment;
	}

	/** The body a gesture's cast is given (blood moveset, stage 3: the Command family's heavy), or null. */
	@Nullable private static LivingEntity given;

	/**
	 * This command cast on {@code target} rather than on the first body along the look, through its own price, cooldown
	 * and Temper: the Command family's quick release Rebukes the read body, and its accent Impresses the puppet. False
	 * when it is not known, cools, the body may not take it, or a gate refused it.
	 */
	public boolean castOn(ServerPlayer player, LivingEntity target) {
		if (target == null || !ready(player)) return false;
		given = target;
		try {
			return tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), 0.0F);
		} finally {
			given = null;
		}
	}

	/** Whether {@link #castOn} may be tried now: the command known and not cooling. */
	public boolean ready(ServerPlayer player) {
		return com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset.knows(player, this) && !isOnCooldown(player);
	}

	private LivingEntity target(Player player) {
		if (given != null) {
			return given.isAlive() && HematicCommandManager.canCommand(given)
					&& com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.canHarm(player, given) ? given : null;
		}
		EntityHitResult hit = DeadlyGazeManip.rayTraceEntities(player, 24,
				entity -> entity instanceof Mob && entity.isAlive());
		return hit != null && hit.getEntity() instanceof LivingEntity living
				&& HematicCommandManager.canCommand(living)
				&& com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.canHarm(player, living) ? living : null;
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		if (target(player) == null) {
			player.displayClientMessage(Component.translatable("message.hemomancy.hematic_command_manip.no_commandable_enemy_in_sight"), true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItem, BlockPos position) {
        try (var schoolCast = com.vincenthuto.hemomancy.common.damage.SchoolDamage.cast(this, player, 1)) {

		if (!(player instanceof ServerPlayer serverPlayer)) return;
		LivingEntity target = target(player);
		if (target == null) return;
		boolean applied = impressment
				? HematicCommandManager.impress(serverPlayer, target)
				: HematicCommandManager.rebuke(serverPlayer, target);
		if (!applied) {
			player.displayClientMessage(Component.translatable("message.hemomancy.hematic_command_manip.that_body_will_not_submit_to"), true);
		}
	        }
    }
}
