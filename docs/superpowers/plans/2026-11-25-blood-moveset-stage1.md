# Blood Moveset, Stage 1: Implementation Plan

> **For agentic workers:** this plan is run by a workflow of Opus 5.5 medium agents (the owner's choice), one agent per
> task. Each agent reads `AGENTS.md`, the spec, this plan's header sections and its own task. Steps use checkbox
> (`- [ ]`) syntax for tracking.

**Goal:** With the Living Staff in weapon grip the player has an always-on moveset (light, heavy, guard, movement) of
plain blood that the active family overlays, four pinned auxiliaries, and an open grip with the two verbs on two
buttons.

**Architecture:** A new `common/manipulation/moveset` package resolves each slot from the active family's kit, then
from the plain-blood base. Heavy and overlay-guard moves are the existing `VerbSculpting` classes, run by the existing
`SculptingDispatcher` machinery; the dispatcher's one switch ("what does the held right click run") reads the grip.
Guard, movement and auxiliaries are small services beside it.

**Tech stack:** Java 21, NeoForge 21.1.251 for Minecraft 1.21.1, payload networking through `PacketHandler`, JUnit
tests under `src/test`, GameTests and review clients under `src/gameTest`.

**Spec:** `docs/superpowers/specs/2026-11-25-blood-moveset-design.md`. Read it whole. Where this plan and the spec
disagree, the spec wins and the disagreement goes in your ledger.

## Global constraints

- `AGENTS.md` binds every task. The ones this work touches most are listed in the spec under "Constraints".
- **No commits.** Leave all work in the working tree. Do not stash, reset or check out anything: the tree holds other
  uncommitted work.
- **Gradle:** only one Gradle process may run at a time. Tasks in Wave 1 never run Gradle. Other tasks run it as their
  steps say.
- **Wave 1 file rule:** a Wave 1 task creates new files and edits only the files its task lists as owned. Every edit
  to any other file is written down instead, as an exact instruction, in the task's wiring note. Task 9 applies them.
- **Wiring note:** `.superpowers/sdd/2026-11-25-blood-moveset/wiring/<task>.md`. One entry per shared-file edit: the
  file, where, and the exact lines to add, change or remove. Typical entries: payload registration in `PacketHandler`,
  key mappings in `KeyMappings`, calls from `ClientInputEvents`, layers in `GuiLayerRegistrar`, lines in
  `ManipulationInit`, poses in `PlayerAnimationRegistry`, allow-list rows under `src/test/resources/architecture/`.
- **Lang fragment:** `.superpowers/sdd/2026-11-25-blood-moveset/lang/<task>.json`, a flat JSON object of new
  `en_us.json` keys. Only Task 8 and Task 9 edit `en_us.json` itself.
- **Ledger:** `.superpowers/sdd/2026-11-25-blood-moveset/ledger/<task>.md`: what was built, every call you made that
  the spec did not decide ("My calls"), what you deferred, and anything you could not verify.
- Player-facing text is a lang key. No `Component.literal` English.
- Every number comes from `MovesetTuning` (Task 1) or an existing rules class. No new magic numbers in services.
- New visuals follow `docs/MANIPULATION_VISUALS.md`. No vanilla particles, no copper, brass or bronze, no rings or
  funnels.
- Session state is a UUID-keyed map registered with `TransientServerStateEvents`. Durable state is an attachment
  behind `HemoCapabilityAccess`. The mod is unreleased: no migration.
- Nothing under `common/` names a client class. Client calls go through `ClientBridge`.

## Review focus

Each line is pinned by a test in the task named.

1. The Staff leaves the main hand, the grip flips, a weapon form is taken or a rite plants the Staff while a heavy, a
   guard or a tendon is held: the hold ends cleanly, with no lingering slow, guard or session (Tasks 1, 2, 3).
2. Blood runs short mid-guard, mid-rush or mid-haul: the move drops, blood never goes below the protected reserve, and
   nothing is refused for lack of Temper (Tasks 2, 3).
3. Death, logout or a dimension change while guarding, clinging or hauling: every session map is cleared (Tasks 2, 3).
4. A cell hand or an empty hand tries the lash tap, the accent, the guard or the movement key: refused on the server,
   whatever the client sent (Tasks 1, 2, 3).
5. A pin points at a memory that is later unequipped, or at a family form that is not unlocked: the pin clears or the
   key does nothing, with no crash and no cast (Task 4).

## File map

| Area | Files | Owner |
|---|---|---|
| Model and state | `common/manipulation/moveset/` (`StaffGrip`, `MovesetSlot`, `MovePart`, `AuxiliaryPin`, `KitMove`, `LightStrike`, `MovesetKit`, `Moveset`, `MovesetDispatcher`, `MovesetHolds`, `MovesetTuning`); `IKnownManipulations`, `KnownManipulations`; `BloodManipulation`; `ManipulationInit`; `SculptingDispatcher`; `VerbSelection`; `VerbChannel`; `VerbPresence`, `PacketSyncVerbPresence`; `LivingStaffItem`; `ClientInputEvents` (tap and accent only); `ClientBridge` | Task 1 |
| Guard | `moveset/GuardService`, `GuardRules`; `client/render/world/BloodGuardGeometry`; a guard pose class under `client/player/` | Task 2 |
| Movement | `moveset/MoveService`, `MoveRules`; `client/event/MovesetMoveInput`; `network/capa/harbinger/manips/MovesetMovePacket`; `ClingService`, `ClingClientMotion`; `animus/TendonLineSculpting`, `TendonLineRules`, `VenousClingSculpting` | Task 3 |
| Loadout and pins | `moveset/AuxiliaryPins`; `network/.../PinAuxiliaryPacket`; `UseManipKeyPacket`; `client/event/ManipulationChargeInput`, `ManipulationInputRules`; `MnemonicReliquaryScreen`, `MnemonicReliquaryMenu`, `EquipManipulationPacket`; `ChangeSelectedManipPacket`, `UpdateCurrentManipPacket`, `RadialChooseManipScreen`; `ManipulationEquipHelper` | Task 4 |
| Open grip | `client/event/OpenGripInput`; `network/.../StaffVerbPacket`; one new mixin under `mixin/core/` | Task 5 |
| Families | `animus/BloodShotVolleySculpting`, `BloodShotVolleyRules`; `congeatio/CruorJavelinRecallLight` | Task 6 |
| HUD and tuning client | `client/screen/overlay/MovesetOverlay`, `MovesetHudLayout`; grip pose class under `client/player/`; `src/gameTest/.../gametest/MovesetTuningClient`, `MovesetTuningFile`; `gradle/review-clients.gradle` | Task 7 |
| Teaching text | `en_us.json`; Liber page JSON under `src/main/resources`; `CoreLoopLessons` | Task 8 |

All paths under `src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/` or `docs/`.

---

## Wave 0

### Task 1: Foundation (grip, slots, kits, dispatcher, Staff routing)

Runs alone. Ends with `./gradlew.bat compileJava compileTestJava compileGameTestJava` green. It does not have to leave
the test suites green: Tasks 9 and 10 own that.

**Produces (exact names later tasks rely on):**

```java
package com.vincenthuto.hemomancy.common.manipulation.moveset;

public enum StaffGrip { WEAPON, OPEN }                 // WEAPON is the default
public enum MovesetSlot { LIGHT, HEAVY, GUARD, MOVE }
public enum MovePart { RUSH, CLING, TENDON }
public enum AuxiliaryPin { R, G, SNEAK_R, SNEAK_G }    // ordinal is the pin index

/** A held move: the memory that must be known and that pays, and the Sculpting that runs. */
public record KitMove(String ownerId, VerbSculpting sculpting) {}

public interface LightStrike {
    boolean wants(Player player);          // both sides: would a click strike now
    boolean strike(ServerPlayer player);   // server: false means "not mine", fall through to the base
}

public final class MovesetKit {            // built once per registry entry, in ManipulationInit
    public static Builder of();
    public Optional<LightStrike> light();
    public Optional<KitMove> held(MovesetSlot slot);   // HEAVY or GUARD
}

public final class Moveset {
    public static boolean focused(Player player);          // the Living Staff itself in the main hand
    public static boolean focusedOrForm(Player player);    // the Staff or any Living weapon form
    public static StaffGrip grip(Player player);           // owner: attachment; onlooker: ClientBridge
    public static boolean weaponGrip(Player player);       // focused && grip == WEAPON
    public static boolean openGrip(Player player);         // focused && grip == OPEN
    public static Optional<SculptingDispatcher.Selected> held(Player player, MovesetSlot slot);
    public static Optional<LightStrike> light(Player player);
    public static Optional<BloodManipulation> baseOwner(MovesetSlot slot);   // LIGHT, HEAVY, GUARD
    public static Optional<BloodManipulation> moveOwner(MovePart part);
    public static boolean knows(Player player, BloodManipulation owner);     // known and, for a form, unlocked
    // registration, called only from ManipulationInit:
    public static void registerBase(MovesetSlot slot, BloodManipulation owner);
    public static void registerMove(MovePart part, BloodManipulation owner);
}

public final class MovesetHolds {          // which slot a right-click hold is running; both sides
    public static MovesetSlot held(Player player);          // HEAVY when none recorded
    public static void begin(Player player, MovesetSlot slot);
    public static void end(Player player);
}

public final class MovesetDispatcher {
    public static SculptingDispatcher.Result runHeld(ServerPlayer player);  // one tick of the held slot
    public static boolean light(ServerPlayer player);                        // one left-click strike
}

public record MovesetTuning(double guardBlockShare, double guardMlPerPoint, double guardUpkeepMlPerSecond,
        double guardArcDegrees, double guardPace, double rushMl, int rushCooldownTicks, double rushImpulse,
        int latchDelayTicks, boolean rushOnPress) {
    public static final MovesetTuning DEFAULT =
            new MovesetTuning(0.5, 4.0, 2.0, 100.0, 0.5, 25.0, 20, 0.9, 5, true);
    public static MovesetTuning get();
    public static void set(MovesetTuning tuning);
}
```

On `BloodManipulation`: `setKit(Supplier<MovesetKit> factory)` and `Optional<MovesetKit> getKit()`.

On `IKnownManipulations`: `StaffGrip getStaffGrip()`, `void setStaffGrip(StaffGrip)`,
`List<MemorySlotRef> getAuxiliaryPins()` (always four entries, `null` for an empty pin) and
`void setAuxiliaryPin(AuxiliaryPin pin, MemorySlotRef ref)`. Saved and synced to the owner with the rest of the
attachment.

On `ClientBridge`: `Optional<StaffGrip> onlookerGrip(Player)`, `Optional<MovesetSlot> onlookerHeldSlot(Player)`.

Stub classes, compiled, with these signatures and empty bodies, for Tasks 2 and 3 to fill:

```java
public final class GuardService {
    public static void raise(ServerPlayer player);     // the guard goes up (use starts, sneaking)
    public static void tick(ServerPlayer player);      // each held tick when no kit fills GUARD
    public static void lower(ServerPlayer player);     // the use stopped
    public static boolean guarding(Player player);     // both sides
}
public final class MoveService {
    public static void press(ServerPlayer player, Vec3 direction);
    public static void latch(ServerPlayer player);
    public static void release(ServerPlayer player);
}
```

**Behaviour to build:**

- [ ] **Kits in `ManipulationInit`.** Every Sculpting in the spec's stage 1 family table moves from
  `setProjectionSculpting` to the entry's kit: `HEAVY` for the lashes, the eight held mechanics, Blood Binding and its
  three forms, and Living Land; `GUARD` for Glacial Rampart. The lashes also get `light` (an adapter over
  `StrandService.tap`). `sanguine_magnetism` gets a kit whose `HEAVY` is Ferric Spikes' run (owner `ferric_spikes`)
  and whose `GUARD` is Ferric Rampart's wall (owner `ferric_rampart`); `ferric_spikes` and `ferric_rampart` keep kits
  of their own for a player who equips the form alone. Narrow and Absorption Sculptings, and every tool Sculpting,
  stay attached to the verbs exactly as they are. `Moveset.registerBase(LIGHT, blood_lash)`,
  `registerBase(HEAVY, blood_lash)`, `registerBase(GUARD, hematic_riposte)`, `registerMove(RUSH, blood_rush)`,
  `registerMove(CLING, venous_cling)`, `registerMove(TENDON, tendon_line)`.
- [ ] **Slot resolution.** `Moveset.held(player, slot)`: the selected, equipped memory's kit move for the slot when
  `knows(player, owner)`; otherwise the base owner's kit move when known; otherwise empty. `Moveset.light` the same
  way. An unknown base move shows `message.hemomancy.moveset.slot_unknown` once per session per slot.
- [ ] **The one switch.** `SculptingDispatcher.sculptings(player, Verb.PROJECT)` returns the held slot's move
  (`Moveset.held(player, MovesetHolds.held(player))`) when `Moveset.weaponGrip(player)`, and an empty list for
  `ABSORB` there. Otherwise it returns the selected memory's verb Sculptings as today. `selected` and `currentClaim`
  follow. Split the body of `trySculpt` so `MovesetDispatcher.runHeld` can run a given candidate list.
- [ ] **Staff routing in `LivingStaffItem`.** Engram tracing and the planting refusal stay first. Then, in weapon
  grip: a sneaking `use` begins a `GUARD` hold and calls `GuardService.raise`; a plain `use` begins a `HEAVY` hold.
  `onUseTick` calls `MovesetDispatcher.runHeld`, which runs the kit move, or `GuardService.tick` when the slot is
  `GUARD` and no kit fills it. No rite, Saint, Will, machine, ground or stain step runs in weapon grip.
  `onStopUsing` ends the hold and calls `GuardService.lower` for a guard. In open grip the Staff behaves as today,
  and the Primal Morphling tap fires only there.
- [ ] **Y.** `VerbSelection.press`: with `Moveset.focused(player)` it flips the grip, ends any session and syncs.
  Otherwise unchanged. `VerbSelection.choose(verb)` with the Staff sets open grip and the verb.
- [ ] **Tap and accent.** `ClientInputEvents.onLashTap` and `LashTapPacket` require `Moveset.weaponGrip` and go
  through `Moveset.light` / `MovesetDispatcher.light`. The accent path requires weapon grip. A click on a block still
  mines.
- [ ] **Onlookers.** `PacketSyncVerbPresence` carries the grip and the held slot. `VerbPresence` sends them.
- [ ] **Hold hygiene.** A held move ends when `Moveset.weaponGrip` stops being true mid-hold.
- [ ] **Guardrail.** `src/test/java/.../architecture/MovesetGuardrailTest`: the `moveset` package names no registered
  manipulation id; `setKit(` appears only in `ManipulationInit`; only `MovesetDispatcher` and `SculptingDispatcher`
  call `getKit()` outside `Moveset`. Update `SculptingGuardrailTest` for the Staff's new chain.

**Tests (JUnit, `src/test/java/.../common/manipulation/moveset/`):**

- [ ] `MovesetKitTest.heldReturnsOnlyRegisteredSlots`: a kit built with `heavy` only has `held(GUARD)` empty and
  `light()` empty.
- [ ] `MovesetTuningTest.defaultsMatchTheSpec`: `DEFAULT` equals the ten values above.
- [ ] `StaffGripTest.defaultIsWeapon`.

**GameTests (`src/gameTest/.../gametest/MovesetGameTests`, batch and template namespace per `docs/TESTING.md`; write
them, Task 10 runs them):**

- [ ] `heavyRunsTheActiveFamilyInWeaponGrip`: Staff, weapon grip, Glacial Grasp selected and known: a held use opens a
  session whose manipulation is `glacial_grasp`.
- [ ] `heavyFallsBackToPlainBlood`: nothing selected, Blood Lash known: the session's manipulation is `blood_lash`.
- [ ] `weaponGripPoursNothing`: aimed at a blood tank for 40 ticks in weapon grip, the tank's volume is unchanged.
- [ ] `cellHandNeverLashes`: Projection hand, lash selected: no strand session opens and `LashTapPacket`'s handler
  does nothing.
- [ ] `holdEndsWhenStaffLeavesHand`: swap the hotbar slot mid-hold: no session and no hold remain.
- [ ] `yFlipsGripOnlyWithStaff`.

- [ ] **Verify:** `./gradlew.bat compileJava compileTestJava compileGameTestJava`. Expected: BUILD SUCCESSFUL.
- [ ] Write the ledger.

---

## Wave 1 (parallel; no Gradle; new and owned files only)

Every Wave 1 task ends by re-reading its own files against the signatures in Task 1's real, compiled code (not this
plan's copy), then writing its wiring note, lang fragment and ledger.

### Task 2: Guard

**Owns:** `moveset/GuardService`, new `moveset/GuardRules`, `client/render/world/BloodGuardGeometry`, a guard pose
class, `src/test/.../moveset/GuardRulesTest`, `src/gameTest/.../gametest/MovesetGuardGameTests`.

**Consumes:** `MovesetTuning.get()`, `Moveset.weaponGrip`, `Moveset.baseOwner(GUARD)`, `MovesetHolds`,
`HematicRiposteEvents.arm`, `HematicRiposteRules`, `DamageStages`, `BloodAccounting.payUpkeep`.

- [ ] `GuardRules` (pure): `boolean inArc(Vec3 look, Vec3 toAttacker, double arcDegrees)`;
  `float blocked(float amount, double blockShare)`; `double price(float blockedPoints, double mlPerPoint)`.
- [ ] `GuardRulesTest`: `inArc` true at 99 degrees and false at 101 with arc 100; `blocked(10, 0.5) == 5`;
  `price(5, 4.0) == 20.0`.
- [ ] `GuardService.raise`: records the guard in a session map; if `Moveset.knows(player, baseOwner(GUARD))` and
  Riposte is off cooldown, arms the parry window exactly as its cast does, charging nothing now. A landed parry is
  charged Riposte's price through Riposte's own path; an empty window starts its 40-tick miss cooldown.
- [ ] `GuardService.tick`: once a second pays `guardUpkeepMlPerSecond` through `BloodAccounting.payUpkeep` with a new
  `Source` (`moveset_guard`, recurring, reserve protected). Unpaid: the guard drops and the use stops.
- [ ] One defender-stage entry in `DamageStages`: while `guarding`, a direct hit or projectile from inside the arc is
  reduced by `guardBlockShare`, and the blocked points are paid at `guardMlPerPoint`. If that cannot be paid the hit
  lands whole and the guard drops. Area, fall and bypass damage are not blocked.
- [ ] Walking pace while guarding is `guardPace`, on both sides, through the mechanism `VerbChannel.applyMovement`
  uses.
- [ ] `BloodGuardGeometry`: a forearm shield of blood with a named timeline (raise, hold, struck, lower), built on the
  layers of `HematicRiposteGeometry`, rooted on the body. A struck pulse on each blocked hit. Onlookers see it through
  `ClientBridge.onlookerHeldSlot`.
- [ ] GameTests: `guardHalvesAFrontalHit` (a 10-point zombie hit lands as 5 and costs 20 mL);
  `guardIgnoresAHitFromBehind`; `guardDropsWhenBloodRunsShort` (blood at the reserve floor: the hit lands whole and
  `guarding` is false); `raiseOpensTheRiposteWindowWhenKnown`; `noParryWithoutRiposteKnown`;
  `guardClearsOnDeathAndLogout`; `cellHandCannotGuard`.

### Task 3: Movement key

**Owns:** `moveset/MoveService`, new `moveset/MoveRules`, `client/event/MovesetMoveInput`,
`network/capa/harbinger/manips/MovesetMovePacket`, `ClingService`, `ClingClientMotion`, `TendonLineSculpting`,
`TendonLineRules`, `VenousClingSculpting`, `src/test/.../moveset/MoveRulesTest`,
`src/gameTest/.../gametest/MovesetMoveGameTests`.

**Consumes:** `MovesetTuning.get()`, `Moveset.focusedOrForm`, `Moveset.moveOwner(MovePart)`, `Moveset.knows`,
`ClingRules`, `BloodManipulation.tryPerformVerbPulse` (or the cast path each memory already pays through).

- [ ] `MoveRules` (pure): `Vec3 rushVelocity(Vec3 moveInput, Vec3 look, double impulse)` (the input direction, or the
  look flattened when there is no input; y at least 0.1); `enum Latch { NONE, CLING, TENDON }`;
  `Latch latch(boolean touchingFace, boolean aimedSturdyFaceInReach)` (cling wins).
- [ ] `MoveRulesTest`: no input uses the look; input wins over the look; `latch(true, true) == CLING`;
  `latch(false, true) == TENDON`; `latch(false, false) == NONE`.
- [ ] `MovesetMovePacket` (serverbound): `PRESS(direction)`, `LATCH`, `RELEASE`. Guarded by `ServerboundGuards`, paced
  by `ServerboundRateLimiter`, each calling one `MoveService` method.
- [ ] `MoveService.press`: needs `focusedOrForm` and Blood Rush known; off its own `rushCooldownTicks` cooldown (a
  session map); pays `rushMl` through Blood Rush as owner; applies `rushVelocity` so the caster's own client moves.
  While clinging, a press leaps off along the look instead.
- [ ] `MoveService.latch`: decides `MoveRules.latch` on the server from its own checks. `CLING` roots through
  `ClingService` at Venous Cling's price and upkeep. `TENDON` throws and roots a line at the aimed face through the
  Tendon Line's own rules and price, and hauls each tick until `release`. Arriving at a wall while still held becomes
  a cling.
- [ ] `MoveService.release`: drops a tendon. A cling holds until jump, as today.
- [ ] `MovesetMoveInput` (client): a key press sends `PRESS` with the current move input and predicts the rush
  locally; still held `latchDelayTicks` later it sends `LATCH`; key up sends `RELEASE`. With `rushOnPress` false, a
  release inside `latchDelayTicks` is the rush and a longer hold only latches.
- [ ] Venous Cling's Projection Sculpting no longer claims: its start is the latch. The Tendon Line's Sculptings keep
  only the creature lead. Wiring note: the `ManipulationInit` lines to change.
- [ ] Wiring note: the key mapping `key.hemomancy.moveset_move.desc`, default `GLFW_KEY_LEFT_ALT`, and the
  `ClientInputEvents` call.
- [ ] GameTests: `rushCostsTwentyFiveAndCoolsDown` (a second press inside 20 ticks does nothing and costs nothing);
  `rushNeedsBloodRushKnown`; `latchAtAWallClings`; `latchAtAFarFaceHauls` (the player ends nearer the face);
  `haulIntoAWallBecomesACling`; `releaseDropsTheLine`; `shortBloodDropsTheHaul`; `moveStateClearsOnDeathAndLogout`;
  `emptyHandCannotRush`.

### Task 4: Loadout and pins

**Owns:** new `moveset/AuxiliaryPins`, new `network/.../PinAuxiliaryPacket`, `UseManipKeyPacket`,
`client/event/ManipulationChargeInput`, `ManipulationInputRules`, `MnemonicReliquaryScreen`, `MnemonicReliquaryMenu`,
`EquipManipulationPacket`, `ChangeSelectedManipPacket`, `UpdateCurrentManipPacket`, `RadialChooseManipScreen`,
`ManipulationEquipHelper`, `src/test/.../moveset/AuxiliaryPinsTest`, `src/gameTest/.../gametest/MovesetPinGameTests`.

**Consumes:** `AuxiliaryPin`, `IKnownManipulations.getAuxiliaryPins/setAuxiliaryPin`, `BloodManipulation.getKit`.

- [ ] `AuxiliaryPins` (pure where it can be): `enum Role { RING, PIN_ONLY, BASE }`;
  `Role role(BloodManipulation registered)`, checked in this order: `BASE` when it is a `Moveset.baseOwner` or
  `Moveset.moveOwner` (Blood Lash, Hematic Riposte, Blood Rush, Venous Cling, Tendon Line); `RING` when it has a kit
  or any verb Sculpting, or is a Staff weapon form; `PIN_ONLY` otherwise;
  `boolean pinnable(BloodManipulation registered)` (it has something to cast on R: not a memory whose R press only
  refuses, such as Blood Lash and the verbs-only memories, not a Staff weapon form, not a conjured hand);
  `Optional<MemorySlotRef> resolve(IKnownManipulations known, AuxiliaryPin pin)` (empty when the pin is unset or its
  entry is no longer equipped, clearing a stale pin).
- [ ] `AuxiliaryPinsTest`: `hemorrhage` is `PIN_ONLY` and pinnable; `glacial_grasp` is `RING` and pinnable;
  `venous_cling` and `blood_lash` are `BASE` and not pinnable; `blood_rush` and `hematic_riposte` are `BASE` and
  pinnable; a pin whose entry was unequipped resolves empty.
- [ ] `PinAuxiliaryPacket(pinIndex, ref-or-empty)` (serverbound): the ref must be equipped and pinnable; setting a pin
  clears the same ref from any other pin.
- [ ] Equip rules in `EquipManipulationPacket`: a `PIN_ONLY` memory can be equipped only together with a free pin, and
  unequipping it clears its pin. Every equipped entry costs one slot. A `BASE` memory can be equipped only to be
  pinned.
- [ ] `UseManipKeyPacket` carries the pin index; the server casts `AuxiliaryPins.resolve(...)` through the paths the
  selected memory uses today (quick, charged, continuous, passive, Thelemic). It no longer reads the selected memory.
  No Staff is required.
- [ ] `ManipulationChargeInput`: one input state per pin. R and G read sneak at key-down to choose `R`/`SNEAK_R` and
  `G`/`SNEAK_G`. Charge and continuous handling per key as today.
- [ ] The ring: the cycle key and the radial offer only `RING` entries. The radial's centre selects nothing (plain
  blood). Selecting a Staff weapon form still reshapes the Staff.
