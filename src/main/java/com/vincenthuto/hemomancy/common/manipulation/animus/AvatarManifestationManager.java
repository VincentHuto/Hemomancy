package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.util.AttributeModifiers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class AvatarManifestationManager {
	private static final ResourceLocation DAMAGE = Hemomancy.rloc("avatar_attack_damage");
	private static final ResourceLocation KNOCKBACK = Hemomancy.rloc("avatar_attack_knockback");
	private static final ResourceLocation SPEED = Hemomancy.rloc("avatar_movement_speed");
	private static final ResourceLocation STEP = Hemomancy.rloc("avatar_step_height");
	private static final ResourceLocation JUMP = Hemomancy.rloc("avatar_jump_strength");
	private static final ResourceLocation SCALE = Hemomancy.rloc("avatar_scale");
	private static final ResourceLocation BLOCK_REACH = Hemomancy.rloc("avatar_block_reach");
	private static final ResourceLocation ENTITY_REACH = Hemomancy.rloc("avatar_entity_reach");
	private static final Map<UUID, State> STATES = new HashMap<>();

	private AvatarManifestationManager() {
	}

	/**
	 * The Avatar's pin (blood moveset, stage 3): with any stage manifest it dismisses it, whatever is pinned or chosen
	 * now. Otherwise it manifests the stage chosen at the Reliquary for the family ({@code Moveset.variant}), or the
	 * baseline with no choice or a lost unlock; a form pinned on its own manifests itself. A choice changed while
	 * manifest takes effect at the next manifest. Returns whether a stage is manifest now.
	 */
	public static boolean toggle(ServerPlayer player, SummonAvatarManip avatar) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null || !carried(known, avatar.getName())) return false;
		if (!known.getActiveAvatarForm().isBlank()) {
			dismiss(player);
			return false;
		}
		SummonAvatarManip stage = chosenStage(player, known, avatar);
		if (!stage.tryPerformSustainedPassivePulse(player)) return false;
		known.setActiveAvatarForm(stage.getName());
		long now = player.level().getGameTime();
		STATES.put(player.getUUID(), new State(now + 20, now + 100));
		applyAttributes(player, stage.getName());
		sync(player, known);
		AvatarManifestationRules.stats(stage.getName()).ifPresent(stats -> ManipulationVisuals.replay(player,
				ManipulationVisuals.Form.AVATAR_MANIFEST, 1, AvatarManifestRules.VISUAL_TICKS, AvatarManifestRules.manifest(stats.stage())));
        com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds.play(player.level(), player, stage);
		return true;
	}

	/** The stage a press of {@code pinned} manifests: the family's chosen variant when the baseline is pinned. */
	private static SummonAvatarManip chosenStage(ServerPlayer player, IKnownManipulations known, SummonAvatarManip pinned) {
		String baseline = ManipulationFamilyRegistry.baselineId(pinned.getName());
		if (!baseline.equals(pinned.getName())) return pinned;
		String chosen = Moveset.variant(player, baseline);
		return ManipulationInit.getByName(chosen) instanceof SummonAvatarManip stage && carried(known, stage.getName())
				? stage : pinned;
	}

	public static void dismiss(ServerPlayer player) {
		STATES.remove(player.getUUID());
		removeAttributes(player);
		var known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known.getActiveAvatarForm().isBlank()) return;
		int stage = AvatarManifestationRules.stats(known.getActiveAvatarForm()).map(AvatarManifestationRules.Stats::stage).orElse(0);
		known.setActiveAvatarForm("");
		if (player.isAlive()) ManipulationVisuals.replay(player, ManipulationVisuals.Form.AVATAR_MANIFEST, 1,
				AvatarManifestRules.VISUAL_TICKS, AvatarManifestRules.dismiss(stage));
		sync(player, known);
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null) return;
		String active = known.getActiveAvatarForm();
		State state = STATES.get(player.getUUID());
		if (active.isBlank()) {
			if (state != null) {
				STATES.remove(player.getUUID());
				removeAttributes(player);
			}
			return;
		}
		SummonAvatarManip avatar = ManipulationInit.getByName(active) instanceof SummonAvatarManip current
				? current : null;
		boolean blocked = UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player));
		if (!player.isAlive() || blocked || avatar == null || !carried(known, active)) {
			dismiss(player);
			return;
		}

		long now = player.level().getGameTime();
		if (state == null) {
			if (!avatar.tryPerformSustainedPassivePulse(player)) {
				dismiss(player);
				return;
			}
			state = new State(now + 20, now + 100);
			STATES.put(player.getUUID(), state);
			applyAttributes(player, active);
		}
		if (now >= state.nextUpkeep) {
			if (!avatar.tryPerformSustainedPassivePulse(player)) {
				dismiss(player);
				return;
			}
			state.nextUpkeep = now + 20;
		}
		if (now >= state.nextMastery) {
			avatar.recordSuccessfulUse(player);
			state.nextMastery = now + 100;
		}
	}

	@SubscribeEvent
	public static void onPlayerDeath(LivingDeathEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) dismiss(player);
	}

	/** Called by {@code TransientServerStateEvents} when the player logs out. */
	public static void logout(ServerPlayer player) {
		STATES.remove(player.getUUID());
		removeAttributes(player);
		HemoCapabilityAccess.getKnownManipulations(player).setActiveAvatarForm("");
	}

	/** Called by {@code TransientServerStateEvents} when a server starts and stops. */
	public static void clearSessionState() {
		STATES.clear();
	}

	/**
	 * Whether stage {@code id} is carried: known and available, and equipped itself or through its family's one entry
	 * (blood moveset, stage 3: a family is equipped as its baseline).
	 */
	private static boolean carried(IKnownManipulations known, String id) {
		BloodManipulation registered = ManipulationInit.getByName(id);
		if (registered == null || !known.isManipulationAvailable(registered)) return false;
		List<String> equipped = known.getEquippedManipNames();
		return equipped.contains(id) || equipped.contains(ManipulationFamilyRegistry.baselineId(id));
	}

	private static void applyAttributes(ServerPlayer player, String avatarForm) {
		AvatarManifestationRules.Stats stats = AvatarManifestationRules.stats(avatarForm).orElse(null);
		if (stats == null) {
			removeAttributes(player);
			return;
		}
		update(player.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE, stats.attackDamage(),
				AttributeModifier.Operation.ADD_VALUE);
		update(player.getAttribute(Attributes.ATTACK_KNOCKBACK), KNOCKBACK, stats.attackKnockback(),
				AttributeModifier.Operation.ADD_VALUE);
		update(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED, stats.movementSpeed(),
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		update(player.getAttribute(Attributes.STEP_HEIGHT), STEP, stats.stepHeight(),
				AttributeModifier.Operation.ADD_VALUE);
		update(player.getAttribute(Attributes.JUMP_STRENGTH), JUMP, stats.jumpStrength(),
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		update(player.getAttribute(Attributes.SCALE), SCALE, stats.sizeBonus(),
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		update(player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), BLOCK_REACH, stats.blockReach(),
				AttributeModifier.Operation.ADD_VALUE);
		update(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), ENTITY_REACH, stats.entityReach(),
				AttributeModifier.Operation.ADD_VALUE);
	}

	private static void removeAttributes(ServerPlayer player) {
		remove(player.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE);
		remove(player.getAttribute(Attributes.ATTACK_KNOCKBACK), KNOCKBACK);
		remove(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED);
		remove(player.getAttribute(Attributes.STEP_HEIGHT), STEP);
		remove(player.getAttribute(Attributes.JUMP_STRENGTH), JUMP);
		remove(player.getAttribute(Attributes.SCALE), SCALE);
		remove(player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), BLOCK_REACH);
		remove(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), ENTITY_REACH);
	}

	private static void update(AttributeInstance attribute, ResourceLocation id, double amount,
			AttributeModifier.Operation operation) {
		AttributeModifiers.sync(attribute, id, amount, operation, amount != 0);
	}

	private static void remove(AttributeInstance attribute, ResourceLocation id) {
		if (attribute != null) attribute.removeModifier(id);
	}

	private static void sync(ServerPlayer player, IKnownManipulations known) {
		KnownManipulationEvents.syncPlayerEvent(player);
		KnownManipulationEvents.syncAvatar(player, ((ServerLevel) player.level()).players(),
				known.getActiveAvatarForm());
	}

	private static final class State {
		private long nextUpkeep;
		private long nextMastery;

		private State(long nextUpkeep, long nextMastery) {
			this.nextUpkeep = nextUpkeep;
			this.nextMastery = nextMastery;
		}
	}
}
