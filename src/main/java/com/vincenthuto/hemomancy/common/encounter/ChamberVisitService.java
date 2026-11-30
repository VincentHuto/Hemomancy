package com.vincenthuto.hemomancy.common.encounter;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.HarbingerEquipmentContainer;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncChamberVisit;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

public final class ChamberVisitService {
	private static final String PREFIX = Hemomancy.MOD_ID + ":chamber_visit_";
	private static final String ACTIVE = PREFIX + "active";
	private static final String MODE = PREFIX + "mode";
	private static final String REMAINING = PREFIX + "remaining";
	private static final String TOTAL = PREFIX + "total";
	private static final String DREAM_INVENTORY = PREFIX + "dream_inventory";
	private static final String DREAM_CRAFTING = PREFIX + "dream_crafting";
	private static final String DREAM_CARRIED = PREFIX + "dream_carried";
	private static final String GUIDED_EQUIPMENT = PREFIX + "guided_equipment";
	private static final String PENDING_CHAIR_SLEEP = PREFIX + "pending_chair_sleep";
	private static final String EXIT_SLEEP_TICKS = PREFIX + "exit_sleep_ticks";
	private static final String FOOD = PREFIX + "food";
	private static final String SATURATION = PREFIX + "saturation";
	private static final String EXHAUSTION = PREFIX + "exhaustion";

	private ChamberVisitService() {
	}

	public static boolean isActive(ServerPlayer player) {
		return player.getPersistentData().getBoolean(ACTIVE);
	}

	public static ChamberVisitMode mode(ServerPlayer player) {
		if (!isActive(player)) return ChamberVisitMode.ADMIN;
		try {
			return ChamberVisitMode.valueOf(player.getPersistentData().getString(MODE));
		} catch (IllegalArgumentException ignored) {
			return ChamberVisitMode.ADMIN;
		}
	}

	public static boolean isObservational(ServerPlayer player) {
		return isActive(player) && !ChamberVisitRules.canMoveItems(mode(player));
	}

	public static boolean hasCompletedGuidedVisit(ServerPlayer player) {
		return access(player).guidedComplete();
	}

	public static boolean hasSeenDream(ServerPlayer player) {
		return access(player).dreamSeen();
	}

	public static ChamberAccess access(ServerPlayer player) {
		return HemoCapabilityAccess.chamberAccess(player);
	}

	public static boolean isProtected(ServerPlayer player) {
		return isActive(player) && ChamberVisitRules.isProtected(mode(player));
	}

	public static boolean isChairBound(ServerPlayer player) {
		return access(player).chairBound();
	}

	public static boolean isAttuned(ServerPlayer player) {
		return access(player).attuned();
	}