- [ ] Reliquary screen: each equipped icon shows its pin letter; a click target on an equipped entry cycles its pin
  (none, R, G, sneak R, sneak G). Chrome from `ScreenDrawUtils`.
- [ ] Wiring note: register `useContManip` on G (rename its lang key to an auxiliary name) and the payload.
- [ ] GameTests: `pinnedMemoryCastsWithoutTheStaff`; `sneakPinIsSeparate`; `unequippingClearsThePin`;
  `pinOnlyMemoryCannotBeEquippedWithoutAFreePin`; `cycleSkipsPinOnlyEntries`; `lockedFormPinDoesNothing`.

### Task 5: Open grip

**Owns:** new `client/event/OpenGripInput`, new `network/.../StaffVerbPacket`, one new mixin under `mixin/core/`
(with its line for `hemomancy.mixins.json` in the wiring note), `src/gameTest/.../gametest/MovesetOpenGripGameTests`.

**Consumes:** `Moveset.openGrip`, `IKnownManipulations.setActiveVerb`, `VerbSelection`.

- [ ] `StaffVerbPacket(Verb)` (serverbound, guarded, rate-limited): with `Moveset.openGrip(player)`, sets the active
  verb without touching the selection or conjuring anything. Refused otherwise.
- [ ] `OpenGripInput`: in open grip, right click sends `PROJECT` then uses the Staff as usual. Left click cancels the
  vanilla attack and block breaking, sends `ABSORB`, and starts the same item use; the use is kept alive while the
  attack key is down and released when it comes up. The mixin makes vanilla's "release when the use key is up" check
  treat the held attack key as the use key in this one case.
