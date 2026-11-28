# Blood Moveset, Stage 3 Framework: Implementation Plan

> **For agentic workers:** run by a workflow of Opus 5.5 medium agents, one agent per task. Each agent reads
> `AGENTS.md`, the specs, this plan's header sections and its own task.

**Goal:** The model every school's moveset is built on: school slots, a `MOVE` that can be overlaid, families as one
loadout entry with a chosen variant, weapon forms taking their Temper's guard and movement, the plain block standing
in, and the Reliquary, HUD and radial showing a Temper's moveset.

**Spec:** `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-families-design.md` (the model, the Loom rules, the
Reliquary), on top of the stage 1 and stage 2 specs. The code as it stands is described in
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/progression.md`; read sections 4 to 6 before touching the
Reliquary, the HUD or the moveset package.

## Global constraints

- Every "Global constraints" line of `docs/superpowers/plans/2026-11-25-blood-moveset-stage1.md` applies, with this
  folder: `.superpowers/sdd/2026-11-26-moveset-stage3/framework/` (`wiring/<task>.md`, `lang/<task>.json`,
  `ledger/<task>.md`).
- No commits. One Gradle process at a time. Wave 1 tasks never run Gradle, create new files, edit only files they own,
  and write every other edit as a wiring instruction for Task 4.
- Eight school designs are being written while this is built, and eight school builds follow it. Build the model
  general: the `moveset` package names no manipulation and no Temper-specific rule.
- Stages 1 and 2 ended green (`test` 6,457, `runGameTestServer` 2,114 required). Any failure is this work's.

## Review focus

1. A school move's memory is not known: the slot falls to plain blood, never to nothing (Task 1).
2. The active family changes, or a weapon form is taken, while a school guard or a school movement is running: it ends
   cleanly and the new answer applies on the next press (Task 1).
3. A family's chosen variant is a form that is not unlocked, or was unlocked and is no longer: the family falls back to
   its baseline (Tasks 1, 2).
4. A guard move that claims nothing at the aim: the plain block answers the same press (Task 1).
5. A save with forms equipped one by one under the old rules: each family collapses to one entry, pins survive, slots
   are freed, nothing crashes (Task 2).

---

## Wave 0

### Task 1: The model

Runs alone, with Gradle. Ends with `compileJava compileTestJava compileGameTestJava` green and its JUnit tests passing.

**Produces (final names go in the ledger):**

```java
// common/manipulation/moveset
public interface MoveStrike {
    boolean press(ServerPlayer player, Vec3 direction);  // false: not mine now, the plain rush answers
    boolean hold(ServerPlayer player);                   // at the latch; false: the plain latch answers
    default void tick(ServerPlayer player) {}            // each tick while a hold it took stays held
    default void release(ServerPlayer player) {}
    default void predict(Player player, Vec3 direction) {}  // client side of a press
}
// MovesetKit.Builder gains move(Supplier<? extends MoveStrike>); MovesetKit gains Optional<MoveStrike> move()

// Moveset
public static void registerSchool(<Temper> temper, MovesetSlot slot, BloodManipulation owner); // LIGHT, GUARD, MOVE; only from ManipulationInit
public static Optional<BloodManipulation> schoolOwner(<Temper> temper, MovesetSlot slot);
public static Optional<<Temper>> activeTemper(Player player);  // the active family's primary Temper; a weapon form's while one is out
public static Optional<MoveStrike> move(Player player);        // the active Temper's known school movement
public static String variant(Player player, String baselineId); // the chosen form's id, or the baseline's when none or not unlocked

