package com.vincenthuto.hemomancy.common.mission.voyager;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.voyager.WhaleSongProgress;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.HemomancyDiscoverySource;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberKnowledgeHelper;
import com.vincenthuto.hemomancy.common.entity.mob.aquatic.MnemonicWhaleEntity;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.HarbingerVoyagerEntity;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.item.component.AncientRecordings;
import com.vincenthuto.hemomancy.common.item.harbinger.CylinderMedia;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerAssignments;
import com.vincenthuto.hemomancy.common.mission.shared.OwedRewards;
import com.vincenthuto.hemomancy.common.mission.vicar.EarlyInitiation;
import com.vincenthuto.hemomancy.common.mission.vicar.VoyagerIntroduction;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSongRules.Reason;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Long Dive (2026-12-10), the Voyagers' quest after The Reef Watch: take a blank Ambergris Cylinder, swim beside a
 * living Mnemonic Whale with it in hand until it carves itself into the whale's song, hear it played on a Clairaudiograph,
 * and give it to a Voyager, who carves it into the Whalesong Scrimshaw. The same recording, without the playback, lifts
 * Mnemonic Drowning ({@link WhaleSin}) or replaces a lost charm. State lives in {@link WhaleSongProgress}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class LongDive {
	public static final ResourceLocation ADV_COMPLETE = Hemomancy.rloc("hemomancy/long_dive_complete");
	/** Recording is counted once a second. */
	private static final int STEP_TICKS = 20;
	/** Motes sent with each second of song: a thread, never a cloud. */
	private static final int SONG_MOTES = 7;
	private static final ParticleColor SONG_PALE =
			new ParticleColor(236, 216, 170);
	private static final ParticleColor SONG_RUNE =
			new ParticleColor(255, 70, 50);

	/** What a hand-in to a Voyager came to: the quest done, the sin atoned, a lost charm replaced, or nothing taken. */
	public enum HandIn { FIRST, ATONED, REPLACED, REFUSED }

	private LongDive() {
	}

	/** The quest as the ledger shows it. */
	public static LongDiveProgress progress(ServerPlayer player) {
		WhaleSongProgress state = existing(player);
		boolean accepted = state != null && state.accepted();
		return new LongDiveProgress(accepted || canOffer(player), accepted, state != null && state.recorded(),
				state != null && state.heard(), state != null && state.charmEarned());
	}

	/** A Voyager offers the Long Dive once The Reef Watch is reported, on the same path, until it is taken. */
	public static boolean canOffer(ServerPlayer player) {
		WhaleSongProgress state = existing(player);
		return (state == null || !state.accepted()) && VoyagerIntroduction.progress(player).reported()
				&& VoyagerIntroduction.eligibleForReferral(player);
	}

	/** The player takes the Long Dive from {@code voyager}: one blank Ambergris Cylinder is owed first, then the quest is taken. */
	public static boolean accept(ServerPlayer player, Entity voyager) {
		if (!(voyager instanceof HarbingerVoyagerEntity) || !EarlyInitiation.near(player, voyager) || !canOffer(player)) return false;
		OwedRewards.give(player, List.of(new ItemStack(ItemInit.ambergris_cylinder.get())));
		HemoCapabilityAccess.whaleSong(player).setAccepted(true);
		return true;
	}

	/** Whether the player still has the charm anywhere: carried, seated on their Staff wherever it is, owed, or kept. */
	public static boolean hasCharm(ServerPlayer player) {
		return ArtificerAssignments.hasFitting(player, ItemInit.whalesong_scrimshaw.get());
	}

	/** Step 3: a playing whale song credits a listener on the quest whose recording is carved. */
	public static void heard(ServerPlayer player) {
		WhaleSongProgress state = existing(player);
		if (state == null || !WhaleSongRules.mayHear(state.accepted(), state.recorded(), state.heard())) return;
		state.setHeard(true);
		player.displayClientMessage(Component.translatable("message.hemomancy.long_dive.heard").withStyle(ChatFormatting.DARK_AQUA), false);
	}

	/**
	 * The player gives a Voyager one whale-song cylinder. ATONED lifts Mnemonic Drowning for the player's own fresh
	 * recording and carves a new charm; FIRST finishes the quest; REPLACED carves a new charm for one earned and lost;
	 * anything else is refused and nothing is taken. The charm is owed before any flag changes.
	 */
	public static HandIn handIn(ServerPlayer player, Entity voyager) {
		WhaleSongProgress state = existing(player);
		if (state == null || !(voyager instanceof HarbingerVoyagerEntity) || !EarlyInitiation.near(player, voyager)) return HandIn.REFUSED;
		ItemStack song = carriedSong(player);
		if (song == null) return HandIn.REFUSED;
		HandIn kind;
		if (state.drowning()) {
			// Atoning needs only the player's own fresh recording; no playback this time.
			if (!state.recorded()) return HandIn.REFUSED;
			kind = HandIn.ATONED;
		} else if (state.accepted() && state.recorded() && state.heard() && !state.charmEarned()) kind = HandIn.FIRST;
		else if (state.charmEarned() && !state.drowning() && state.recorded() && !hasCharm(player)) kind = HandIn.REPLACED;
		else return HandIn.REFUSED;
		song.shrink(1);
		player.getInventory().setChanged();
		OwedRewards.give(player, List.of(new ItemStack(ItemInit.whalesong_scrimshaw.get())));
		state.setCharmEarned(true);
		state.setRecorded(false);
		state.setHeard(false);
		if (kind == HandIn.ATONED) WhaleSin.lift(player);
		if (kind == HandIn.FIRST) {
			HarbingerAdvancementGranter.grantIfNotDone(player, ADV_COMPLETE);
			LiberKnowledgeHelper.unlockEntry(player, LiberEntryDefinitions.LIVING_HARPOON, HemomancyDiscoverySource.DIALOGUE);
		}
		return kind;
	}

	/** Whether the player carries a whale-song cylinder, in the inventory or the off hand. */
	public static boolean carriesSong(ServerPlayer player) {
		return carriedSong(player) != null;
	}

	/** A blank Ambergris Cylinder, one or a stack of them: nothing carved or pressed into it. */
	public static boolean blankAmbergris(ItemStack stack) {
		return stack.is(ItemInit.ambergris_cylinder.get()) && CylinderMedia.blank(stack.copyWithCount(1));
	}

	@SubscribeEvent
	public static void tick(PlayerTickEvent.Post event) {
		if (event.getEntity() instanceof ServerPlayer player && player.tickCount % STEP_TICKS == 0) recordStep(player);
	}

	/**
	 * One second of recording: a living player who may record, in water, holding a blank Ambergris Cylinder within reach
	 * of a living whale banks the second; at the full time exactly one held cylinder carves itself into the whale's song.
	 * Called once a second by the player tick; tests call it directly.
	 */
	public static void recordStep(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) return;
		WhaleSongProgress state = existing(player);
		if (state == null) return;
		Reason reason = WhaleSongRules.mayRecord(state.accepted(), state.recorded(), state.recorded() && carriesSong(player),
				state.charmEarned(), state.drowning(),
				state.charmEarned() && !state.drowning() && hasCharm(player));
		if (reason == Reason.NONE) return;
		InteractionHand hand = blankHand(player);
		MnemonicWhaleEntity whale = nearestWhale(player);
		double distance = whale == null ? Double.POSITIVE_INFINITY : player.distanceTo(whale);
		if (!WhaleSongRules.recordsThisTick(reason, player.isInWater(), hand != null, distance)) return;
		songBed(player, state.recordTicks());
		state.setRecordTicks(state.recordTicks() + STEP_TICKS);
		songMotes(player, whale, hand);
		if (state.recordTicks() < WhaleSongRules.RECORD_TICKS) return;
		carve(player, hand);
		state.setRecorded(true);
		state.setRecordTicks(0);
		player.displayClientMessage(Component.translatable("message.hemomancy.long_dive.recorded").withStyle(ChatFormatting.DARK_AQUA), false);
	}

	/**
	 * The song heard faintly while it is carved, by the recorder only: the clean bed starts with the first counted second
	 * and again each time a whole song's length has been counted, so copies never stack (a song's length of counted
	 * seconds takes at least that long to count).
	 */
	private static void songBed(ServerPlayer player, int recordedTicks) {
		if (recordedTicks % AncientRecordings.WHALE_SONG.duration() != 0) return;
		player.playNotifySound(SoundInit.VOYAGER_WHALE_SONG_BED.get(), SoundSource.NEUTRAL, 0.35F, 1.0F);
	}

	/** One held blank cylinder becomes the whale's song: the hand's stack itself when it was one, else one carved from it. */
	private static void carve(ServerPlayer player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		ItemStack song = AncientRecordings.cylinder(AncientRecordings.WHALE_SONG);
		if (held.getCount() == 1) {
			player.setItemInHand(hand, song);
			return;
		}
		held.shrink(1);
		OwedRewards.give(player, List.of(song));
	}

	@Nullable
	private static InteractionHand blankHand(ServerPlayer player) {
		if (blankAmbergris(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
		if (blankAmbergris(player.getOffhandItem())) return InteractionHand.OFF_HAND;
		return null;
	}

	/** The nearest living whale within recording reach, or null. */
	@Nullable
	private static MnemonicWhaleEntity nearestWhale(ServerPlayer player) {
		MnemonicWhaleEntity nearest = null;
		for (MnemonicWhaleEntity whale : player.level().getEntitiesOfClass(MnemonicWhaleEntity.class,
				player.getBoundingBox().inflate(WhaleSongRules.RECORD_RANGE), MnemonicWhaleEntity::isAlive)) {
			if (nearest == null || player.distanceTo(whale) < player.distanceTo(nearest)) nearest = whale;
		}
		return nearest;
	}

	/**
	 * A second of song carved: a few fine motes drift from the whale toward the cylinder in the recorder's hand, scattered
	 * along the way so the thread reads in one second's pulse; pale ambergris with now and then a red rune's spark.
	 * Sent to every player near them.
	 */
	private static void songMotes(ServerPlayer player, MnemonicWhaleEntity whale, InteractionHand hand) {
		if (!(player.level() instanceof ServerLevel level)) return;
		float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
		boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
		double side = right ? -0.38D : 0.38D;
		Vec3 cylinder = player.position().add(Mth.cos(yaw) * side,
				player.getBbHeight() * 0.45D, Mth.sin(yaw) * side)
				.add(player.getLookAngle().scale(0.35D));
		Vec3 source = whale.position().add(0.0D, whale.getBbHeight() * 0.55D, 0.0D);
		RandomSource random = player.getRandom();
		for (int i = 0; i < SONG_MOTES; i++) {
			double t = 0.15D + random.nextDouble() * 0.85D;
			Vec3 at = source.lerp(cylinder, t).add((random.nextDouble() - 0.5D) * 0.5D * (1.0D - t),
					(random.nextDouble() - 0.5D) * 0.5D * (1.0D - t), (random.nextDouble() - 0.5D) * 0.5D * (1.0D - t));
			Vec3 heading = cylinder.subtract(at).normalize();
			var colour = random.nextInt(5) == 0 ? SONG_RUNE : SONG_PALE;
			level.sendParticles(HemoParticleData.glow(colour), at.x, at.y, at.z, 0,
					heading.x, heading.y, heading.z, 0.06D + 0.05D * (1.0D - t));
		}
	}

	@Nullable
	private static ItemStack carriedSong(ServerPlayer player) {
		for (ItemStack stack : player.getInventory().items) if (AncientRecordings.get(stack) == AncientRecordings.WHALE_SONG) return stack;
		for (ItemStack stack : player.getInventory().offhand) if (AncientRecordings.get(stack) == AncientRecordings.WHALE_SONG) return stack;
		return null;
	}

	/** The player's Long Dive state, or null when they have none: read without creating it on every player. */
	@Nullable
	static WhaleSongProgress existing(ServerPlayer player) {
		return HemoCapabilityAccess.hasWhaleSong(player) ? HemoCapabilityAccess.whaleSong(player) : null;
	}
}