- [ ] Left click in open grip never mines or strikes.
- [ ] Wiring note: the `ClientInputEvents` calls.
- [ ] GameTests: `staffVerbPacketSetsVerbOnlyInOpenGrip`; `openGripProjectionFeedsATank` (the plain verb still pours);
  `openGripRunsAToolSculpting` (Vital Effusion selected, held on a crop: fed ground);
  `openGripNeverRunsAKitMove` (Glacial Grasp selected, held on a creature: no ice hand session).

### Task 6: Families (Blood Shot, the javelin's recall)

**Owns:** new `animus/BloodShotVolleySculpting`, `animus/BloodShotVolleyRules`, new
`congeatio/CruorJavelinRecallLight`, `src/test/.../animus/BloodShotVolleyRulesTest`,
`src/gameTest/.../gametest/MovesetFamilyGameTests`.

**Consumes:** `VerbSculpting`, `LightStrike`, `KitMove`, `Moveset.knows`, `BloodShotManip`, the registry entries
`blood_shot`, `guided_blood_shot`, `hematic_mortar`, `sanguine_halo`.

- [ ] `BloodShotVolleyRules` (pure): `enum Shot { PLAIN, GUIDED, MORTAR }`;
  `Shot onRelease(int heldTicks, boolean guidedUnlocked, boolean mortarUnlocked)` (`MORTAR` at 40 ticks or more when
  unlocked; else `GUIDED` when unlocked; else `PLAIN`).
