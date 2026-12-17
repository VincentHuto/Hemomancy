package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.util.ClientBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Living Harpoon's thrown heads (2026-12-10), one a player at most: session state, never saved. The use throws the
 * head ({@link #throwHead}) and, with it lodged in a body the mass may move, drags that body in ({@link #pull}); the attack
 * button while it is out reels it home for free ({@link #recall}). The head runs itself ({@link HarpoonHeadEntity}) and
 * leaves this table when it is removed, however that happens. Cleared through {@code TransientServerStateEvents}.
 */
public final class HarpoonHeads {
	/** Each block of chain paid out. Not reserve-protected: the chain is formed from what the player holds. */
	public static final BloodAccounting.Source CHAIN = BloodAccounting.Source.of("living_harpoon_chain", Category.TOOL, false);

	private static final Map<UUID, HarpoonHeadEntity> HEADS = new HashMap<>();

	private HarpoonHeads() {
	}

	/**
	 * Throws the head from the harpoon in {@code player}'s main hand at {@code draw} (0 to 1) of a full throw's speed. Its
	 * range is judged from whether the player is in water now. False when a head is already out or there is no harpoon.
	 */
	public static boolean throwHead(ServerPlayer player, float draw) {
		ItemStack harpoon = player.getMainHandItem();
		float pace = Mth.clamp(draw, 0.0F, 1.0F);
		if (headOf(player) != null || !(harpoon.getItem() instanceof LivingHarpoonItem) || pace <= 0.0F) return false;
		HarpoonHeadEntity head = new HarpoonHeadEntity(player.level(), player, harpoon,
				HarpoonRules.range(player.isInWater()));
		head.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, (float) (HarpoonRules.THROW_SPEED * pace), 0.0F);
		if (!player.level().addFreshEntity(head)) return false;
		HEADS.put(player.getUUID(), head);
		player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundInit.ITEM_LIVING_HARPOON_THROW.get(),
				SoundSource.PLAYERS, 0.8F + 0.2F * pace, 0.85F + 0.15F * pace + player.getRandom().nextFloat() * 0.05F);
		return true;
	}

	/**
	 * {@code player}'s head while it is out, or null. On the server the table answers; on a client, the player's head from
	 * the client's set of live heads.
	 */
	@Nullable
	public static HarpoonHeadEntity headOf(Player player) {
		if (player == null) return null;
		if (!player.level().isClientSide) {
			HarpoonHeadEntity head = HEADS.get(player.getUUID());
			if (head != null && head.isRemoved()) {
				HEADS.remove(player.getUUID(), head);
				return null;
			}
			return head;
		}
		return ClientBridge.get().harpoonHeadOf(player);
	}

	/** The use again, with the head out: a lodged body the mass may move starts coming in. False for anything else. */
	public static boolean pull(ServerPlayer player) {
		HarpoonHeadEntity head = headOf(player);
		return head != null && head.haul();
	}

	/** The attack button with the head out: it lets go and reels home, free. False when no head is out. */
	public static boolean recall(ServerPlayer player) {
		HarpoonHeadEntity head = headOf(player);
		if (head == null) return false;
		head.reel();
		return true;
	}

	/**
	 * The owner's side of the head, once a tick from the owner's own tick ({@code LivingStaffWeaponFormEvents}), so a head
	 * that cannot run its own tick (left in another level, or in a chunk nothing ticks) still ends: it is dropped, with
	 * any drag of the owner stopped, when the owner no longer holds a Living Harpoon in the main hand, is dead or gone,
	 * or the head is gone, in another level, or not entity-ticking.
	 */
	public static void ownerTick(ServerPlayer owner) {
		HarpoonHeadEntity head = HEADS.get(owner.getUUID());
		if (head == null || keeps(owner, head)) return;
		HEADS.remove(owner.getUUID(), head);
		head.drop(owner);
	}

	private static boolean keeps(ServerPlayer owner, HarpoonHeadEntity head) {
		return !owner.isRemoved() && owner.isAlive() && owner.getMainHandItem().getItem() instanceof LivingHarpoonItem
				&& !head.isRemoved() && head.isAlive() && head.level() == owner.level()
				&& owner.serverLevel().isPositionEntityTicking(head.blockPosition());
	}

	/** A head was removed: it leaves the table. */
	public static void forget(HarpoonHeadEntity head) {
		HEADS.values().removeIf(out -> out == head);
	}

	/** A player leaving takes their head with them. */
	public static void logout(Player leaving) {
		HarpoonHeadEntity head = HEADS.remove(leaving.getUUID());
		if (head != null && !head.isRemoved()) head.discard();
	}

	public static void clearSessionState() {
		HEADS.clear();
	}
}
