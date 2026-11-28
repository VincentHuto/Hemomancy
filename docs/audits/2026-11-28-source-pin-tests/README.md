# Source-pin test audit (2026-11-28)

**Done 2026-11-28:** tier A (A1 and A2, 51 files, 65 tests) was deleted on the owner's go-ahead. The files are kept in
the untracked `removed_assets/2026-11-28-source-pin-tests/`.

**Done 2026-11-28:** tier B: 101 of 103 files (215 tests) deleted, copies in the same folder. Two were kept:
`ManipulationTreeCoverageSourceTest` (a coverage rule: every manipulation has one tree node, no duplicates) and
`MyelinBorerRegistrationSourceTest` (guards a crash on spawn when the entity's attributes are missing). On a closer look,
seven of the nine "rewrite against" rows already had a real test of their rules class (`PuppetStringsGeometryTest`,
`VesperCombatRulesTest`, `TemperAffinityRulesTest`, `WillAbsorptionRulesTest`, `SkillTreeLayerRulesTest`,
`HarbingerRecruitmentRules` through GameTests, `MaterialAtlasSpec` through `qliphothAtlasTeachingFollowsArchonRevelation`).
`CastImpactGeometry` is client render wiring. So only one was rewritten: `ArmatureGeometryTest` replaces the footprint
pins of `HematicArmatureInteractionSourceTest` by calling `ArmatureGeometry.fillers` and `holdsSubject`.

**Done 2026-11-28:** tier C: 188 of 209 files trimmed by `trim.py` (in this folder). It drops every statement that
reads a mod `.java` file or uses a value derived from one, then the helpers, fields, imports and `@Test` methods left
with nothing to do. Their tests went from 475 to 361 and their `contains` checks from 4,364 to 1,197 (what is left
checks lang, data, assets, shaders and docs). The originals are in
`removed_assets/2026-11-28-source-pin-tests/tier-c-before/`. Fixed by hand after the script:
`WaterloggableDecorativeBlocksTest` and `FinalBloodLustArmorModelResourceTest` had their blockstate, item-model and
texture checks inside the same loop as source checks, so they were rewritten to keep only those;
`BloodDrunkPuppeteerBehaviorSourceTest` was all source checks and is deleted. Two lost checks are worth a real test
later: `ScaleGripRulesTest` guarded the recipe codec against encoding a single unit instance (a past bug; a codec
round-trip would prove it), and `CondenserTeachingResourceTest` checked that only `SanguineCondenserBlockEntity` calls
the condenser's projection path (a single-caller rule that could live in `architecture/`).

The 21 tier C files that pull names out of source with regular expressions were left alone, because most are coverage
rules (lang, data, loom, effect icons, creative tabs) and a script can't tell rule from pin: `OutpouringScreenPassesTest`,
`HematicArmatureModelSourceTest`, `VialCentrifugeModelSourceTest`, `MnemonicReliquaryModelSourceTest`,
`DaemonHazeSourceTest`, `ModelFirstTileRendererResourceTest`, `HemomancyCreativeTabsSourceTest`,
`DataCoverageResourceTest`, `MobEffectIconCoverageResourceTest`, `AnnettaDialogueSourceTest`,
`VesperManipulationCoverageTest`, `MemoryOverlayResourceTest`, `LivingStaffArmamentSourceTest`, `LangCoverageTest`,
`LuxTenebrisCombatStyleSourceTest`, `MovesetLoomCoverageTest`, `HarbingerArtificerFittingSourceTest`,
`HarbingerHermitRoadMissionSourceTest`, `MnemonicTerminologySourceTest`, `ProgressionResourceIntegrityTest`,
`GameTestHarnessSourceContractTest`.

**Done 2026-11-28, closing the audit:**

- The 21 regex files were sorted by hand. Six coverage rules stay whole (`DataCoverageResourceTest`,
  `MobEffectIconCoverageResourceTest`, `VesperManipulationCoverageTest`, `MemoryOverlayResourceTest`,
  `LangCoverageTest`, `MovesetLoomCoverageTest`). Ten wiring-style files were trimmed with `trim.py`: their lang,
  model, texture and shader checks stay, `MnemonicTerminologySourceTest` emptied and is deleted, and
  `ModelFirstTileRendererResourceTest` had its block and item model checks put back by hand. Five lost only their pure
  pin tests: the three "legacy model is gone" guards in the Armature, Centrifuge and Reliquary model tests, Annetta's
  route wiring, and the ledger packet's text check.
- Tier D: `EchoCastCoverageTest` stays as a coverage rule. `OutpouringWiringSourceTest` and
  `BloodReservoirContractSourceTest` are deleted; the retired names the latter guarded (`IBloodTile`,
  `IBloodReservoirContainer`), and the Cortical Drift's `nerve_bridge`, joined `RetiredNamesGuardrailTest`.
  `ManipulationVanillaParticleSourceTest` is deleted too; `VanillaParticleRatchetTest` already enforces it.
- The two lost bug guards are real tests now: the `harbinger_repair` GameTest `scaleGripRecipeRoundTripsAnyInstance`
  round-trips the recipe through JSON and the network buffer (it needs the game's registries, so it can't be a JUnit
  test), and `CoreLoopTeachingGuardrailTest.onlyTheCondenserRecordsTheFormationProof` keeps the
  single-caller rule.
- `SourcePinRatchetTest` (architecture) holds the 20 files that still read mod source to exact counts in
  `src/test/resources/architecture/source-pin-allow-list.txt`, each with its reason; the counts may only fall.
  `PrivateTestHelperRatchetTest`'s ceiling fell from 101 to 57 with the cut.

A dated snapshot. This is the draft deletion list for the JUnit tests that read a mod
`.java` file and check that certain text is in it ("source pins"), outside `src/test/java/.../architecture/`.
`SourceAssertions` already says new source-text checks are for architecture guardrails only; these are the ones from
before that rule or that slipped past it.

## The numbers

The JUnit suite is 6,962 tests in 1,792 classes and the last full run took 98 seconds, so this is about upkeep, not
speed. A pin breaks on a rename or reformat when nothing is wrong, and passes when the text is there but the behaviour
is broken.

| Bucket | Files | Tests | Pin asserts | What to do |
|---|---|---|---|---|
| A1. Guards for retired code only | 4 | 5 | 7 | Delete. The mod is unreleased, so retired code has no saves to protect. |
| A2. Pure pins, every class read is exercised elsewhere | 47 | 60 | 413 | Delete. |
| B. Pure pins, nothing else touches the classes | 103 | 219 | 2,163 | 9 rewrite as unit tests of the pure rules class they pin, 34 client ones delete, 60 delete unless one pins a bug fix |
| C1. Mixed, mostly pins | 165 | 351 | 4,911 | Cut the pin lines, keep the real asserts; delete the file if nothing is left |
| C2. Mixed, mostly real checks | 44 | 206 | 155 | Cut the pin lines |
| D. Scans a whole source folder (rule-like) | 3 | 11 | 30 | See below |
| **Total** | **366** | **852** | **7,679** | |

If A and B were all deleted, about 280 tests would go (6,962 down to about 6,680), and C1 would take more. The bigger
win is about 7,700 asserts that stop breaking on refactors.

### How it was sorted

`classify.py` (in this folder; run it from the repo root as `python docs/audits/2026-11-28-source-pin-tests/classify.py . out.csv`,
then `lists.py out.csv` prints the tables below) read every test outside `architecture/` and `support/` that names a `.java` file. `pins.csv` holds one row per file:
the classes read, which of them a GameTest or a non-reading unit test calls, the pin counts and the real-assert count.

- **Mixed (C)** means the file also calls mod code, uses reflection, or reads data or assets.
- **Covered (A2)** means a GameTest or a unit test calls every class the pin reads. That is weaker than proof that the
  pinned fact is checked: the other test exercises the class, not necessarily that line. It is the lowest-risk tier,
  not a guarantee. Two A2 files pin a pure class and would be better rewritten than deleted: `WillCombatRulesTest`
  (`WillCombatRules`) and `PowerGuardrailStateTest` (its save and load could be a round-trip test).
- **B's "rewrite against"** names the pure rules, geometry or layout class the pin reads; a unit test can call it
  directly. For a file that reads several classes it is a starting point, not the whole rewrite.
- **Retired (A1)** means it only asserts that text is absent.
- Pins in `architecture/` (323 tests) are out of scope: they are the guardrails.

Spot checks: `IronBrazierOfferingSourceTest`, `VesperCombatImplementationSourceTest`, `PowerGuardrailStateTest`,
`WillCombatRulesTest`, `BloodManipulationSourceTest`, `RegistryCreativeOrderSourceTest`, `BlackVeilRendererSourceTest`,
`OutpouringWiringSourceTest`, `EchoCastCoverageTest` and `BloodReservoirContractSourceTest` were read by hand and
match their bucket. `TransientServerStateLifecycleTest` was first misfiled as a pure pin; it works by reflection and is
now in C.

### D. Rule-like scans

- `client/render/outpouring/OutpouringWiringSourceTest.java`: `noVanillaParticlesInTheOutpouring` repeats
  `VanillaParticleRatchetTest`. Delete it and the four wiring pins.
- `client/render/tile/harbinger/crafting/echo/EchoCastCoverageTest.java`: a real coverage rule (every manipulation has an
  echo cast or is listed pending). Keep it; move it to `architecture/` if it should count as a guardrail.
- `common/tile/BloodReservoirContractSourceTest.java`: move the whole-tree scan into `architecture/` and drop the
  single-file pins.

### After the cut

Add a ratchet in `architecture/`, the way `VanillaParticleRatchetTest` works: count `.java` reads per test file outside
`architecture/` against an allow-list, so the number can only go down. Then regenerate
`docs/architecture/evidence/source-text-impact-map.csv` with `python gradle/source-text-impact-map.py`.

## The lists

Paths are under `src/test/java/com/vincenthuto/hemomancy/`.

### A1. Delete: guards for retired code only

| File | Tests | Pins |
|---|---|---|
| `client/render/entity/misc/ArborOfWillRendererBufferLifetimeTest.java` | 1 | 1 |
| `client/render/entity/misc/AwakenedIchorianSigilRenderBufferSourceTest.java` | 2 | 3 |
| `common/creative/FerventChitiniteCreativeTabSourceTest.java` | 1 | 2 |
| `common/rite/HarbingerParticleBoundaryTest.java` | 1 | 1 |

### A2. Delete: every class it reads is exercised by another test

| File | Tests | Pins | Covered by |
|---|---|---|---|
| `client/event/SharedMemoryInputSourceTest.java` | 2 | 7 | GameTest |
| `client/render/world/LodestoneFieldVisualSourceTest.java` | 2 | 6 | GameTest + unit |
| `client/render/world/floor/FloorMeshSeatSourceTest.java` | 1 | 3 | unit |
| `client/screen/MnemonicReliquaryConjurationIconSourceTest.java` | 2 | 18 | GameTest |
| `client/screen/MnemonicReliquaryScreenScalingResourceTest.java` | 1 | 11 | GameTest |
| `client/screen/item/BloodlineScreenRegressionSourceTest.java` | 1 | 30 | GameTest |
| `client/screen/skilltree/harbinger/HarbingerBestiaryTabSourceTest.java` | 1 | 7 | GameTest + unit |
| `client/screen/skilltree/harbinger/HarbingerProgressTabVisibilitySourceTest.java` | 1 | 8 | GameTest + unit |
| `client/screen/skilltree/harbinger/SummonsDetailSourceTest.java` | 1 | 7 | unit |
| `client/screen/skilltree/harbinger/SummonsSidebarHitTestSourceTest.java` | 1 | 3 | unit |
| `client/screen/skilltree/shared/SkillTraceParentColorSourceTest.java` | 1 | 2 | unit |
| `common/block/CraftingVesselShapeTest.java` | 2 | 5 | GameTest |
| `common/block/harbinger/HematicArmatureUpgradeFeedbackSourceTest.java` | 1 | 11 | GameTest + unit |
| `common/capability/block/vein/VeinIdentitySourceTest.java` | 2 | 3 | GameTest + unit |
| `common/capability/player/harbinger/bloodvolume/PowerGuardrailStateTest.java` | 1 | 14 | unit |
| `common/capability/player/harbinger/manip/ManipulationLoadoutTest.java` | 1 | 10 | GameTest + unit |
| `common/capability/player/harbinger/scar/ScarStateSyncSourceTest.java` | 1 | 6 | GameTest |
| `common/capability/player/harbinger/temperament/TemperShiftConfigSourceTest.java` | 2 | 3 | GameTest |
| `common/entity/boss/endgame/VesperWingedFlightPersistenceSourceTest.java` | 6 | 11 | GameTest |
| `common/entity/mob/monster/will/WillCombatRulesTest.java` | 1 | 23 | unit |
| `common/entity/mob/monster/will/WillFalterBurstSourceTest.java` | 1 | 24 | GameTest |
| `common/entity/npc/circus/CircusPerformerDollSourceTest.java` | 1 | 5 | GameTest |
| `common/event/worldevent/FaneFootprintSourceTest.java` | 1 | 13 | GameTest + unit |
| `common/event/worldevent/OrbOfPerspectiveIntegrationSourceTest.java` | 1 | 12 | GameTest |
| `common/init/CreativeTabTechnicalBlockGuardTest.java` | 1 | 5 | GameTest |
| `common/init/EnzymeBrewingRecipeSourceTest.java` | 1 | 4 | GameTest |
| `common/init/GourdStewBowlReturnSourceTest.java` | 1 | 2 | GameTest |
| `common/init/HematicIronSwordAttributesSourceTest.java` | 1 | 1 | GameTest |
| `common/init/RegistryCreativeOrderSourceTest.java` | 1 | 0 | GameTest |
| `common/item/harbinger/QliphothPomeSpineGrantSourceTest.java` | 1 | 8 | GameTest |
| `common/item/harbinger/SilentArchonIncorporealitySourceTest.java` | 1 | 32 | GameTest |
| `common/item/harbinger/bloodline/BloodlineFoundingCanonSourceTest.java` | 1 | 3 | GameTest |
| `common/item/harbinger/memories/BloodMemoryItemAutoEquipSourceTest.java` | 1 | 2 | GameTest + unit |
| `common/item/harbinger/memories/LivingWeaponGraftUnlockSourceTest.java` | 1 | 18 | GameTest |
| `common/item/harbinger/memories/LivingWeaponMemoryGrantSourceTest.java` | 1 | 18 | GameTest + unit |
| `common/item/harbinger/tool/LivingSyringeTooltipSourceTest.java` | 1 | 3 | GameTest |
| `common/item/harbinger/tool/living/LivingStaffPlayerFocusSourceTest.java` | 1 | 11 | GameTest + unit |
| `common/item/harbinger/tool/living/TemperWeaponHelperSourceTest.java` | 1 | 5 | GameTest |
| `common/manipulation/BloodManipulationSourceTest.java` | 1 | 0 | GameTest + unit |
| `common/manipulation/ferric/CellHandFormSwapSourceTest.java` | 1 | 8 | GameTest |
| `common/rite/ArchonPathRiteSourceTest.java` | 1 | 16 | GameTest |
| `common/rite/harbinger/CardinalRiteStructureFailureSourceTest.java` | 1 | 7 | GameTest |
| `common/rite/harbinger/FoundingFaneHeartLayoutSourceTest.java` | 1 | 5 | GameTest |
| `common/rite/sigil/CardinalRiteSigilFeedbackSourceTest.java` | 1 | 7 | GameTest |
| `common/tile/ReservoirGateSourceTest.java` | 3 | 4 | GameTest |
| `common/util/SpecimenJarDataRulesTest.java` | 1 | 9 | GameTest |
| `config/CorticalDriftConfigSourceTest.java` | 1 | 3 | GameTest |

### B. Delete or rewrite: no other test touches what it reads

| File | Tests | Pins | Suggestion |
|---|---|---|---|
| `client/screen/skilltree/shared/MaterialsAtlasMetadataSourceTest.java` | 1 | 51 | rewrite against `MaterialAtlasSpec` |
| `common/block/harbinger/HematicArmatureInteractionSourceTest.java` | 1 | 27 | rewrite against `ArmatureGeometry` |
| `common/entity/boss/endgame/VesperCombatImplementationSourceTest.java` | 17 | 192 | rewrite against `PuppetStringsGeometry` |
| `common/entity/boss/endgame/VesperFlammeusBreathIntegrationSourceTest.java` | 2 | 12 | rewrite against `VesperWeaponCombatRules` |
| `common/entity/boss/endgame/VesperTemperDefenseIntegrationSourceTest.java` | 6 | 17 | rewrite against `TemperAffinityRules` |
| `common/entity/mob/monster/will/WillBloodUtilitySourceTest.java` | 1 | 50 | rewrite against `WillAbsorptionRules` |
| `common/entity/npc/dialogue/HarbingerRecruitmentDialogueSourceTest.java` | 1 | 39 | rewrite against `HarbingerRecruitmentRules` |
| `common/init/SkillPointBranchSourceTest.java` | 1 | 149 | rewrite against `SkillTreeLayerRules` |
| `common/manipulation/impact/CastImpactSourceTest.java` | 3 | 8 | rewrite against `CastImpactGeometry` |
| `common/block/harbinger/CovenantThroneSpectacleSourceTest.java` | 1 | 35 | delete unless it pins a bug fix |
| `common/block/harbinger/CustomBlockItemGuiPoseSourceTest.java` | 1 | 19 | delete unless it pins a bug fix |
| `common/block/harbinger/MycelialLanternRendererLightingResourceTest.java` | 1 | 6 | delete unless it pins a bug fix |
| `common/block/harbinger/ScarStationRendererLightingResourceTest.java` | 1 | 5 | delete unless it pins a bug fix |
| `common/block/harbinger/ScarletVanityLayerToggleSourceTest.java` | 1 | 21 | delete unless it pins a bug fix |
| `common/block/harbinger/rite/BrazierMountCallSitesSourceTest.java` | 3 | 7 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/bloodvolume/BloodlineDisbandFaneSourceTest.java` | 1 | 13 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/equipment/HarbingerEquipmentRenderLayerVisibilitySourceTest.java` | 1 | 10 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/livingstaff/LivingStaffBondSourceTest.java` | 1 | 12 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/livingstaff/LivingStaffProgressSourceTest.java` | 1 | 16 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/morphling/MorphlingDeathRecoveryTest.java` | 3 | 11 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/scar/FungalScarLayerToggleSourceTest.java` | 1 | 16 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/scar/RegistryBackedScarRefactorSourceTest.java` | 1 | 120 | delete unless it pins a bug fix |
| `common/capability/player/harbinger/scar/fungal/FungalScarBehaviorSourceTest.java` | 1 | 16 | delete unless it pins a bug fix |
| `common/capability/player/shared/knowledge/VirtualFieldNotesSourceTest.java` | 1 | 20 | delete unless it pins a bug fix |
| `common/command/ChamberThemeCommandSourceTest.java` | 2 | 50 | delete unless it pins a bug fix |
| `common/command/FanePreviewCommandSourceTest.java` | 1 | 13 | delete unless it pins a bug fix |
| `common/command/ManipulationKnowledgeCommandSourceTest.java` | 1 | 24 | delete unless it pins a bug fix |
| `common/command/PuppeteerSummonCommandSourceTest.java` | 1 | 11 | delete unless it pins a bug fix |
| `common/command/QliphothPomeCommandSourceTest.java` | 1 | 16 | delete unless it pins a bug fix |
| `common/command/WillAmbushCommandSourceTest.java` | 1 | 23 | delete unless it pins a bug fix |
| `common/encounter/ChamberProgressionIntegrationSourceTest.java` | 1 | 13 | delete unless it pins a bug fix |
| `common/encounter/FungalProjectionSourceTest.java` | 1 | 9 | delete unless it pins a bug fix |
| `common/entity/FargoneVariantSourceTest.java` | 2 | 9 | delete unless it pins a bug fix |
| `common/entity/MyelinBorerBoringSourceTest.java` | 6 | 12 | delete unless it pins a bug fix |
| `common/entity/MyelinBorerRegistrationSourceTest.java` | 3 | 6 | delete unless it pins a bug fix |
| `common/entity/boss/BossTelegraphsSourceTest.java` | 2 | 13 | delete unless it pins a bug fix |
| `common/entity/boss/annetta/AnnettaCombatSourceTest.java` | 6 | 8 | delete unless it pins a bug fix |
| `common/entity/mob/monster/DesiccantStingSourceTest.java` | 1 | 15 | delete unless it pins a bug fix |
| `common/entity/mob/monster/EnthralledDollBloodMeltSourceTest.java` | 1 | 4 | delete unless it pins a bug fix |
| `common/entity/npc/circus/CircusPerformerThreadSourceTest.java` | 3 | 8 | delete unless it pins a bug fix |
| `common/entity/npc/circus/CircusPresentationRegressionTest.java` | 11 | 59 | delete unless it pins a bug fix |
| `common/entity/npc/dialogue/DialogueHubMigrationSourceTest.java` | 1 | 1 | delete unless it pins a bug fix |
| `common/entity/summon/puppeteer/PuppetStringsSourceTest.java` | 3 | 22 | delete unless it pins a bug fix |
| `common/entity/utility/arbor/ArborOfWillIntegrationSourceTest.java` | 5 | 15 | delete unless it pins a bug fix |
| `common/event/ScratchEngramInteractionSourceTest.java` | 1 | 0 | delete unless it pins a bug fix |
| `common/init/SkillPointCrossBranchParentSourceTest.java` | 1 | 2 | delete unless it pins a bug fix |
| `common/item/harbinger/FinalBloodlustArmorAbilitySourceTest.java` | 1 | 34 | delete unless it pins a bug fix |
| `common/item/harbinger/MemoryOfVesperItemSourceTest.java` | 1 | 5 | delete unless it pins a bug fix |
| `common/item/harbinger/PhantasmalUmbralStepSourceTest.java` | 1 | 13 | delete unless it pins a bug fix |
| `common/item/harbinger/SilentArchonInputAndCombatSourceTest.java` | 1 | 40 | delete unless it pins a bug fix |
| `common/item/harbinger/memories/LivingWeaponGraftNoProgressGateSourceTest.java` | 1 | 6 | delete unless it pins a bug fix |
| `common/item/harbinger/tool/TerrestrialSpeculumPlantingWiringTest.java` | 2 | 5 | delete unless it pins a bug fix |
| `common/item/harbinger/tool/living/BloodAbsorptionItemSourceTest.java` | 1 | 34 | delete unless it pins a bug fix |
| `common/item/harbinger/tool/living/LivingArsenalInventoryGuardSourceTest.java` | 1 | 24 | delete unless it pins a bug fix |
| `common/item/harbinger/tool/living/LivingStaffMorphWiringSourceTest.java` | 2 | 5 | delete unless it pins a bug fix |
| `common/item/harbinger/tool/living/LivingStaffUtilitySourceTest.java` | 1 | 18 | delete unless it pins a bug fix |
| `common/manipulation/ferric/LivingStaffWeaponFormSourceTest.java` | 1 | 15 | delete unless it pins a bug fix |
| `common/manipulation/mortem/LignumMortisWiringTest.java` | 4 | 16 | delete unless it pins a bug fix |
| `common/manipulation/stillarts/StillArtPresentationSourceTest.java` | 6 | 13 | delete unless it pins a bug fix |
| `common/network/capa/PacketSyncFaneBoundariesSourceTest.java` | 1 | 8 | delete unless it pins a bug fix |
| `common/recipe/BloodStructureFloorlessSourceTest.java` | 5 | 12 | delete unless it pins a bug fix |
| `common/rite/BrazierItemAbsorptionRiteSourceTest.java` | 1 | 21 | delete unless it pins a bug fix |
| `common/rite/harbinger/CardinalRiteThreatProtectionSourceTest.java` | 1 | 1 | delete unless it pins a bug fix |
| `common/rite/zone/RiteSpaceSourceTest.java` | 3 | 4 | delete unless it pins a bug fix |
| `common/tile/IronBrazierOfferingSourceTest.java` | 1 | 29 | delete unless it pins a bug fix |
| `common/tile/LivingWeaponGraftRiteSourceTest.java` | 1 | 41 | delete unless it pins a bug fix |
| `common/worldgen/terrain/cortical/CorticalArcManagerSourceTest.java` | 4 | 9 | delete unless it pins a bug fix |
| `common/worldgen/terrain/cortical/CorticalDriftSurfaceRuleSourceTest.java` | 2 | 5 | delete unless it pins a bug fix |
| `compat/jei/JeiProgressArrowSourceTest.java` | 1 | 6 | delete unless it pins a bug fix |
| `client/render/MonolithicDislocationShellRenderSourceTest.java` | 1 | 38 | delete (review clients check the look) |
| `client/render/entity/LanternTickAnimationResourceTest.java` | 1 | 19 | delete (review clients check the look) |
| `client/render/entity/boss/annetta/AnnettaModelSourceTest.java` | 9 | 36 | delete (review clients check the look) |
| `client/render/item/HelmetItemRendererPoseSourceTest.java` | 1 | 4 | delete (review clients check the look) |
| `client/render/item/harbinger/CellHandItemRendererParticleOriginTest.java` | 2 | 13 | delete (review clients check the look) |
| `client/render/item/harbinger/LivingArmamentRenderPlacementSourceTest.java` | 1 | 20 | delete (review clients check the look) |
| `client/render/item/unstained/UnstainedWeaponRendererRoutingSourceTest.java` | 1 | 11 | delete (review clients check the look) |
| `client/render/layer/mob/endgame/VesperEveningStarPresentationRenderSourceTest.java` | 2 | 12 | delete (review clients check the look) |
| `client/render/layer/player/CellHandRenderingResourceTest.java` | 1 | 59 | delete (review clients check the look) |
| `client/render/outpouring/CastVeinsSourceTest.java` | 4 | 6 | delete (review clients check the look) |
| `client/render/outpouring/OutpouringRemovalSourceTest.java` | 4 | 3 | delete (review clients check the look) |
| `client/render/scar/OculifloraRevealSourceTest.java` | 1 | 11 | delete (review clients check the look) |
| `client/render/tile/harbinger/functional/EarthenVeinRendererSourceTest.java` | 1 | 3 | delete (review clients check the look) |
| `client/render/world/BalancePassVisualSourceTest.java` | 3 | 10 | delete (review clients check the look) |
| `client/render/world/BlackVeilRendererSourceTest.java` | 1 | 8 | delete (review clients check the look) |
| `client/render/world/BloodBallRendererSourceTest.java` | 1 | 8 | delete (review clients check the look) |
| `client/render/world/BloodShotVisualSourceTest.java` | 8 | 22 | delete (review clients check the look) |
| `client/render/world/CardinalRiteBoundaryRendererSourceTest.java` | 6 | 16 | delete (review clients check the look) |
| `client/render/world/CastBasicsVisualSourceTest.java` | 3 | 13 | delete (review clients check the look) |
| `client/render/world/ChamberThemeEffectsSourceTest.java` | 1 | 45 | delete (review clients check the look) |
| `client/render/world/ClawSlashRendererSourceTest.java` | 1 | 47 | delete (review clients check the look) |
| `client/render/world/FaneBoundaryDomeCacheTest.java` | 1 | 3 | delete (review clients check the look) |
| `client/render/world/FaneBoundaryRendererSourceTest.java` | 1 | 47 | delete (review clients check the look) |
| `client/render/world/TendonLineRendererSourceTest.java` | 1 | 12 | delete (review clients check the look) |
| `client/render/world/rite/escalation/RingGatingClientSourceTest.java` | 4 | 10 | delete (review clients check the look) |
| `client/screen/MycelialLanternScreenPerformanceResourceTest.java` | 1 | 12 | delete (review clients check the look) |
| `client/screen/manips/RadialChooseManipScreenSourceTest.java` | 1 | 38 | delete (review clients check the look) |
| `client/screen/manips/ThelemicMemoryUiIntegrationSourceTest.java` | 1 | 0 | delete (review clients check the look) |
| `client/screen/overlay/WillPresenceOverlaySourceTest.java` | 1 | 5 | delete (review clients check the look) |
| `client/screen/skilltree/harbinger/HarbingerProgressLayeringSourceTest.java` | 1 | 34 | delete (review clients check the look) |
| `client/screen/skilltree/harbinger/ManipulationFamilyRadialMenuSourceTest.java` | 1 | 7 | delete (review clients check the look) |
| `client/screen/skilltree/harbinger/ManipulationSoftParentConnectionSourceTest.java` | 1 | 3 | delete (review clients check the look) |
| `client/screen/skilltree/harbinger/ManipulationTreeCoverageSourceTest.java` | 1 | 0 | delete (review clients check the look) |
| `client/screen/skilltree/harbinger/SummonsPreviewSourceTest.java` | 1 | 19 | delete (review clients check the look) |

### C1. Trim: mostly pins (cut the pin lines; delete the file if nothing is left)

| File | Tests | Pins | Real asserts | Data reads |
|---|---|---|---|---|
| `client/render/world/ApotheosFloorFunnelSourceTest.java` | 1 | 449 | 0 | 9 |
| `client/render/world/ChamberOfWillEffectsSourceTest.java` | 1 | 224 | 0 | 8 |
| `client/render/world/MnemonicLowtideLakeSourceTest.java` | 1 | 202 | 0 | 4 |
| `common/entity/summon/puppeteer/PuppeteerIntegrationSourceTest.java` | 1 | 183 | 0 | 5 |
| `testing/GameTestHarnessSourceContractTest.java` | 11 | 174 | 9 | 1 |
| `common/block/ModelFirstTileRendererResourceTest.java` | 1 | 154 | 4 | 57 |
| `common/mission/HarbingerHermitRoadMissionSourceTest.java` | 1 | 145 | 0 | 19 |
| `common/recipe/MemoryWeavingRedesignSourceTest.java` | 1 | 104 | 0 | 1 |
| `common/resource/UtilityPolishResourceTest.java` | 1 | 103 | 0 | 20 |
| `common/entity/npc/harbinger/HarbingerHermitFarewellDeathSourceTest.java` | 1 | 99 | 0 | 2 |
| `common/network/keybind/BloodProjectionStructureCraftingResourceTest.java` | 1 | 97 | 0 | 1 |
| `common/block/harbinger/FaneHeartAndStakeSourceTest.java` | 1 | 90 | 0 | 3 |
| `client/render/world/rite/DaemonHazeSourceTest.java` | 12 | 82 | 1 | 4 |
| `common/mission/VeinMasonMissionSourceTest.java` | 1 | 80 | 0 | 13 |
| `client/render/world/LowtideRuinObjAssetResourceTest.java` | 1 | 76 | 0 | 7 |
| `common/capability/player/shared/skill/LivingStaffSkillSourceTest.java` | 1 | 76 | 0 | 1 |
| `common/item/MonolithFragmentShaderResourceTest.java` | 1 | 72 | 0 | 1 |
| `client/render/world/MnemonicLowtideParchmentSourceTest.java` | 1 | 62 | 0 | 3 |
| `common/mission/HarbingerArtificerAssignmentSourceTest.java` | 1 | 56 | 0 | 2 |
| `common/item/UnstainedWeaponRendererResourceTest.java` | 1 | 55 | 0 | 10 |
| `common/item/harbinger/HarbingerArmor3dModelResourceTest.java` | 1 | 55 | 0 | 5 |
| `client/render/world/QliphothBloomBlackHoleResourceTest.java` | 10 | 54 | 0 | 1 |
| `common/unstained/UnstainedProgressionRepairSourceTest.java` | 1 | 52 | 0 | 5 |
| `common/manipulation/ManipulationGapCombatStyleSourceTest.java` | 1 | 49 | 0 | 6 |
| `common/mission/HarbingerAssignmentLedgerCollapseSourceTest.java` | 1 | 47 | 0 | 2 |
| `common/item/harbinger/tool/living/LivingSickleFeatureSourceTest.java` | 7 | 44 | 0 | 5 |
| `common/manipulation/LuxTenebrisCombatStyleSourceTest.java` | 1 | 40 | 0 | 9 |
| `common/block/harbinger/SanguineOmenResourceTest.java` | 1 | 38 | 0 | 11 |
| `common/mission/HarbingerArtificerFittingSourceTest.java` | 1 | 38 | 0 | 6 |
| `client/render/item/QliphothSeedItemRendererSourceTest.java` | 1 | 36 | 0 | 2 |
| `client/screen/skilltree/harbinger/ManipulationsDetailPanelSourceTest.java` | 1 | 35 | 0 | 1 |
| `common/entity/boss/endgame/EndgameBossRewardResourceTest.java` | 1 | 35 | 0 | 6 |
| `common/entity/mob/monster/will/WillResourceSourceTest.java` | 1 | 35 | 0 | 5 |
| `common/entity/npc/dialogue/HarbingerArtificerNpcSourceTest.java` | 1 | 35 | 0 | 5 |
| `common/item/harbinger/SilentSeveranceDislocationSourceTest.java` | 1 | 35 | 0 | 1 |
| `common/item/harbinger/tool/living/LivingTorchReworkSourceTest.java` | 5 | 35 | 0 | 4 |
| `common/util/CrimsonFireVisualSourceTest.java` | 1 | 35 | 0 | 1 |
| `common/entity/boss/endgame/MycophantImplementationSourceTest.java` | 9 | 34 | 3 | 0 |
| `common/item/unstained/VestmentOfTheFinalMoltResourceTest.java` | 1 | 34 | 0 | 4 |
| `common/entity/mob/animal/CrimsonDoeVenousStriderResourceTest.java` | 1 | 32 | 0 | 9 |
| `common/block/harbinger/ScarletVanityResourceTest.java` | 1 | 31 | 0 | 4 |
| `common/mission/FirstSeparationAssignmentSourceTest.java` | 2 | 31 | 0 | 3 |
| `common/item/harbinger/SilentSlippingNoClipSourceTest.java` | 1 | 30 | 0 | 1 |
| `common/item/harbinger/tool/living/LivingStaffArmamentSourceTest.java` | 1 | 30 | 0 | 9 |
| `common/block/harbinger/DendriticDistributorSynapticLoadoutSourceTest.java` | 1 | 29 | 0 | 3 |
| `common/item/armor/PrismaticArmorModelResourceTest.java` | 1 | 28 | 0 | 3 |
| `common/lore/SettledLoreSynchronizationSourceTest.java` | 1 | 28 | 0 | 4 |
| `common/mission/HarbingerAssignmentReturnReadySourceTest.java` | 1 | 28 | 0 | 2 |
| `common/mission/FirstBloodcraftAssignmentSourceTest.java` | 2 | 27 | 0 | 1 |
| `common/mission/HarbingerAssignmentStructureSourceTest.java` | 1 | 26 | 0 | 3 |
| `compat/jei/LivingWeaponGraftJeiIntegrationTest.java` | 1 | 26 | 0 | 1 |
| `client/render/world/rite/escalation/RiteWorldSourceTest.java` | 8 | 25 | 1 | 1 |
| `common/creative/HemomancyCreativeTabsSourceTest.java` | 1 | 25 | 0 | 1 |
| `common/entity/npc/dialogue/VicarBloodCraftingAssignmentSourceTest.java` | 1 | 25 | 0 | 1 |
| `common/item/harbinger/memories/LivingWeaponGraftSourceTest.java` | 1 | 25 | 0 | 3 |
| `common/block/harbinger/ScryingPodiumDiagnosticsResourceTest.java` | 1 | 24 | 0 | 1 |
| `common/item/harbinger/PhantasmalMasqueradeSourceTest.java` | 1 | 24 | 0 | 2 |
| `common/lore/SupportingLoreCanonSourceTest.java` | 1 | 24 | 0 | 3 |
| `common/entity/boss/annetta/AnnettaCanonSourceTest.java` | 1 | 23 | 0 | 2 |
| `common/entity/summon/MorphlingPolypResourceTest.java` | 1 | 22 | 0 | 7 |
| `common/item/armor/FinalBloodLustArmorModelResourceTest.java` | 1 | 22 | 0 | 3 |
| `common/item/harbinger/EnzymeReagentEconomyResourceTest.java` | 1 | 22 | 0 | 17 |
| `common/resource/ReleaseResourceIntegrityTest.java` | 1 | 22 | 0 | 25 |
| `client/font/AbocipherUiVeilSourceTest.java` | 1 | 21 | 0 | 1 |
| `common/manipulation/animus/HematicRiposteSourceTest.java` | 5 | 21 | 0 | 6 |
| `common/recipe/ArmorPreparationResourceTest.java` | 1 | 20 | 0 | 12 |
| `common/entity/mob/animal/VerdigrisMothResourceTest.java` | 1 | 19 | 0 | 5 |
| `common/entity/summon/PuppeteerSummonVisualResourceTest.java` | 1 | 19 | 0 | 2 |
| `common/rite/harbinger/RingGatingServerSourceTest.java` | 5 | 19 | 0 | 2 |
| `client/render/SilentArchonPlayerCoreRenderSourceTest.java` | 1 | 18 | 0 | 1 |
| `client/render/world/SilentArchonMonolithDepthSourceTest.java` | 1 | 18 | 0 | 1 |
| `common/item/harbinger/memories/BloodStainedStonePlacementResourceTest.java` | 1 | 18 | 0 | 3 |
| `common/resource/LanternTickResourceTest.java` | 1 | 18 | 6 | 9 |
| `common/capability/player/harbinger/bestiary/SpecimenBestiaryDefinitionsSourceTest.java` | 1 | 17 | 0 | 2 |
| `common/entity/mob/animal/PeacockSpiderAndVampireBatModelTextureTest.java` | 4 | 17 | 5 | 6 |
| `common/manipulation/BloodBindingManipulationSourceTest.java` | 1 | 17 | 6 | 5 |
| `common/block/harbinger/SaintRelicEncounterResourceTest.java` | 1 | 16 | 0 | 5 |
| `client/render/tile/harbinger/functional/MnemonicReliquaryModelSourceTest.java` | 5 | 15 | 1 | 6 |
| `common/entity/boss/endgame/VesperMountArsenalResourceTest.java` | 2 | 15 | 0 | 1 |
| `common/entity/mob/arthropod/VenomRibCentipedeRulesTest.java` | 4 | 15 | 8 | 4 |
| `common/entity/mob/monster/TemperMobSpawnRulesSourceTest.java` | 1 | 15 | 0 | 7 |
| `common/mission/AlchemistEnzymeMasteryAssignmentSourceTest.java` | 1 | 15 | 0 | 3 |
| `client/render/entity/mob/will/WillRendererSourceTest.java` | 1 | 14 | 0 | 1 |
| `client/render/tile/harbinger/crafting/VialCentrifugeModelSourceTest.java` | 4 | 14 | 1 | 7 |
| `common/capability/player/harbinger/scar/fungal/FungalScarRosterResourceTest.java` | 1 | 14 | 2 | 8 |
| `common/entity/npc/dialogue/AlchemistDialogueScopeTest.java` | 2 | 14 | 0 | 1 |
| `common/item/MonolithFragmentResourceTest.java` | 1 | 14 | 0 | 2 |
| `common/worldgen/terrain/cortical/CorticalArchipelagoFeatureSourceTest.java` | 7 | 14 | 4 | 5 |
| `compat/jei/HematicArmatureJeiIntegrationTest.java` | 1 | 14 | 0 | 1 |
| `common/block/WaterloggableDecorativeBlocksTest.java` | 1 | 13 | 0 | 1 |
| `common/block/harbinger/BloodCrystalGrowthResourceTest.java` | 1 | 13 | 0 | 6 |
| `common/entity/summon/PuppeteerSummonStructureTest.java` | 3 | 13 | 0 | 0 |
| `common/item/harbinger/tile/SpecimenJarItemRendererSourceTest.java` | 1 | 13 | 0 | 1 |
| `common/worldgen/structure/vagrantmind/VagrantMindPlacementSourceTest.java` | 6 | 13 | 0 | 3 |
| `client/particle/AbocipherParticleResourceTest.java` | 1 | 12 | 0 | 2 |
| `common/block/GourdPresentationResourceTest.java` | 1 | 12 | 0 | 3 |
| `common/effect/MnemonicPotionSourceTest.java` | 1 | 12 | 0 | 4 |
| `client/render/tile/harbinger/crafting/HematicArmatureModelSourceTest.java` | 6 | 11 | 1 | 6 |
| `client/render/tile/harbinger/functional/DendriticDistributorSelectorSourceTest.java` | 2 | 11 | 5 | 1 |
| `common/capability/player/shared/skill/ToggleableSkillIntegrationSourceTest.java` | 1 | 11 | 0 | 1 |
| `common/entity/boss/endgame/VesperEveningStarPresentationSourceTest.java` | 3 | 11 | 0 | 1 |
| `common/item/harbinger/morphlings/MorphlingStage4To8SourceTest.java` | 1 | 11 | 0 | 1 |
| `common/block/LivingWorkshopResourceTest.java` | 1 | 10 | 0 | 5 |
| `common/block/OrganicPrismResourceTest.java` | 1 | 10 | 0 | 6 |
| `common/capability/player/unstained/ClarityBiologyWiringSourceTest.java` | 1 | 10 | 0 | 1 |
| `common/entity/mob/monster/BloodDrunkPuppeteerBehaviorSourceTest.java` | 1 | 10 | 0 | 1 |
| `common/entity/npc/dialogue/CircusDiscoveryIntegrationSourceTest.java` | 1 | 10 | 0 | 2 |
| `client/model/entity/summon/PaleIntercessionAssetContractTest.java` | 7 | 9 | 6 | 8 |
| `common/block/PuppeteersWoolResourceTest.java` | 1 | 9 | 0 | 6 |
| `common/item/harbinger/GrinningMaskRenameResourceTest.java` | 1 | 9 | 0 | 11 |
| `common/mission/HarbingerAssignmentLedgerPortraitSourceTest.java` | 1 | 9 | 0 | 5 |
| `client/screen/overlay/MicroscopeSpecialSampleVisualSourceTest.java` | 2 | 8 | 1 | 11 |
| `common/item/harbinger/HarbingerArmorTextureResourceTest.java` | 1 | 8 | 0 | 11 |
| `common/manipulation/HematicCommandWiringSourceTest.java` | 1 | 8 | 0 | 2 |
| `common/manipulation/ManipulationDisplayNameSourceTest.java` | 4 | 8 | 1 | 1 |
| `compat/jei/JeiPurposeCategorySourceTest.java` | 3 | 8 | 0 | 1 |
| `client/particle/DaemonDiffuseGlowParticleResourceTest.java` | 1 | 7 | 0 | 1 |
| `client/render/item/harbinger/crossbar/MarionetteCrossbarModelResourceTest.java` | 3 | 7 | 5 | 2 |
| `client/render/world/rite/CardinalRiteVisualsSourceTest.java` | 3 | 7 | 0 | 1 |
| `common/block/HematicIronDoorWaterloggingTest.java` | 1 | 7 | 0 | 1 |
| `common/block/ScryingPodiumShaderResourceTest.java` | 1 | 7 | 0 | 1 |
| `common/block/VenousWallResourceTest.java` | 1 | 7 | 0 | 2 |
| `common/block/harbinger/crafting/StationTierPersistenceResourceTest.java` | 3 | 7 | 0 | 3 |
| `common/entity/mob/aquatic/PrismCuttleRulesTest.java` | 1 | 7 | 5 | 4 |
| `common/entity/mob/monster/BloodDrunkPuppeteerPolishTest.java` | 3 | 7 | 2 | 3 |
| `common/manipulation/HeartManipulationWiringSourceTest.java` | 1 | 7 | 0 | 2 |
| `common/recipe/ArmatureBloodlustVicarGateSourceTest.java` | 1 | 7 | 0 | 12 |
| `common/worldgen/DynastyCastleWorldgenSourceTest.java` | 2 | 7 | 0 | 3 |
| `common/worldgen/terrain/cortical/CorticalDriftBiomeRegistrationSourceTest.java` | 5 | 7 | 2 | 1 |
| `client/render/BloodPoolSquareResourceTest.java` | 2 | 6 | 0 | 1 |
| `client/render/cinematic/scene/SaintRiseTest.java` | 6 | 6 | 5 | 1 |
| `common/entity/MyelinBorerClimbingSourceTest.java` | 2 | 6 | 0 | 1 |
| `common/item/shared/CanonicalBlueprintRewardSourceTest.java` | 3 | 6 | 0 | 1 |
| `common/worldgen/terrain/cortical/CorticalDriftBlockPaletteSourceTest.java` | 5 | 6 | 0 | 2 |
| `mixin/MixinConfigResourceTest.java` | 1 | 6 | 0 | 1 |
| `client/render/world/rite/OfferingDissolveRulesTest.java` | 5 | 5 | 2 | 0 |
| `common/item/harbinger/FinalBloodLustArmorResourceTest.java` | 1 | 5 | 0 | 3 |
| `common/manipulation/stillarts/PaleIntercessionRewardTest.java` | 4 | 5 | 0 | 0 |
| `common/mission/CondenserTeachingResourceTest.java` | 4 | 5 | 3 | 3 |
| `common/worldgen/structure/circus/CircusPavilionWorldgenResourceTest.java` | 3 | 5 | 1 | 6 |
| `client/model/entity/boss/endgame/MycophantModelSourceTest.java` | 4 | 4 | 1 | 5 |
| `client/render/cinematic/scene/VesperSceneTimingTest.java` | 4 | 4 | 2 | 0 |
| `client/render/layer/player/AvatarFirstPersonRendererTest.java` | 5 | 4 | 0 | 0 |
| `client/render/world/NerveCommandGeometryTest.java` | 2 | 4 | 1 | 0 |
| `common/entity/boss/annetta/AnnettaDialogueSourceTest.java` | 2 | 4 | 0 | 1 |
| `common/item/harbinger/PlayerFacingAmountFormattingTest.java` | 2 | 4 | 2 | 0 |
| `common/item/harbinger/tile/SpecimenJarCaptureSourceTest.java` | 1 | 4 | 0 | 1 |
| `client/render/world/QliphothMonolithCapShaderTest.java` | 1 | 3 | 1 | 1 |
| `common/entity/MyelinBorerLootSourceTest.java` | 3 | 3 | 0 | 2 |
| `common/entity/npc/circus/CircusPerformerEquipmentSourceTest.java` | 2 | 3 | 0 | 0 |
| `common/event/TransientServerStateLifecycleTest.java` | 4 | 3 | 0 | 0 |
| `common/mission/MnemonicTerminologySourceTest.java` | 3 | 3 | 0 | 2 |
| `common/recipe/ProgressionResourceIntegrityTest.java` | 5 | 3 | 0 | 2 |
| `common/resource/PhaseThreeSerpentUtilityResourceTest.java` | 1 | 3 | 0 | 4 |
| `client/data/QliphothBloomClientDataTest.java` | 2 | 2 | 0 | 0 |
| `client/player/CastingDocsSourceTest.java` | 3 | 2 | 0 | 0 |
| `client/render/cinematic/scene/NaeglerophaeonIntroTest.java` | 2 | 2 | 1 | 0 |
| `common/block/harbinger/MortalDisplayActivationMessageTest.java` | 1 | 2 | 0 | 1 |
| `common/entity/mob/monster/HematicConstructResourceTest.java` | 1 | 2 | 0 | 1 |
| `common/event/SanguineCondenserProjectionSourceTest.java` | 2 | 2 | 0 | 1 |
| `common/item/harbinger/morphlings/MorphlingEnvironmentWiringSourceTest.java` | 1 | 2 | 0 | 1 |
| `common/item/shared/ScaleGripRulesTest.java` | 1 | 2 | 1 | 0 |
| `common/entity/MyelinBorerSpawnSourceTest.java` | 2 | 1 | 0 | 1 |
| `common/entity/projectile/LivingFlailReworkSourceTest.java` | 4 | 1 | 0 | 1 |
| `common/recipe/WorkingCraftPlayerCopyTest.java` | 2 | 1 | 0 | 1 |

### C2. Trim: mostly real checks with a few pins (cut the pin lines)

| File | Tests | Pins | Real asserts |
|---|---|---|---|
| `client/screen/overlay/IronheartedClientRegressionSourceTest.java` | 9 | 21 | 24 |
| `common/worldgen/FieldMycologyResourceTest.java` | 14 | 16 | 31 |
| `client/screen/skilltree/harbinger/BestiaryEntityPreviewSourceTest.java` | 1 | 8 | 12 |
| `common/item/harbinger/OrbOfPerspectiveResourceTest.java` | 1 | 8 | 10 |
| `client/player/WaistPivotRulesTest.java` | 9 | 7 | 17 |
| `client/render/outpouring/OutpouringScreenPassesTest.java` | 6 | 7 | 12 |
| `common/recipe/PuppeteerCardinalOrdealResourceTest.java` | 4 | 6 | 7 |
| `client/render/cinematic/scene/AnnettaSceneTimingTest.java` | 6 | 5 | 10 |
| `client/screen/overlay/MorphlingStaticSpriteTest.java` | 4 | 5 | 15 |
| `common/entity/mob/animal/HematicBurrowerRulesTest.java` | 1 | 5 | 6 |
| `common/entity/npc/circus/CircusCarouselResourceTest.java` | 2 | 5 | 9 |
| `common/recipe/BloodInfusionRecipeResourceTest.java` | 3 | 5 | 8 |
| `common/recipe/CardinalRiteProgressionResourceTest.java` | 14 | 5 | 18 |
| `client/render/world/CardinalRiteFogShaderResourceTest.java` | 3 | 4 | 5 |
| `client/render/world/DeadlyGazeGeometryTest.java` | 4 | 4 | 5 |
| `client/render/world/WorkingCraftSwallowRulesTest.java` | 11 | 4 | 22 |
| `common/manipulation/verb/FirstConversionsDataTest.java` | 5 | 4 | 17 |
| `common/resource/HematicStakeBloodStructureRecipeTest.java` | 2 | 4 | 11 |
| `common/resource/WarpChairAssetTest.java` | 4 | 3 | 18 |
| `common/worldgen/NaeglerophaeonResourcesTest.java` | 3 | 3 | 10 |
| `common/worldgen/terrain/phlegethontic/PhlegethonticRegistrationTest.java` | 5 | 3 | 16 |
| `client/render/world/BloodAneurysmGeometryTest.java` | 4 | 2 | 3 |
| `client/render/world/CongeatioStructureTest.java` | 3 | 2 | 2 |
| `client/render/world/PhoenixDebtGeometryTest.java` | 4 | 2 | 6 |
| `client/render/world/StillArtRingsTest.java` | 3 | 2 | 2 |
| `client/render/world/TierThreeVisualsTest.java` | 4 | 2 | 2 |
| `client/render/world/WorldRiteFinaleRulesTest.java` | 4 | 2 | 11 |
| `client/render/world/zone/RiteZoneBoundaryRulesTest.java` | 4 | 2 | 10 |
| `common/entity/mob/animal/LeechResourceTest.java` | 2 | 2 | 3 |
| `common/entity/npc/circus/CircusFacultyResourceTest.java` | 1 | 2 | 8 |
| `client/model/entity/mob/animal/CrimsonDoeRedesignTest.java` | 3 | 1 | 9 |
| `common/entity/summon/PuppeteerSummonTextureUvTest.java` | 8 | 1 | 25 |
| `common/manipulation/family/ManipulationFamilyRegistryTest.java` | 9 | 1 | 26 |
| `common/manipulation/outpouring/OutpouringWorldEffectsTest.java` | 3 | 1 | 1 |
| `common/tile/harbinger/crafting/SomaticLoomMissingEnzymeFeedbackTest.java` | 2 | 1 | 1 |
| `client/player/tracks/CastingTracksTest.java` | 13 | 0 | 25 |
| `client/render/world/SchoolStateVisualRulesTest.java` | 5 | 0 | 20 |
| `common/data/DataCoverageResourceTest.java` | 6 | 0 | 6 |
| `common/effect/MobEffectIconCoverageResourceTest.java` | 1 | 0 | 0 |
| `common/entity/boss/endgame/VesperManipulationCoverageTest.java` | 4 | 0 | 9 |
| `common/entity/mob/animal/LuminalCicadaResourceTest.java` | 1 | 0 | 0 |
| `common/item/harbinger/memories/MemoryOverlayResourceTest.java` | 1 | 0 | 0 |
| `common/lang/LangCoverageTest.java` | 4 | 0 | 4 |
| `common/manipulation/moveset/MovesetLoomCoverageTest.java` | 6 | 0 | 8 |