- [ ] `BloodShotVolleyRulesTest`: 39 ticks with the Mortar unlocked is not `MORTAR`; 40 is; `GUIDED` needs its form;
  nothing unlocked is `PLAIN`.
- [ ] `BloodShotVolleySculpting`: holds the channel while charging, pays nothing per pulse, and on release casts the
  chosen form through that form's own cast path, so its price, cooldown, Temper and practice are its own. The accent
  raises the Sanguine Halo through its own cast when unlocked. It names its forms only through a small holder set in
  `ManipulationInit`, the way `Sculptings` factories are attached.
- [ ] `CruorJavelinRecallLight implements LightStrike`: `wants` when the crosshair is on the player's own stuck
  javelin; `strike` runs the recall the Absorption Sculpting runs today. Otherwise it declines and the whip taps.
- [ ] Wiring note: the kit lines for `blood_shot` (`HEAVY`) and `cruor_javelin` (`light`) in `ManipulationInit`, and
  removing the javelin's Absorption recall Sculpting.
- [ ] GameTests: `quickReleaseFiresAShot`; `fullChargeLobsTheMortarWhenUnlocked`; `accentRaisesTheHaloWhenUnlocked`;
  `ferricKitFillsHeavyAndGuardFromOneEntry` (Sanguine Magnetism selected with both forms unlocked: a plain hold runs
  the spike run and a sneaking hold raises iron); `ferricKitWithoutFormsFallsBackToPlainBlood`;
  `clickOnOwnJavelinRecallsIt`.

