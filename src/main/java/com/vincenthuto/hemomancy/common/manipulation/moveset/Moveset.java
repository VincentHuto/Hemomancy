package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.util.ClientBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The weapon grip's moveset (blood moveset, stages 1 and 3): which move each slot answers with now. The Staff's moveset
 * is set at the Staff Cradle and nowhere else (the owner's correction, 2026-11-27): its active Temper and the heavy family
 * chosen for that Temper ({@link CradleMoveset}). A slot asks the active family ({@link #activeFamily}, through its chosen
 * variant's {@link MovesetKit}) first, then the active Temper's school move ({@link #activeTemper}), then plain blood, whose base owner for the slot is registered here from
 * {@code ManipulationInit} as the school owners are; {@link SlotResolution} holds the order. A move answers only once
 * the memory that owns it is known and, for a family form, unlocked, so an unknown school move falls to plain blood.
 * While a Living weapon form is out (flicked out of the Cradle's Temper with G, {@code FormFlick}) its clicks stay the
 * weapon's own, the Cradle's heavy family does not apply, and the Cradle's Temper stays the active one: its movement key,
 * and its guard where the form has no sneak-use of its own ({@link #formGuards}), are that Temper's school moves. This
 * class names no manipulation. Safe on both sides.
 *
 * <p>Another player on this client is answered only from what their server last sent, never from their attachments,
 * which are not synced here: their grip ({@code StaffGripPresence}, and {@code VerbPresence} while they channel), and
 * for a held slot the owner of the move it runs ({@code VerbPresence}). With nothing sent, an onlooker is drawn in the
 * default grip, holding nothing, knowing nothing.
 *
 * <p>Which slots a player has been told are not yet learned, and when each was last told of a fallback, are session
 * maps, cleared through {@code TransientServerStateEvents}.
 */
public final class Moveset {
	private static final Map<MovesetSlot, BloodManipulation> BASE = new EnumMap<>(MovesetSlot.class);
	private static final Map<MovePart, BloodManipulation> MOVES = new EnumMap<>(MovePart.class);
	private static final Map<EnumBloodTemper, Map<MovesetSlot, BloodManipulation>> SCHOOL = new EnumMap<>(EnumBloodTemper.class);
	private static final Map<UUID, Set<MovesetSlot>> TOLD_UNKNOWN = new HashMap<>();
	/** Per player and slot, the game tick a fallback line was last shown. */
	private static final Map<UUID, Map<MovesetSlot, Long>> TOLD_FALLBACK = new HashMap<>();
	private static final Map<MovesetSlot, List<MovesetGesture>> PLAIN_GESTURES = new EnumMap<>(MovesetSlot.class);
	private static final Set<String> CHOICES = new java.util.HashSet<>();
	private static MoveParts moveParts;
	private static GuardParry guardParry;

	private Moveset() {
	}

	// ── The focus and the grip ──

	/** Whether the Living Staff itself is in the main hand. */
	public static boolean focused(Player player) {
		return player != null && player.getMainHandItem().getItem() instanceof LivingStaffItem;
	}

	/** Whether the Staff or one of its Living weapon forms is in the main hand. */
	public static boolean focusedOrForm(Player player) {
		if (player == null) return false;
		ItemStack held = player.getMainHandItem();
		return held.getItem() instanceof LivingStaffItem || LivingStaffWeaponFormHelper.isTransformedStaffWeapon(held);
	}

	/** A Living weapon form, not the Staff, in the main hand. */
	public static boolean formOut(Player player) {
		return focusedOrForm(player) && !focused(player);
	}

	/**
	 * Whether a sneaking use with the form in the main hand is the guard: a form is out and its item has no sneak-use of
	 * its own ({@link KeepsItsSneakUse}).
	 */
	public static boolean formGuards(Player player) {
		return formOut(player) && !(player.getMainHandItem().getItem() instanceof KeepsItsSneakUse);
	}

	/** Whether a sneaking, held use raises the guard now: the Staff in the weapon grip, or a form that guards. */
	public static boolean guardArmed(Player player) {
		return weaponGrip(player) || formGuards(player);
	}

	/**
	 * The grip the player holds the Staff in: their own saved grip, or for an onlooker what their server sent (the
	 * default grip until it has).
	 */
	public static StaffGrip grip(Player player) {
		if (onlooker(player)) return ClientBridge.get().onlookerGrip(player).orElse(StaffGrip.DEFAULT);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		return known == null ? StaffGrip.DEFAULT : known.getStaffGrip();
	}

	/** The Staff in the main hand, held as a weapon: the moveset is on. */
	public static boolean weaponGrip(Player player) {
		return focused(player) && grip(player) == StaffGrip.WEAPON;
	}

	/** The Staff in the main hand, held open: the two verbs. */
	public static boolean openGrip(Player player) {
		return focused(player) && grip(player) == StaffGrip.OPEN;
	}

	/**
	 * The Temper whose school moves answer the slots the active family leaves empty: the one set at the Staff Cradle,
	 * whether the Staff or its form is out (weapon forms in the moveset, 2026-11-28: a form is its Temper's second
	 * stance, flicked out of the Cradle's Temper). Empty with none set, when every slot is plain blood, and for an
	 * onlooker, whose held move their server sends by its owner. Never the radial's selection.
	 */
	public static Optional<EnumBloodTemper> activeTemper(Player player) {
		return cradleTemper(player);
	}

	/** The Temper set at the Staff Cradle; empty for plain blood and for an onlooker. */
	public static Optional<EnumBloodTemper> cradleTemper(Player player) {
		if (player == null || onlooker(player)) return Optional.empty();
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		return known == null ? Optional.empty() : Optional.ofNullable(known.getMovesetTemper());
	}

	/**
	 * The active family: the heavy family chosen at the Staff Cradle for the active Temper, as its registry entry
	 * ({@link CradleMovesetRules#heavy}). A choice no longer known, or no longer of the Temper, falls back to the
	 * Temper's first learned heavy family, else to plain blood. Empty while a weapon form is out (the form is the family), with
	 * no Temper set, when plain blood's whip is the heavy, and for an onlooker.
	 */
	public static Optional<BloodManipulation> activeFamily(Player player) {
		if (player == null || onlooker(player) || formOut(player)) return Optional.empty();
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null || known.getMovesetTemper() == null) return Optional.empty();
		EnumBloodTemper temper = known.getMovesetTemper();
		List<String> candidates = heavyFamilies(player, temper).stream().map(BloodManipulation::getName).toList();
		return CradleMovesetRules.heavy(known.getMovesetHeavy(temper), candidates, plainWhipId(), choosesPlainWhip(temper))
				.map(ManipulationInit::getByName);
	}

	/**
	 * Whether {@code manipulation} is a family the Staff Cradle can choose as a Temper's heavy: its kit, or one of its
	 * forms' kits, fills {@code HEAVY}, and it is neither plain blood's own move, a family's form nor a weapon form. Its
	 * Temper is its primary one.
	 */
	public static boolean heavyFamily(BloodManipulation manipulation) {
		if (manipulation == null || manipulation == BloodManipulation.BLANK) return false;
		BloodManipulation registered = ManipulationInit.getByName(manipulation.getName());
		if (registered == null || registered.getKeyPress() == KeyPress.WEAPON_FORM || FamilyEntries.form(registered.getName())) return false;
		if (BASE.containsValue(registered) || MOVES.containsValue(registered)) return false;
		if (registered.getKit().filter(kit -> kit.fills(MovesetSlot.HEAVY)).isPresent()) return true;
		for (var form : FamilyEntries.forms(registered.getName())) {
			BloodManipulation member = ManipulationInit.getByName(form.id());
			if (member != null && member.getKit().filter(kit -> kit.fills(MovesetSlot.HEAVY)).isPresent()) return true;
		}
		return false;
	}

	/** The heavy families of {@code temper} the player knows, in the order they learned them, each once. */
	public static List<BloodManipulation> heavyFamilies(Player player, EnumBloodTemper temper) {
		List<BloodManipulation> families = new ArrayList<>();
		if (player == null || temper == null || onlooker(player)) return families;
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null) return families;
		for (BloodManipulation entry : known.getManipList()) {
			BloodManipulation registered = entry == null ? null : ManipulationInit.getByName(entry.getName());
			if (registered != null && registered.getTend() == temper && heavyFamily(registered) && knows(player, registered)
					&& !families.contains(registered)) families.add(registered);
		}
		return families;
	}

	/** Plain blood's whip: the base owner of {@code HEAVY}, which Animus may choose over its families at the Cradle. */
	public static Optional<BloodManipulation> plainWhip() {
		return baseOwner(MovesetSlot.HEAVY);
	}

	/** Whether {@code temper} may choose plain blood's whip as its heavy: the whip's own Temper (Animus). */
	public static boolean choosesPlainWhip(EnumBloodTemper temper) {
		return temper != null && plainWhip().map(BloodManipulation::getTend).filter(temper::equals).isPresent();
	}

	private static String plainWhipId() {
		return plainWhip().map(BloodManipulation::getName).orElse("");
	}

	// ── Slots ──

	/**
	 * The held move {@code slot} runs now ({@code HEAVY} or {@code GUARD}): the active family's when it fills the slot
	 * and its owner is known, else the active Temper's school move when known (the guard only: {@code HEAVY} has no
	 * school move), else plain blood's when its base owner is known, else empty. The selection's manipulation is the
	 * owner, which pays.
	 */
	public static Optional<SculptingDispatcher.Selected> held(Player player, MovesetSlot slot) {
		if (slot != MovesetSlot.HEAVY && slot != MovesetSlot.GUARD) return Optional.empty();
		if (onlooker(player)) {
			// An onlooker's server sends the owner of the move their held slot runs; the owner's own kit holds it.
			BloodManipulation owner = ClientBridge.get().onlookerSelection(player)
					.filter(sent -> !sent.isEmpty()).map(ManipulationInit::getByName).orElse(null);
			return owner == null ? Optional.empty() : kitMove(owner, slot).flatMap(Moveset::selected);
		}
		return SlotResolution.held(layers(player, slot, true), slot, id -> knows(player, ManipulationInit.getByName(id)))
				.flatMap(answer -> selected(answer.move()));
	}

	/**
	 * What a left click strikes with now, in the weapon grip only: the active family's light strike when it wants this
	 * click, else the active Temper's school light, else plain blood's ({@link #baseLight}). Empty outside the weapon
	 * grip or when none answers.
	 */
	public static Optional<LightStrike> light(Player player) {
		return lights(player).stream().findFirst();
	}

	/**
	 * Every light strike that wants this click, in answer order (the family, the school, plain blood), each once: the
	 * dispatcher strikes with the first and tries the next when one declines. Empty outside the weapon grip.
	 */
	public static List<LightStrike> lights(Player player) {
		if (!weaponGrip(player)) return List.of();
		return SlotResolution.lights(layers(player, MovesetSlot.LIGHT, false), strike -> strike.wants(player)).stream()
				.map(SlotResolution.Answer::move).toList();
	}

	/** Plain blood's light strike, once its base owner is known and when it wants this click. */
	public static Optional<LightStrike> baseLight(Player player) {
		return baseOwner(MovesetSlot.LIGHT).filter(owner -> knows(player, owner))
				.flatMap(BloodManipulation::getKit)
				.flatMap(MovesetKit::light)
				.filter(strike -> strike.wants(player));
	}

	/**
	 * The movement key's move in place of plain blood's: the active family's own, else the active Temper's known school
	 * movement. Empty when plain blood answers, when the key is not armed (the Staff in the weapon grip, or a weapon
	 * form), and for an onlooker. With a form out only the school answers: the form is the family, and has no kit.
	 */
	public static Optional<MoveStrike> move(Player player) {
		if (player == null || onlooker(player) || !(weaponGrip(player) || formOut(player))) return Optional.empty();
		return SlotResolution.move(layers(player, MovesetSlot.MOVE, false)).map(SlotResolution.Answer::move);
	}

	/**
	 * The memory whose move answers {@code slot} now ahead of plain blood: the active family or the active Temper's
	 * school owner (for a held slot, the move's paying owner). Empty when plain blood answers. For the HUD and the Staff
	 * Cradle.
	 */
	public static Optional<BloodManipulation> answering(Player player, MovesetSlot slot) {
		if (player == null || slot == null) return Optional.empty();
		return switch (slot) {
			case HEAVY, GUARD -> held(player, slot).map(SculptingDispatcher.Selected::manipulation)
					.filter(owner -> !isBase(slot, owner));
			case LIGHT -> !weaponGrip(player) || onlooker(player) ? Optional.empty()
					: SlotResolution.lights(layers(player, slot, false), strike -> strike.wants(player)).stream().findFirst()
							.map(SlotResolution.Answer::owner).filter(owner -> !isBase(slot, owner));
			case MOVE -> move(player).isEmpty() ? Optional.empty()
					: SlotResolution.move(layers(player, slot, false)).map(SlotResolution.Answer::owner);
		};
	}

	/** The reason a guard move that claims nothing at the aim, and says nothing of its own, gives. */
	public static final String NOTHING_TO_TAKE = "nothing_to_take";

	/**
	 * Whether the move that answers {@code slot} ahead of plain blood ({@link #answering}) can answer now, and why not
	 * (the owner's decision, 2026-11-27: keep the fallback, make it visible). Each move answers for itself, by the rule
	 * its press or claim uses: a movement move through {@link MoveStrike#readiness}; a guard move through its Sculpting's
	 * {@link HeldReadiness}, told whether it claims the aim, or, saying nothing, ready exactly when it claims (else the plain
	 * block stands in); a heavy only where its Sculpting declares {@link HeldReadiness}. A light that does not want the
	 * click already falls out of {@link #answering}. Ready when plain blood answers, and for an onlooker. Safe on both
	 * sides; changes nothing.
	 */
	public static MoveReadiness readiness(Player player, MovesetSlot slot) {
		if (player == null || slot == null || onlooker(player)) return MoveReadiness.READY;
		return switch (slot) {
			case MOVE -> move(player).map(move -> move.readiness(player)).orElse(MoveReadiness.READY);
			case GUARD, HEAVY -> held(player, slot).filter(selected -> !isBase(slot, selected.manipulation()))
					.map(selected -> heldReadiness(player, slot, selected)).orElse(MoveReadiness.READY);
			case LIGHT -> MoveReadiness.READY;
		};
	}

	private static MoveReadiness heldReadiness(Player player, MovesetSlot slot, SculptingDispatcher.Selected selected) {
		boolean declares = selected.sculpting() instanceof HeldReadiness;
		if (!declares && slot != MovesetSlot.GUARD) return MoveReadiness.READY;
		boolean claims = SculptingDispatcher.claim(player, Verb.PROJECT, List.of(selected)).isPresent();
		MoveReadiness own = selected.sculpting() instanceof HeldReadiness held ? held.readiness(player, claims) : MoveReadiness.READY;
		// A guard that claims nothing never answers, whatever it says: the plain block stands in for that hold.
		return slot == MovesetSlot.GUARD ? MoveReadiness.first(own, MoveReadiness.unless(claims, NOTHING_TO_TAKE)) : own;
	}

	/** The plain-blood move that answers {@code slot} when nothing ahead of it can: the rush for the movement key. */
	public static Optional<BloodManipulation> plainOwner(MovesetSlot slot) {
		if (slot == null) return Optional.empty();
		return slot == MovesetSlot.MOVE ? moveOwner(MovePart.RUSH) : baseOwner(slot);
	}

	/**
	 * The form a family entry answers with now: the variant chosen for {@code baselineId} when it is one of that
	 * family's forms and still unlocked, else the baseline. An onlooker is answered with the baseline.
	 */
	public static String variant(Player player, String baselineId) {
		if (player == null || baselineId == null || onlooker(player)) return baselineId;
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null) return baselineId;
		return SlotResolution.variant(baselineId, known.getFamilyVariant(baselineId),
				id -> ManipulationFamilyRegistry.form(id).isPresent() && baselineId.equals(ManipulationFamilyRegistry.baselineId(id)),
				id -> knows(player, ManipulationInit.getByName(id)));
	}

	/** The memory plain blood's move in {@code slot} needs known: {@code LIGHT}, {@code HEAVY} or {@code GUARD}. */
	public static Optional<BloodManipulation> baseOwner(MovesetSlot slot) {
		return Optional.ofNullable(BASE.get(slot));
	}

	/** The memory registered as {@code temper}'s school move in {@code slot} ({@code LIGHT}, {@code GUARD} or {@code MOVE}). */
	public static Optional<BloodManipulation> schoolOwner(EnumBloodTemper temper, MovesetSlot slot) {
		if (temper == null || slot == null) return Optional.empty();
		return Optional.ofNullable(SCHOOL.getOrDefault(temper, Map.of()).get(slot));
	}

	/** The school slots {@code manipulation} is registered for, under any Temper. */
	public static Set<MovesetSlot> schoolSlotsOf(BloodManipulation manipulation) {
		Set<MovesetSlot> slots = EnumSet.noneOf(MovesetSlot.class);
		if (manipulation == null) return slots;
		SCHOOL.values().forEach(bySlot -> bySlot.forEach((slot, owner) -> {
			if (owner.equals(manipulation)) slots.add(slot);
		}));
		return slots;
	}

	/** The memory that owns and pays {@code part} of the movement key. */
	public static Optional<BloodManipulation> moveOwner(MovePart part) {
		return Optional.ofNullable(MOVES.get(part));
	}

	/**
	 * The weapon-grip slots {@code manipulation} answers: those its own kit fills, those it is plain blood's or a
	 * school's owner of, and {@code MOVE} when it owns a part of the movement key. Its memory tooltip lists them.
	 */
	public static Set<MovesetSlot> slotsOf(BloodManipulation manipulation) {
		Set<MovesetSlot> slots = EnumSet.noneOf(MovesetSlot.class);
		if (manipulation == null || manipulation == BloodManipulation.BLANK) return slots;
		manipulation.getKit().ifPresent(kit -> {
			for (MovesetSlot slot : MovesetSlot.values()) if (kit.fills(slot)) slots.add(slot);
		});
		BASE.forEach((slot, owner) -> {
			if (owner.equals(manipulation)) slots.add(slot);
		});
		if (MOVES.containsValue(manipulation)) slots.add(MovesetSlot.MOVE);
		slots.addAll(schoolSlotsOf(manipulation));
		return slots;
	}

	/**
	 * The memories outside its family that {@code baseline}'s kit offers as a choice of the family's own (stage 3: the
	 * Hunger's communion), for the Staff Cradle's choice of variant. Empty for a memory with no kit.
	 */
	public static List<String> offers(BloodManipulation baseline) {
		if (baseline == null) return List.of();
		return baseline.getKit().map(MovesetKit::offers).orElse(List.of());
	}

	// ── Gestures (closing pass) ──

	/**
	 * How {@code entry}'s own kit plays {@code slot}: the gestures it declares, each with the memory that answers it.
	 * Empty for a slot the kit leaves to its school or to plain blood, and for a memory with no kit. A family is asked
	 * through its answering entry ({@link FamilyEntries#answeringEntry}) by the caller, so a chosen variant's kit shows.
	 */
	public static List<MovesetGesture> gestures(BloodManipulation entry, MovesetSlot slot) {
		if (entry == null || slot == null) return List.of();
		BloodManipulation registered = ManipulationInit.getByName(entry.getName());
		if (registered == null) return List.of();
		return registered.getKit().map(kit -> kit.gestures(slot)).orElse(List.of());
	}

	/** How plain blood plays {@code slot} where no family or school move answers it. */
	public static List<MovesetGesture> plainGestures(MovesetSlot slot) {
		if (slot == null) return List.of();
		List<MovesetGesture> plain = PLAIN_GESTURES.get(slot);
		if (plain != null) return plain;
		// Plain blood's light and heavy are its base owner's kit.
		return baseOwner(slot).map(owner -> gestures(owner, slot)).orElse(List.of());
	}

	/**
	 * Whether {@code memberId} is a real choice of variant for the family {@code baselineId} heads, one that changes
	 * what the family does when chosen: a member the play code reads the chosen variant for (registered from
	 * {@code ManipulationInit}), a memory the baseline's kit offers beside its forms, or a form with a kit of its own,
	 * which {@link FamilyEntries#answeringEntry} answers with. A form spread over the family's gestures is none: it
	 * answers its own gesture whatever is chosen. The baseline itself is never one (choosing it clears the choice).
	 */
	public static boolean isChoice(String baselineId, String memberId) {
		if (baselineId == null || memberId == null || memberId.equals(baselineId) || !FamilyEntries.head(baselineId)) return false;
		BloodManipulation baseline = ManipulationInit.getByName(baselineId);
		if (baseline != null && offers(baseline).contains(memberId)) return true;
		if (!FamilyEntries.form(memberId) || !baselineId.equals(ManipulationFamilyRegistry.baselineId(memberId))) return false;
		if (CHOICES.contains(memberId)) return true;
		BloodManipulation form = ManipulationInit.getByName(memberId);
		return form != null && form.getKit().isPresent();
	}

	/** Whether the family {@code baselineId} heads has any real choice of variant ({@link #isChoice}). */
	public static boolean choosesVariant(String baselineId) {
		if (baselineId == null || !FamilyEntries.head(baselineId)) return false;
		BloodManipulation baseline = ManipulationInit.getByName(baselineId);
		if (baseline != null && !offers(baseline).isEmpty()) return true;
		return FamilyEntries.forms(baselineId).stream().anyMatch(form -> isChoice(baselineId, form.id()));
	}

	/**
	 * Whether {@code player} knows {@code owner} and, when it is a family form, has unlocked it. Never for an onlooker,
	 * whose memories this client does not hold.
	 */
	public static boolean knows(Player player, BloodManipulation owner) {
		if (player == null || owner == null || owner == BloodManipulation.BLANK || onlooker(player)) return false;
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		return known != null && known.isManipulationAvailable(owner);
	}

	/**
	 * Another player on this client: their state is what their server sent, never their attachments, and nothing this
	 * client runs for them (a use tick) may end what their server keeps going.
	 */
	public static boolean onlooker(Player player) {
		return player.level().isClientSide && player != ClientBridge.get().localPlayer();
	}

	private static boolean isBase(MovesetSlot slot, BloodManipulation owner) {
		return baseOwner(slot).filter(owner::equals).isPresent();
	}

	/**
	 * The layers {@code slot} is answered from, in order: the active family set at the Cradle (none while a form is out), the active
	 * Temper's school owner (none for {@code HEAVY}), plain blood's base owner (none for {@code MOVE}). A held slot's family layer counts as known: its move's own owner
	 * is checked instead, as the Ferric family's forms are.
	 */
	private static List<SlotResolution.Layer<BloodManipulation>> layers(Player player, MovesetSlot slot, boolean heldSlot) {
		List<SlotResolution.Layer<BloodManipulation>> layers = new ArrayList<>(3);
		if (!formOut(player)) {
			// The Cradle's heavy family answers with its chosen variant's kit when that form has one (stage 3), else its own.
			activeFamily(player).map(family -> FamilyEntries.answeringEntry(player, family))
					.flatMap(family -> SlotResolution.Layer.of(family, family.getKit(), heldSlot || knows(player, family)))
					.ifPresent(layers::add);
		}
		// The heavy has no school move: it is the active family's, else plain blood's whip.
		if (slot != MovesetSlot.HEAVY) {
			activeTemper(player).flatMap(temper -> schoolOwner(temper, slot)).flatMap(owner ->
					SlotResolution.Layer.of(owner, owner.getKit(), knows(player, owner))).ifPresent(layers::add);
		}
		if (slot != MovesetSlot.MOVE) {
			baseOwner(slot).flatMap(owner -> SlotResolution.Layer.of(owner, owner.getKit(), knows(player, owner)))
					.ifPresent(layers::add);
		}
		return layers;
	}

	private static Optional<KitMove> kitMove(BloodManipulation entry, MovesetSlot slot) {
		return entry.getKit().flatMap(kit -> kit.held(slot));
	}

	private static Optional<SculptingDispatcher.Selected> selected(KitMove move) {
		BloodManipulation owner = ManipulationInit.getByName(move.ownerId());
		return owner == null ? Optional.empty() : Optional.of(new SculptingDispatcher.Selected(owner, move.sculpting()));
	}

	// ── Registration, from ManipulationInit only ──

	/** Plain blood's move in {@code slot} wakes once {@code owner} is known. */
	public static void registerBase(MovesetSlot slot, BloodManipulation owner) {
		if (slot == MovesetSlot.MOVE) throw new IllegalArgumentException("the movement key registers its parts");
		BASE.put(slot, owner);
	}

	/**
	 * {@code owner} is {@code temper}'s school move in {@code slot} ({@code LIGHT}, {@code GUARD} or {@code MOVE}): once
	 * known it answers that slot for every family of the Temper, through its own kit. It takes no loadout slot unless
	 * its kit also has a heavy. {@code HEAVY} has no school move: the heavy is the active family.
	 */
	public static void registerSchool(EnumBloodTemper temper, MovesetSlot slot, BloodManipulation owner) {
		if (slot == MovesetSlot.HEAVY) throw new IllegalArgumentException("the heavy is the active family's, never a school's");
		if (temper == null || slot == null || owner == null) {
			throw new IllegalArgumentException("a school move needs a Temper, a slot and an owner");
		}
		SCHOOL.computeIfAbsent(temper, key -> new EnumMap<>(MovesetSlot.class)).put(slot, owner);
	}

	/** How plain blood plays {@code slot} where its base owner has no kit to say it (the guard, the movement key). */
	public static void registerPlainGestures(MovesetSlot slot, List<MovesetGesture> gestures) {
		if (slot == null || gestures == null) throw new IllegalArgumentException("plain gestures need a slot");
		for (MovesetGesture gesture : gestures) {
			if (gesture.slot() != slot) throw new IllegalArgumentException(gesture + " is not a gesture of " + slot);
		}
		PLAIN_GESTURES.put(slot, List.copyOf(gestures));
	}

	/**
	 * {@code member}, a form of its family, changes what the family does when chosen as its variant: the play code reads
	 * the variant for it ({@link #variant}), so the Staff Cradle offers it as a choice. Registered from
	 * {@code ManipulationInit} on the form's registration; it is chosen at the Staff Cradle.
	 */
	public static void registerChoice(BloodManipulation member) {
		if (member == null) throw new IllegalArgumentException("a choice needs its form");
		CHOICES.add(member.getName());
	}

	/** {@code part} of the movement key wakes once {@code owner} is known, and pays through it. */
	public static void registerMove(MovePart part, BloodManipulation owner) {
		MOVES.put(part, owner);
	}

	/** What the movement key's parts do, lent by the memories that own them ({@link MoveParts}). */
	public static void registerMoveParts(MoveParts parts) {
		if (parts == null) throw new IllegalArgumentException("the movement key needs its parts");
		moveParts = parts;
	}

	/** The parry the guard memory lends the raised guard ({@link GuardParry}). */
	public static void registerParry(GuardParry parry) {
		if (parry == null) throw new IllegalArgumentException("a parry needs its window");
		guardParry = parry;
	}

	/** What the movement key's parts do; registered from {@code ManipulationInit} before anything presses a key. */
	public static MoveParts moveParts() {
		if (moveParts == null) throw new IllegalStateException("ManipulationInit registers the movement key's parts");
		return moveParts;
	}

	/** The parry the raised guard opens, when one is registered. */
	public static Optional<GuardParry> parry() {
		return Optional.ofNullable(guardParry);
	}

	// ── The once-a-session line ──

	/**
	 * Tells the player, once a session per slot, that the slot's base move is not yet learned. Says nothing when the
	 * base owner is known (the slot was empty for another reason) or none is registered.
	 */
	public static void sayUnknown(ServerPlayer player, MovesetSlot slot) {
		Optional<BloodManipulation> owner = slot == MovesetSlot.MOVE ? moveOwner(MovePart.RUSH) : baseOwner(slot);
		if (owner.isEmpty() || knows(player, owner.get())) return;
		if (!TOLD_UNKNOWN.computeIfAbsent(player.getUUID(), id -> EnumSet.noneOf(MovesetSlot.class)).add(slot)) return;
		player.displayClientMessage(Component.translatable("message.hemomancy.moveset.slot_unknown",
				Component.translatable(slot.langKey()), owner.get().getDisplayName()).withStyle(ChatFormatting.DARK_GRAY), true);
	}

	/** How long after one fallback line the same slot keeps quiet. */
	public static final int FALLBACK_LINE_TICKS = 80;

	/**
	 * A press or hold that plain blood answered because the slot's move ahead of it could not (the owner's decision,
	 * 2026-11-27): one action-bar line naming the move and why ("Umbral Step: needs shade"), at most once every
	 * {@link #FALLBACK_LINE_TICKS} per slot. Says nothing while the move is ready (it refused for a reason it says itself,
	 * such as blood) or when plain blood is all the slot has.
	 */
	public static void sayFallback(ServerPlayer player, MovesetSlot slot) {
		Optional<BloodManipulation> owner = answering(player, slot);
		if (owner.isEmpty()) return;
		MoveReadiness readiness = readiness(player, slot);
		if (readiness.ready()) return;
		long now = player.level().getGameTime();
		Map<MovesetSlot, Long> said = TOLD_FALLBACK.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(MovesetSlot.class));
		Long last = said.get(slot);
		if (last != null && now - last < FALLBACK_LINE_TICKS && now >= last) return;
		said.put(slot, now);
		player.displayClientMessage(Component.translatable("message.hemomancy.moveset.fallback", owner.get().getDisplayName(),
				Component.translatable(readiness.reasonKey())).withStyle(ChatFormatting.DARK_GRAY), true);
	}

	public static void clearSessionState() {
		TOLD_UNKNOWN.clear();
		TOLD_FALLBACK.clear();
	}

	public static void logout(Player player) {
		TOLD_UNKNOWN.remove(player.getUUID());
		TOLD_FALLBACK.remove(player.getUUID());
	}
}
