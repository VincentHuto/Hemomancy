# The Core Loop

Status (2026-11-14): the 2026-11-09 core loop overhaul is built, all of it in the working tree and uncommitted. Round
one built the twelve tracks (Tracks 0 to 12; the lash spike 12a was a plan and was not built). Round two (packages P1
to P12) made the GameTest suite deterministic, fixed the old-save kick and the first round's known defects, and built
what round one deferred: the second-wave Sculptings, the strand skill line and second-wave strands, the vessel screen and
the brood, fungal strain beds, the field of dark and carried crossings, 16 more firsts, the 40 hidden Liber pages, 21
NPC lessons, seven visual fixes and the onlooker sync. On 2026-11-12 the lash was rebuilt as a tap and a charged whip,
eight held manipulations were rebuilt with mechanics of their own and six lost their held form. On 2026-11-12 and
2026-11-13 the living HUD, the Titration Bandolier, the Sanguine Vigil's model and joined vats were built.
On 2026-11-25 the blood moveset, stage 1, was built (uncommitted): the Living Staff's weapon grip is an always-on
moveset of plain blood that the active family overlays, R casts the selected memory (pins on R and G until 2026-11-27), and the open grip keeps the two
verbs (see "The blood moveset" under "Rulings that bind"). Stage 2 (the target decides) followed the same day: in the
open grip the known memory that works the aimed thing answers the held verb with no selection. On 2026-11-26 the
framework of stage 3 followed, on the owner's standing instruction of that day: a Temper's school moves answer the
slots its family leaves empty, and a family is one loadout entry (see "The blood moveset, stage 3" below). The
same day batches A and B gave all eight Tempers a move of their own in every slot, and the closing pass finished
stage 3: the Reliquary shows each family as it plays, and every move is proven learned at the Loom and the Brazier
at its Degree. On 2026-11-27 the owner moved the moveset out of the Reliquary to a new Working station, the Staff Cradle,
which also takes the Staff's fitting, and corrected it the same day: the Cradle sets the moveset (the active Temper,
that Temper's heavy family, each family's variant) and it changes only there; the Reliquary sets which memories stand
on the radial, the player selects one there or with the cycle key, and R casts it; no pins, no ring, no key bound to
an entry (see "The moveset at the Staff Cradle" under "Rulings that bind"). No core-loop rule changed (the Cradle makes
and keeps no blood). `PROTOCOL_VERSION` is 69 since the weapon forms' `FormFlickPacket` (2026-11-28, which also removed
`BloodVerbKeyPacket`); 68 was the correction's `CradleMovesetPacket` (67 was the first Cradle's
`StaffRingPacket`, removed with `PinAuxiliaryPacket`; 66 before it: the moveset, its review fixes, stage 2's synced tool selection, the leash's
keeper mirrored to trackers, stage 3's family variant and `ChooseFamilyVariantPacket`, the shared hooks'
`MovePressDeclinedPacket`, batch A's new visual forms and batch B's `DeadPledgeSyncPacket` and `GravewalkPacket`). The owner answered the question sheet on 2026-11-13, and the overnight build of 2026-11-14
(packages P03, P04 and P05) built the core-loop answers that waited on nothing. The clear rulings for CL-1 to CL-28 and
CQ-1 to CQ-63 are under "Rulings that bind" below. What still needs an answer, what is ruled but not built and what is
owed in play are in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md). The track files stay in [core_loop/](archive/tracks/core_loop/00-README.md)
until the `AGENTS.md` lines are pasted (CQ-13, CQ-14); the two build logs there hold what each track and package built,
deferred and learned. Start a play session from [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md).

On 2026-12-06 the stain block gave way to ground blood, stage 1 ([GROUND_BLOOD.md](GROUND_BLOOD.md)): blood a
Harbinger's violence spills (hits, kills, hard bleeding, their own wounds and casts) lies as free pools on any surface,
in a synced chunk attachment, and nothing wakes yet. The plain Projection chain still ends in `GroundNetwork.stain`,
which now pours into a pool; the jet, spray, plant and brand kits and the stain run are retired. The core-loop rules
hold: a pool never pays a cost or fills Temper, and its blood is dead (living blood). `PROTOCOL_VERSION` is 79.
The same day stage 2 was built: spilled blood wakes for the Harbinger who spilled it, by their lean toward its Temper
(slight, middle, major), twice a second by chance, with no input; Flammeus is the pilot ladder (crimson flame, jets,
a burst and napalm). Waking is not a cast: woken blood spends and fills no Temper, shifts no Temperament and pays no
kill bounty, and it never gives blood back to Absorption, so the living-blood rule holds. Along the Red is granted at
the first wake, and the Liber gains Ground Blood and Woken Flammeus. `PROTOCOL_VERSION` is 80.
On 2026-12-07 stage 3 gave the other seven Tempers their ladders, so all eight wake (Animus reels and ruptures, Ferric
snaps and crushes, Mortem rots and reopens, Congeatio slides and sets, Ductilis arcs and breaks attacks, Lux lights and
answers shots, Tenebris shades and takes the spiller from an enemy's target). The rules still hold: woken blood is no
cast, spends and fills no Temper, never pays a cost and is never drawn back; a turned Ductilis pool is a conductor and
a turned Tenebris pool is shade only while turned. `PROTOCOL_VERSION` is 81.

## What it is

The overhaul turns blood from a mana bar into a material that lives, moves and answers. Three rules carry it:

1. **Two verbs for the world, a moveset for the fight** (reworded 2026-11-25). Projection pushes blood into the world
   and Absorption pulls it back. They are picked on the radial's inner ring, not selected (there is no verb key since
   2026-11-28); with the Living Staff they are the open
   grip, Projection on the use button and Absorption on the attack button. A memory can carry a **Sculpting**: it
   changes what the held verb does to the thing aimed at. Since stage 2 (2026-11-25) a known memory answers on its own
   when the target is its own (wood, ore, a crop, a drop, a furnace, water, a creature); only three any-face memories are
   selected on the radial, and sneaking pours plainly. Rites, Saints and Wills claim first, then the selected or
   answering Sculpting, then the plain verb; a block that receives blood is never taken unasked. Combat left the verbs: in the Staff's weapon grip four inputs always answer (light strike,
   heavy strike, guard, movement), plain blood fills each slot once its memory is known, and the heavy family chosen
   at the Staff Cradle for the active Temper replaces only the slots it has a move of its own for. The lashes (Blood Lash, Searing Lash, Gloam Laceration)
   are the light and heavy strikes; the eight held mechanics, Blood Binding, Living Land and Blood Shot are heavy
   strikes; the two Ramparts are guards. The weapon grip pours nothing into the world. R casts the one memory selected on
   the radial, with or without the Staff.
2. **Living blood.** Blood is fuel only while something alive holds it. A machine's tank stays fresh for five minutes
   after it was last fed, then clots; a top-up only blends the tank's age. Clot takes room and comes out as Sanguine
   Formations, or Projection and a suture's draw wake it: half of the pour goes to the clot. Gourds, kept creatures,
   living veins and the Gourdvine Tap never clot. A sutured machine drinks from its owner while they are near.
3. **Temper is carried.** Beside Temperament (the permanent profile) each player carries **Temper**, a small pool per
   school, burned by casts and Sculptings, filled by drawing from creatures, kept creatures, Wills, meals, dissolved
   catalysts and, a little, carrying a new school to a new enemy. Running dry is never a refusal: it costs more blood and lands softer. Scars slow the burn. From the third Degree the alignment also reads as a humoral constitution (2026-12-01): a balanced body refills its grown schools to a floor and runs dry more cheaply, an unbalanced one fills and burns its three dominant schools faster and, from a full pool, has a paroxysm that ends in a vent. Since 2026-12-10 a Degree 3 body can lean its alignment a little a day in a Transfusion Chair ([TRANSFUSION.md](TRANSFUSION.md)): it moves grown points toward a donor's Tempers and loses three in ten, but it never fills a Temper pool and never gives blood.

