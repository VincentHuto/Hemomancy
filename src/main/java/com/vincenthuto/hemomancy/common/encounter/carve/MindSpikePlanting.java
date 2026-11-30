package com.vincenthuto.hemomancy.common.encounter.carve;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.ChamberVisitService;
import com.vincenthuto.hemomancy.common.entity.utility.ArborOfWillEntity;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketCardinalRiteStaffPlanting;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRitePlantingSequence;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The Mind Spike driven into the owner's Arbor of Will: the shared two-handed planting pose, and at its impact tick
 * the Spike is spent, lodged in the trunk, and the owner's Chamber sky cracks for good. Modelled on
 * {@code TerrestrialSpeculumPlantingManager}; the session map is cleared through {@code TransientServerStateEvents}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class MindSpikePlanting {
	/** The Degree a player must have reached to crack their sky. */
	public static final int DEGREE = 4;
	/** How near the Arbor the player must still stand at the impact: four blocks. */
	private static final double MAX_DISTANCE_SQUARED = 16.0D;
	private static final ParticleColor SPLINTER = new ParticleColor(150, 8, 20);
	private static final Map<UUID, Planting> ACTIVE = new HashMap<>();

	private MindSpikePlanting() {
	}

	/** Why this player may not drive a Spike now, first reason first; empty when they may. */
	public static Optional<Component> refusal(ServerPlayer player) {
		String reason = refusalReason(player);
		return reason == null ? Optional.empty()
				: Optional.of(Component.translatable("message.hemomancy.mind_spike.refusal." + reason)
						.withStyle(ChatFormatting.DARK_RED));
	}

	private static String refusalReason(ServerPlayer player) {
		if (!ChamberOfWillManager.inOwnRoom(player)) return "not_own_room";
		if (ChamberVisitService.isObservational(player)) return "observational";
		if (ChamberOfWillManager.encounterRunning(player)) return "encounter";
		if (!ProgressionGates.hasDegree(player, DEGREE)) return "degree";
		if (!ProgressionGates.isBloodActive(player)) return "inactive_blood";
		if (ChamberOfWillManager.get(player.getServer()).skyCracked(player.getUUID())) return "already_cracked";
		return null;
	}

	/** Starts the planting pose toward {@code arbor}; false when one is already running or it is not their Arbor. */
	public static boolean start(ServerPlayer player, ArborOfWillEntity arbor, InteractionHand hand) {
		if (ACTIVE.containsKey(player.getUUID())) return false;
		if (!arbor.isOwnedBy(player)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.mind_spike.refusal.not_own_room")
					.withStyle(ChatFormatting.DARK_RED), true);
			return false;
		}
		ItemStack spike = player.getItemInHand(hand);
		if (!spike.is(ItemInit.mind_spike.get())) return false;
		ACTIVE.put(player.getUUID(), new Planting(player.level().dimension(), arbor.getUUID(), hand,
				player.level().getGameTime(), false));
		player.getCooldowns().addCooldown(ItemInit.mind_spike.get(), CardinalRitePlantingSequence.DURATION_TICKS);
		PacketHandler.sendTracking(player, new PacketCardinalRiteStaffPlanting(player.getId(), arbor.blockPosition(), spike));
		return true;
	}

	/** Whether a planting is running for this player. */
	public static boolean isPlanting(ServerPlayer player) {
		return ACTIVE.containsKey(player.getUUID());
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (event.getEntity() instanceof ServerPlayer player) tick(player);
	}

	/** One tick of the player's planting: the impact at {@link CardinalRitePlantingSequence#IMPACT_TICK}, then the end. */
	public static void tick(ServerPlayer player) {
		Planting planting = ACTIVE.get(player.getUUID());
		if (planting == null) return;
		if (!player.level().dimension().equals(planting.dimension())) {
			cancel(player);
			return;
		}
		long elapsed = player.level().getGameTime() - planting.startedAt();
		if (elapsed < 0L || elapsed >= CardinalRitePlantingSequence.DURATION_TICKS) {
			ACTIVE.remove(player.getUUID());
			return;
		}
		if (planting.struck() || elapsed < CardinalRitePlantingSequence.IMPACT_TICK) return;

		ArborOfWillEntity arbor = player.serverLevel().getEntity(planting.arbor()) instanceof ArborOfWillEntity found
				? found : null;
		ItemStack spike = player.getItemInHand(planting.hand());
		boolean valid = player.isAlive() && arbor != null && arbor.isOwnedBy(player)
				&& spike.is(ItemInit.mind_spike.get())
				&& player.distanceToSqr(arbor) <= MAX_DISTANCE_SQUARED
				&& refusalReason(player) == null;
		if (!valid) {
			cancel(player);
			player.displayClientMessage(Component.translatable("message.hemomancy.mind_spike.slipped")
					.withStyle(ChatFormatting.DARK_RED), true);
			return;
		}

		ChamberOfWillManager manager = ChamberOfWillManager.get(player.getServer());
		spike.shrink(1);
		manager.crackSky(player.getUUID());
		arbor.setSpiked(true);
		manager.syncTo(player);
		impact(player, player.serverLevel(), arbor);
		ACTIVE.put(player.getUUID(), planting.struck(true));
	}

	/** The room answers the blow: the trunk splinters, the floor rumbles and the sky tears over the striker. */
	private static void impact(ServerPlayer player, ServerLevel level, ArborOfWillEntity arbor) {
		double x = arbor.getX();
		double y = arbor.getY() + 1.35D;
		double z = arbor.getZ() + 0.6D;
		level.sendParticles(HemoParticleData.bloodCell(SPLINTER), x, y, z, 14, 0.18D, 0.22D, 0.1D, 0.04D);
		level.playSound(null, x, y, z, SoundInit.SCAR_CARVING_SPIKE_IMPACT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
		level.playSound(null, arbor.getX(), arbor.getY(), arbor.getZ(), SoundInit.SCAR_CARVING_RUMBLE.get(),
				SoundSource.AMBIENT, 1.0F, 1.0F);
		level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundInit.SCAR_CARVING_SKY_CRACK.get(),
				SoundSource.AMBIENT, 1.0F, 1.0F);
	}

	/** Called by {@code TransientServerStateEvents} when the player logs out. */
	public static void logout(ServerPlayer player) {
		if (ACTIVE.containsKey(player.getUUID())) cancel(player);
	}

	/** Called by {@code TransientServerStateEvents} when a server starts and stops. */
	public static void clearSessionState() {
		ACTIVE.clear();
	}

	private static void cancel(ServerPlayer player) {
		ACTIVE.remove(player.getUUID());
		PacketHandler.sendTracking(player, PacketCardinalRiteStaffPlanting.stop(player.getId()));
	}

	private record Planting(ResourceKey<Level> dimension, UUID arbor, InteractionHand hand, long startedAt,
			boolean struck) {
		private Planting struck(boolean value) {
			return new Planting(dimension, arbor, hand, startedAt, value);
		}
	}
}
