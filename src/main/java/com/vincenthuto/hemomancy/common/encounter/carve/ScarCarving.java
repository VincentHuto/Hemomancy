package com.vincenthuto.hemomancy.common.encounter.carve;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.IScars;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarLearning;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarType;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.ChamberRoomShape;
import com.vincenthuto.hemomancy.common.encounter.ChamberVisitService;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ScarInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ScarDefinition;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.scar.ScarCarveStatePacket;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Carving a Cerebral Scar in the owner's own Chamber room (2026-11-29). With the Vivianite Scalpel in the main hand and
 * a pattern paper in the off hand, the player holds use on the crack their Mind Spike tore; the cut opens, and from then
 * the server reads their look each tick, as Engram Weaving does, and owns every cut, price and refusal. Layers are cut
 * in order; each closes by burning its offering from a lit Brazier in the room. Finished layers are kept on the player
 * ({@link IScars#carvedLayers}); the last one learns the scar through {@link ScarLearning}. The session maps are cleared
 * through {@code TransientServerStateEvents}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class ScarCarving {
	/** A closed layer's price. */
	public static final BloodAccounting.Source SCAR_CARVE = BloodAccounting.Source.of("scar_carve", Category.SCAR, false);
	/** A stray cut's price; Sanguine Reserve's floor holds against it. */
	public static final BloodAccounting.Source SCAR_CARVE_STRAY = BloodAccounting.Source.of("scar_carve_stray",
			Category.SCAR, true);

	private static final String REFUSAL_PREFIX = "message.hemomancy.scar_carving.refusal.";
	/** How far above the room's floor a Brazier may stand and still count as the room's. */
	private static final int BRAZIER_HEIGHT = 4;

	private static final Map<UUID, ScarCarveSession> SESSIONS = new HashMap<>();
	/** Ticks of held use aimed at the crack before a cut opens; -1 once an opening was refused, until use is released. */
	private static final Map<UUID, Integer> OPENING = new HashMap<>();

	private ScarCarving() {
	}

	/** Why a cut cannot open, in the order they are asked. */
	public enum Refusal {
		SKY_UNCRACKED, CRACK_HIDDEN, OBSERVATIONAL, NOT_OWN_ROOM, ENCOUNTER, DEGREE, INACTIVE_BLOOD, NO_PAPER, KNOWN,
		DEEP_INSCRIPTION, OFFERING_UNLIT, BLOOD;

		public String key() {
			return REFUSAL_PREFIX + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The scar the off hand's paper names and its recipe, when it names exactly one Cerebral Scar with a recipe. */
	private record Target(ResourceLocation scarId, ScarRecipe recipe) {
		int count() {
			return recipe.layers().count();
		}
	}

	// ── Opening ──────────────────────────────────────────────────────────────

	/** Why this player may not open a cut now, first reason first; empty when they may. */
	public static Optional<Refusal> check(ServerPlayer player) {
		ChamberOfWillManager manager = ChamberOfWillManager.get(player.getServer());
		if (!manager.skyCracked(player.getUUID())) return Optional.of(Refusal.SKY_UNCRACKED);
		if (manager.crackHidden(player.getUUID())) return Optional.of(Refusal.CRACK_HIDDEN);
		if (ChamberVisitService.isObservational(player)) return Optional.of(Refusal.OBSERVATIONAL);
		if (!ChamberOfWillManager.inOwnRoom(player)) return Optional.of(Refusal.NOT_OWN_ROOM);
		if (ChamberOfWillManager.encounterRunning(player)) return Optional.of(Refusal.ENCOUNTER);
		if (!ProgressionGates.hasDegree(player, ScarCarvingRules.DEGREE)) return Optional.of(Refusal.DEGREE);
		if (!ProgressionGates.isBloodActive(player)) return Optional.of(Refusal.INACTIVE_BLOOD);
		Target target = target(player);
		if (target == null) return Optional.of(Refusal.NO_PAPER);
		IScars scars = HemoCapabilityAccess.getScarState(player);
		if (scars.knowsCerebralScar(target.scarId())) return Optional.of(Refusal.KNOWN);
		if (target.recipe().getTier() >= ScarCarvingRules.DEEP_INSCRIPTION_TIER
				&& !SkillPointHelper.hasDeepInscription(player)) return Optional.of(Refusal.DEEP_INSCRIPTION);
		int kept = kept(scars, target);
		if (kept >= target.count()) return Optional.empty();
		if (findOffering(player, target.recipe().offering(kept + 1)) == null) return Optional.of(Refusal.OFFERING_UNLIT);
		if (!BloodAccounting.canPayInFull(player, ScarCarvingRules.LAYER_BLOOD, SCAR_CARVE)) return Optional.of(Refusal.BLOOD);
		return Optional.empty();
	}

	/** The refusal as the player reads it; an unlit offering names the item it waits for. */
	public static Component message(ServerPlayer player, Refusal refusal) {
		if (refusal == Refusal.OFFERING_UNLIT) {
			return Component.translatable(refusal.key(), offeringName(player)).withStyle(ChatFormatting.DARK_RED);
		}
		return Component.translatable(refusal.key()).withStyle(ChatFormatting.DARK_RED);
	}

	/**
	 * One tick of held use while no cut is open. Counts the ticks the look stays on the crack and opens the cut after
	 * {@link ScarCarvingRules#OPEN_TICKS}; a look away starts the count again. Returns true on the tick the cut opens.
	 */
	public static boolean aim(ServerPlayer player) {
		if (SESSIONS.containsKey(player.getUUID())) return false;
		int held = OPENING.getOrDefault(player.getUUID(), 0);
		if (held < 0) return false;
		if (!ChamberCrackRules.aimed(player.getYRot(), player.getXRot())) {
			OPENING.remove(player.getUUID());
			// held with everything in order but off the crack: say where the blade goes, once a second
			if (player.tickCount % 20 == 0) {
				player.displayClientMessage(Component.translatable("message.hemomancy.scar_carving.aim_at_crack")
						.withStyle(ChatFormatting.GRAY), true);
			}
			return false;
		}
		held++;
		if (held < ScarCarvingRules.OPEN_TICKS) {
			OPENING.put(player.getUUID(), held);
			return false;
		}
		if (begin(player)) {
			OPENING.remove(player.getUUID());
			return true;
		}
		OPENING.put(player.getUUID(), -1);
		return false;
	}

	/**
	 * Opens the cut, centred on the player's look; the caller has held use on the crack for
	 * {@link ScarCarvingRules#OPEN_TICKS}. Refuses with its message, or learns the scar at once when every layer is
	 * already kept. The blade starts lifted until the opening use is released.
	 */
	public static boolean begin(ServerPlayer player) {
		if (SESSIONS.containsKey(player.getUUID())) return false;
		Optional<Refusal> refusal = check(player);
		if (refusal.isPresent()) {
			player.displayClientMessage(message(player, refusal.get()), true);
			return false;
		}
		Target target = target(player);
		IScars scars = HemoCapabilityAccess.getScarState(player);
		int kept = kept(scars, target);
		if (kept >= target.count()) {
			learn(player, target.scarId());
			sound(player, SoundInit.SCAR_CARVING_COMPLETE.get());
			return true;
		}
		ScarCarveSession session = new ScarCarveSession(target.scarId(), kept + 1, player.getYRot(), player.getXRot(),
				ChamberVisitService.isActive(player));
		SESSIONS.put(player.getUUID(), session);
		send(player, session, kept);
		// the opening is heard where the body stands; once the view is out the client voices the cuts itself
		sound(player, SoundInit.SCAR_CARVING_CUT_OPEN.get());
		return true;
	}

	// ── Cutting ──────────────────────────────────────────────────────────────

	/** One use tick with the cut open: the blade is down, and every cell from where it was to where it is now is cut. */
	public static void cut(ServerPlayer player) {
		ScarCarveSession session = SESSIONS.get(player.getUUID());
		if (session == null || !session.armed) return;
		Target target = target(player);
		if (target == null || !target.scarId().equals(session.scarId)) {
			end(player, session);
			return;
		}
		float[] tip = ScarCarvingRules.tip(session.yaw0, session.pitch0, player.getYRot(), player.getXRot());
		int cell = ScarCarvingRules.cell(tip[0], tip[1]);
		long cells = session.lastCell < 0 ? 1L << cell
				: ScarCarvingRules.stroke(session.lastCell, cell) & ~(1L << session.lastCell);
		session.lastCell = cell;
		if (cells == 0L) return;
		boolean changed = false;
		for (int at = 0; at < 64; at++) {
			if ((cells & (1L << at)) == 0L) continue;
			switch (ScarCarvingRules.classify(target.recipe().layers(), session.layer, session.opened, at)) {
				case CUT -> {
					session.opened |= 1L << at;
					changed = true;
				}
				case STRAY -> {
					if (session.openStray(at)) {
						BloodAccounting.pay(player, ScarCarvingRules.STRAY_BLOOD, SCAR_CARVE_STRAY);
						wear(player, ScarCarvingRules.STRAY_DURABILITY);
						changed = true;
					}
				}
				case ALREADY -> {
				}
			}
		}
		if (changed) send(player, session, kept(HemoCapabilityAccess.getScarState(player), target));
		if (ScarCarvingRules.closed(target.recipe().layers(), session.layer, session.opened)
				&& (changed || player.level().getGameTime() >= session.nextRetry)) {
			tryClose(player, session, target);
		}
	}

	/** Use released: the blade lifts, and the next press starts a new stroke. */
	public static void lift(ServerPlayer player) {
		OPENING.remove(player.getUUID());
		ScarCarveSession session = SESSIONS.get(player.getUUID());
		if (session == null) return;
		session.lastCell = -1;
		session.armed = true;
	}

	/**
	 * A closed layer burns its offering and is paid for, or waits, naming what it waits for. The last layer learns the
	 * scar and ends the carve.
	 */
	private static void tryClose(ServerPlayer player, ScarCarveSession session, Target target) {
		session.nextRetry = player.level().getGameTime() + ScarCarvingRules.CLOSE_RETRY_TICKS;
		IronBrazierBlockEntity brazier = findOffering(player, target.recipe().offering(session.layer));
		if (brazier == null) {
			waitFor(player, session, Refusal.OFFERING_UNLIT);
			return;
		}
		if (!BloodAccounting.canPayInFull(player, ScarCarvingRules.LAYER_BLOOD, SCAR_CARVE)) {
			waitFor(player, session, Refusal.BLOOD);
			return;
		}
		ItemStack consumed = brazier.consumeForRite(true);
		if (consumed.isEmpty()) {
			waitFor(player, session, Refusal.OFFERING_UNLIT);
			return;
		}
		BloodAccounting.pay(player, ScarCarvingRules.LAYER_BLOOD, SCAR_CARVE);
		IScars scars = HemoCapabilityAccess.getScarState(player);
		scars.setCarvedLayers(session.scarId, session.layer);
		wear(player, ScarCarvingRules.LAYER_DURABILITY);
		if (session.layer >= target.count()) {
			SESSIONS.remove(player.getUUID());
			learn(player, session.scarId);
			PacketHandler.sendToPlayer(player, ScarCarveStatePacket.closed(session.scarId, target.count()).withOffering(consumed));
			return;
		}
		int kept = session.layer;
		session.advance();
		player.displayClientMessage(Component.translatable("message.hemomancy.scar_carving.layer_closed",
				kept, target.count()).withStyle(ChatFormatting.DARK_RED), true);
		PacketHandler.sendToPlayer(player, session.state(kept).withOffering(consumed));
		if (findOffering(player, target.recipe().offering(session.layer)) == null) {
			waitFor(player, session, Refusal.OFFERING_UNLIT);
		}
	}

	private static void waitFor(ServerPlayer player, ScarCarveSession session, Refusal reason) {
		if (session.waiting == reason) return;
		session.waiting = reason;
		player.displayClientMessage(message(player, reason), true);
	}

	private static void learn(ServerPlayer player, ResourceLocation scarId) {
		ScarLearning.learn(player, scarId);
		player.displayClientMessage(Component.translatable("message.hemomancy.scar_carving.learned",
				ItemScarPattern.scarName(scarId)).withStyle(ChatFormatting.DARK_RED), false);
	}

	// ── Ending ───────────────────────────────────────────────────────────────

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (event.getEntity() instanceof ServerPlayer player) tick(player);
	}

	/**
	 * One tick of the player's carve: it ends, keeping finished layers, when they sneak, leave their room, their visit
	 * ends, a fight starts, or the scalpel or the paper leaves their hands. Otherwise strays close over and a closed
	 * layer looks again for its offering and its blood.
	 */
	public static void tick(ServerPlayer player) {
		ScarCarveSession session = SESSIONS.get(player.getUUID());
		if (session == null) return;
		Target target = target(player);
		boolean ends = !player.isAlive()
				|| player.isShiftKeyDown()
				|| !ChamberOfWillManager.inOwnRoom(player)
				|| session.visitAtBegin && !ChamberVisitService.isActive(player)
				|| ChamberVisitService.isObservational(player)
				|| ChamberOfWillManager.encounterRunning(player)
				|| !player.getMainHandItem().is(ItemInit.vivianite_scalpel.get())
				|| target == null || !target.scarId().equals(session.scarId);
		if (ends) {
			end(player, session);
			return;
		}
		boolean changed = session.closeStrays();
		if (ScarCarvingRules.closed(target.recipe().layers(), session.layer, session.opened)
				&& player.level().getGameTime() >= session.nextRetry) {
			tryClose(player, session, target);
			return;
		}
		if (changed) send(player, session, kept(HemoCapabilityAccess.getScarState(player), target));
	}

	/** The player withdraws from the carve: finished layers are kept, the open layer's cells close. */
	public static void withdraw(ServerPlayer player) {
		ScarCarveSession session = SESSIONS.get(player.getUUID());
		if (session != null) end(player, session);
	}

	/** Whether a cut is open for this player; false on a client. */
	public static boolean active(Player player) {
		return SESSIONS.containsKey(player.getUUID());
	}

	/** The open carve as its owner's client last had it, for tests and diagnostics; empty when none is open. */
	public static Optional<ScarCarveStatePacket> state(ServerPlayer player) {
		ScarCarveSession session = SESSIONS.get(player.getUUID());
		if (session == null) return Optional.empty();
		return Optional.of(session.state(HemoCapabilityAccess.getScarState(player).carvedLayers(session.scarId)));
	}

	/** Called by {@code TransientServerStateEvents} when the player logs out: the session goes, kept layers stay. */
	public static void logout(ServerPlayer player) {
		SESSIONS.remove(player.getUUID());
		OPENING.remove(player.getUUID());
	}

	/** Called by {@code TransientServerStateEvents} when a server starts and stops. */
	public static void clearSessionState() {
		SESSIONS.clear();
		OPENING.clear();
	}

	private static void end(ServerPlayer player, ScarCarveSession session) {
		SESSIONS.remove(player.getUUID(), session);
		OPENING.remove(player.getUUID());
		int kept = HemoCapabilityAccess.getScarState(player).carvedLayers(session.scarId);
		PacketHandler.sendToPlayer(player, ScarCarveStatePacket.closed(session.scarId, kept));
		player.displayClientMessage(Component.translatable("message.hemomancy.scar_carving.withdrawn", kept)
				.withStyle(ChatFormatting.DARK_RED), true);
	}

	// ── Reading the player and the room ──────────────────────────────────────

	/** The off hand's paper, when it names exactly one Cerebral Scar that has a carving recipe. */
	private static Target target(ServerPlayer player) {
		ItemStack paper = player.getOffhandItem();
		if (!paper.is(ItemInit.scar_pattern.get())) return null;
		List<ResourceLocation> ids = ItemScarPattern.getScarIds(paper);
		if (ids.size() != 1) return null;
		ResourceLocation scarId = ids.get(0);
		ScarDefinition definition = ScarInit.getByName(scarId.toString());
		if (definition == null || definition.getScarType() != ScarType.CEREBRAL) return null;
		ScarRecipe recipe = ItemScarPattern.getRecipeForScarId(scarId, player.level());
		if (recipe == null || recipe.layers().count() == 0 || recipe.offerings().size() < recipe.layers().count()) return null;
		return new Target(scarId, recipe);
	}

	/** Layers kept toward the scar, read as at most the recipe's count. */
	private static int kept(IScars scars, Target target) {
		return Math.max(0, Math.min(target.count(), scars.carvedLayers(target.scarId())));
	}

	/** A lit Brazier inside the player's own room whose offering passes {@code ingredient}; null when there is none. */
	private static IronBrazierBlockEntity findOffering(ServerPlayer player, Ingredient ingredient) {
		if (!ChamberOfWillManager.inOwnRoom(player)) return null;
		ChamberOfWillManager manager = ChamberOfWillManager.get(player.getServer());
		BlockPos cell = manager.cellPos(manager.idFor(player.getUUID()));
		int radius = manager.builtRadiusFor(player.getUUID());
		int reach = ChamberRoomShape.reach(radius);
		ServerLevel level = player.serverLevel();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= reach; dz++) {
				if (!ChamberRoomShape.contains(dx, dz, radius)) continue;
				for (int dy = 1; dy <= BRAZIER_HEIGHT; dy++) {
					pos.set(cell.getX() + dx, cell.getY() + dy, cell.getZ() + dz);
					if (!BrazierBlock.isLit(level.getBlockState(pos))) continue;
					if (level.getBlockEntity(pos) instanceof IronBrazierBlockEntity brazier
							&& brazier.hasOffering() && ingredient.test(brazier.getOfferingForMatching())) {
						return brazier;
					}
				}
			}
		}
		return null;
	}

	/** The current layer's offering, named for the player: the open carve's, else the one the paper's next layer asks. */
	private static Component offeringName(ServerPlayer player) {
		Target target = target(player);
		if (target == null) return Component.empty();
		ScarCarveSession session = SESSIONS.get(player.getUUID());
		int layer = session != null && session.scarId.equals(target.scarId()) ? session.layer
				: Math.min(target.count(), kept(HemoCapabilityAccess.getScarState(player), target) + 1);
		ItemStack[] items = target.recipe().offering(layer).getItems();
		return items.length == 0 ? Component.empty() : items[0].getHoverName();
	}

	private static void wear(ServerPlayer player, int amount) {
		ItemStack scalpel = player.getMainHandItem();
		if (scalpel.is(ItemInit.vivianite_scalpel.get())) scalpel.hurtAndBreak(amount, player, EquipmentSlot.MAINHAND);
	}

	private static void sound(ServerPlayer player, SoundEvent event) {
		player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), event, SoundSource.PLAYERS,
				1.0F, 1.0F);
	}

	private static void send(ServerPlayer player, ScarCarveSession session, int kept) {
		PacketHandler.sendToPlayer(player, session.state(kept));
	}
}