### Task 7: HUD, grip poses and the tuning client

**Owns:** new `client/screen/overlay/MovesetOverlay`, `MovesetHudLayout`, a grip pose class under `client/player/`,
`src/gameTest/.../gametest/MovesetTuningClient`, `MovesetTuningFile`, `gradle/review-clients.gradle`,
`src/test/.../client/screen/overlay/MovesetHudLayoutTest`.

**Consumes:** `Moveset.*`, `MovesetHolds`, `MovesetTuning`, `AuxiliaryPin`, `IKnownManipulations.getAuxiliaryPins`,
the patterns in `LashTuningClient`, `LashTuningFile`, `BloodHudLayout`, `HudBinding`.

- [ ] `MovesetHudLayout` (pure): positions for the family row, the four slot cells, the four pin cells and the grip
  mark, beside the blood HUD, at whole screen pixels.
- [ ] `MovesetHudLayoutTest`: no cell overlaps another or the vessel at GUI scales 2, 3 and 4.
- [ ] `MovesetOverlay`: shown while `Moveset.focusedOrForm`. Weapon grip: the active family's icon and name, what each
  slot does now (the kit move's memory icon, or plain blood's), the pins with a cooldown sweep. Open grip: the two
  verbs in place of the slot row. Uses the blood HUD's binding and palette; textures drawn 1:1.