	public static void bindChair(ServerPlayer player) {
		if (!isChairBound(player)) {
			access(player).setChairBound(true);
			HarbingerAdvancementGranter.grantIfNotDone(player, HarbingerAdvancementGranter.ADV_WARP_CHAIR_BOUND);
			player.displayClientMessage(Component.translatable("message.hemomancy.somnolent_seat.bound")
					.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), false);
		}
	}

	public static void attune(ServerPlayer player) {
		bindChair(player);
		access(player).setAttuned(true);
		HarbingerAdvancementGranter.grantIfNotDone(player, HarbingerAdvancementGranter.ADV_CHAMBER_RITE_ATTUNED);
	}


	private static void restoreEarnedAccess(ServerPlayer player) {
		if (!isAttuned(player) && HarbingerAdvancementGranter.hasAdvancement(player,
				HarbingerAdvancementGranter.ADV_CHAMBER_RITE_ATTUNED)) {
			attune(player);
		} else if (!isChairBound(player) && HarbingerAdvancementGranter.hasAdvancement(player,
				HarbingerAdvancementGranter.ADV_WARP_CHAIR_BOUND)) {
			bindChair(player);
		}
	}

	public static boolean beginChairVisit(ServerPlayer player) {
		if (!ProgressionGates.hasDegree(player, 3)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.somnolent_seat.degree"), true);
			return false;
		}
		if (!canStartVisit(player)) {
			player.displayClientMessage(Component.translatable(chairRefusal(player)), true);
			return false;
		}
		bindChair(player);
		return startVisit(player, isAttuned(player) ? ChamberVisitMode.ATTUNED : ChamberVisitMode.CHAIR);
	}

	public static boolean beginGuidedVisit(ServerPlayer player) {
		if (hasCompletedGuidedVisit(player) || !ProgressionGates.hasDegree(player, 3)
				|| !HemoCapabilityAccess.getBloodVolume(player).isActive()
				|| (HemoCapabilityAccess.getUnstainedProgress(player).hasBegunPurification() || HemoCapabilityAccess.getUnstainedProgress(player).hasClarityUnlocked())
				|| FungalGardenTravelHelper.isProjectionActive(player)
				|| !player.containerMenu.getCarried().isEmpty()
				|| !(HemoCapabilityAccess.getEquipment(player) instanceof HarbingerEquipmentContainer)) return false;
		return startVisit(player, ChamberVisitMode.GUIDED);
	}

	public static boolean beginRiteVisit(ServerPlayer player) {
		if (!ProgressionGates.hasDegree(player, 6)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.chamber_visit.rite_degree"), true);
			return false;
		}
		Component refusal = riteRefusal(player);
		if (refusal == null) {
			attune(player);
			if (startVisit(player, ChamberVisitMode.ATTUNED)) return true;
		}
		player.displayClientMessage(Component.translatable("message.hemomancy.chamber_visit.rite_unavailable"), false);
		return false;
	}

	/**
	 * Why the Rite of the Chamber of Will cannot end in a visit now, or null. The rite refuses rather than attune a
	 * player no visit can take: a visit already running, a projection or possession, standing in the Chamber, or no
	 * Chamber at all.
	 */
	public static Component riteRefusal(ServerPlayer player) {
		return canStartVisit(player) ? null : Component.translatable("message.hemomancy.chamber_visit.rite_unavailable");
	}

	/**
	 * Through the husk: no timer and the whole inventory, as an attuned visit is, arriving at the corridor's far end.
	 * It binds the seat so a way back exists, but it is not the rite: it grants no attunement.
	 */
	public static boolean beginGatewayVisit(ServerPlayer player, net.minecraft.world.phys.Vec3 returnTo, float returnYaw) {
		if (!canEnterByGateway(player)) return false;
		bindChair(player);
		return startVisit(player, ChamberVisitMode.ATTUNED,
				manager -> manager.enterAtGate(player, returnTo, returnYaw));
	}

	/** Whether a visit could start for this player now. */
	public static boolean canEnterByGateway(ServerPlayer player) {
		return canStartVisit(player);
	}

	/** Whether part of this player is already somewhere else: a visit running, a projection or a possession. */
	public static boolean isAway(ServerPlayer player) {
		return isActive(player) || FungalGardenTravelHelper.isProjectionActive(player) || HemoCapabilityAccess.isPossessing(player);
	}

	/**
	 * Out through the corridor gate. The visit ends beside the owner's husk; a husk that has gone clears the link, and
	 * the visit ends wherever it would have otherwise.
	 */
	public static void walkOutThroughGate(ServerPlayer player) {
		ChamberOfWillManager manager = ChamberOfWillManager.get(player.getServer());
		ChamberOfWillManager.GatewayLink link = manager.gateway(player.getUUID());
		if (link != null) {
			var level = player.getServer().getLevel(net.minecraft.resources.ResourceKey.create(
					net.minecraft.core.registries.Registries.DIMENSION, link.dimension()));
			if (level != null) level.getChunkAt(link.husk());
			if (level != null && level.getBlockEntity(link.husk()) instanceof com.vincenthuto.hemomancy.common.tile.harbinger.functional.SanguineMonolithBlockEntity stone
					&& stone.isBroken() && player.getUUID().equals(stone.owner())) {
				net.minecraft.world.phys.Vec3 stand = stone.standingBeside(player, stone.front());
				manager.setReturnPoint(player.getUUID(), link.dimension(), stand, stone.front().toYRot());
				stone.openBriefly();
			} else {
				manager.clearGateway(player.getUUID(), link.dimension(), link.husk());
			}
		}
		returnFromVisit(player);
	}

	public static boolean beginAdminVisit(ServerPlayer player) {
		return startVisit(player, ChamberVisitMode.ADMIN);
	}

	public static void markPendingChairSleep(ServerPlayer player, BlockPos chairPos) {
		player.getPersistentData().putLong(PENDING_CHAIR_SLEEP, chairPos.asLong());
	}

	public static void clearInterruptedChairSleep(ServerPlayer player) {
		player.getPersistentData().remove(PENDING_CHAIR_SLEEP);
	}

	public static void onCompletedSleep(ServerPlayer player, boolean completedNormally) {
		var data = player.getPersistentData();
		if (data.contains(PENDING_CHAIR_SLEEP)) {
			data.remove(PENDING_CHAIR_SLEEP);
			if (completedNormally) beginChairVisit(player);
			return;
		}
		if (!completedNormally) return;

		int degree = HemoCapabilityAccess.getPlayerDegreeNumber(player);
		if (!ChamberVisitRules.ordinaryBedDreamEligible(degree, isActive(player),
				FungalGardenTravelHelper.isProjectionActive(player))) return;
		ChamberAccess access = access(player);
		boolean seen = access.dreamSeen();
		int attempts = access.dreamAttempts();
		if (player.getRandom().nextDouble() < ChamberVisitRules.dreamChance(attempts, seen)) {
			access.setDreamSeen(true);
			access.setDreamAttempts(0);
			startVisit(player, ChamberVisitMode.DREAM);
		} else if (!seen) {
			access.setDreamAttempts(attempts + 1);
		}
	}

	private static boolean canStartVisit(ServerPlayer player) {
		return !isActive(player) && !FungalGardenTravelHelper.isProjectionActive(player)
				&& !com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess.isPossessing(player)
				&& !player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)
				&& player.getServer().getLevel(ChamberOfWillManager.CHAMBER_OF_WILL) != null;
	}

	/** Why {@link #canStartVisit} refused a chair visit, as a message key. */
	private static String chairRefusal(ServerPlayer player) {
		if (isActive(player)) return "message.hemomancy.somnolent_seat.visit_active";
		if (FungalGardenTravelHelper.isProjectionActive(player)
				|| com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess.isPossessing(player))
			return "message.hemomancy.somnolent_seat.elsewhere";
		return "message.hemomancy.somnolent_seat.unavailable";
	}

	private static boolean startVisit(ServerPlayer player, ChamberVisitMode visitMode) {
		return startVisit(player, visitMode, manager -> manager.enterChamber(player));
	}

	private static boolean startVisit(ServerPlayer player, ChamberVisitMode visitMode,
			java.util.function.Consumer<ChamberOfWillManager> enter) {
		if (!canStartVisit(player)) return false;
		if (!ChamberVisitRules.canMoveItems(visitMode) && player.containerMenu != player.inventoryMenu)
			player.closeContainer();
		int degree = HemoCapabilityAccess.getPlayerDegreeNumber(player);
		int total = ChamberVisitRules.durationTicks(degree, visitMode, isAttuned(player));
		var data = player.getPersistentData();
		data.putBoolean(ACTIVE, true);
		data.putString(MODE, visitMode.name());
		data.putInt(REMAINING, total);
		data.putInt(TOTAL, total);
		data.putInt(FOOD, player.getFoodData().getFoodLevel());
		data.putFloat(SATURATION, player.getFoodData().getSaturationLevel());
		data.putFloat(EXHAUSTION, player.getFoodData().getExhaustionLevel());
		if (!ChamberVisitRules.canMoveItems(visitMode)) {
			data.put(DREAM_INVENTORY, player.getInventory().save(new ListTag()));
			var crafting = new ListTag();
			for (int slot = 1; slot <= 4; slot++)
				crafting.add(player.inventoryMenu.getSlot(slot).getItem().saveOptional(player.registryAccess()));
			data.put(DREAM_CRAFTING, crafting);
			data.put(DREAM_CARRIED, player.inventoryMenu.getCarried().saveOptional(player.registryAccess()));
		}
		if (visitMode == ChamberVisitMode.GUIDED
				&& HemoCapabilityAccess.getEquipment(player) instanceof HarbingerEquipmentContainer equipment)
			data.put(GUIDED_EQUIPMENT, equipment.serializeNBT(player.registryAccess()));
		enter.accept(ChamberOfWillManager.get(player.getServer()));
		if (!player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)) {
			recoverOutsideChamber(player);
			return false;
		}
		player.level().playSound(null, player.blockPosition(), SoundInit.CHAMBER_VISIT_ENTER.get(), SoundSource.PLAYERS,
				0.9F, 1.0F);
		sync(player);
		return true;
	}

	public static void beginPairedChairExit(ServerPlayer player, BlockPos chairPos) {
		if (!player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)
				|| player.getPersistentData().contains(EXIT_SLEEP_TICKS)) return;
		player.getPersistentData().putInt(EXIT_SLEEP_TICKS, 40);
		player.startSleeping(chairPos);
	}

	public static void tick(ServerPlayer player) {
		if (!isActive(player)) return;
		if (!player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)) {
			returnFromVisit(player);
			return;
		}
		if (isProtected(player)) restoreFood(player);
		var data = player.getPersistentData();
		if (data.contains(EXIT_SLEEP_TICKS)) {
			int ticks = data.getInt(EXIT_SLEEP_TICKS) - 1;
			if (ticks <= 0) {
				data.remove(EXIT_SLEEP_TICKS);
				// Woken by the chair, not by a night: the wake handlers read an unhurried wake with no level update as a
				// full night's sleep (Well Rested, the full-night first, Concentrated Blood settling).
				player.stopSleepInBed(true, false);
				returnFromVisit(player, true);
			} else {
				data.putInt(EXIT_SLEEP_TICKS, ticks);
			}
			return;
		}
		if (!mode(player).timed()) return;
		int remaining = data.getInt(REMAINING) - 1;
		data.putInt(REMAINING, remaining);
		if (remaining <= 0) {
			returnFromVisit(player, true);
			return;
		}
		if (remaining % 20 == 0) {
			int seconds = remaining / 20;
			player.displayClientMessage(Component.translatable("message.hemomancy.chamber_visit.timer",
					seconds / 60, String.format("%02d", seconds % 60)), true);
			if (seconds == 60 || seconds == 30 || seconds == 10) {
				player.displayClientMessage(Component.translatable("message.hemomancy.chamber_visit.warning", seconds)
						.withStyle(ChatFormatting.DARK_RED), false);
			}
		}
		if (remaining % 20 == 0) sync(player);
	}

	/** Ends the visit early (a logout, death protection, the gate, an admin): a guided lesson stays incomplete. */
	public static void returnFromVisit(ServerPlayer player) {
		returnFromVisit(player, false);
	}

	/** {@code finished}: the visit ran out or ended at the paired chair, the only ends that complete a guided lesson (PT-24). */
	private static void returnFromVisit(ServerPlayer player, boolean finished) {
		if (!isActive(player)) {
			if (player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)) {
				ChamberOfWillManager.get(player.getServer()).exitChamber(player);
			}
			return;
		}
		if (mode(player) == ChamberVisitMode.GUIDED
				&& !player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)) {
			recoverOutsideChamber(player);
			return;
		}
		var data = player.getPersistentData();
		boolean guidedReturn = finished && mode(player) == ChamberVisitMode.GUIDED
				&& player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL);
		if (isObservational(player) && data.contains(DREAM_INVENTORY)) clearObservationalCopies(player);
		else if (player.containerMenu != player.inventoryMenu) player.closeContainer();
		// Dimension transfer removes the player's menu; restore originals only after that removal.
		ChamberOfWillManager.get(player.getServer()).exitChamber(player);
		if (!player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL))
			player.level().playSound(null, player.blockPosition(), SoundInit.CHAMBER_VISIT_EXIT.get(), SoundSource.PLAYERS,
					0.9F, 1.0F);
		restoreObservationalInventory(player);
		restoreFood(player);
		clearSession(data);
		if (guidedReturn && !player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL))
			access(player).setGuidedComplete(true);
		PacketHandler.sendToPlayer(player, PacketSyncChamberVisit.inactive());
	}

	/** Repairs a persisted visit after a crash/reconnect that already returned the player to another dimension. */
	public static void recoverOutsideChamber(ServerPlayer player) {
		if (!isActive(player)) return;
		var data = player.getPersistentData();
		restoreObservationalInventory(player);
		restoreFood(player);
		clearSession(data);
		PacketHandler.sendToPlayer(player, PacketSyncChamberVisit.inactive());
	}

	private static void restoreObservationalInventory(ServerPlayer player) {
		var data = player.getPersistentData();
		if (isObservational(player) && data.contains(DREAM_INVENTORY)) {
			clearObservationalCopies(player);
			player.getInventory().load(data.getList(DREAM_INVENTORY, net.minecraft.nbt.Tag.TAG_COMPOUND));
			var crafting = data.getList(DREAM_CRAFTING, net.minecraft.nbt.Tag.TAG_COMPOUND);
			for (int slot = 1; slot <= Math.min(4, crafting.size()); slot++)
				player.inventoryMenu.getSlot(slot).set(ItemStack.parseOptional(player.registryAccess(), crafting.getCompound(slot - 1)));
			player.inventoryMenu.setCarried(ItemStack.parseOptional(player.registryAccess(), data.getCompound(DREAM_CARRIED)));
			player.inventoryMenu.broadcastFullState();
		}
		if (mode(player) == ChamberVisitMode.GUIDED && data.contains(GUIDED_EQUIPMENT)
				&& HemoCapabilityAccess.getEquipment(player) instanceof HarbingerEquipmentContainer equipment) {
			boolean blocked = equipment.isEventBlocked();
			equipment.setEventBlock(true);
			try {
				equipment.deserializeNBT(player.registryAccess(), data.getCompound(GUIDED_EQUIPMENT));
			} finally {
				equipment.setEventBlock(blocked);
			}
		}
	}

	private static void clearObservationalCopies(ServerPlayer player) {
		player.containerMenu.setCarried(ItemStack.EMPTY);
		if (player.containerMenu != player.inventoryMenu) player.closeContainer();
		player.inventoryMenu.setCarried(ItemStack.EMPTY);
		player.inventoryMenu.clearCraftingContent();
	}

	private static void restoreFood(ServerPlayer player) {
		var data = player.getPersistentData();
		if (!data.contains(FOOD)) return;
		player.getFoodData().setFoodLevel(data.getInt(FOOD));
		player.getFoodData().setSaturation(data.getFloat(SATURATION));
		player.getFoodData().setExhaustion(data.getFloat(EXHAUSTION));
	}

	private static void clearSession(net.minecraft.nbt.CompoundTag data) {
		for (String key : new String[] { ACTIVE, MODE, REMAINING, TOTAL, DREAM_INVENTORY, DREAM_CRAFTING, DREAM_CARRIED, GUIDED_EQUIPMENT,
				EXIT_SLEEP_TICKS, FOOD, SATURATION, EXHAUSTION }) data.remove(key);
	}

	public static void sync(ServerPlayer player) {
		PacketHandler.sendToPlayer(player, isActive(player)
				? new PacketSyncChamberVisit(true, mode(player), player.getPersistentData().getInt(REMAINING),
						player.getPersistentData().getInt(TOTAL))
				: PacketSyncChamberVisit.inactive());
	}
}