Around them: blood on the ground (pools a Harbinger's violence spills, since 2026-12-06), the ground network (gouges, living veins, basins and gutters, catalyst runs), farming and water
(fed ground, scab drips, planting basins, the cloche, chum), the menagerie (leash, Specimen Vat and joined vats,
sampling costs, unread humors, animal dose, the vessel's screen, the wider Bestiary and the brood; since 2026-12-10 a
kept creature also fills a Vellum Transfusion Sac and a vat-bred Lantern Tick becomes an Engorged Tick, the two donors
of a transfusion), the growing Living
Staff and its mining, Living Land and Venous Cling, the body and the day (food and sleep feed regeneration, meat is
blood) and the world's answer (spilled blood counted per region, raising the Blood Moon, Wills and scavengers). The
living HUD shows it: the vessel, the reserve, the Morphling's jar and, with a Crasis Gauge set to show there, its dial of
vials. Six outpost speakers teach every one of these systems as a lesson in their Conversation box (round two P10).

## Where it lives

| Area | Code | Data and assets | Tests and review |
| --- | --- | --- | --- |
| Verbs and Sculptings | `common/manipulation/verb/` (`SculptingDispatcher`, `SculptingSessions`, `VerbTargeting`, `VerbReach`, `Sculptings`, `CrawlSession`); `BloodManipulation.tryPerformVerbPulse` | `hemomancy.manipulation.<id>.sculpting.<verb>` lang | `SculptingGuardrailTest`, `sculpting_validation`, `verbReviewClient`, `sculptingsReviewClient` |
| Blood moveset (2026-11-25; its pins removed 2026-11-27) | `common/manipulation/moveset/` (`StaffGrip`, `MovesetSlot`, `MovePart`, `MovesetKit`, `Moveset`, `MovesetDispatcher`, `MovesetHolds`, `MovesetTuning`, `GuardService` and `GuardRules`, `MoveService` and `MoveRules`); kits attached with `setKit` in `ManipulationInit`; `animus/BloodShotVolleySculpting`, `congeatio/CruorJavelinLight` (was `CruorJavelinRecallLight`); payloads `MovesetMovePacket`, `StaffVerbPacket`; client `client/event/MovesetMoveInput`, `OpenGripInput`, mixin `MixinOpenGripUse`, `client/screen/overlay/MovesetOverlay` and `MovesetHudLayout`, `client/render/world/BloodGuardGeometry`, poses `BloodGuardPlayerPose` and `StaffGripPose` | `hemomancy.manipulation.<id>.moveset.<slot>` lang; `moveset-tuning.json` in the tuning client's game directory | `MovesetGuardrailTest`, `MovesetKitTest`, `MovesetTuningTest`, `StaffGripTest`, `GuardRulesTest`, `MoveRulesTest`, `BloodShotVolleyRulesTest`, `MovesetHudLayoutTest`; GameTests `Moveset*GameTests` over `MovesetFixtures`; `movesetTuningClient` |
| Blood moveset, stage 2 (2026-11-25; its tool ring removed 2026-11-27) | `common/manipulation/verb/UnaskedSculptings` (the order, registered by `ManipulationInit.registerUnaskedOrders` from `Hemomancy.commonSetup`), `ReceivesBlood` (the one rule for what receives blood), `VerbSculpting.answersUnasked`, `SculptingDispatcher.poursPlainly` / `preview` / `selectedTool` (the one radial selection since 2026-11-27), `UnaskedSculptings.selectedOnly`; client `client/screen/overlay/VerbPreviewOverlay` and `VerbPreviewLayout` (layer `hemomancy:verb_preview`); the floor rule `MoveRules.tendonTakes` | tag `block/effusion_needs_selecting`; `tendonFloorClearance` in `moveset-tuning.json` | `UnaskedSculptingsTest`, `VerbPreviewLayoutTest`, `MoveRulesTest`, `SculptingGuardrailTest`; GameTests `MovesetToolGameTests`, `MovesetUnaskedProjectionGameTests`, `MovesetUnaskedOtherGameTests` (`sculpting_validation`); the tool yard of `movesetTuningClient` (`-PmovesetOnly=yard,radial`) |
| Blood moveset, stage 3 framework (2026-11-26; `AuxiliaryPins` removed 2026-11-27) | `common/manipulation/moveset/` (`SlotResolution`, `MoveStrike`, `FormGuard`, `KeepsItsSneakUse`, `FamilyEntries`, `MovesetPreview`; `Moveset.registerSchool` through the `school(...)` helper in `ManipulationInit`; `ReliquaryPool.Role.SCHOOL`; `GuardService.standIn`); the family variant on `IKnownManipulations`; payload `ChooseFamilyVariantPacket`; client `MnemonicReliquaryScreen`, `MovesetOverlay`, `RadialChooseManipScreen` | `screen.hemomancy.mnemonic_reliquary.*` and `message.hemomancy.moveset.variant.*` lang | `SlotResolutionTest`, `MovesetLoomCoverageTest`, `MovesetGuardrailTest`; GameTests `MovesetSchoolGameTests`, `MovesetFamilyEntryGameTests` (`strand_validation`); `movesetTuningClient -PmovesetOnly=hud-school,radial-weapon,reliquary` |
| Blood moveset at the Staff Cradle (2026-11-27, corrected) | `common/manipulation/moveset/CradleMoveset`, `CradleMovesetRules`, `ReliquaryPool`, `EntryEquip`; `common/manipulation/RadialSelection`, `SelectedCasts`; payload `CradleMovesetPacket`; the Cradle's block, menu and screen (`StaffCradleScreen`, `StaffCradleLayout`); the ring, pins and tool ring (`StaffRing`, `AuxiliaryPin(s)`, `ToolRing`) removed to `removed_assets/2026-11-27-moveset-at-the-cradle/` | `screen.hemomancy.staff_cradle.*`, `screen.hemomancy.radial_choose_manip.*`, `screen.hemomancy.mnemonic_reliquary.*` lang; Liber `the_staff_cradle`, `mnemonic_reliquary` | `CradleMovesetStateTest`, `CradleMovesetRulesTest`, `ReliquaryPoolTest`, `StaffCradleLayoutTest`; GameTests `MovesetCradleGameTests`, `MovesetRadialGameTests`, `StaffCradleGameTests` |
| Strands | `common/manipulation/verb/strand/` (`StrandService`, `StrandSkills`, `LashProfile`, `LashStyle`, `LashTuning`, the lash and brand rule classes; only the lash kit is on a memory, and the jet, spray, plant and brand kits were retired on 2026-12-06); `client/render/world/StrandRenderer`, `StrandSchoolGeometry` | `manipulations/pages/strand_forms`, `second_strands` | `strand_validation`, `strandReviewClient`, `lashTuningClient` |
| Living blood | `common/tile/` (`BlockBloodVolume`, `ReservoirBlood`, `CoagulationRules`, `HeldFormations`, `BloodDrawRights`) | `hemomancy:bottled_at` | `living_blood_validation`, `livingBloodReviewClient` |
| Temper | `common/capability/player/harbinger/temperament/` (`BloodTemper`, `TemperRules`, `TemperCharge`, `TemperCatalysts`) | `data/hemomancy/temper_catalyst/` | `TemperGuardrailTest`, `temper_validation`, `temperReviewClient` |
| Humoral constitution | `common/capability/player/harbinger/temperament/` (`HumoralRules`, `HumoralReading`, `HumoralConstitution`, `HumoralParoxysm`, `HumoralStates`); `client/screen/item/HumoralLabels`, the Scrying Constitution tab; `client/render/world/ParoxysmSurgeGeometry` | `hemomancy:paroxysm` effect, `humoral.paroxysm` sound; Liber `temperament/pages/humoral_constitution` | `HumoralRulesTest`, `HumoralLabelsTest`, `HumoralCueTest`, `SchoolHitStrengthTest`, GameTests `HumoralConstitutionGameTests` |
| Temperament transfusion (2026-12-10, stage 1) | `common/capability/player/harbinger/temperament/TransfusionRules`, `TransfusionService`; `common/effect/AssimilatingEffect`; the chair `TransfusionChairBlock`, `TransfusionChairBlockEntity`, `TransfusionView`, `TransfusionChairMenu`, `TransfusionSeatEntity`, `TransfusionEvents`; donors in `common/item/harbinger/transfusion/`; client `TransfusionChairScreen`, `HumoralCompass`, `TransfusionChairPose`, `TransfusionLineRenderer` | `hemomancy:transfusion_blood`; `recipe/cardinal_rite/working/transfusion_chair.json`; Liber `temperament/pages/transfusion` | `TransfusionRulesTest`, `DonorBloodRulesTest`, `transfusion_validation`, `transfusionReviewClient`; [TRANSFUSION.md](TRANSFUSION.md) |
| Menagerie | `common/entity/menagerie/`, `common/tile/harbinger/menagerie/` (`KeptSpecimen`, `SpecimenVessels`, `VatVigorRules`, joined vats `VatAssembly`; round two: `VesselView`, `BroodRules`, `SpecimenBrood`, `KeptQuirks`), the vessel screen `common/menu/tile/functional/SpecimenVesselMenu` and `client/screen/tile/functional/SpecimenVesselScreen`, `BloodResearch.met` / `recordMet` | tags `entity_type/menagerie_no_brood`, `menagerie_unkeepable`, `menagerie_people`, `menagerie_wills`; Liber `the_brood` | `menagerie_validation`, `BroodRulesTest`, `KeptQuirksTest`, `MenagerieKeepingGuardrailTest`, `menagerieReviewClient`, `vesselReviewClient` |
| Ground network | `common/world/ground/` (with `FurnaceHeat`, `DarkFields`, `DarkFieldRules`), `common/block/harbinger/ground/`; `client/event/UmbralFieldFog`; `compat/jei/GougeCatalystRecipeCategory` | `data/hemomancy/gouge_catalyst/` | `ground_network_validation`, `earthen_vein_travel_validation`, `DarkFieldRulesTest`, `groundNetworkReviewClient`, `jeiReviewClient` |
| Farming and water | `common/world/farm/`, `common/world/chum/`, `BloodFedGrowthEvents`; strain beds in `common/block/harbinger/plant/` (`FungalStrains`, `FungalStrainBlock`, `CatalystCropBlock`), `TaintedHarvestModifier`, hunters in `WorldAnswer.drawHunter` | `loot_modifiers/chum_catch.json`, `tainted_harvest.json`; tags `strain_substrates/*`, `scab_floor`, `chum_hunters`; generator `tools/model_export/fungal_strains.py` | `farming_validation`, `chum_validation`, `daily_loop_validation`, `FungalStrainsTest`, `farmingReviewClient` |
| Staff and mining | `common/item/harbinger/tool/living/`, `common/manipulation/ferric/` | | `staff_mining_validation`, `staffMiningReviewClient` |
| Living Land and cling | `common/manipulation/animus/`, `common/world/livingland/`, `capability/player/harbinger/cling/` | | `living_land_validation`, `cling_validation`, `livingLandReviewClient` |
| Body and the world's answer | `DailyLoopEvents`, `common/world/answer/` | `data/hemomancy/blood_food/` | `daily_loop_validation`, `dailyLoopReviewClient` |
| Second-wave Sculptings | `common/manipulation/{ferric,flammeus,congeatio,mortem}/*Sculpting`, `verb/SweepTrail`, `world/ground/SwitchableLights`, `mixin/core/FurnaceFuelAccessor` | tags `mendable_constructs`, `carrion_remains`, `carrion_blocks` | `SecondSculptingsGameTests` (`sculpting_validation`), `secondSculptingsReviewClient` |
| Teaching | `LiberEntryDefinitions.CORE_LOOP_PAGES` and `OLDER_PAGES`, the "Core loop firsts" in `HarbingerAdvancementGranter`, `LiberKnowledgeHelper.unlockForMemory` / `unlockForUnstained` | 32 core-loop Liber pages (Transfusion the 32nd, 2026-12-10) plus the 40 older pages registered in round two P9, 29 advancements (27 then, the Paroxysm since 2026-12-01, Another's Lean since 2026-12-10) | `CoreLoopTeachingGuardrailTest`, `LiberPageRegistrationGuardrailTest`, `core_loop_validation`, `coreLoopTeachingReviewClient`, `liberPagesReviewClient` |
| NPC lessons | `common/entity/npc/dialogue/CoreLoopLessons` (the table), `CoreLoopLessonDialogue` (the cards), `route/CoreLoopLessonRoutes` (the event's guard) | `hemomancy.<npcKey>.craft.*` lang and briefs; six round-two item inquiries | `CoreLoopLessonsTest`, `CoreLoopLessonGameTests` (`core_loop_validation`), 63 rows in `route-fingerprints.txt`, `lessonReviewClient` |
| Onlookers | `common/manipulation/verb/VerbPresence` sending `PacketSyncVerbPresence`; `common/manipulation/moveset/StaffGripPresence` sending `PacketSyncStaffGrip` (an idle player's grip, since 2026-11-25); `client/data/OnlookerVerbState`; `ClientBridge.onlookerReach`, `onlookerSelection`, `onlookerVerb`, `onlookerGrip`, `onlookerHeldSlot`; `VerbRefusalPacket` and `client/data/VerbRefusalClientState` for the refused-claim mark | `payload-registry.txt` (protocol 49 when this was built, 51 today) | `OnlookerPayloadsTest`, `onlookerReviewClient` and `onlookerObserverClient` through `tools/review/review-onlooker.ps1` |
| Living HUD | `client/screen/overlay/bloodhud/`, `client/screen/overlay/BloodVolumeOverlay`, `BloodHudLayout`, `HudVisibilityRules`; `common/item/harbinger/tool/CrasisGaugeItem`, `CrasisGauges`; `client/render/gauge/` | `textures/gui/blood_hud/`; generators `tools/gui/living_hud_art.py` and `tools/gui/vessel_frame_seats.py`; the Gradle task `exportHudLayouts` | `HudAssemblyTest`, `HudBindingTest`, `HudHeartbeatTest`, `BloodHudLayoutTest`, `HudVisibilityRulesTest`, `temperRackReviewClient` |
| Visual fixes | `TendonLineRenderer`, `PyreticForgeSculpting`, `HematicCleatsModel` with `HematicCleatsLayer`, `LivingStaffRingModel.withRings`, `ReservoirReadout.Link` with `BloodVolumeBarWidget`, `VerbChannelOverlay` | cleats texture from `living_land_sprites.py` | `visualFixesReviewClient` |
| Dev fixtures | `common/command/CoreLoopFixtures` with `TemperPoolSubcommand`, `TankSubcommand`, `VatSubcommand`, `GougeSubcommand` (`/hemo temperpool`, `tank`, `vat`, `gouge`) | `commands.hemomancy.<branch>.*` lang | `HemoCommandTreeTest`, `hemo_command_validation`, `CoreLoopClosingGameTests` |
| Deterministic GameTests | `src/gameTest/java/.../gametest/GameTestIsolation` and the four `gametest/mixin/GameTest*Mixin`, loaded by `src/gameTest/resources/gametest-isolation.mixins.json` through `gradle/game-tests.gradle` | the all-air template `hemomancy:open_room` | [TESTING.md](TESTING.md) "Deterministic GameTests" |

Mechanics and numbers: the dated core-loop sections at the top of [HEMOMANCY_REFERENCE.md](HEMOMANCY_REFERENCE.md).
Lore: [LORE_REFERENCE.md](LORE_REFERENCE.md) §4.1. Rules and guardrails: [ARCHITECTURE_STANDARDS.md](architecture/ARCHITECTURE_STANDARDS.md).
Ledger of every player-facing change and where it is taught: [CORE_LOOP_TEACHING_LEDGER.md](CORE_LOOP_TEACHING_LEDGER.md).

## Rulings that bind

A line that ends "Not built yet." is ruled and waits in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) section 3. A line with
no such ending is how the code stands today. The owner's answers for the core loop are in the chunk files
`owner_answers/01-living-blood-and-containers.md` to `owner_answers/05-verbs-sculpting-and-strands.md`.

- **The blood moveset (owner, 2026-11-25).** The design `superpowers/specs/2026-11-25-blood-moveset-design.md` was
  approved and stage 1 built the same day. The moveset is a plain-blood base kit plus an overlay; the overlay's unit
  is a family, one active at a time, picked by the cycle key and the radial; family forms customise a slot. Projection
  and Absorption stay tools, not part of the arsenal. The Living Staff is the focus: no Staff in hand (or the Staff
  planted in a rite), no moveset, and no moveset before the Staff bond. The input map of the spec's section 2 stands.
  One pool of loadout slots, mix and match. Pins do not change with the active family. Build order: the combat slice,
  then tools (stage 2), then families (stage 3). (Superseded in part by the owner's correction of 2026-11-27, below:
  the active family is chosen at the Staff Cradle, never by the cycle key or the radial, and there are no pins.) The
  rulings it changes:

  | Ruling | Before | Since 2026-11-25 |
  | --- | --- | --- |
  | Core loop rule 1 | Two verbs; a selected memory sculpts the held verb | Two verbs for the world, a moveset for the fight |
  | CL-20 | Held Projection stays a weapon | Reversed. Combat left the verbs |
  | CL-2, RV-29 | Y sets the verb and conjures the hand | With the Staff in the main hand, Y flips the grip. Without it, as before (Y removed 2026-11-28: the inner ring) |
  | CL-22, UN-30 | Left click is the tap, or the accent of what holds the channel | The same, in the weapon grip only. In the open grip it holds Absorption |
  | RV-31 | A short Staff tap calls the Primal Morphling | In the open grip only, and only a use-button tap |
  | CL-1 | R casts the selected memory | R, G and their sneak pair cast pinned memories |
  | CL-23 | Blood Lash is the teaching lash | It is the base kit's strike, and needs the Staff |
  | CL-4 | A claiming Sculpting runs ahead of machines | Holds in the open grip. The weapon grip pours nothing |

  The numbers are in the reference's dated section "The blood moveset, stage 1"; the calls the builders made are in
  [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Calls made without the user" and, one row each, in
  [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) (BM rows).
- **The blood moveset, stage 2: the target decides (owner, 2026-11-25).** The design
  `superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md` was approved and built the same day. The owner
  decided two things: unambiguous targets (wood, ore, crops, dropped items, furnaces, water, creatures) answer on their
  own, and a small ring is kept only for the memories that act on any block face (Vascular Dowsing, Hematic Beacon,
  Hematic Hewing). Outside the weapon grip each tick asks rites, Saints and Wills, then the memory selected on the tool
  ring by its full rule, then every known memory that answers unasked in a fixed order, then the plain verb. A block
  that receives blood is never taken unasked, and sneaking with nothing selected pours plainly. (The small ring was
  folded into the one radial selection by the owner's correction of 2026-11-27, below.) The rulings it changes:

  | Ruling | Before | Since stage 2 |
  | --- | --- | --- |
  | Core loop rule 1 | A selected memory sculpts the held verb | A known memory answers its own target unasked; a selection overrides |
  | CL-2 | A verb pick puts the selected memory down | It clears the tool ring's selection and leaves the weapon family |
  | CL-4 | A claiming Sculpting runs ahead of machines | Only a selected one. Unasked, a block that receives blood is always fed |
  | Stage 1 pins | A memory with a verb Sculpting sits on the ring | A tool memory takes no slot; one with an R cast is carried only pinned |

  The same day the owner ruled one stage 1 change, built with this stage: **the movement key's tendon ignores the floor
  underfoot** (BM-40). An upward face no higher than `tendonFloorClearance` (0.6) above the feet is floor the player
  could run on, and the latch never throws a tendon at it; walls, ledges above the feet and ceilings still take it, and
  the cling is unaffected (`MoveRules.tendonTakes`, asked by `MoveService`). A sprinting player on the shared Left
  Control key is no longer thrown a line at the ground ahead. The numbers are in the reference's dated section "The
  blood moveset, stage 2"; the builders' calls are BM-41 to BM-51 in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md).
- **The blood moveset, stage 3 (owner's instruction, 2026-11-26).** The owner asked for stage 3 to run on until all
  eight Tempers have complete movesets, shown properly in the Mnemonic Reliquary, with every move still learned at the
  Somatic Loom at its Degree; there is no approval gate per school, so the design's calls are builder's calls. The
  framework was built the same day (`superpowers/specs/2026-11-26-blood-moveset-stage3-families-design.md`; the model
  in [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "School moves and families"). A slot asks the active
  family, then its Temper's school move once known, then plain blood; a school move takes no slot; the movement key can
  be overlaid by a school; a weapon form takes its Temper's guard and movement; the plain block stands in for a guard
  that claims nothing (BM-2, built as recommended); a family is one loadout entry and answers with the form chosen in
  the Reliquary's fan (since 2026-11-27 no loadout entry: the heavy family and its variant are chosen at the Staff
  Cradle). A slot still wakes only when its memory is known, and a form only when unlocked, so the Loom and
  the Brazier stay the only way in. Nothing here pours blood into the world or makes Temper refuse. It changes one
  line of the stage 1 ruling above:

  | Ruling | Before | Since 2026-11-26 |
  | --- | --- | --- |
  | Stage 1: family forms customise a slot | A form could be equipped as its own ring entry | A family is one entry; a form answers through the chosen variant, and is carried alone only to pin its R cast |

  The numbers are in the reference's dated section "The blood moveset, stage 3: the framework"; the builders' calls
  are BM-53 to BM-60 in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md). Batch A followed the same day (Animus, Flammeus,
  Congeatio, Ferric; [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Batch A"): every slot of the four
  schools has a move of its own and four memories were added, each learned at the Loom and the Brazier at its rank's
  Degree. The three rules hold: every new move pays its owner on the pulse path and never refuses for want of Temper;
  the Hematic Slab's soak is a guard's price paid through its own reserve-protected source with no Temper, as the plain
  block's is; the ice and blades it places are the caster's block edits and melt or expire; nothing stores blood.
  Its calls are BM-62 to BM-85, its sittings PR-34 to PR-37. Batch B followed (Ductilis, Lux, Mortem, Tenebris;
  [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Batch B"), so every Temper now has a move of its own in
  all four slots: four more memories, Radiant Wake re-ranked to Summa so Lux's movement is learnable at the third
  Degree, and White Verdict, Exsanguinate and Eclipse Well made forms of their families. The three rules hold: every
  move pays its owner on the pulse path or, like the plain block and the lash tap, through its own reserve-protected
  source with no Temper (the arc tap, the glint, the sheath's points), and none refuses for want of Temper; the pledge
  defers harm to the caster's own body and makes no blood; the walk places and breaks nothing. Its calls are BM-96 to
  BM-115, its questions BM-89 and BM-90 (built to their recommendations in the closing pass), its sittings PR-38 to
  PR-41. The closing pass the same day changed no rule: the Reliquary lists each family's gestures and the fan
  chooses only a variant the play code reads; `MovesetUnlockGameTests` and `MovesetLoomCoverageTest` prove every
  moveset owner is woven at a Loom that opens by its Degree and wakes only once known; the plain tap lays Pressure
  only under Animus or nothing (BM-117). The whole map is [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md)
  "Every Temper's moveset"; its calls are BM-116 to BM-123, its sitting PR-33 (sitting 25).
- **CL-28 (2026-11-09):** the eight kinds are Tempers, a player's permanent profile is their Temperament, and the
  spendable pool is Temper. Pool and profile stay distinct in code and prose.
- **The moveset at the Staff Cradle, the radial for R (owner, 2026-11-27).** The first Staff Cradle (same day) carried
  families on a ring and left the Reliquary to pin memories to keys. The owner corrected it
  (`superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md`): "the Staff Cradle sets what the Staff does by
  default", the moveset chosen by Temper with the unlocked variations tweaked there (Blood Needle against Blood Needle
  Fan); "the Reliquary sets the manipulations usable by selecting them in the radial and tapping R"; "the radial menu
  shouldn't be tied to any keys, it should be one selected manipulation the player has to select between and then cast
  with R"; and the moveset changes only at the Cradle ("Cradle only. The Staff keeps one moveset until you go back and
  change it"). Built the same day: `CradleMoveset` (the active Temper, each Temper's heavy family), `ReliquaryPool`,
  `RadialSelection`, `SelectedCasts`; the ring, the four pins, the tool ring and the G cast removed. The three rules
  hold: it makes and keeps no blood, the two verbs and their claim order are unchanged, and Temper still never refuses.
  The rulings it changes:

  | Ruling | Before | Since the correction |
  | --- | --- | --- |
  | CL-1 | R, G and their sneak pair cast pinned memories | R casts the one memory selected on the radial |
  | CL-2 | A verb pick clears the tool ring's selection | A verb pick puts the one selection down |
  | Stage 1, the active family | Chosen on the radial or with the cycle key | Chosen at the Staff Cradle, per Temper; the radial never changes it |
  | Stage 2, the tool ring | Its own selection for the open grip | The one radial selection is the open grip's tool when it has a verb Sculpting |
  | Stage 3, a form carried alone | Only to pin its R cast | Equipped at the Reliquary for its R cast, selected on the radial |
  | The first Staff Cradle (same day) | Carries the Staff's ring of families, with its own count | Sets the Temper, each Temper's heavy family and each family's variant; no ring, no count |

  The numbers are in the reference's dated section "The moveset at the Staff Cradle, the radial for R"; the builders'
  calls are in `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/` and, where they change play, in
  [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md).
- **Weapon forms in the moveset, grips on the radial (owner, 2026-11-28).** The design
  `superpowers/specs/2026-11-28-weapon-forms-in-the-moveset-design.md` was approved and built the same day. A weapon form
  is the Temper's weapon: a second stance of the Temper set at the Staff Cradle. G flicks the active Temper's form out
  of the held Staff and back (`FormFlick`, `FormFlickPacket`, numbers in `FormFlickRules`): out costs 20 mL and 1 Temper
  of the school (Weapons Master 4 mL less a level to 4 mL, the fifth ring 2 mL less to 2 mL; dry it is dearer, never
  refused), back is free, and a 10-tick lockout separates any two flicks. While a form is out its light and heavy are the
  weapon's own, guard and movement stay the school's, and the Cradle's heavy family steps aside until the flick back.
  Each form's heavy has a finisher that spends its Temper's state on the body it reaches (Blade rupture, Torch flare,
  Flail shatter, Axe needle rip, Crossbow chain along Disrupted bodies, Spear lunge through Illuminated bodies, Sickle
  drain, Claws blindside critical). Mortem's form stays the Sickle, Vesper's reward at Degree 7 to 8 (the owner: "to feel
  special", "a bit of fun mystery"); until then the HUD says a Mortem moveset has no form yet and never names it. Forms
  left the radial and the Reliquary (known, never equipped); the 250 mL hot swap and R toggling a form are gone. The verb
  key (Y) is removed: the radial's inner ring sets the grip and the cell hands. The Living Pickaxe is retired (Ferric's
  form is the Axe) and Hematic Hewing moved to Mediocritas (Degree 1). The three rules hold: the flick pays through
  `BloodAccounting` and `TemperCharge` and never refuses, the finishers pour and keep no blood, and the two verbs and
  their claim order are unchanged. The rulings it changes:

  | Ruling | Before | Since 2026-11-28 |
  | --- | --- | --- |
  | CL-2, RV-29 | Y sets the verb and conjures the hand; with the Staff, Y flips the grip | No verb key. An inner-ring verb opens the Staff's grip, the Staff's slice takes the weapon grip and then dismisses it; without the Staff a verb conjures its hand, the other verb turns it, the same verb lets it go |
  | Stage 3, a form carried alone | Equipped at the Reliquary for its R cast, selected on the radial; R puts it on for 250 mL | Known, never equipped; G flicks the Cradle Temper's form for 20 mL and 1 Temper |
  | The active Temper with a form out | The form's own Temper | Always the Cradle's; the heavy family steps aside while a form is out |
  | Track 8, the pickaxe form | Learned with the bond; digs stone and ore | Retired; Hematic Hewing is a Degree 1 memory |
  | CB-25, the hot swap | A swap into a form costs 250 mL (Weapons Master and the fifth ring lower it) and burns 1 Temper | The flick: 20 mL and 1 Temper out, back free; Weapons Master and the fifth ring lower the flick; the Temper rule kept |

  The builders' calls are in `.superpowers/sdd/2026-11-28-weapon-forms/ledger/` and, where they change play, in
  [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md).
- **CL-2 (2026-11-10; its verb key superseded 2026-11-28):** the verb is player state set by the verb key (Y), and Projection and Absorption are also verb
  picks on the radial's inner ring, drawn with their hand item icons. A pick sends `BloodVerbChoicePacket` and
  `VerbSelection.choose` sets the active verb, puts the selected memory down (the plain verb) and conjures the hand if the main hand
  is empty. The verbs are never equipped, so the cycle key steps past them (round two P3, task J). With the Staff in
  the main hand Y flips the grip since 2026-11-25, and a verb pick sets the open grip (the blood moveset, above). Since
  stage 2 a verb pick clears the tool ring's selection instead of the memory, and the weapon family stays. Since
  2026-11-27 there is one selection again: a verb pick puts it down, and the moveset is the Cradle's.
  Since 2026-11-28 there is no verb key: the inner ring alone sets the verb, the Staff's grip and the cell hands (the
  weapon forms ruling, above).
- **Held manipulations (2026-11-12):** a held manipulation is not bound to the five strand forms, and none may be a
  recolour of another. Each has its own mechanic. The same day the owner ruled the lash a left-click tap and a charged,
  flicked whip with a capped view, and approved the eight rebuilds. The detail is in
  [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md). (This ruling has no CL id yet; CL-29 is planned for it,
  UN-60.)
- **SS-9 (2026-11-24, a builder's default the owner has not reviewed):** a sixth Temper source. A direct school hit on a
  different enemy with a different school than the caster's last, within 100 ticks, fills 2 Temper of the new school,
  once in 20 ticks and once an attack root (`TemperCharge.fillFromSwitch`, from `SchoolSwitches`). The owner asked for a
  lesser reward "in efficiency or bonus stacks" for changing status between targets, so that a fast kill is not
  punished; a fill was chosen over a discount. It keeps the three rules: it makes no blood, and Temper still never
  refuses. Built 2026-11-24.
- **CL-9, CL-10, CL-11 (2026-11-13):** the pool is Temper; one Temper rule for R casts and Sculptings, never refused;
  death keeps half. Kept as built. The Temper numbers ruled the same day (LP-13, CB-19, CB-25, CQ-16) are in
  [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md).
- **RV-28 (2026-11-13):** round one's prices stay as first values and are tuned in play.
- **Verbs, Sculptings and strands (2026-11-13):**
  - **CL-1:** R stays for combat casts. A memory with a Sculpting keeps its R cast. Changed 2026-11-25: R, G and the
    sneak pair cast pinned memories, not the selection (the blood moveset, above). Changed back 2026-11-27: R casts
    the one memory selected on the radial; no pins.
  - **CN-1:** the cycle key keeps skipping the two verbs.
  - **CL-3:** "Shaping" is renamed "Sculpting", mod-wide. Built 2026-11-14 (B01): class names, ids, lang keys, the
    recipe field, the blood source id, the GameTest batch, the Gradle rows, the Liber page ids and the lesson ids all
    follow. No registry id or payload changed. Dated logs, audits, the archive, track files and plans keep the old word.
  - **NQ-05-1, NQ-05-2 (2026-11-13):** the noun is "a Sculpting" (plural "Sculptings"), the verb "sculpts", and the
    first-pulse advancement is "Sculpted" (`hemomancy:hemomancy/sculpted`). "Shape" stays where it means geometry or a
    summon's body.
  - **NQ-05-3 to NQ-05-6 (accepted 2026-11-14):** code names follow (`VerbSculpting`, `SculptingDispatcher`,
    `SculptingGuardrailTest` and the rest); "narrow", "main", "claiming" and "held" keep their words; every id follows;
    only live docs are rewritten.
  - **CL-4:** a claiming Sculpting runs ahead of machines and reservoirs. A block that takes blood is never claimed by a
    lash or the dome. Since 2026-11-25 this holds in the open grip; the weapon grip pours nothing. Since stage 2 it
    holds only for a memory selected on the tool ring (the radial since 2026-11-27): a memory answering unasked never takes a block that receives
    blood (`ReceivesBlood`), and the lash's own rule is that same predicate.
  - **CL-20:** held Projection stays a weapon. Reversed 2026-11-25: combat left the verbs (the blood moveset, above).
  - **CL-21:** converted memories keep their R cast through the first play pass. The owner decides after that.
  - **CL-22:** left click snaps a strand, as built. (Since 2026-11-12 the same button is also the lash's tap and the
    accent of a held manipulation; recording the ruling in that wider form is UN-30.) Since 2026-11-25 in the weapon grip
    only.
  - **CL-23:** Blood Lash is the first strand, the teaching lash. Since 2026-11-25 it is the base kit's light and heavy
    strike, and needs the Staff.
  - **CL-24:** Absorption damage names the drawer. A kill by draw pays no kill blood and no bounty.
  - **CL-26:** one Absorption rider table keyed by school state (`AbsorptionRiders`).
  - **CL-27:** the off-hand Second Strand stays. What it does is an open question (CQ-22).
  - **CQ-21:** Whipcrack and Deep Brand stay at D5 and Second Strand at D6.
  - **CQ-24:** Blood Binding brands every creature it holds.
  - **CN-13:** protection is asked again on every pulse of a held Sculpting. Built 2026-11-14.
  - **CN-14:** Hematic Hewing checks only the struck block in `admits`; later cells are checked as they break.
  - **CQ-19:** Glacial Grasp's R cast leaves water when its Frozen Cruor melts. Built 2026-11-14 for the player's cast.
  - **CQ-41:** a hung field of dark hides only its caster. Built 2026-11-14.
  - **FX-9:** other players see the Tendon Line cord (built in round two P11).
  - **The kept rows** RV-29 to RV-36, RV-40, RV-49 to RV-56, RV-68, RV-69 and RV-75 (the verb key, one reach, the
    Staff tap, the Sculpting homes, the second-wave Sculptings' numbers, the field of dark's numbers) stay as built, but
    RV-29 (the verb key) and RV-35's pickaxe were superseded on 2026-11-28. They
    are recorded one by one in [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md).
- **Staff, Living Land and cling (2026-11-13):**
  - **CL-16:** the Living Staff digs at stone tier at the bond, iron at ring 2, diamond at ring 4.
  - **CL-17:** Living Land is Animus first, Ferric second.
  - **CN-4:** Living Land is a power of its own, a held channel, not a plant strand.
  - **CQ-8:** the Talaromyces vein pays 6 to 12 mL per extra ore, and Staff rings count only blood spent or drawn from
    creatures. The ring half is built (a tank round trip grows no ring). The vein price is not built yet.
  - **CB-20:** Hematic Hewing costs 2 mL per hardness point. Not built yet.
  - **CB-21:** Hematic Cleats halve the cling upkeep: a wall 2 mL a second, a ceiling 3. Built 2026-11-14.
  - **CN-10:** Hematic Cleats become a fitting the Hematic Armature puts on any Hemomancy boots the player wears,
    toggled from the radial. Built 2026-11-15 (`CleatsFitting`, `ToggleCleatsPacket`, `HematicCleatsLayer`).
  - **NQ-05-7 A (2026-11-14):** the player puts a Hematic Cleats item in an Armature bowl. It is crafted from 2 scrap,
    4 bone and a Sinew Cord without boots, and is no longer wearable. Built 2026-11-15.
  - **NQ-05-11 A (2026-11-14):** fitting needs only the base Armature, no new Degree gate, and the blood of a hematic
    iron upgrade (250 mL). It gives no armor-upgrade practice toward the Consecration kits. Built 2026-11-15.
  - **NQ-05-8 (2026-11-14):** the fitting is the `hemomancy:cleats` data component on the boots. It survives repair, is
    carried across the Armature's lineage upgrades and cannot be removed. Built 2026-11-15.
  - **NQ-05-9 (2026-11-14):** the item tag `hemomancy:takes_cleats` names the nine blood-side boots, Silent Archon's
    among them. Unstained boots are left out. Built 2026-11-15.
  - **NQ-05-10 (2026-11-14):** off means no discount, no faster crawl and no spurs drawn. The state is saved on the
    boots. One new serverbound payload, `ToggleCleatsPacket` (protocol 50 to 51). Built 2026-11-15.
  - **NQ-05-12 (2026-11-14):** the worn look is spurs and studs drawn over each boot's own model, in the cleats' iron,
    sinew and bone. No copper. The whole-boot model is gone. Built 2026-11-15.
- **Living blood (2026-11-13):**
  - **CL-5:** a tank stays fresh 5 minutes after it was fed, then 10% of what is fresh clots each minute, and none is
    fresh an hour after feeding. Kept as built.
  - **CQ-6, LP-3:** clot takes room in a tank, and while a tank holds clot 50% (a config value) of blood projected in
    goes to reviving the clot (built 2026-11-15, see NQ-01-2).
  - **LP-4:** sutured buffers follow the same clot-revive rule, with a cheaper revive so suturing is worth it (built
    2026-11-15, see NQ-01-7).
  - **CL-6:** Flask and Jug clot and Blood Rock does not; all three give less and less when several are used quickly
    (built 2026-11-15, see NQ-01-9).
  - **CL-7:** with its owner offline, dead or out of reach, a sutured machine stalls and its buffer clots. Kept as
    built.
  - **CN-9:** a bloodline member may stand in for an offline owner at a sutured machine (built 2026-11-15, see
    NQ-01-16).
  - **CL-8:** only the owner and their bloodline may draw from a placed machine or vat; others only behind
    `bloodline.foreignReservoirDraw` (off). Kept as built. A backlash on a stranger's draw is a possible later feature,
    not now.
  - **CQ-3:** a scab spike drips only from tanks its placer may draw (built 2026-11-15, see NQ-01-15).
  - **CQ-4:** only the owner and bloodline may empty, pick up or fill a specimen vessel (built 2026-11-15).
  - **RV-47:** a Condenser made by a drip takes the tank owner's crystallization while that owner is online, and 0
    otherwise. Kept as built.
  - **LP-1:** no recipe makes a Sanguine Formation. The shapeless craft and the Blood Stained Stone distillation are
    removed (built 2026-11-14). The gourd fill recipes were left as they are.
  - **LP-5:** Hematic Iron Scrap distils to 1 powder (built 2026-11-14).
  - **LP-8:** a bleeding mob sheds a Formation on 0.02% of its ticks (built 2026-11-14).
  - **LP-15:** coal and charcoal give 1 Flammeus Temper each (built 2026-11-14).
  - **FX-1, CN-12:** only the worn gourd grows, feeds its wearer or gives regeneration; a carried gourd does neither
    (built 2026-11-14).
  - **FX-2:** every Flask and Jug is stamped `bottled_at` when it is made: loot, gifts and the machine slot (built
    2026-11-14).
  - **FX-3:** nothing to do. The Mycelial Lantern spends its own tank, not a player's blood.
  - **CQ-5:** the bone meal and flint brazier recipes need a Sculpting (built 2026-11-15, see NQ-01-12).
  - **CB-18:** the brazier's ice chain is 4:1; the other brazier yields and Pyretic Forge's 15 mL smelting stay (built
    2026-11-15, see NQ-01-13).
  - **CB-13:** a Lantern enzyme costs 150 mL (answered 2026-11-14, built 2026-11-15).
  - **CB-14:** rendering stays free: 25% for blaze powder, scrap, packed ice and spider eye; 10% for bone, charcoal,
    coal, glowstone dust, ink sac and rotten flesh (answered 2026-11-14, built 2026-11-15).
  - **CB-16:** a tincture jug costs 4,000 mL for 6 doses (built 2026-11-14).
  - **CB-17:** `memory_blood_rush` costs 100 mL and 2 enzymes (built 2026-11-15, see NQ-01-18).
  - **CB-28:** the recipes that spend Formations are rebalanced now that none are free (built 2026-11-15). Six crafts
    changed: a blank Hematic Memory takes four Blood Stained Stones and a Neurotic Enzyme (8 Formations in all to 4);
    the Charm of Vascularium, Morphling Jar, Sanguine Conduit and Self-Reflection Mirror take 2 Formations (from 4);
    the Vitality Chalice takes 2 (from 3). Tinctures, gourd fills, grafts, Blood Structures, rites and Working crafts
    and the other crafts keep their counts. The sheet lists each recipe's old and new count
    (`owner_answers/01-T11-formation-price-sheet.csv`).
  - **NQ-01-20:** one Formation is worth 150 mL at D1 to D2 and 100 mL from D3, the Condenser's own prices (answered
    2026-11-14, built 2026-11-15).
  - **NQ-01-1, LP-2:** the gourd fill stays at 4 Formations for 200 mL, a loss on purpose (accepted 2026-11-14, kept by
    the Formation pass 2026-11-15).
- **Living blood (2026-11-14 answers and defaults, built 2026-11-15):**
  - **NQ-01-9:** repeated Rock, Flask and Jug drinks give 100, 80, 60, 40, then 25%, read from the Blood Drunkenness
    level the drinker already has. Three minutes without a drink resets it. The lost share is gone; a clotted share
    still breaks out as whole Formations.
  - **NQ-01-10:** Blood Drunkenness is that counter and keeps its +15% cast cost a level.
  - **NQ-01-11:** a suture draws only from the worn gourd. A carried gourd still pours in a machine slot, fills at the
    Gourdvine Tap and takes the crafting refill.
  - **NQ-01-12:** bone meal needs Vital Effusion selected, flint Pyretic Forge. Every brazier transmutation now names a
    Sculpting.
  - **NQ-01-13:** packed ice takes the bowl's ice and 3 more ice in the off hand, blue ice the bowl's packed ice and 3
    more packed ice; all are spent on completion and the blood stays 30 and 60 mL. A recipe field `catalyst_count` says
    how many.
  - **NQ-01-14:** Morphic Nectar turns 1 Hematic Iron Scrap into 1 powder.
  - **NQ-01-15:** a hanging spike's placer is kept in a chunk attachment keyed by the spike's root. A spike with no
    placer drips only from tanks nobody owns. A block added below a spike keeps its first placer.
  - **NQ-01-16:** the stand-in works only while the owner is offline: kin within 16 blocks of the machine, alive, D3 or
    higher, blood awake, paying from their own blood above the 50% floor. The Gauge and the bar say kin is feeding it.
  - **NQ-01-18:** `memory_blood_rush` costs Animus 1 and Flammeus 1.
  - **NQ-01-19:** breaking a stranger's specimen vessel stays possible.
  - **NQ-01-2 (answered 2026-11-14, built 2026-11-15):** while a tank holds clot, half of each pour goes to reviving
    it. Each mL of that half is used up and wakes 2 mL of clot. Server config `living_blood.clotReviveShare` (0.5) and
    `living_blood.clotReviveYield` (2.0). What does not fit as fresh blood also goes to the clot, so a pour is never
    charged for blood the tank cannot use.
  - **NQ-01-3:** a top-up no longer makes the whole tank fresh. The tank's age blends by volume.
  - **NQ-01-4:** only Projection and the suture's draw revive clot. Flask and gourd pours, gutters and couriers add
    fresh blood into free room. The Condenser never revives.
  - **NQ-01-5:** a Blood Thrall's delivery keeps the age of the tank it came from and does not revive. The thrall saves
    that age with its load.
  - **NQ-01-6:** a station held by an upgrade rite pauses its clot clock. It comes out as old as it went in.
  - **NQ-01-7 (answered 2026-11-14, built 2026-11-15):** a sutured buffer clots like any tank; the free keep-fresh near
    the owner is gone. The suture revives the clot from the owner's blood at 4 mL of clot per mL, server config
    `living_blood.suturedClotReviveYield` (4.0). An idle 600 mL buffer costs its owner about 15 mL a minute. The
    working reserve counts clot, so a buffer whose clot fills its room still asks.
  - **NQ-01-8:** a tank with no free room takes a pour and spends all of it on reviving.
  - **FX-2 (stacking, ingredient):** the `bottled_at` stamp is rounded down to the minute. The Alembic distils a Flask
    into vials by its fresh share (2 vials fresh, 1 half clotted, none clotted). Covenant Mantle and Morphic Tonic take a
    Flask or Jug as built.
- **Feed runs (CB-24, 2026-11-13):** a feeding run grows each crop beside it one stage every 30 s, once per crop however
  many feeding cells touch it.
- **Ground, farming and the daily loop (2026-11-13):**
  - **CQ-7 (built 2026-11-15):** a Catalyst Feeder spends blood each time it keeps a run lit.
    - **NQ-02-2 (answered 2026-11-14, built 2026-11-15):** 15 mL for each catalyst dissolved
      (`GroundRunRules.FEEDER_ML`). Feed runs stay at 30 s a stage with no beat charge.
    - **NQ-02-1 (accepted 2026-11-14, built 2026-11-15):** the player who lit the run pays, reserve protected (source
      `ground_feeder`). If that player is away, dead, out of the level or short, the feeder does not feed and the run
      goes dark on time. The feeder has no tank.
  - **CQ-43 (built 2026-11-15):** one hot run burns at most 4 furnaces (`GroundRunRules.HOT_FURNACE_MAX`). Its pulse
    picks the four nearest it, each once, and saves the sides on each lit cell. A furnace set down later joins at the
    next pulse or feeder top-up. Campfires and candles are not capped (02 T2 default, accepted 2026-11-14).
  - **CL-14 (built 2026-11-15):** living veins move blood only toward an end that is drawing; a vein with nothing
    drawing does not siphon and costs no upkeep (the owner's design).
    - **NQ-02-3 A (answered 2026-11-14, built 2026-11-15):** a machine under its 600 mL working reserve pulls down a
      vein; stores (the Venous Basin, the Gourdvine Tap, vats) never pull by their level.
    - **02 T5 default (accepted 2026-11-14, built 2026-11-15):** "drawing" means blood left that end's tank in the last
      5 seconds (`GroundRunRules.VEIN_DRAW_WINDOW_TICKS` 100) by anything but the vein or clotting. The stamp is
      `LastDrawn` on the tank. With both ends drawing, the fuller levels into the emptier as before.
  - **CQ-44 (built 2026-11-15):** water breaks gouges and does not break living veins; veins are the dearer, better
    tier (the owner's design).
    - **NQ-02-5 (answered 2026-11-14, built 2026-11-15):** only water that flows or is poured into a gouge's cell
      breaks it. Rain and water standing beside it do not.
    - **NQ-02-4 (answered 2026-11-14, built 2026-11-15):** a custom water state. A living vein holds any water, a source
      or flowing water of any level (`LivingVeinBlock.WATER`), so water flows over a vein instead of being dammed. A
      mixin on `FlowingFluid.tick` keeps the vein when the water over it changes or drains off.
    - **02 T6 default (accepted 2026-11-14, built 2026-11-15):** a wet vein that withers back to gouge is washed out
      and leaves its water. A new vein starts dry.
  - **CQ-15 (built 2026-11-15):** Furnace Veins is priced per furnace fed.
    - **NQ-02-9 (answered 2026-11-14, built 2026-11-15):** 6 mL a pulse for each furnace fed, so a bank of 8 is 48 mL a
      pulse. Only furnaces with something to cook count. The client readout shows the one-furnace price (02 T4
      default, accepted 2026-11-14).
  - **CB-26 (built 2026-11-15):** kills supply only a capped share of a region's pressure.
    - **NQ-02-7 (answered 2026-11-14, built 2026-11-15):** kills stop counting at 600 mL, the uneasy floor
      (`WorldAnswerRules.KILL_SHARE_CAP_ML`). Heavy and seething then need spilled blood. Stains and chum are not capped (pools since 2026-12-06, and the blood a kill lays is not capped either).
  - **CB-3 (built 2026-11-15):** tainted meat gives 10 mL per nutrition and raw fish 4.
    - **NQ-02-8 (answered 2026-11-14, built 2026-11-15):** cooked fish 5, tainted harvest stays 12.
  - **CB-11:** the Blood Moon cast discount goes only to Harbingers in the moon's region. Not built yet.
  - **CQ-42:** a carried crossing between two stented Earthen Veins on one living run stays a flat 125 mL.
  - **RV-45:** a run with no owner present still smelts and holds crops back, and lights and freezes nothing.
  - **RV-46:** a Catalyst Feeder keeps a run for whoever lit it.
  - **CL-15:** the cloche is the Mycelial Lantern re-housed (done). Cloche tiers for specialty fungus are only an idea,
    parked until farming is played.
  - **CQ-34:** the Brined Votary is the chum hunter in the Court's home waters.
  - **CQ-35:** the substrate split stays: Vivacious, Fervent and Ruinous on flesh; Neurotic, Frigid and Ferric on
    Salt-Stained Timber; Incandescent and Umbral on common ground.
  - **CQ-36:** Salt-Stained Timber and its two recipes stay.
  - **CQ-37:** the tainted harvest rules stay (8%, level-2 ground only).
  - **CQ-38:** no catalyst crops for the other six schools; the strains stand for them.
  - **CQ-39:** farmable spore income is accepted.
  - **CQ-40:** floor spikes stay cosmetic.
  - **RV-63:** strains are bush blocks the cloche does not grow: 1 in 6, no light, bone meal +1 on fed ground.
  - **RV-64:** the strain-bed first comes from cutting a ripe strain, Harbingers only.
  - **RV-65:** catalyst crops are worth 2; ripe glowroot gives light 4, the Incandescent strain 3.
  - **RV-66:** chum hunters spawn as events, despawn normally, one at a time, with the elder guardian curse sound at
    low volume (until a sound pass replaces it).
  - **RV-67:** the Materials atlas placement of timber, glowroot, emberpod and tainted harvest stays.
  - **RV-70:** ground runs draw before translucent blocks; the snuff stream uses the Mortem flow material.
  - **RV-72:** the JEI gouge pages stay in function order.
  - **CL-18:** food and sleep feed regeneration, as built.
  - **CQ-48:** Brought On credits every awake player on counted ground.
  - **CQ-49:** Carried by the Vein is granted when the opening is fed in full.
- **Menagerie, research and teaching (2026-11-13):**
  - **CL-12:** an unread kind's blood is weaker to that player until they examine it; the body and mind do not yet
    understand it. Built 2026-11-15.
  - **NQ-03-1 A, NQ-03-3 A (2026-11-14):** an unread draw loses Temper only, from the first draw at every Degree; the
    early blood economy stays as tuned and the Microscope pays off at Degree 2. Built 2026-11-15.
  - **NQ-03-2 (2026-11-14):** a draw from an unread kind gives half its Temper (`BloodResearch.UNREAD_SHARE` 0.5).
    Built 2026-11-15.
  - **NQ-03-4 (2026-11-14):** the weak draw applies to wild Absorption and to draws from a kept vessel; an injected
    sample of an unread kind is unchanged. Built 2026-11-15.
  - **CL-12, its shape (2026-11-14):** the cut keys on read (`BloodResearch.knows`), never on met, and a Creative player
    reads everything. The hurt to the creature, the Vigor a pull costs and the acclimation thresholds do not change.
    The hollow phials stay with a "half its Temper" line under them, and a weak draw says so on the action bar. Built
    2026-11-15.
  - **CR-26:** keeping reads entity type tags, never class names: `hemomancy:menagerie_unkeepable` holds
    `menagerie_people`, `menagerie_wills` and `#hemomancy:bosses`. Who is refused did not change (built 2026-11-14).
  - **CR-26, the Will tag (2026-11-14):** `hemomancy:menagerie_wills` holds only `will` and `will_anchor`;
    `#hemomancy:wills` is not included, so the Blood-Drunk Puppeteer stays keepable. Built 2026-11-14 (P05).
  - **NQ-03-5 (2026-11-14):** all kinds can go in vessels; no kind is added to `hemomancy:menagerie_unkeepable`, so the
    `UNKEEPABLE` verdict still reaches none. The Mnemonic Whale (4.2 blocks wide) fits no vessel, so leading one home
    leads nowhere.
  - **CQ-47 (2026-11-13, built 2026-11-15):** the school pages carry no mL price and teach only the held forms that are
    built; `LiberPageRegistrationGuardrailTest` pins both (a price inside the type brackets, a rate, "costs N mL", and
    no "held it sprays", jet, "plants a strand" or "brands it").
  - **CQ-23 A on the pages (2026-11-14):** the six memories that lost their held form read R-only on their school pages.
  - **The Temper page's phial line (2026-11-15):** "The phials under your blood bar show what you hold" stays: CQ-63 A
    gives the Titration Bandolier a survival giver, built 2026-11-15, so it is true.
  - **Joined vats:** empty vats set together join into one square vessel, up to 3 across and 2 high, at most 40 health
    a vat.
  - **CQ-27:** the brood's numbers stay: 30 mL a health point (at least 150), 120 fed seconds, 75 Vigor to breed, a
    6,000-tick rest, the young at 40 Vigor and a baby (`BroodRules`).
  - **CQ-28:** a Sanguine Vigil and an in-range suture may finish a brood; hand Projection is not required.
  - **CQ-29:** vat breeding is not limited to ageable mobs, and hostile kinds breed, on purpose: it gives the keeper a
    hemomancy way to make more of any living kind. Only the undead and `hemomancy:menagerie_no_brood` are refused.
  - **CQ-30:** a kind is met by sampling, leading in, jarring, breeding or opening its vessel's screen, profiled kinds
    only; seeing one does not count.
  - **CQ-31:** quirks stay notes read from existing rules, as built for now. Real quirks are a later pass.
  - **CQ-32:** a Living Syringe draw from glass costs 3 Vigor, a vial 5, and a vial is refused free on a syringe-only
    kind.
  - **CQ-33:** hollow phials keep showing how many humors an unread kind has.
  - **CL-13:** no vat cap; one led creature at D3, two at D5, three at D7. As built for now, revisited after play.
  - **CN-15:** the blaze stays bloodless to Absorption; the syringe and the vat are its route.
  - **CN-8:** no vessel form on the syringe draw packet, as built.
  - **RV-60:** the vessel screen stays a slotless menu with no payload, 300 by 236, Met Creatures first.
  - **RV-61:** the brood design stays: side by side, one keeper, parting loses what was paid, the inheritance odds,
    hostile kinds allowed.
  - **RV-62:** the brood thread arcs over the lids and the birth bloom comes from a block event.
  - **CQ-46:** the older Liber pages keep their Degree floors.
  - **CQ-47:** the school pages stay free of mL prices; the tooltip and HUD show the live price.
  - **CN-6:** Brought On and Carried by the Vein wear the goal frame (built 2026-11-14). Along the Red keeps the task
    frame (CQ-45 closed with ground blood's stage 2, 2026-12-06).
  - **RV-73:** What the Dead Give is granted on every draw, even at the cap; Stoked is not gated on the owner's blood.
  - **RV-74:** a learned memory opens its school's pages; Liber Immaculatus floors are purity and clarity stages;
    Annetta's page opens when her route starts.
  - **RV-37:** "crossing" for the Spine's trip, and the first nine firsts with their parents, stay.
- **Living Bestiary preview (FX-20, 2026-11-13):** the creature preview shows at GUI scale 3.
- **Living HUD (2026-11-13, approved after follow-ups):** a thin binding in the vessel frame's material grows around
  whatever shows; eight Temper vials pour only into the vessel; the red darkens on a slow heart, 25 bpm at full blood,
  and never glows; textures are never flipped, only the layout mirrors; the Morphling sits in a jar above the reserve
  and its effect icon leaves vanilla's row while the jar shows; the HUD draws at whole screen pixels.
- **Titration Bandolier (2026-11-13):** the Temper vials show only while it is worn in its own Scarlet Vanity slot; the
  Vascularium Charm shows the vessel, reserve and jar. Since 2026-11-15 the Alchemist gives one with her D2 Temper lesson and a lost one is crafted (CQ-63 A).
- **CQ-63 A (2026-11-14):** the Alchemist gives the Titration Bandolier once, with her D2 Temper lesson, against no
  further proof, as a one-time owed reward (`TitrationBandolierGift`, `OwedRewards`); a plain recipe replaces a lost
  one (two leather, a Sinew Cord, three glass bottles). Owning it proves nothing. Built 2026-11-15.
- **The Crasis Gauge (2026-12-03, the owner's design):** the Titration Bandolier is replaced by the Crasis Gauge, a
  wrist instrument on the off-hand forearm whose face shows the humoral compass roughly (a needle for the lean, wells
  for the pools) and is looked at by holding a key; any action lowers it. The Scrying podium stays the detailed view.
  A HUD dial seated like the Morphling jar is the fallback (`crasisGaugeDisplay`). Same slot, same D2 gift, same
  one-time owed reward; the vials are retired. Design [superpowers/specs/2026-12-03-crasis-gauge-design.md](superpowers/specs/2026-12-03-crasis-gauge-design.md).
- **The Crasis Lens (2026-12-04, the owner's ruling):** a lost gauge is built round a Crasis Lens instead of plain
  vivianite glass: the glass in the middle of a shaped grid with the eight enzymes round it, each across from its own
  Temper, so the recipe teaches the compass. The lore: the lancet's blood hunts its contrary, so it runs into the cut
  seeded with what it lacks, which sits at the point of its own lean. The gift is unchanged and free.
- **Project instructions (2026-11-13):** **CQ-13:** the core-loop `AGENTS.md` lines are pasted after the CL rulings.
  Built 2026-11-15, each line checked against the code first: the six Part A replacements, the Part B bullets in
  Sculpting words, a rewritten lash bullet, a new bullet for the 2026-11-12 held-manipulation ruling, the dome on
  `DarkFields` and a HUD line. **CQ-14:** the track files moved to `docs/archive/tracks/core_loop/` on 2026-11-15.
  **NQ-05-14:** the play script and the Track 11 ledger stay live at `docs/` root as
  [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md) and [CORE_LOOP_TEACHING_LEDGER.md](CORE_LOOP_TEACHING_LEDGER.md).
- **Parked (2026-11-13):** **CN-7**, Track 10's leftovers (Wills reading recent spend, a Tenebris or Lux answer,
  spreading sod, Bestiary world pages), stay deferred until the CL rulings land. Three hunters already answer chum (the
  Drowned, the Bog Revenant and the Brined Votary), so "only drowned" no longer holds. **CL-19**, the Parish, stays
  deferred to its own design. **CN-3**, Vascular Dowsing's veins toward ore, waits for a later visuals pass.
- **The strand skills and the held paces (2026-11-14):** CQ-20 B with RV-57, CQ-22 A, CQ-23 A and RV-58 with CL-25 are
  recorded in [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Strands and lashes".
- **Not recorded here, because the 2026-11-12 work overtook the answer:** CQ-25, CQ-45, VX-18 and LP-10 (with CB-1,
  base regeneration, which was accepted only if the strand prices stay). CQ-25 and VX-18 were closed on 2026-12-06 by the ground-blood design ([GROUND_BLOOD.md](GROUND_BLOOD.md)); CQ-45 was closed by its stage 2 the same day.
- RV-38, CQ-62 (2026-11-14, accepted default): the core-loop fixtures stay the four dev-only `/hemo` branches
  (`temperpool`, `tank`, `vat`, `gouge`). RV-38's "keep them as `/hemo test` scenarios" is overtaken.
- UN-37 (2026-11-14, accepted default): the Vial Centrifuge sentence in `LORE_REFERENCE.md` stays as corrected. The
  Centrifuge makes no blood.
- From `AGENTS.md`, unchanged by the overhaul: Harbinger and Unstained stay exclusive with their reset rules;
  `volume.isActive()` is the opt-in gate; every `PendingDelivery` claim keeps its contract; personal eligibility for
  station upgrades stays mandatory; no proof is granted by ownership, dialogue or a gift.

- **The humoral constitution (2026-12-01, the owner's design):** the eight Tempers keep their names and sit on a
  humoral compass that keeps their opposite pairs (Animus sanguine, Lux choleric, Mortem melancholic, Tenebris
  phlegmatic; Flammeus hot, Congeatio cold, Ductilis wet, Ferric dry). Balance is measured on the compass, so opposites
  cancel. Dyskrasia is a volatile way to play, never a punishment: no vulnerability, no hidden penalty. The paroxysm
  fires on its own at the first dominant cast from a full pool. Nothing applies before the third Degree. The Saints are
  read from their Canon Memory at 2:1, one to a humor, as computed. Built 2026-12-01; design
  [superpowers/specs/2026-12-01-humoral-constitution-design.md](superpowers/specs/2026-12-01-humoral-constitution-design.md), numbers in `HEMOMANCY_REFERENCE.md` "The humoral constitution".

## Calls made without the user

Round one: each track's "My own calls" in [archive/tracks/core_loop/BUILD_LOG.md](archive/tracks/core_loop/BUILD_LOG.md). Round two: every
package's "My calls", gathered in one list (with counts per package) in the closing section of
[archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md). The ones that still change play most:

- **Prices and paces.** Every price and pace is a first value, kept to be tuned in play (RV-28): the plain Sculptings 4 to 48 mL/s (rechecked from code 2026-11-16),
  2 mL per point of hardness to dig. The three lashes cost 15 mL/s (Blood Lash, 8 mL a tap),
  40 mL/s (Gloam Laceration, 12 mL a tap) and 60 mL/s (Searing Lash, 24 mL a tap). The eight rebuilt held
  manipulations cost 35 to 60 mL/s.
- **The world's answer.** Blood Moons come about one night in fourteen in a quiet world.
- **The strand skills.** Ruled 2026-11-14 (CQ-20 B, CQ-22 A); the numbers stay first values to tune in play.
- **The firsts.** The 28 core-loop firsts and their parents (CQ-45). Along the Red is granted the first time spilled
  blood wakes for the player (`SympathyFirsts.woke`, ground blood stage 2, 2026-12-06); its parent is Carried.
- **The lessons.** Which speaker teaches which system, and that a lesson opens Liber pages and nothing else (CQ-50 to
  CQ-55).
- **The stain look (CQ-59).** Retired with the stain block on 2026-12-06; the pools' look is a builder's call in
  [GROUND_BLOOD.md](GROUND_BLOOD.md).
- **The lash rework and the rebuilt held manipulations (2026-11-12, UN-23 to UN-29).** Every `LashTuning`,
  `LashProfile` and `LashStyle` number, the prices and paces of the eight rebuilt held manipulations, and the small
  calls inside them (the javelin breaks on a body, the dome hides everyone inside, the whip returns to the crosshair).
  They are listed in [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) and in
  [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) section 4.
- **2026-11-13, built without a design round.** The Sanguine Vigil's model and lit state (UN-34). The joined-vat
  details: only squares join, a kept vessel never grows, breaking any vat frees the creature, 800 mL of buffer a vat
  (UN-35). The vivianite Morphling jar and the polished vials, made after the HUD was approved (UN-33).
- **Overnight build, P03 (2026-11-14).** For the Staff ring rule (CQ-8), "a tank" was read as anything that keeps the
  blood to be drawn back: stations, basins, jars, vats, the Bloodwell and an unlit Brazier. Blood a block uses up still
  grows rings. The other P03 calls are in [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md).
- **Overnight build, P04 (2026-11-14).** The new gourd tooltip ("Works only when worn in the gourd slot") and the two changed Alchemist lines. A crop touching two
  feeding cells is grown by the one that comes first by position.
- **Overnight build, P05 (2026-11-14).** The Living Bestiary's list narrows from 160 to 130 px and the text column's
  floor is 108 px when the panel is too narrow for the preview (FX-20). `hemomancy:menagerie_wills` holds only the Will
  and its anchor, so the Blood-Drunk Puppeteer stays keepable. A new refusal line, "%s cannot be kept.", reaches no
  kind yet.
- **Build 2, B06 (2026-11-15).** A distilled Flask's vials round to the nearest whole vial by its fresh share, and its
  clot is lost in the Alembic (no Formations come out). A kin stand-in draws at the plain owner rate (8 mL a tick, no
  suture skill) and never through a gourd or the bloodline pool; Blood Thralls drawing on that suture reach the same
  stand-in. The Lantern's 1,200 mL buffer is kept, so it now holds eight enzymes' worth.
- **The blood moveset (2026-11-25).** The design's eighteen calls (spec "My calls, gathered") came with the approved
  design; the builders' calls are gathered in [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Calls made
  without the user" and are one BM row each in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md). The ones that change the core
  loop most: the weapon grip's paid pulses still age the Staff; Living Land runs only from the Staff, so its dry raise
  stands as tall as a full one (BM-1); the movement key works with a weapon form but not in the open grip; the parry's
  cooldown starts at the raise; the guard's first second is paid at the raise.
- **The blood moveset, stage 2 (2026-11-25).** The design's nine calls came with its approval (BM-41). The builders'
  calls are one BM row each, BM-42 to BM-51; the ones that change the core loop most: every blood endpoint receives
  blood lit or not, so a lash no longer claims an unlit Iron Brazier (BM-42); a selected memory still takes a block that
  receives blood (BM-43); a creature the Tendon Line may not lead is still claimed unasked, so dosing an animal needs a
  sneak (BM-46); a tool memory with an R cast is carried only pinned (BM-48, gone with the pins on 2026-11-27); Pyretic Forge fires floors of its recipe
  blocks unasked (BM-51).
- **The blood moveset, stage 3 framework (2026-11-26).** Built on the owner's standing instruction, so every call is a
  builder's call: BM-2 (the plain block stands in, as recommended) and BM-53 to BM-60. The ones that change the core
  loop most: eight of the nine weapon forms guard on sneak and use, the sickle keeping its mode cycle (BM-53); a family
  change mid-hold ends the hold (BM-55); a form is carried alone only on a pin (BM-56, gone 2026-11-27); Blood Needle's heavy is plain
  until its Lance is chosen (BM-57; superseded by batch A, where the baseline carries the burst, the Fan and the volley);
  the two Ramparts no longer take a ring slot (BM-60, gone with the ring on 2026-11-27).
- **The blood moveset, stage 3, batch A (2026-11-26).** Every call is a builder's call (BM-62 to BM-85), with one owner
  question (BM-61: should Animus's plain tap lay Pressure; built as recommended in the closing pass, BM-117). The ones that touch the core loop most: Cautery prices its
  upkeep on one tick a second so the guard rises on the tick it is raised (BM-70); any stop of the Staff's use counts
  as a release, so switching items vents Cautery or blows a held seed (BM-73); the Grasp's quick-release window is
  free and casts the Pulse through its own R cast (BM-77); the course and the Recoil fall to the plain rush when they
  take nothing (BM-78, BM-84); a needle count rides the Lodestone entry and goes with it (BM-81).
- **The blood moveset, stage 3, batch B (2026-11-26).** Every call is a builder's call (BM-96 to BM-115), with two owner
  questions (BM-89: Dead Pledge's logout save under `PlayerPersisted`; BM-90: a pattern putting down its school
  memories; both built as recommended in the closing pass, BM-118 and BM-119). The ones that touch the core loop most: the arc tap and the glint pay their own way with no Temper, as the
  lash tap does, and take every click (BM-96, BM-102); the pane, the pledge and the slip pulse every tick and price
  only their upkeep so a guard rises on the tick it is raised (BM-104, BM-109, BM-112); the Current holds its channel
  against the design so its charge survives the aim's movement (BM-98); one shade rule
  now counts domes and fields for every Tenebris reader (BM-112); an unpaid shade step or signal run uses up the press
  rather than falling to the rush (BM-100, BM-113); the communion is chosen in the Reliquary's fan without being a
  form (BM-108; at the Staff Cradle since 2026-11-27).
- **The blood moveset, stage 3, closing pass (2026-11-26).** Every call is a builder's call (BM-116 to BM-123; the
  full list is in [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Calls made without the user"). The
  ones that touch the core loop most: four questions taken at their recommendation, not the owner's rulings (the
  plain tap's Pressure, BM-117; Dead Pledge's owed points on an attachment, BM-118; a pattern pinning its school
  memories, BM-119, gone with the pins on 2026-11-27; the crouched overexertion pin, BM-122, sneak and R since); a guard or crest opens on the tick it is asked and a
  re-aim inside a hold is no opening (BM-121); a form's guard walks at the guard's pace (BM-120); the fan chooses only
  a real variant and a gesture form is pinned instead (BM-116); marker armour stands are never a target.
- **The moveset at the Staff Cradle, the radial for R (2026-11-27).** The owner ruled the shape (above); the rest is
  the builders' (BM-138 to BM-142 in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md); ledgers
  `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/`). The ones that touch the core loop most: a Temper with
  two or more known heavy families and none chosen plays the first one learned, so a later learn never changes it (BM-139); a
  selected weapon form goes on only when R is pressed (BM-140); sneak and R still arms a selected Thelemic memory's
  overexertion (BM-140); the one selection is also the open grip's tool, so picking a verb on the inner ring puts it
  down (BM-140); upkeep puts down only what the Reliquary could not equip now (BM-141). Superseded by the correction
  (rows deleted): the first Cradle's ring (BM-126), its Reliquary refusals (BM-129, BM-130) and its pin teaching (BM-134).

Now rulings, and no longer calls: the brood (CQ-27 to CQ-29), the older pages' floors (CQ-46), "crossing" (RV-37), the
substrate split and Salt-Stained Timber (CQ-35, CQ-36), the flat 125 mL carried crossing (CQ-42), stone-tier harvest at
the bond (CL-16), no kill blood for a kill by draw (CL-24), the scar's Temper refill (LP-13) and who the hung field of
dark hides (CQ-41).

## Open questions

Open questions live in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), section 1. The ids that belong to this doc: living
blood none; ground, farming and the day CB-11; menagerie and the firsts none; Staff and mining NQ-04-5, NQ-04-14;
the HUD none; the blood moveset BM-1 (BM-3 went with the pins on 2026-11-27; stage 2 raised no question; BM-2 was built with the stage 3
framework; BM-4 was built to its recommendation in the closing pass, BM-122). The core-loop ids about the lashes and Temper are also in the pointer of
[MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md): LP-10, NQ-04-8, NQ-04-10, NQ-04-12. Blood on the ground (the GB rows) is in [GROUND_BLOOD.md](GROUND_BLOOD.md).

## Proof owed and known gaps

- **Feel, by a human:** nothing of the core loop has been played by the owner. [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)
  is the script: one sitting per system, with its review client, its `/hemo` fixture and what to try in order. The play
  rows are in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) section 4: the verbs (PR-13), the first conversions (PR-14), living
  blood (PR-15, owed after the clot-revive rule is built), Temper (PR-16), the menagerie (PR-17), the ground network
  (PR-18), farming (PR-19: judge the 30 s feed run against the cloche), the lashes and held manipulations (PR-20), the
  Staff and mining (PR-21), Living Land and the cling (PR-22), the daily loop (PR-23) and the firsts and the Liber's
  pace (PR-24).
- **The blood moveset (2026-11-25):** its feel is owed in `movesetTuningClient` (PR-31; sitting 15 of
  [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)). Proven so far: the JVM suite (6,447 tests) and the combined GameTest
  run (2,075 required) green, and 50 review stills of every slot in both grips
  (`build/moveset-tuning-client/screenshots/`). Seen from a second client in closing pass C7 (`review-onlooker.ps1`, BM-123).
  Owed: any played session. The opt-in
  playthrough suite ran in the closing pass (2026-11-26): 439 required green twice, the baseline's 10 optional failures.
- **The blood moveset, stage 2 (2026-11-25):** its feel is owed in the PR-32 sitting (sitting 16 of
  [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)). Proven so far: the JVM suite (6,456 tests) and the combined GameTest
  run (2,111 required, twice in a row) green, with a GameTest for each row of the spec's table, each guard, each order
  note and the ring-only memories staying quiet; review stills of the preview on every yard target, sneaking, mid-hold,
  the tool ring's radial and a sprint on open ground throwing no tendon. Owed: GUI scales 2 and 4 (the layout test
  only), a cell hand's preview, (a watcher drew the answering memory's stream in closing pass C7, BM-123). (The opt-in playthrough suite ran in the closing pass.)
- **The blood moveset, stage 3 framework (2026-11-26):** its feel is owed in the PR-33 sitting. Proven so far: the JVM
  suite (6,470 tests) and the combined GameTest run (2,125 required) green, the eleven new GameTests passing on their
  first run and again on a second strand-suite run, and nine review stills of the HUD with three school answers, the
  weapon ring's family tooltip and the Reliquary's rows, tooltips and fan (`build/moveset-tuning-client/screenshots/`).
  Owed: other GUI scales, a HUD with a chosen variant, a release on a form in the fan, the other radials after the
  centre-text change, and every school's own moves (batches A and B). (The opt-in playthrough suite ran in the closing
  pass.)
- **The blood moveset, stage 3, batch A (2026-11-26):** its feel is owed in the PR-34 to PR-37 sittings, one a school.
  Proven: JVM 6,667 tests, `runStrandGameTestServer` 282 of 282 and the combined GameTest run 2,279 of 2,279 twice, and
  257 client stills of every new move in both views (`build/moveset-stage3-stills/`). Owed: a full `test` and GameTest
  run after the client proofs' small play fixes, the sourced sounds' listen (UN-44); the second client came in closing pass C7 (BM-123). The full
  runs were made after them by batch A's verification, green.
- **The blood moveset, stage 3, batch B (2026-11-26):** its feel is owed in the PR-38 to PR-41 sittings, one a school.
  Proven: JVM `test` green (6,863 at integration), `runStrandGameTestServer` 396 of 396 and the combined GameTest run
  2,393 of 2,393 twice, and 262 client stills of every new move in both views (`build/moveset-stage3-stills/`). The
  full runs after the client proofs' small play fixes were made by its review fixes and again by the closing pass;
  the weapon forms with their school guard and movement were staged in closing pass C6. Owed: the four sourced
  sounds' listen (UN-44) and the communion chosen by a click (BM-91).
- **The blood moveset, stage 3, closing pass (2026-11-26):** its feel is owed in the PR-33 sitting (sitting 25 of
  [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)). Proven, each run alone and passing the first time: JVM `test`
  6,877, `runStrandGameTestServer` 436, the combined GameTest run 2,433 at two random origins and at 487231, -312017,
  `alphaCheck`, and the sculpting, cling, living land, menagerie, Somatic Loom, core loop, ground network, farming
  and clinical suites; the playthrough suite 439 required green twice (its 10 optional failures are the baseline's);
  106 closing stills (`build/moveset-stage3-stills/closing/`) and 78 two-client pairs (`onlooker/`). Owed: other
  window sizes and GUI scales, a first-person Updraft slam, a played two-client session (PR-25).
- **The moveset at the Staff Cradle, the radial for R (2026-11-27):** its feel is owed in the PR-42 sitting and PR-43
  (sitting 26 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)). Proven: JVM `test` 6,921, `runStrandGameTestServer`
  449 required, the combined GameTest run 2,446 required, the playthrough suite 439 required (its 10 optional failures
  the baseline's), and 31 client stills (`build/moveset-stage3-stills/moveset-at-the-cradle/`), among them the Cradle
  set by real clicks (Temper, heavy, the needle Fan) and a heavy family picked on the radial with the moveset logged
  unchanged. Owed: other window sizes and GUI scales, a played session, a second client.
- **The lash:** its feel is owed in `lashTuningClient` (UN-41). Sitting 5 of the play script was rewritten for the
  tap, the charged whip, the three lashes and the eight held manipulations on 2026-11-15 (UN-59). The three lash profiles and the eight rebuilt held manipulations are first values and
  unplayed (UN-24, UN-28, UN-29), and eight single-player cases were never seen in a client (UN-42).
- **Two clients:** round two P11's onlooker review (`tools/review/review-onlooker.ps1`) shows another player's
  streams landing where the caster's do (reach and selection synced), the cling with cleats, the Tendon Line and the
  field of dark. Since closing pass C7 it runs the moveset tuning client's own third-person shots and every pair
  matches within a tick (BM-123); the lashes' whip aim and the 2026-11-12 held forms outside the moveset shots are
  still unseen from a second client. A played multiplayer session (PR-25, with UN-43), latency and a dedicated server
  are still unseen.
- **Unplayed since the overnight build:** the Formation supply at D1 to D3 with no free recipes and the 0.02% mob drop
  (LP-1, LP-8); coal at 1 Temper (LP-15); the jug tincture, now cheaper per dose than a flask (CB-16); the new gourd
  and Alchemist lines (FX-1); the scale 3 Bestiary shots (FX-20). Blood pools (2026-12-06, GB rows).
- **The HUD and 2026-11-13 builds:** the vivianite jar and polished vials (UN-33); vial hover and an F3+T reload in a
  real session (UN-46); the owner's own frame texture edits (UN-45); the Sanguine Vigil in a client (UN-34); joined
  vats in play (UN-35). Since 2026-11-15 `menagerieReviewClient` stages a dormant and a lit Vigil and a joined 2x2 and 2x2x2 vessel.
- **Known test faults:** none known. The three frozen snapshot GameTests once named here (registry ids, creative tab
  order, one dialogue fingerprint) pass: the combined run and `alphaCheck` were green in closing pass C8
  (2026-11-26).
- **Text a player reads that is false today:** eight lesson lines were false on 2026-11-14 (fixed in B32); the
  Mnemonist's `strands.stain` branch, the last of them, was rewritten as `strands.sympathy` by ground blood's stage 2
  (2026-12-06), with the lines that still taught stains. The Liber Temper page's phial line is true since the CQ-63 build of 2026-11-15.
- **Deferred:** the first build log's closing section lists what round one left out, by track; the round-two closing
  section lists everything still deferred after both rounds, by system, with each round-one item marked closed or open.
- **Project instructions:** `AGENTS.md` was not edited by either round or by the overnight build;
  [archive/tracks/core_loop/AGENTS_PATCH.md](archive/tracks/core_loop/AGENTS_PATCH.md) holds the lines to paste (CQ-13). Its strand bullet teaches
  five strand forms and must be rewritten before it is pasted (UN-58), and its header says protocol 49 while the code
  says 50.

## History

| Date | Event | Source |
| --- | --- | --- |
| 2026-11-09 | Design conversation; fifteen track files and nine design plates written; CL-1 to CL-28 asked | [archive/tracks/core_loop/00-README.md](archive/tracks/core_loop/00-README.md) |
| 2026-11-09 | CL-28 ruled and the Temper rename carried out | `c2323f8af` |
| 2026-11-09 to 11-10 | Tracks 0 to 12 built in order 0, 1, 2, 3, 4, 6, 7, 5, 12, 8, 9, 10, 11 | [archive/tracks/core_loop/BUILD_LOG.md](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | CL-2 ruled: Projection and Absorption back on the radial's inner ring as verb picks (`BloodVerbChoicePacket`, protocol 48) | [archive/tracks/core_loop/BUILD_LOG.md](archive/tracks/core_loop/BUILD_LOG.md) "After the run" |
| 2026-11-11 | Round two P1: the GameTest isolation harness (64-block grid, two margin chunks, chunk-aligned origin) and per-test root-cause fixes; the old-save kick (CQ-11) fixed | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P2: `alphaCheck` green and the playthrough suite's required probes all passing; four mod bugs fixed (the stack-aware inquiry id, the met-Vicar flag, the caster's own rite ground, a stain in a Saint's tomb) | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P3: the first round's known defects: `admits` on five older Sculptings (CQ-2), run owners for hot and cold runs, the gouge catalyst mirror, shared gutters, the Temper preview refresh, drip Condenser owners, strand pace only while out (CQ-10), `PlayerBlockEditGuardrailTest` per site, fillers reading their main tank | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P4: the second wave of Sculptings (Sanguine Mending, Crimson Flame Conjuration, Furnace Veins, Glacial Grasp freeze and thaw, Glacial and Ferric Ramparts, Carrion Communion) and narrow Sculptings ahead of a main one | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P5: the six strand skills (Long Strand to Second Strand, ids 74 to 79), eleven more strand memories, Blood Binding as the Animus brand, the stain run, first-person strand poses | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P6: the vessel screen, syringe sampling in glass, the met tier of the Living Bestiary, quirks, and the brood | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P7: the eight fungal strains as beds on their substrates, Salt-Stained Timber, glowroot and emberpod, tainted harvest, floor spikes, chum hunters by water | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P8: Blood Eclipse's field of dark, hot runs burning furnaces, living veins carrying Earthen Vein travel, gouges holding water, the JEI Gouge Catalysts category | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P9: sixteen more core-loop firsts (27 in all) and the forty older Liber pages registered with Degree floors and openers, the school pages rewritten | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P10: NPC lesson trees, 21 lessons across the Hermit, Vicar, Alchemist, Mnemonist, Artificer and Vein-Mason, each opening its Liber pages; six new item inquiries | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P11: the Tendon Line cord, Pyretic Forge's own look, stains, worn cleats, planted Staff rings, a stalled machine's screen and the refused-claim mark fixed; verb presence and the Tendon anchor synced to onlookers (protocol 49); the core-loop fixtures became four dev `/hemo` branches | [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Round two P12: docs made true for both rounds, the `AGENTS.md` patch and the play-test script written, the round's closing section, and the final proof | [archive/tracks/core_loop/AGENTS_PATCH.md](archive/tracks/core_loop/AGENTS_PATCH.md), [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md), [archive/tracks/core_loop/BUILD_LOG_ROUND2.md](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-12 | Owner ruling that held manipulations are not bound to the five strand forms. The lash rebuilt as a tap and a charged whip (`LashTuning`, `lashTuningClient`); eight held manipulations rebuilt with their own mechanics; six memories lost their held form | [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "History", [superpowers/specs/2026-11-12-lash-rework-design.md](superpowers/specs/2026-11-12-lash-rework-design.md) |
| 2026-11-12 to 11-13 | The living HUD built and approved, the Titration Bandolier added (tenth equipment slot), the Sanguine Vigil modelled, vats learned to join | `.superpowers/sdd/2026-11-12-living-hematic-hud/progress.md` |
| 2026-11-13 | The owner answered the question sheet. The core-loop answers (chunks 01 to 05) are recorded under "Rulings that bind" | `owner_answers/01-living-blood-and-containers.md` to `owner_answers/05-verbs-sculpting-and-strands.md` |
| 2026-11-14 | Overnight build. P03: the Temper and cast numbers, the tank half of the Staff ring rule (CQ-8), the hung field of dark hiding only its caster (CQ-41). P04: LP-1, LP-5, LP-8, LP-15, CB-16, FX-1, FX-2 and CB-24 built, the chunk 01 and 02 kept rows recorded. P05: the goal frames, the scale 3 Bestiary preview, the keeping tags, the last school-page price, CB-21, CN-13 and CQ-19 built, the chunk 03 kept rows recorded | [owner_answers/BUILD_LOG_2026-11-14.md](owner_answers/BUILD_LOG_2026-11-14.md) |
| 2026-11-14 | Open questions consolidated into one list; this doc brought up to date with the chunk 01 to 05 rulings | [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) |
| 2026-11-25 | The blood moveset designed and approved; stage 1 built: the Staff's two grips, the base kit and family kits, the guard, the movement key, four pins, the open grip, Blood Shot and Ferric as families, the HUD panel and `movesetTuningClient` (protocol 59; 60 after the review fixes added `PacketSyncStaffGrip`). Rule 1 reworded; CL-20 reversed; CL-1, CL-2, CL-4, CL-22, CL-23, RV-29, RV-31 and UN-30 changed | [superpowers/specs/2026-11-25-blood-moveset-design.md](superpowers/specs/2026-11-25-blood-moveset-design.md), [superpowers/plans/2026-11-25-blood-moveset-stage1.md](superpowers/plans/2026-11-25-blood-moveset-stage1.md), `.superpowers/sdd/2026-11-25-blood-moveset/progress.md` |
| 2026-11-25 | The blood moveset, stage 2 designed, approved and built: the target decides which known memory answers a held verb outside the weapon grip (`UnaskedSculptings`, `ReceivesBlood`), sneaking pours plainly, the tool ring and its three ring-only memories, tool memories out of the loadout, the crosshair preview (protocol 61). The owner ruled the tendon ignores the floor underfoot (BM-40). Rule 1, CL-2 and CL-4 changed | [superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md](superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md), [superpowers/plans/2026-11-25-blood-moveset-stage2.md](superpowers/plans/2026-11-25-blood-moveset-stage2.md), `.superpowers/sdd/2026-11-25-blood-moveset-stage2/progress.md` |
| 2026-11-26 | The owner's standing instruction for stage 3 (complete movesets for all eight Tempers, in the Reliquary, learned at the Loom; no per-school gate). The stage 3 framework built: school moves, the `MOVE` overlay, the `SCHOOL` role, weapon forms' guard and movement, the plain block standing in (BM-2), families as one entry with a chosen variant, the Reliquary's moveset row and fan (protocol 63) | [superpowers/specs/2026-11-26-blood-moveset-stage3-families-design.md](superpowers/specs/2026-11-26-blood-moveset-stage3-families-design.md), [superpowers/plans/2026-11-26-blood-moveset-stage3-framework.md](superpowers/plans/2026-11-26-blood-moveset-stage3-framework.md), `.superpowers/sdd/2026-11-26-moveset-stage3/framework/progress.md` |
| 2026-11-26 | The blood moveset, stage 3, batch A: Animus, Flammeus, Congeatio and Ferric get a move of their own in every slot; Hematic Tide, Hematic Slab, Glacial Course and Ferric Recoil added; protocol 65 | [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Batch A", `.superpowers/sdd/2026-11-26-moveset-stage3/batch-a/progress.md` |
| 2026-11-26 | The blood moveset, stage 3, batch B: Ductilis, Lux, Mortem and Tenebris get a move of their own in every slot, so all eight Tempers do; Saltatory Conduction, the Specular Pane, Dead Pledge and Gravewalk added; Radiant Wake re-ranked to Summa; White Verdict, Exsanguinate and Eclipse Well become forms; protocol 66 | [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Batch B", `.superpowers/sdd/2026-11-26-moveset-stage3/batch-b/progress.md` |
| 2026-11-26 | The blood moveset, stage 3, closing pass (defaults and cleanups): the recommended answers to BM-4, BM-61, BM-89 and BM-90 built as builder's calls (BM-117 to BM-122: the plain tap's Pressure under Animus or nothing, Dead Pledge's owed points on an attachment, a pattern pinning its school memories, the crouched overexertion pin); a form's guard paced and sent to onlookers; guard and crest openings that wait for no other pulse; the teaching sweep | [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "closing pass: defaults and cleanups", `.superpowers/sdd/2026-11-26-moveset-stage3/closing/ledger/c2-defaults-cleanups.md` |
| 2026-11-26 | The blood moveset, stage 3, closing pass (the rest): the Reliquary shows each family as it plays (gesture tables, real variants only), the Loom unlock walked with a real player for every moveset owner, the GameTests held to the designs' numbers (the pillar's pin, a re-aim inside a hold and a dry Gravewalk's length fixed), the playthrough suite moved to the open grip and the Memory of Vesper's lines with it, 106 closing stills and 78 two-client pairs (marker stands untargetable, a watcher no longer ends another player's use); every suite green in the final runs (`test` 6,877, strand 436, grid 2,433) | [MANIPULATIONS_AND_CASTING.md](MANIPULATIONS_AND_CASTING.md) "Every Temper's moveset", `.superpowers/sdd/2026-11-26-moveset-stage3/progress.md` |
| 2026-11-27 | The owner's correction of the Staff Cradle: the Cradle sets the moveset (Temper, heavy family, variants) and it changes only there; the Reliquary fills the radial, one selection, cast with R; the ring, the pins, the tool ring and the G cast removed (protocol 68). CL-1, CL-2 and the stage 1 and 2 selection rules changed; `test` 6,921; `runStrandGameTestServer` 449 of 449 required; `runGameTestServer` 2,446 of 2,446 required; the playthrough suite 439 of 439 required with the same 10 optional failures | [superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md](superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md), `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/` |
| 2026-12-01 | The humoral constitution: the compass, coction, crisis and the paroxysm, the Scrying Constitution tab, the Liber page and two lessons, the 28th core-loop first | [superpowers/specs/2026-12-01-humoral-constitution-design.md](superpowers/specs/2026-12-01-humoral-constitution-design.md) |
| 2026-12-03 | The Crasis Gauge replaces the Titration Bandolier: the bracer, the glance, the HUD dial, the gift and the Liber lines | [superpowers/specs/2026-12-03-crasis-gauge-design.md](superpowers/specs/2026-12-03-crasis-gauge-design.md) |
| 2026-12-04 | The Crasis Lens: the gauge's recipe seeds its face with the eight enzymes, each across from its school; blood hunts its contrary | `docs/LORE_REFERENCE.md` (the humoral compass) |
| 2026-12-06 | Ground blood, stage 1 (pools): the stain block, the strand kits and the stain run retired; free pools spilled by a Harbinger's violence, read by the old stain readers; six blood profiles changed; the kill shift follows the profiles; protocol 79 | [GROUND_BLOOD.md](GROUND_BLOOD.md), [superpowers/plans/2026-12-06-ground-blood-stage1-pools.md](superpowers/plans/2026-12-06-ground-blood-stage1-pools.md) |
| 2026-12-06 | Ground blood, stage 2 (sympathy and the Flammeus pilot): the waking engine, the recoil, Flammeus's turn, spurt and burst with napalm, `hemomancy:woken_blood`, Along the Red granted at the first wake, the Liber pages Ground Blood and Woken Flammeus, the Mnemonist's `strands.sympathy` branch and the stain lines rewritten; protocol 80 | [GROUND_BLOOD.md](GROUND_BLOOD.md), [superpowers/plans/2026-12-06-ground-blood-stage2-sympathy.md](superpowers/plans/2026-12-06-ground-blood-stage2-sympathy.md) |
| 2026-12-07 | Ground blood, stage 3 (the other seven Tempers): Animus, Ferric, Mortem, Congeatio, Ductilis, Lux and Tenebris wake in three steps each over the shared `WokenForce`, `TurnedHost` and `BloodPools.turnedCovers`; a turned Ductilis pool conducts and a turned Tenebris pool is shade; seven Liber pages Woken `<Temper>`; protocol 81 | [GROUND_BLOOD.md](GROUND_BLOOD.md), [superpowers/plans/2026-12-06-ground-blood-stage3-seven-schools.md](superpowers/plans/2026-12-06-ground-blood-stage3-seven-schools.md) |
| 2026-12-10 to 12-11 | Temperament transfusion, stage 1 (Degree 3): the Crimson Doe renamed and remodelled as the Hollowhind and the Hollowhart, Hollow Hide and Insatiate Vellum, the Vellum Transfusion Sac and the Engorged Tick, the Titration Cannula, the Transfusion Chair and its Drip Stand (a Working craft), the shift with its daily budget and loss, Assimilating, the screen, pose and line, the Liber page (the 32nd core-loop page), the Alchemist's `transfusion` lesson and the 29th core-loop first; no payload | [TRANSFUSION.md](TRANSFUSION.md), [superpowers/plans/2026-12-10-temperament-transfusion-stage1.md](superpowers/plans/2026-12-10-temperament-transfusion-stage1.md) |