- [ ] Grip pose: the Staff is held differently in open grip, in both views, through `PlayerAnimationRegistry`.
- [ ] `MovesetTuningFile`: `moveset-tuning.json` in the game directory, polled by modified time, written with the
  defaults when missing, pushed through `MovesetTuning.set`.
- [ ] `MovesetTuningClient`: gated by `hemomancy.movesetTuning`; stages once per world: a floored arena, husks,
  skeletons, two walls and a ledge to zip to; a bonded player with the Staff, the five base memories, Glacial Grasp,
  Blood Shot with its forms, Sanguine Magnetism with its forms and two pins; upkeep refills blood and respawns
  targets. It also answers the review inbox op by taking stills of each slot in both grips, logging
  `MOVESET_REVIEW captured N`, and stopping.
- [ ] The row `movesetTuningClient` in `gradle/review-clients.gradle` (user name 16 characters or fewer).
- [ ] Wiring note: the `GuiLayerRegistrar` layer and the pose's place in `PlayerAnimationRegistry.THIRD_PERSON`.

### Task 8: Teaching text

**Owns:** `src/main/resources/assets/hemomancy/lang/en_us.json`, the Liber page JSON, `CoreLoopLessons`, the brief
files beside the lessons. Edits existing text only; new keys from other tasks arrive through Task 9.

