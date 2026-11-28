package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.manipulation.TemperAffinityRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastingRules;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.UnaskedSculptings;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Blood moveset, stage 1: the one fixture the moveset, strand, lash and held-manipulation GameTests share. A bonded
 * caster (active blood, both verbs, the memories asked for, Temper carried) holding the Living Staff in the weapon
 * grip, and the Staff's own use, use tick and stop driven the way vanilla drives them. A held move runs only through
 * the weapon grip now, so a test of a lash or a held mechanic goes through {@link #heavy} rather than the Projection
 * hand.
 */
public final class MovesetFixtures {
	private MovesetFixtures() {
	}

	// ── The room ──

	/** A clear room: a stone floor at y 0 over x 0..{@code xMax}, z 0..{@code zMax} and air above it to {@code yMax}. */
	public static void floor(GameTestHelper helper, int xMax, int yMax, int zMax) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= xMax; x++) {
			for (int z = 0; z <= zMax; z++) {
				level.setBlock(at(helper, x, 0, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 1; y <= yMax; y++) level.setBlock(at(helper, x, y, z), Blocks.AIR.defaultBlockState(), 2);
			}
		}
	}

	/** The usual moveset room: x 0..20, z 0..14, air to y 8. */
	public static void clear(GameTestHelper helper) {
		floor(helper, 20, 8, 14);
	}

	public static BlockPos at(GameTestHelper helper, int x, int y, int z) {
		return helper.absolutePos(new BlockPos(x, y, z));
	}

	/** Feet on the room's floor at {@code x}, {@code z} (relative). */
	public static Vec3 feet(GameTestHelper helper, double x, double z) {
		BlockPos base = at(helper, 0, 1, 0);
		return new Vec3(base.getX() + x, base.getY(), base.getZ() + z);
	}

	// ── The caster ──

	/**
	 * Active blood, both verbs known, each of {@code known} known and equipped, with a family's baseline raised to the
	 * highest level its listed forms need; {@code selected} sets the Staff's moveset as the Staff Cradle would
	 * ({@link #moveset}: its Temper active, and it as that Temper's heavy when it is a heavy family), or plain blood when
	 * null. The one selected memory is set by {@link #selectFor}: {@code selected}, unless it answers a verb unasked.
	 * The weapon grip, Temper carried. Hands are left as they are.
	 */
	public static void prepare(ServerPlayer player, double blood, String selected, String... known) {
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(Math.max(5_000.0D, blood + 1_000.0D));
		volume.setBloodVolume(blood);
		IKnownManipulations memories = HemoCapabilityAccess.getKnownManipulations(player);
		memories.getKnownManips().put(ManipulationInit.blood_projection.get(), new ManipLevel(1, 0));
		memories.getKnownManips().put(ManipulationInit.blood_absorption.get(), new ManipLevel(1, 0));
		List<String> equipped = new ArrayList<>();
		for (String id : known) {
			learn(player, id);
			equipped.add(id);
		}
		memories.setEquippedManipNames(equipped);
		memories.setSelectedManip(BloodManipulation.BLANK);
		memories.setSelectedMemoryRef(null);
		moveset(player, selected);
		selectFor(player, selected);
		memories.setStaffGrip(StaffGrip.WEAPON);
		TemperFixtures.carry(player);
	}

	/**
	 * {@link #prepare} with {@code form}'s family as the one carried, active entry and {@code form} unlocked and chosen as
	 * its variant (stage 3: a form's kit is reached through its family, never by selecting the form). A memory that is
	 * no family's form, or a form with no kit of its own (a test may lend it a verb Sculpting), is prepared as itself.
	 */
	public static void prepareVariant(ServerPlayer player, double blood, String form) {
		if (ManipulationFamilyRegistry.form(form).isEmpty() || ManipulationInit.getByName(form).getKit().isEmpty()) {
			prepare(player, blood, form, form);
			return;
		}
		String family = ManipulationFamilyRegistry.baselineId(form);
		prepare(player, blood, family, family);
		learn(player, form);
		HemoCapabilityAccess.getKnownManipulations(player).setFamilyVariant(family, form);
	}

	/**
	 * {@code id} known at level 1, its Temper alignment met, and, for a family form, its baseline known at least at the
	 * form's level, so the form is unlocked. Not equipped.
	 */
	public static void learn(ServerPlayer player, String id) {
		IKnownManipulations memories = HemoCapabilityAccess.getKnownManipulations(player);
		BloodManipulation registered = ManipulationInit.getByName(id);
		if (!memories.getKnownManips().containsKey(registered)) memories.getKnownManips().put(registered, new ManipLevel(1, 0));
		ManipulationFamilyRegistry.form(id).ifPresent(form -> {
			BloodManipulation baseline = ManipulationInit.getByName(ManipulationFamilyRegistry.baselineId(id));
			ManipLevel had = memories.getKnownManips().get(baseline);
			if (had == null || had.getCurrentLevel() < form.requiredLevel()) {
				memories.getKnownManips().put(baseline, new ManipLevel(form.requiredLevel(), 0));
			}
		});
		var temperament = HemoCapabilityAccess.getBloodTemperament(player);
		if (temperament.getAlignmentByTemper(registered.getTend()) < registered.getAlignLevel()) {
			temperament.setTemperAlignment(registered.getTend(), (float) registered.getAlignLevel() + 1.0F);
		}
	}

	/**
	 * Sets the Staff's moveset as the Staff Cradle would for {@code id} (2026-11-27): its Temper active, and it as that
	 * Temper's heavy when it is a heavy family (or plain blood's whip); a form that is a real choice of a heavy family is
	 * that family with the form chosen as its variant; any other memory makes its Temper active with no heavy chosen.
	 * Null is plain blood. The one selected memory is not touched.
	 */
	public static void moveset(ServerPlayer player, String id) {
		IKnownManipulations memories = HemoCapabilityAccess.getKnownManipulations(player);
		BloodManipulation registered = id == null ? null : ManipulationInit.getByName(id);
		if (registered == null || registered.getTend() == null) {
			memories.setMovesetTemper(null);
			return;
		}
		// A form that is a real choice of a heavy family is that family with the form chosen as its variant.
		if (ManipulationFamilyRegistry.form(id).isPresent()) {
			String baselineId = ManipulationFamilyRegistry.baselineId(id);
			BloodManipulation baseline = ManipulationInit.getByName(baselineId);
			if (baseline != null && Moveset.heavyFamily(baseline) && Moveset.isChoice(baselineId, id)) {
				memories.setFamilyVariant(baselineId, id);
				cradle(player, baseline.getTend(), baselineId);
				return;
			}
		}
		cradle(player, registered.getTend(), Moveset.heavyFamily(registered)
				|| Moveset.plainWhip().filter(registered::equals).isPresent() ? id : "");
	}

	/** Sets the Staff's active Temper and that Temper's heavy family ({@code ""} for none chosen), as the Cradle would. */
	public static void cradle(ServerPlayer player, EnumBloodTemper temper, String heavy) {
		IKnownManipulations memories = HemoCapabilityAccess.getKnownManipulations(player);
		memories.setMovesetTemper(temper);
		if (temper != null) memories.setMovesetHeavy(temper, heavy);
	}

	/**
	 * Makes {@code id} the one selected memory (the radial's pick; 2026-11-27), which R casts and whose verb Sculpting
	 * the open grip and the cell hands answer with; null selects nothing, so the target decides. The memory must be
	 * known for the dispatcher to read it; it need not be equipped for its verb Sculpting.
	 */
	public static void selectTool(ServerPlayer player, String id) {
		IKnownManipulations memories = HemoCapabilityAccess.getKnownManipulations(player);
		if (id == null) {
			memories.setSelectedManip(BloodManipulation.BLANK);
			memories.setSelectedMemoryRef(null);
			return;
		}
		memories.setSelectedMemoryRef(MemorySlotRef.manipulation(id));
	}

	/**
	 * The one selected memory a test with {@code id} known gets (2026-11-27: one selection for R and the open grip). A
	 * memory in an unasked order is left unselected, so it answers a verb because it is known and aimed at (known,
	 * nothing selected, aim and hold); any other memory is selected, so R casts it and, with a verb Sculpting in no order
	 * (Vascular Dowsing, Hematic Beacon, Hematic Hewing, Living Land), the open grip answers with it. Null selects
	 * nothing.
	 */
	public static void selectFor(ServerPlayer player, String id) {
		BloodManipulation tool = id == null ? null : ManipulationInit.getByName(id);
		if (tool == null) {
			selectTool(player, null);
			return;
		}
		boolean sculpts = SculptingDispatcher.sculpts(tool, Verb.PROJECT) || SculptingDispatcher.sculpts(tool, Verb.ABSORB);
		boolean unasked = UnaskedSculptings.order(Verb.PROJECT).contains(tool) || UnaskedSculptings.order(Verb.ABSORB).contains(tool);
		selectTool(player, sculpts && unasked ? null : id);
	}

	/** {@code id} known, equipped (alone) and selected, the Staff in the weapon grip in the main hand. */
	public static void wield(ServerPlayer player, String id, double blood) {
		prepare(player, blood, id, id);
		holdStaff(player);
	}

	public static void aim(ServerPlayer player, Vec3 feet, Vec3 at) {
		player.setPos(feet.x, feet.y, feet.z);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, at);
		player.setOldPosAndRot();
		player.yHeadRotO = player.getYHeadRot();
	}

	public static double blood(ServerPlayer player) {
		return HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
	}

	public static String sessionOf(ServerPlayer player) {
		SculptingSessions.Session session = SculptingSessions.current(player);
		return session == null ? "no session" : session.manipulation();
	}

	// ── The Staff ──

	/** The Living Staff into the main hand (hotbar slot 0), with no use running. */
	public static ItemStack holdStaff(ServerPlayer player) {
		ItemStack staff = new ItemStack(ItemInit.living_staff.get());
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, staff);
		return staff;
	}

	/** The Living Staff into the main hand, and a press of the use button with it. */
	public static ItemStack pressStaff(ServerPlayer player) {
		ItemStack staff = holdStaff(player);
		staff.use(player.level(), player, InteractionHand.MAIN_HAND);
		return staff;
	}

	/** The Living Staff into the main hand and a sneaking press of the use button: the guard goes up. */
	public static ItemStack raiseGuard(ServerPlayer player) {
		ItemStack staff = holdStaff(player);
		player.setShiftKeyDown(true);
		staff.use(player.level(), player, InteractionHand.MAIN_HAND);
		return staff;
	}

	/** One use tick of whatever the player is using, as vanilla's use loop runs it. */
	public static void useTick(ServerPlayer player) {
		ItemStack used = player.getUseItem();
		if (used.isEmpty()) return;
		used.getItem().onUseTick(player.level(), player, used, player.getUseItemRemainingTicks());
	}

	/**
	 * One tick of the weapon grip's held heavy, as a right-click hold of the Staff runs it, with the Staff put in the
	 * main hand first if it is not there. Stands in for the old {@code projectFromEntity} step of the Projection hand.
	 */
	public static SculptingDispatcher.Result heavy(ServerPlayer player) {
		if (!player.getMainHandItem().is(ItemInit.living_staff.get())) holdStaff(player);
		return MovesetDispatcher.runHeld(player);
	}

	/** Lets go of the use button: the Staff's own stop runs, and the session ends as a release. */
	public static void release(ServerPlayer player) {
		player.stopUsingItem();
		SculptingSessions.end(player, true);
	}

	// ── What a move is worth ──

	/**
	 * What a school hit of {@code multiplier} x Crimson Mastery through {@code owner} lands on {@code body}: the hit as
	 * the move states it, times the caster's Temper affinity against the body ({@code SchoolCombatEvents.prepare}
	 * applies it to every school hit; the fixture's {@link #learn} raises the alignment a memory needs).
	 */
	public static double expectedHit(ServerPlayer player, LivingEntity body, String owner, double multiplier) {
		return multiplier * SkillPointHelper.getCrimsonMasteryMultiplier(player)
				* TemperAffinityRules.manipulationDamageMultiplier(player, body, ManipulationInit.getByName(owner));
	}

	/** Whether {@code amount} is {@link #expectedHit}, to a hundredth and half a percent. */
	public static boolean landed(ServerPlayer player, LivingEntity body, String owner, double amount, double multiplier) {
		double expected = expectedHit(player, body, owner, multiplier);
		return Math.abs(amount - expected) <= 0.01D + expected * 0.005D;
	}

	/**
	 * The cooldown {@code owner}'s entry starts for {@code player}: its own ticks, shortened by Blood Flow and by the
	 * memory's mastery level as {@code BloodManipulation.startCooldown} does (the fixture's other cooldown sources are
	 * neutral).
	 */
	public static long cooldownOf(ServerPlayer player, BloodManipulation owner) {
		long ticks = (long) (owner.getCooldownTicks() * SkillPointHelper.getBloodFlowMultiplier(player));
		ManipLevel level = HemoCapabilityAccess.getKnownManipulations(player).getManipLevel(owner);
		return (long) (ticks * (level == null ? 1.0D : level.getCooldownMultiplier()));
	}

	/** Whether {@code owner}'s cooldown, started this tick, is its own ticks as {@link #cooldownOf} shortens them. */
	public static boolean coolingFromNow(ServerPlayer player, BloodManipulation owner) {
		return owner.getRemainingCooldownTicks(player) == cooldownOf(player, owner);
	}

	/**
	 * One pulse of {@code id} at {@code base} mL read at {@code cadence}, as the Sculpting pulse path prices it: the cost
	 * ledger and the Temper band. Read before the pulse is paid, while the Temper is still carried.
	 */
	public static double pulseCost(ServerPlayer player, String id, double base, int cadence) {
		BloodManipulation owner = ManipulationInit.getByName(id);
		var charge = TemperCharge.forPulse(player, owner, cadence, base);
		return base * ManipulationCostLedger.collect(player, owner, 1.0D, charge).totalMultiplier();
	}

	/**
	 * What a cast of {@code id} held {@code chargeTicks} costs, as {@code BloodManipulation.tryPerformAction} prices it:
	 * the cost ledger with its Temper, and a charged cast's share of it. Read before the cast is paid.
	 */
	public static double castCost(ServerPlayer player, String id, float chargeTicks) {
		BloodManipulation owner = ManipulationInit.getByName(id);
		var charge = TemperCharge.forCast(player, owner,
				ManipulationCastingRules.rewardScale(owner.getType(), chargeTicks, owner.getRequiredChargeTicks()), false);
		double cost = ManipulationCostLedger.collect(player, owner, 1.0D, charge).effectiveCost();
		if (owner.getType() != EnumManipulationType.CHARGED) return cost;
		return ManipulationCastingRules.chargedCost(cost, chargeTicks, owner.getRequiredChargeTicks()).orElse(Double.NaN);
	}

	/** Whether a payment of {@code paid} is {@code price}, to a hundredth of a mL and half a percent. */
	public static boolean paidExactly(double paid, double price) {
		return Math.abs(paid - price) <= 0.01D + Math.abs(price) * 0.005D;
	}

	/** Ticks left of {@code effect} on {@code body}; -1 when it has none. */
	public static int effectTicks(LivingEntity body, Holder<MobEffect> effect) {
		MobEffectInstance instance = body.getEffect(effect);
		return instance == null ? -1 : instance.getDuration();
	}

	/** Ticks left of school state {@code state} on {@code body}, by the level's clock; -1 when it has none. */
	public static long stateTicks(LivingEntity body, SchoolState state) {
		SchoolCombatState.Entry entry = SchoolStates.data(body).get(state);
		return entry == null ? -1L : entry.expires - body.level().getGameTime();
	}
}
