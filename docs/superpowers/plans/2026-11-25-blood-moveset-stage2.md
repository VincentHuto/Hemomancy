# Blood Moveset, Stage 2 (the target decides): Implementation Plan

> **For agentic workers:** this plan is run by a workflow of Opus 5.5 medium agents (the owner's choice), one agent per
> task. Each agent reads `AGENTS.md`, both specs, this plan's header sections and its own task. Steps use checkbox
> (`- [ ]`) syntax for tracking.

**Goal:** Outside the weapon grip, a held verb is answered by whichever known memory works the thing aimed at, with no
selection; three any-face memories keep a small ring; tool memories take no loadout slot.

**Architecture:** `VerbSculpting` gains a narrowed "unasked" claim. `SculptingDispatcher`'s candidate list, outside the
weapon grip, becomes the selected tool memory's Sculptings, or else every known memory's Sculptings in a registered
order filtered by the unasked claim, by one "receives blood" predicate and by sneak. The tool ring is a second
selection on the same attachment.

**Tech stack:** as stage 1 (Java 21, NeoForge 21.1.251, payloads through `PacketHandler`, JUnit, GameTests, review
clients).

**Spec:** `docs/superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md`, on top of
`docs/superpowers/specs/2026-11-25-blood-moveset-design.md`. Stage 1's handoff is
`.superpowers/sdd/2026-11-25-blood-moveset/progress.md`. Where this plan and the spec disagree, the spec wins and the
disagreement goes in your ledger.

## Global constraints

- Every line of "Global constraints" in `docs/superpowers/plans/2026-11-25-blood-moveset-stage1.md` applies, with this
  stage's folder: wiring notes, lang fragments and ledgers go under
  `.superpowers/sdd/2026-11-25-blood-moveset-stage2/` (`wiring/<task>.md`, `lang/<task>.json`, `ledger/<task>.md`).
- No commits. One Gradle process at a time. Wave 1 tasks never run Gradle, create new files, edit only the files they
  own, and write every other edit as a wiring instruction for Task 7. Only Task 6 and Task 7 edit `en_us.json`.
- `SculptingDispatcher` and the `verb` package name no manipulation. Order and attachment live in `ManipulationInit`.
- An unasked claim must be decidable on both sides from what both sides see.
- Stage 1's rules hold: a kit move never answers a verb; the weapon grip pours nothing.

## Review focus

1. The aim is on a tank, a machine, the Iron Brazier, a ground mark or a Blood Structure frame waiting to be fed, and
   the player knows a memory that would claim that block: the pour feeds the block (Task 1).
2. Sneak goes down or comes up mid-hold: the running session ends cleanly, the other answer takes over on the next
   tick, and no pulse is paid twice (Task 1).
3. A memory that is not known, or a family form that is not unlocked, never answers unasked (Tasks 1, 2, 3).
4. Protected ground: an unasked claim still asks `admits` on every pulse and pays nothing when refused (Tasks 2, 3).
5. A save with tool memories equipped under the old rules: they are put down, their slots are free, a pinned R cast
   keeps its slot and its pin, and nothing crashes (Task 4).

## File map

| Area | Files | Owner |
|---|---|---|
| Dispatch and state | `common/manipulation/verb/` (`VerbSculpting`, `SculptingDispatcher`, new `UnaskedSculptings`, new `ReceivesBlood`), `IKnownManipulations`, `KnownManipulations`, `ManipulationInit`, `VerbPresence`, `LivingStaffItem`, the two cell hand items, `moveset/MoveRules`, `MoveService`, `MovesetTuning` | Task 1 |
| Unasked claims, Projection | `SanguineMendingSculpting`, `PyreticForgeSculpting`, `LodeDrawSculpting`, `LignumMortisSculpting`, `FurnaceVeinsSculpting`, `FlameKindleSculpting`, `VitalEffusionSculpting` | Task 2 |
| Unasked claims, water, creatures, Absorption | `GlacialFreezeSculpting`, `GlacialThawSculpting`, `SynapticLiveSculpting`, `TendonLineSculpting`, `CarrionDrawSculpting`, `ItemDrawSculpting` (Sanguine Magnetism's), `EclipseSnuffSculpting` | Task 3 |
| Rings and loadout | `moveset/AuxiliaryPins`, `EquipManipulationPacket`, `ChangeSelectedManipPacket`, `UpdateCurrentManipPacket`, `RadialChooseManipScreen`, `MnemonicReliquaryScreen`, `MnemonicReliquaryMenu`, `ManipulationEquipHelper`, `KnownManipulationUpkeep`, `SynapticLoadoutActionPacket` | Task 4 |
| Preview and review scene | new `client/screen/overlay/VerbPreviewOverlay`, `VerbPreviewLayout`, `VerbChannelOverlay`, `MovesetOverlay`, `src/gameTest/.../gametest/MovesetTuningClient` | Task 5 |
| Teaching text | `en_us.json`, Liber page JSON, `CoreLoopLessons`, brief files | Task 6 |

---

## Wave 0

### Task 1: Dispatch, the two guards, the tool selection, the tendon's floor rule

Runs alone. Ends with `./gradlew.bat compileJava compileTestJava compileGameTestJava` green and its own JUnit tests
passing. Tasks 7 and 8 own the full suites.

**Produces:**

```java
// VerbSculpting
/** The narrowed claim used when nothing is selected: whether this Sculpting answers {@code target} unasked. */
default boolean answersUnasked(Player player, VerbTarget target) { return false; }

// common/manipulation/verb/UnaskedSculptings
public static void register(Verb verb, BloodManipulation... inOrder);        // only from ManipulationInit
public static List<SculptingDispatcher.Selected> candidates(Player player, Verb verb);  // known and unlocked, in order
public static boolean ringOnly(BloodManipulation registered);   // has a verb Sculpting and is in no registered order

// common/manipulation/verb/ReceivesBlood
public static boolean test(Level level, BlockPos pos, Player player);  // the one predicate; both sides

// SculptingDispatcher
public static boolean poursPlainly(Player player);   // sneaking with no tool memory selected
public static Optional<Claim> preview(Player player, Verb verb);   // what would answer now, for the HUD; both sides

// IKnownManipulations
MemorySlotRef getSelectedToolRef();          // null when nothing is selected
void setSelectedToolRef(MemorySlotRef ref);

// MovesetTuning: one new field at the end
double tendonFloorClearance   // DEFAULT 0.6

// MoveRules
static boolean tendonTakes(Direction face, double faceY, double feetY, double floorClearance);
```

- [ ] **Candidates outside the weapon grip.** `SculptingDispatcher.sculptings(player, verb)`: the selected tool
  memory's Sculptings with their full `claims`, when one is selected and known; otherwise
  `UnaskedSculptings.candidates`, each claiming through `answersUnasked` instead of `claims`. With `poursPlainly`
  the list is empty. A candidate is dropped when its target is a block and `ReceivesBlood.test` is true. A held
  channel already open keeps the channel, as today.
- [ ] **`ReceivesBlood`.** True for everything the plain Projection chain feeds as infrastructure: what
  `StrandSculpting.takesBlood` covers today (move that body here and make `takesBlood` call it), plus a Blood
  Structure frame the structure feed would take and the Condenser. Not true for infusion inputs, water, saplings or
  bare ground. Read `BloodProjectionItem.performProjection` to find each endpoint's own test and reuse it.
- [ ] **Order, in `ManipulationInit`.** `UnaskedSculptings.register(Verb.PROJECT, sanguine_mending, pyretic_forge,
  lode_draw, canopy_mortis, lignum_mortis, worked_lignum, furnace_veins, crimson_flame_conjuration, glacial_grasp,
  synaptic_jolt, vital_effusion, tendon_line)` and `register(Verb.ABSORB, tendon_line, carrion_communion,
  sanguine_magnetism, glacial_grasp, blood_eclipse)`. Vascular Dowsing, Hematic Beacon and Hematic Hewing are in
  neither, so `ringOnly` is true for them.
- [ ] **Sneaking use.** With the Staff in the open grip a sneaking use now starts (after the engram cut-back check).
  Sneak is read every tick, so pressing or releasing it mid-hold changes the answer on the next tick.
- [ ] **Tool selection.** `selectedToolRef` saved, copied on death and synced to the owner. Outside the weapon grip
  the dispatcher reads it and never the weapon ring's selection. `VerbSelection.choose` no longer blanks the weapon
  selection.
- [ ] **Onlookers.** `VerbPresence` sends the memory that is answering (the open session's manipulation) as
  `selected` while one answers, so another client draws the right stream without knowing what the caster knows.
- [ ] **The tendon's floor rule (owner, 2026-11-25).** `MoveRules.tendonTakes`: false when the face points up and
  `faceY <= feetY + floorClearance`; true for every other face. `MoveService.latch` and the client's prediction ask
  it before a tendon is thrown. A cling is unaffected.
- [ ] **Guardrails.** `SculptingGuardrailTest`: `UnaskedSculptings.register(` only in `ManipulationInit`;
  `answersUnasked(` is called only by `SculptingDispatcher` and `UnaskedSculptings`; `ReceivesBlood` is the only
  class that decides what receives blood (`takesBlood` delegates).

**Tests (JUnit):**

- [ ] `MoveRulesTest.tendonIgnoresTheFloorUnderfoot`: `tendonTakes(UP, 64.0, 64.0, 0.6)` false;
  `tendonTakes(UP, 64.6, 64.0, 0.6)` false; `tendonTakes(UP, 65.0, 64.0, 0.6)` true (a ledge);
  `tendonTakes(NORTH, 64.0, 64.0, 0.6)` true (a wall); `tendonTakes(DOWN, 67.0, 64.0, 0.6)` true (a ceiling).
- [ ] `MovesetTuningTest.defaultsMatchTheSpec` updated for the eleventh value.
- [ ] `UnaskedSculptingsTest.ringOnlyIsWhatNoOrderHolds` (with stand-in manipulations).

**GameTests (`MovesetToolGameTests`; write them, Task 8 runs them):**

- [ ] `aTankIsFedEvenWhenAMemoryWouldClaimIt`: Synaptic Jolt known, Projection held on an Iron Brazier: the brazier's
  blood rises and no Synaptic session opens.
- [ ] `sneakPoursPlainly`: Lignum Mortis known, sneaking Projection on an oak log: no rot session.
- [ ] `sneakReleasedMidHoldHandsOver`: the same hold, sneak released: a rot session opens on a later tick, and total
  blood paid equals the sum of the pulses recorded.
- [ ] `unknownMemoryNeverAnswers`.
- [ ] `selectedToolMemoryClaimsByItsFullRule`: Vital Effusion selected claims a grass block; unselected it does not.
- [ ] `sprintHeldOnOpenGroundThrowsNoTendon`; `tendonStillTakesAWallAndALedge`.

- [ ] **Verify:** the compile command, then `./gradlew.bat test --tests "*MoveRulesTest" --tests "*MovesetTuningTest"
  --tests "*UnaskedSculptingsTest" --tests "*SculptingGuardrailTest" --tests "*MovesetGuardrailTest"`.
- [ ] Ledger, with the exact final signatures.

---

## Wave 1 (parallel; no Gradle; new and owned files only)

### Task 2: Unasked claims, Projection

**Owns:** the seven Sculpting classes in the file map, their rules classes, `src/gameTest/.../MovesetUnaskedProjectionGameTests`.

- [ ] Override `answersUnasked` on each, to the spec's table: Mending (a heap with a damaged damageable stack; an
  injured creature it may mend; a worn anvil), Pyretic Forge (a heap with a smeltable item; its recipe blocks), Lode
  Draw, Lignum and its forms, Furnace Veins: each the same as its `claims`. Flame kindling: only when the aimed block
  itself is an unlit campfire, an unlit candle or TNT. Vital Effusion: `claims`, minus ground cover (grass blocks,
  moss, nylium and the like; a new block tag `hemomancy:effusion_needs_selecting`, its JSON written by you, listed in
  the wiring note if a registry needs it).
- [ ] Once claimed unasked, each works exactly as it does selected (kindling still lights neighbours within 2).
- [ ] GameTests, one per row, memory known and nothing selected: `mendingAnswersADamagedTool`,
  `aDamagedIronToolIsMendedNotMelted` (both known), `pyreticSmeltsADrop`, `pyreticFiresItsRecipeBlock`,
  `lodeDrawAnswersOre`, `lignumRotsALog`, `workedLignumNeedsItsForm`, `furnaceVeinsAnswersAFurnace`,
  `kindlingAnswersOnlyTheLightItself` (a stone beside an unlit candle is not claimed), `effusionAnswersACropNotGrass`,
  `lodeDrawUnaskedIsRefusedOnProtectedGround` (nothing paid).

### Task 3: Unasked claims, water, creatures and Absorption

**Owns:** the seven Sculpting classes in the file map, their rules classes, `src/gameTest/.../MovesetUnaskedOtherGameTests`.

- [ ] Override `answersUnasked`: the freeze and the thaw as their `claims`; Synaptic's conductor half on a conductor
  block or water (the dispatcher already drops what receives blood); the Tendon Line's lead on any creature the player
  does not lead, its haul on one they do; Carrion and the item draw as their `claims`; the snuff only when the aimed
  block itself is a lit campfire or candle.
- [ ] GameTests: `waterFreezesBeforeItConducts` (both known), `waterTakesChumWhenSneaking`, `thawAnswersIce`,
  `conductorAnswersIronNotTheBrazier`, `tendonLeadsACreature`, `aCowIsDosedWhenSneaking`, `haulAnswersALedMob`,
  `carrionBeforeMagnetism` (both known, rotten flesh on the ground), `magnetismAnswersOtherDrops`,
  `snuffAnswersOnlyTheLightItself`.

### Task 4: Rings and loadout

**Owns:** the files in the file map, `src/test/.../moveset/AuxiliaryPinsTest`, `src/gameTest/.../MovesetToolRingGameTests`.

**Consumes:** `getSelectedToolRef/setSelectedToolRef`, `UnaskedSculptings.ringOnly`, `Moveset.weaponGrip`.

- [ ] `AuxiliaryPins.Role` no longer reads verb Sculptings: `BASE` as before; `RING` for a kit or a Staff weapon form;
  `PIN_ONLY` when pinnable; else a new `NONE` (a memory with only a tool half: never equipped, takes no slot).
- [ ] Equip rules follow: a `NONE` memory cannot be equipped; `AuxiliaryPins.settle` puts down every equipped `NONE`
  entry and every unpinned `PIN_ONLY` one, freeing the slots; a pinned R cast keeps its slot and pin.
- [ ] The cycle key and the radial act on the ring of the grip in hand. Weapon grip: kits and weapon forms, as now.
  Otherwise: the radial shows every known memory with a verb Sculpting and writes `selectedToolRef`; the cycle key
  steps through the known `ringOnly` memories and then nothing. The radial's centre clears the selection of the ring
  shown. The verb picks on the inner ring stay.
- [ ] The Reliquary no longer offers tool-only memories for equipping; it shows them as known tools (no slot).
- [ ] `AuxiliaryPinsTest`: `lode_draw` and `hematic_hewing` are `NONE`; `pyretic_forge` is `PIN_ONLY`;
  `glacial_grasp` is `RING`.
- [ ] GameTests: `toolOnlyMemoryTakesNoSlot`; `anOldEquippedToolMemoryIsPutDown` (set the equipped list directly,
  run upkeep: the entry is gone and the cap count dropped); `aPinnedRCastKeepsItsSlot`;
  `cycleInOpenGripStepsOnlyRingOnlyMemories`; `weaponRingAndToolRingAreSeparate` (selecting Hewing in the open grip
  leaves the active family untouched).

### Task 5: The preview and the review scene

**Owns:** new `VerbPreviewOverlay`, `VerbPreviewLayout`, `VerbChannelOverlay`, `MovesetOverlay`, `MovesetTuningClient`,
`src/test/.../client/screen/overlay/VerbPreviewLayoutTest`.

**Consumes:** `SculptingDispatcher.preview`, `poursPlainly`, `ReceivesBlood.test`.

- [ ] `VerbPreviewOverlay` (a layer; registration in the wiring note): outside the weapon grip, with a verb tool in
  hand and nothing held, two small marks beside the crosshair, Projection on the right and Absorption on the left
  (the buttons' sides). A memory's icon when `preview` finds one; the plain verb's mark when the aimed block receives
  blood or the plain verb has a creature to draw from; nothing otherwise. In the living HUD's palette, at whole
  pixels, small enough not to cover the aim. Hidden while a channel is held (`VerbChannelOverlay` takes over and
  names the memory that answered).
- [ ] `VerbPreviewLayoutTest`: neither mark overlaps the crosshair's 15 by 15 box at GUI scales 2, 3 and 4.
- [ ] `MovesetOverlay`: in the open grip, show the selected tool memory, or "the target decides" when none.
- [ ] `MovesetTuningClient`: add a tool yard to the scene (a small tree, an ore face, a furnace with something to
  cook, dropped raw iron and a damaged iron pickaxe, a pond, a crop row, a cow, an unlit campfire, a blood tank) and
  review shots of the preview on each, plus one sneaking and one mid-hold. Every shot has a floor and waits on client
  conditions.

### Task 6: Teaching text

**Owns:** `en_us.json` (existing keys only), the Liber page JSON, `CoreLoopLessons`, the brief files.

- [ ] Find every player-facing line that tells the player to select a tool memory and then hold a verb (the school
  Manipulations pages, the Sculpting and verb pages, each tool memory's page and `.sculpting.<verb>` tooltip, the
  lessons of the Hermit, Vicar, Alchemist, Mnemonist, Artificer and Vein-Mason, the Reliquary's equip hints).
- [ ] Rewrite to the spec: known is enough; aim and hold; sneak pours plainly; machines are always fed; the three
  any-face memories are picked on the open grip's ring; tool memories take no slot. Each NPC inside its sheet in
  `docs/NPC_VOICES.md`. No mL prices on school pages.
- [ ] Ledger: every key changed, old line and new line.

---

## Wave 2 (serial)

### Task 7: Integration and unit tests

- [ ] Apply every wiring note, merge every lang fragment, bump `PROTOCOL_VERSION` once if any payload or synced layout
  changed, rewrite `payload-registry.txt`.
- [ ] Compile until green, then `./gradlew.bat test` with no failure caused by this work (guardrails, allow-lists,
  frozen snapshots, the impact map).

### Task 8: GameTests

- [ ] Move the GameTests that select a tool memory and hold a verb to "known, nothing selected, aim and hold", keeping
  one selected-path test per ring-only memory. Run the suites that hold the new and moved tests, then
  `./gradlew.bat runGameTestServer`. A test that fails once and passes on a re-run is a defect.

### Task 9: Client proof

- [ ] Launch the `movesetTuningClient` review run, get past the Accessibility screen, read every new still: the
  preview on each yard target, sneaking, mid-hold, the tool ring's radial, and the sprint-on-open-ground shots (no
  tendon at the floor now). Fix what is visibly wrong and re-launch.

### Task 10: Docs

- [ ] As stage 1's Task 12, for this stage: `CORE_LOOP.md`, `MANIPULATIONS_AND_CASTING.md`, `HEMOMANCY_REFERENCE.md`,
  `CORE_LOOP_TEACHING_LEDGER.md`, `CORE_LOOP_PLAYTEST.md`, `ARCHITECTURE_STANDARDS.md`, `AGENTS.md`, the wiki page.
  In `docs/OPEN_QUESTIONS.md`: delete BM-5 (stage 2 is built) and BM-40 (the floor rule answers it, recorded under
  "Rulings that bind"), add a play row for this stage's sitting and one row per builder call that changes play.
  `.superpowers/sdd/2026-11-25-blood-moveset-stage2/progress.md` summarises every ledger.

### Task 11: Final review (read-only)

- [ ] Spec requirements with no code; code that breaks the spec or `AGENTS.md` (a memory answering unasked on a block
  that receives blood, a kit move answering a verb, a second place deciding what receives blood, `answersUnasked` that
  cannot be decided on the client, a tool-only memory still costing a slot); Review Focus lines with no test.