- [ ] Find every player-facing line that teaches selecting a lash or held manipulation and holding Projection, the Y
  key as the verb key, or R as "cast the selected memory": the school Manipulations pages, `strand_forms`,
  `second_strands`, the verbs and Sculpting pages, the Mnemonist's and Hermit's lessons, the lash and held-form
  tooltips (`hemomancy.manipulation.<id>.sculpting.<verb>`), key names.
- [ ] Rewrite each to the spec: weapon grip and its four inputs, the active family, pins on R and G, open grip with
  the two verbs on two buttons, the Staff as the focus. Keep each NPC inside its sheet in `docs/NPC_VOICES.md`. Keep
  the school pages free of mL prices.
- [ ] A number said aloud in a lesson must match `MovesetTuning.DEFAULT`.
- [ ] Ledger: every key changed, old line and new line.

---

## Wave 2 (serial)

### Task 9: Integration and unit tests

- [ ] Apply every wiring note and merge every lang fragment into `en_us.json`.
- [ ] Bump `PacketHandler.PROTOCOL_VERSION` once and rewrite `src/test/resources/network/payload-registry.txt`.
- [ ] `./gradlew.bat compileJava compileTestJava compileGameTestJava` until green. Fix what the parallel tasks got
  wrong against each other; record each fix in the ledger.