// IKnownManipulations
String getFamilyVariant(String baselineId);            // "" when none chosen
void setFamilyVariant(String baselineId, String formId);
```

`<Temper>` is the enum `BloodManipulation.getTend()` returns.

- [ ] **School resolution.** `Moveset.light` and `Moveset.held`: the active family's own kit move; else the active
  Temper's school owner's kit move for that slot, when `knows`; else the base. A school owner supplies its move through
  its own kit (`light()`, `held(GUARD)`, `move()`), so registration only points at it.
- [ ] **`MOVE`.** `MoveService.press` and `latch` ask `Moveset.move(player)` first. A `false` answer falls through to
  the plain rush or the plain latch. A hold it took gets `tick` until `release`. Session state clears on the hub.
- [ ] **Role `SCHOOL`** in `AuxiliaryPins`: a memory registered as a school owner whose kit has no `HEAVY`. It takes
  no slot and is never on the ring; it may be equipped only to pin its R cast. A school owner with a `HEAVY` stays
  `RING`.
- [ ] **Weapon forms.** While a Living weapon form is out, `activeTemper` is the form's Temper. The movement key asks
  that Temper's school movement. Sneak and use raises that Temper's school guard only when the form's item has no
  sneak-use of its own (decide from the item classes, and list each form's answer in the ledger).
- [ ] **The plain block stands in (BM-2).** When the guard slot's move claims nothing at the aim, the same hold runs
  `GuardService`'s plain block.
- [ ] **Family variant.** Saved, copied on death, synced to the owner. `Moveset.variant` falls back to the baseline
  when the chosen form is not available.
- [ ] **Registrations for what exists**, so the model is exercised: Flammeus `LIGHT` `searing_lash`; Tenebris `LIGHT`
  `gloam_laceration`; Congeatio `GUARD` `glacial_rampart`; Ferric `GUARD` `ferric_rampart`. The school builds add the
  rest and may change these.
- [ ] **Loom coverage test** (`MovesetLoomCoverageTest`, JUnit over the resources): every base, school and kit owner
  has `data/hemomancy/recipe/memory_weaving/memory_<id>.json`, or is on a list in the test with its reason (the nine
  weapon forms, `conjure_staff`, the two verbs, `thread_ripper`).
- [ ] **Guardrails.** `MovesetGuardrailTest`: `registerSchool(` only in `ManipulationInit`; the `moveset` package
  still names no manipulation.
- [ ] **JUnit:** school resolution order with stand-in kits; `variant` falling back; the `SCHOOL` role.
- [ ] **GameTests (`MovesetSchoolGameTests`; write them, Task 5 runs them):** `schoolLightAnswersWhenAFamilyOfItsTemperIsActive`
  (Crimson Flame active, Searing Lash known and not equipped: the tap is the Searing tap);
  `schoolSlotFallsToPlainBloodWhenUnknown`; `schoolGuardAnswersForAnotherFamilyOfTheTemper` (Glacial Grasp active:
  sneak and hold raises the ice wall); `plainBlockStandsInWhenTheWallClaimsNothing`;
  `schoolMoveEndsWhenTheFamilyChanges` (with a test-only `MoveStrike`); `weaponFormTakesItsTempersMovement`.

---

## Wave 1 (parallel; no Gradle)

### Task 2: The Reliquary

**Owns:** `MnemonicReliquaryScreen`, `MnemonicReliquaryMenu`, `EquipManipulationPacket`, `ManipulationEquipHelper`,
`KnownManipulationUpkeep`, `AuxiliaryPins` (the equip rules only; the `SCHOOL` role is Task 1's), new
`network/capa/harbinger/manips/ChooseFamilyVariantPacket`, new GameTests `MovesetFamilyEntryGameTests`.

- [ ] **A family is one entry.** Equipping any member of a mastery family equips its baseline. A form is equipped on
  its own only together with a pin. Upkeep collapses a save's separately equipped forms into the baseline entry,
  keeping pinned ones as pins.
- [ ] **The fan chooses the variant.** Holding a family icon opens the fan of unlocked forms; releasing on one sends
  `ChooseFamilyVariantPacket(baselineId, formId)` (guarded: known, unlocked, Reliquary open) instead of equipping it.
  The chosen form is marked. Releasing on the baseline clears the choice.
- [ ] **The moveset row.** At the top of each Temper's drawer, three small sockets for the school's `LIGHT`, `GUARD`
  and `MOVE` owners (`Moveset.schoolOwner`; for Animus the base owners). Lit when known; dim otherwise, with a tooltip
  naming the move, its slot and the Degree it is learned at (`ManipulationRankGates.minDegreeFor`). An empty socket
  (no owner registered yet) reads "plain blood".
- [ ] **Drawer order below the row:** families and other ring entries, then pin-only memories, then known tools.
- [ ] **The family tooltip** lists what the entry fills: each slot and gesture with the memory that answers it, lit or
  dim, with the Degree and mastery level of each locked form. It reads the kit and `Moveset`, never a hard-coded list.
- [ ] **A carried family's socket tooltip** shows the whole moveset it gives: its own moves, its Temper's school
  moves, plain blood for the rest.
- [ ] Chrome from `ScreenDrawUtils`; text through lang keys; the drawers still fit at the screen's smallest scale.
- [ ] GameTests: `equippingAFormEquipsItsFamily`; `oldSeparatelyEquippedFormsCollapse`; `aPinnedFormKeepsItsPin`;
  `variantNeedsTheFormUnlocked`; `variantFallsBackWhenTheFormIsLost`.

### Task 3: The HUD, the radial and the review scene

**Owns:** `MovesetOverlay`, `MovesetHudLayout`, `RadialChooseManipScreen`, `MovesetTuningClient`.

- [ ] `MovesetOverlay`'s slot row shows what answers each slot now through `Moveset` (the family's move, the school's,
  or plain blood), and the `MOVE` cell shows the school movement's owner when one answers.
- [ ] The radial's slice tooltip for a family lists the slots it fills and names its Temper.
- [ ] `MovesetTuningClient`: a Mnemonic Reliquary in the scene and review shots of the open screen: one per wall with
  drawers filled (the review player knows a spread of memories across all eight Tempers), a family tooltip, the fan,
  a carried family's socket tooltip. Plus shots of the HUD with a Flammeus, a Congeatio and a Ferric family active.
  Every shot has a floor and waits on client conditions.

---

## Wave 2 (serial)

### Task 4: Integration and unit tests

Apply wiring and lang, bump `PROTOCOL_VERSION` once, rewrite `payload-registry.txt`, compile, `./gradlew.bat test`
green.

### Task 5: GameTests

Make this stage's GameTests real and passing; fix what the family-entry rule broke in older tests; run the suites,
then `./gradlew.bat runGameTestServer`. A flake is a defect.

### Task 6: Client proof

Launch the `movesetTuningClient` review run; read every Reliquary and HUD still; fix what is visibly wrong (a drawer
that overflows, a socket off its place, an unreadable tooltip); re-launch.

### Task 7: Docs, and Task 8: Final review (parallel, no Gradle)

Docs: the model's rules in `MANIPULATIONS_AND_CASTING.md`, `CORE_LOOP.md`, `HEMOMANCY_REFERENCE.md`,
`ARCHITECTURE_STANDARDS.md` and `AGENTS.md`; BM-2 deleted from `docs/OPEN_QUESTIONS.md` (built as recommended, recorded
as a builder's call); builder calls added; `.superpowers/sdd/2026-11-26-moveset-stage3/framework/progress.md`.
Review: read-only, against the spec's model and this plan's review focus. A fix pass follows if it finds spec breaks.