- [ ] `./gradlew.bat test`. Fix every failure this work caused: guardrails, allow-lists, the frozen snapshots,
  `source-text-impact-map.csv` (regenerate), tests that drove a lash through the Projection hand. A failure that
  predates this work is listed in the ledger with the evidence (it fails the same way with the moveset files
  reverted in thought, or it is in the known list in `docs/CORE_LOOP.md` "Known test faults"), not fixed.
- [ ] Expected at the end: `./gradlew.bat test` shows no failure caused by this work.

### Task 10: GameTests

- [ ] Move the existing strand, lash and held-manipulation GameTests to the new entry points with one shared fixture
  (a bonded player, the Staff in the main hand, weapon grip).
- [ ] Run the suites that hold the new and moved tests, then `./gradlew.bat runGameTestServer`.
- [ ] A test that fails once and passes on a re-run is a defect: find the cause.
- [ ] Expected: every required test passes, or each remaining failure is shown to predate this work.

### Task 11: Client proof

- [ ] Launch `runMovesetTuningClient` as a review run (the inbox op), get past the Accessibility screen, and collect
  the stills. Look at each: the HUD in both grips, the guard raised and struck, the rush, a cling, a tendon haul, the
  plain whip, one family heavy, the Blood Shot charge.
- [ ] Fix what is visibly wrong (a misplaced HUD cell, a missing pose, a guard drawn off the arm). Re-launch to
  confirm.
- [ ] Run `tools/review/review-onlooker.ps1` if it can stage the moveset with a small change; otherwise record it as
  owed.
- [ ] Ledger: the path of every still and what it shows.

### Task 12: Docs

- [ ] `docs/CORE_LOOP.md`: rule 1 reworded, the rulings table from the spec recorded under "Rulings that bind", a
  history row. `docs/MANIPULATIONS_AND_CASTING.md`: a "The moveset" section, the rulings, "Calls made without the
  user" gathered from every ledger. `docs/HEMOMANCY_REFERENCE.md`: a dated section with the numbers.
  `docs/CORE_LOOP_TEACHING_LEDGER.md`: what is taught where. `docs/CORE_LOOP_PLAYTEST.md`: a sitting for the tuning
  client. `docs/architecture/ARCHITECTURE_STANDARDS.md`: the moveset rule and `MovesetGuardrailTest`.
- [ ] `docs/OPEN_QUESTIONS.md`: a play row for the tuning-client sitting, and one row for each builder call that
  changes play. Nothing open is listed anywhere else.
- [ ] `AGENTS.md`: one bullet for the moveset, in the style of its neighbours, each line checked against the code.
- [ ] `.superpowers/sdd/2026-11-25-blood-moveset/progress.md`: one summary of all ledgers: built, calls, deferred,
  failures that predate the work, proof owed.

### Task 13: Final review (read-only)

- [ ] Read the spec, then the code. Report every spec requirement with no code behind it, every place the code does
  something the spec forbids (a kit move answering a verb, weapon grip pouring blood, a magic number outside
  `MovesetTuning`, a `Component.literal`, a vanilla particle, an unregistered session map), and every Review Focus
  line with no test. Edit nothing.
