# Crasis Gauge Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or
> superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the Titration Bandolier with the Crasis Gauge: a bracer on the off-hand forearm whose face shows the
humoral compass, raised into view with a held key, with a small dial seated in the Living HUD as the fallback.

**Architecture:** The Bandolier's item, slot, gift and flag are renamed in place. One pure geometry class turns a
`HumoralReading` and the Temper pools into a needle and eight well steps for every view. The bracer is a render layer
on the off-hand arm; the glance is client state with a key, a first-person hand renderer, a third-person pose and a
two-payload relay for onlookers. In the HUD the `vials` part becomes a `dial` part seated like the Morphling jar.

**Tech Stack:** NeoForge 1.21.1, Java 21, JUnit 5, NeoForge GameTests, review clients for stills.

**Spec:** `docs/superpowers/specs/2026-12-03-crasis-gauge-design.md`

## Global Constraints

- Item id `hemomancy:crasis_gauge`; the Bandolier is removed outright (no alias, no migration); removed art and code
  go to `removed_assets/2026-12-03-crasis-gauge/`.
- The gauge sits on the off-hand forearm: `player.getMainArm().getOpposite()`.
- No text on the face or the HUD dial; precise numbers stay on the Scrying Constitution tab.
- Materials: hematic iron, bone, lacquer, vivianite glass; no copper, brass or bronze.
- Player text is `en_us.json` keys; the Alchemist's lines follow `docs/NPC_VOICES.md`; spell it "humor".
- Every animation reads `client/render/AnimationTime`; easing through `HemoEasing`; no vanilla particles.
- New payloads bump `PacketHandler.PROTOCOL_VERSION` (77 → 78) and rewrite `src/test/resources/network/payload-registry.txt`.
- Session maps register with `TransientServerStateEvents`; serverbound payloads go through `ServerboundGuards` and
  `ServerboundRateLimiter`.
- Windows commands from the project root, one Gradle process at a time; no commits (the owner commits).

## Review Focus

1. A left-handed player: the bracer, the raised arm and the hidden off-hand item are all on the right side.
2. The glance key held through an action: the action goes ahead, the wrist lowers, and it stays down until the key is
   pressed again.
3. Another player's gauge: an idle face (no needle, dim wells) unless their paroxysm cue is live, then the red flare.
4. HUD mode `wrist` with the gauge worn: no Temper part at all, the layout identical to wearing nothing in the slot.
5. A watcher who starts tracking a player mid-glance sees the arm raised (the start-tracking resend).

---

### Task 1: The Bandolier becomes the Crasis Gauge

**Files (rename in place; the recon list in the ledger is the full surface):**
- `common/item/harbinger/tool/TitrationBandolierItem.java` → `CrasisGaugeItem.java`
- `common/mission/alchemist/TitrationBandolierGift.java` → `CrasisGaugeGift.java`
- `common/init/ItemInit.java:939` (`crasis_gauge`), `common/init/CreativeTabGroup.java:31`
- `common/capability/player/harbinger/equipment/HarbingerEquipmentType.java` (`BANDOLIER(9)` → `GAUGE(9)`)
- `common/menu/HarbingerEquipmentMenu.java` (`GAUGE_SLOT_INDEX = 9`, `GAUGE_MENU_SLOT`, the slot, quickMove)
- `HarbingerEquipmentEntityEventHandler`, `SyncEquipmentLayerVisibilityPacket` (field `gaugeVisible`),
  `ToggleEquipmentLayerVisibilityPacket`, `client/screen/tile/functional/HarbingerEquipmentScreen.java`
- `common/capability/player/harbinger/temperament/BloodTemper.java` (`gaugeGiven()`, `markGaugeGiven()`, NBT
  `gauge_given`)
- `common/entity/npc/dialogue/route/AlchemistDialogueEvents.java:16,39`, `CoreLoopLessonRoutes.java:18` (Javadoc)
- `client/screen/overlay/BloodVolumeOverlay.java` (`wearsGauge`)
- Resources: item model `crasis_gauge.json`, `textures/item/crasis_gauge.png`,
  `textures/gui/empty_crasis_gauge_slot_background.png`, recipe `data/hemomancy/recipe/crasis_gauge.json`
  (shaped `["IBI","SVS"]`: I `hemomancy:hematic_iron_scrap`, B `minecraft:bone`, S `hemomancy:sinew_cord`,
  V `hemomancy:vivianite_glass`), lang keys `item.hemomancy.crasis_gauge`, `.tooltip`,
  `screen.hemomancy.scarlet_vanity.gauge_slot`, `hemomancy.dialogue.event.alchemist_gauge_given`
- Frozen files: `src/gameTest/resources/frozen/registry-ids.txt`, `frozen/creative-tab-order.txt`
- Tests: `HarbingerEquipmentTypeTest`, `TemperGuardrailTest:31-32` (allow-listed path),
  `CoreLoopLessonGameTests` (the three Bandolier tests and helpers renamed), `TemperRackReview:183`,
  `VanityMirrorClientReview:50-52,107-108`
- Untouched: the Circus knife-thrower's knife bandolier.

**Interfaces:**
- Produces: `ItemInit.crasis_gauge`, `CrasisGaugeItem`, `HarbingerEquipmentMenu.GAUGE_SLOT_INDEX` (9),
  `HarbingerEquipmentType.GAUGE`, `CrasisGaugeGift.give(ServerPlayer)` and `LESSON = "temper"`,
  `BloodTemper.gaugeGiven()` / `markGaugeGiven()`, `CrasisGauges.worn(Player) -> boolean` (new, in
  `common/item/harbinger/tool/`: the stack in slot 9 is a `CrasisGaugeItem`; every reader uses it).

- [ ] **Step 1: Rename the tests first** — `HarbingerEquipmentTypeTest` asserts `GAUGE_SLOT_INDEX == 9` and
  `HarbingerEquipmentType.GAUGE`; `CoreLoopLessonGameTests` becomes `theAlchemistsTemperLessonGivesTheGaugeOnce`,
  `theGaugeWaitsForRoomAndIsNotGivenOutOfTurn`, `aLostGaugeCanBeCrafted` (recipe `crasis_gauge`).
- [ ] **Step 2: Watch them fail** — `./gradlew.bat test --tests "*HarbingerEquipmentTypeTest"`: compile failure.
- [ ] **Step 3: Rename** every file above; the item icon and slot background come from `tools/gui/living_hud_art.py`
  (rename its `bandolier()` and `bandolier_slot()` to `gauge_icon()` and `gauge_slot()`: a round vivianite face on an
  iron-and-bone strap). The worn Bandolier model, layer and `tools/model_export/titration_bandolier.py` stay until
  Task 3 replaces them. Add the two frozen ids and the tab entry, drop the Bandolier's.
- [ ] **Step 4: Pass** — `./gradlew.bat test --tests "*HarbingerEquipmentTypeTest" --tests "*TemperGuardrailTest"`,
  then `./gradlew.bat runCoreLoopGameTestServer` (the gift tests). The route fingerprint at `route-fingerprints.txt:662`
  changes with the gift line; adopt the actual file after reading its diff.

---

### Task 2: The dial's geometry

**Files:**
- Create: `client/render/gauge/CrasisDial.java` (pure: no client classes)
- Test: `src/test/java/com/vincenthuto/hemomancy/client/render/gauge/CrasisDialTest.java`

**Interfaces:**
- Produces: `record CrasisDial(boolean lit, boolean slack, float needleAngle, float needleLength, int[] wells,
  NeedleTone tone)`; `enum NeedleTone { PALE, LEANING, CRISIS }`; `static final int WELL_STEPS = 4`;
  `static CrasisDial of(HumoralReading reading, float[] pools, float[] caps, boolean bloodActive)`;
  `static CrasisDial idle()`; `static float wellAngle(EnumBloodTemper t)` (= `HumoralRules.angle`).
  - `lit` = blood active. `slack` = `!reading.settled()` (needle hangs straight down, angle -90, length 0.6).
  - Settled: `needleAngle = reading.angle()`, `needleLength = max(0.12, reading.imbalance())`.
  - `tone`: `EUKRASIA` band → `PALE`, `LEANING` → `LEANING`, `DYSKRASIA` → `CRISIS`.
  - `wells[ordinal] = round(WELL_STEPS * clamp(pool / cap, 0, 1))`.
  - `idle()`: lit, slack, all wells 0 (another player's face).

- [ ] **Step 1: Tests** in `CrasisDialTest`: `aSettledReadingPointsTheNeedle` (Flammeus 120 at D3 reading → angle 0,
  length 1, tone `CRISIS`); `anUnsettledReadingHangsSlack` (`reading.unsettled()` → slack, angle -90, length 0.6);
  `aBalancedBodyKeepsAShortPaleNeedle` (Flammeus 100 + Congeatio 100 → length 0.12, `PALE`); `wellsStepByFill`
  (pool 0 / 10 / 20 / 40 of cap 40 → 0 / 1 / 2 / 4); `inactiveBloodIsDark` (`lit` false); `idleIsBlank`.
- [ ] **Step 2: Fail** — `./gradlew.bat test --tests "*CrasisDialTest"`.
- [ ] **Step 3: Implement** `CrasisDial`.
- [ ] **Step 4: Pass** — same command.

---

### Task 3: The bracer on the forearm

**Files:**
- Create: `client/model/armor/CrasisGaugeModel.java` (hand-written `EntityModel`, like the Bandolier's: parts `bracer`,
  `face`, `lancet`; `LAYER = new ModelLayerLocation(Hemomancy.rloc("crasis_gauge"), "main")`)
- Create: `client/render/layer/player/CrasisGaugeLayer.java`
- Create: `client/render/gauge/CrasisFaceRenderer.java` (draws a `CrasisDial` on a face of given size in a `PoseStack`:
  the eight marks in their Temper colours, the needle, the wells, full bright; used by the layer and the glance)
- Create: `tools/model_export/crasis_gauge.py` (writes `textures/entity/crasis_gauge.png` with the model's UVs)
- Modify: `client/event/LayerEvents.java:101-102,388` (register the gauge layer and model, drop the Bandolier's)
- Remove to `removed_assets/2026-12-03-crasis-gauge/`: `TitrationBandolierModel`, `TitrationBandolierLayer`,
  `tools/model_export/titration_bandolier.py`, `textures/entity/titration_bandolier.png`

**Interfaces:**
- Consumes: `CrasisGauges.worn`, `CrasisDial`, `HumoralConstitution.of`, `BloodTemper` pools and `TemperCharge.cap`.
- Produces: `CrasisFaceRenderer.draw(PoseStack, MultiBufferSource, CrasisDial, float faceSize, boolean flare,
  float alpha)`; `CrasisGaugeLayer.dialFor(Player) -> CrasisDial` (the local player's live dial; `idle()` for others).

- The layer attaches to `getParentModel().leftArm` or `rightArm` by the off-hand side
  (`player.getMainArm().getOpposite()`), honours `equipment.isRenderLayerVisible(GAUGE_SLOT_INDEX)` and invisibility,
  and draws the face with `flare` true while `ManipulationVisualRenderer.liveCue(player.getId(),
  Form.PAROXYSM_SURGE) != null` (needle pinned at the rim in red, wells emptying when the cue retires).
- No first-person drawing here (vanilla does not draw an empty off-hand arm); Task 4 draws the raised arm.

- [ ] **Step 1: Test** `CrasisGaugeLayerTest.dialForAnotherPlayerIsIdle` is not possible without a client; instead
  extend `CrasisDialTest` with `flareOverridesTheNeedle` for a pure helper `CrasisDial.flared()` (needle angle kept,
  length 1, tone `CRISIS`, wells 0) that the renderer uses.
- [ ] **Step 2: Fail**, **Step 3: Implement** the model, texture script, face renderer and layer.
- [ ] **Step 4: Pass** — `./gradlew.bat test --tests "*CrasisDialTest" --tests "*VanillaParticleRatchetTest"
  --tests "*RenderTypeCachingGuardrailTest" --tests "*AnimationTimeGuardrailTest"`, then `./gradlew.bat classes`.
- [ ] **Step 5: See it** — `./gradlew.bat runVanityMirrorReviewClient` with its bandolier shots renamed to the gauge
  (`9-gauge-armoured`, `10-gauge-bare`); read the stills.

---

### Task 4: The glance

**Files:**
- Create: `client/player/CrasisGlance.java` (client state: `tick()`, `cancel()`, `progress(float partial)`,
  `raised()`, `clear()`)
- Create: `client/player/CrasisGlancePose.java` (third person: `static boolean apply(Player, HumanoidModel<?>, float)`)
- Create: `client/event/CrasisGlanceHandEvents.java` (`@SubscribeEvent(priority = EventPriority.HIGH)
  renderHand(RenderHandEvent event)`)
- Create: `common/item/harbinger/tool/CrasisGlanceRules.java` (pure: `RAISE_TICKS = 7`, `progress(int ticksSince,
  boolean raising) -> float`)
- Create: `common/network/capa/harbinger/CrasisGlancePacket.java` (`playToServer`, `boolean raised`)
- Create: `common/network/capa/harbinger/PacketSyncCrasisGlance.java` (`playToClient`, `int entityId, boolean raised`)
- Create: `common/item/harbinger/tool/CrasisGlancePresence.java` (server: session `Set<UUID>` of raised players,
  `raise(ServerPlayer, boolean)` refusing without a worn gauge, `onStartTracking` resend, `logout`,
  `clearSessionState`)
- Modify: `client/registry/KeyMappings.java` (`crasisGlance`, `"key.hemomancy.crasis_glance.desc"`, `GLFW_KEY_V`,
  category `key.hemomancy.category`), `client/event/ClientInputEvents.java` (`CrasisGlance.tick()` in
  `handleCommonClientTickInput`; `cancel()` in `onLashTap`'s `InteractionKeyMappingTriggered` for every attack, use
  and pick), `ManipulationChargeInput` (cancel on a cast send), `MovesetFlickInput` and `MovesetMoveInput` (cancel on
  a send), `ClientSessionEvents` (`CrasisGlance.clear()`), `client/player/PlayerAnimationRegistry.java`
  (`claims("crasis_glance", …)` first among the claiming entries), `ClientBridge` / `ClientBridgeImpl`
  (`onlookerGlance(Player) -> boolean`), `client/network/ClientboundStateHandlers.java`, `PacketHandler`
  (registrations, `PROTOCOL_VERSION = "78"`), `TransientServerStateEvents`, `SoundInit` (`CRASIS_GLANCE =
  registerSoundEvent("item.crasis_gauge.glance")`) and `sounds.json` (root entry, a vanilla `item.spyglass.use` event
  at pitch 1.6, subtitle `subtitle.hemomancy.item.crasis_gauge.glance`)
- Tests: `src/test/.../item/harbinger/tool/CrasisGlanceRulesTest.java`; `PlayerAnimationGuardrailTest` (pin
  `CrasisGlanceHandEvents` at `HIGH`); `payload-registry.txt`; GameTest `CrasisGlanceGameTests`
  (`@GameTestHolder("temper_validation")`, batch `crasis`)

**Interfaces:**
- Consumes: `CrasisGauges.worn`, `CrasisFaceRenderer.draw`, `CrasisGaugeLayer.dialFor`.
- Produces: `CrasisGlance.progress(partial)` (0 lowered … 1 raised) read by the hand renderer and the local player's
  pose; `ClientBridge.onlookerGlance(Player)` read by the pose for others.
- **Rules:** raising needs the key down, no screen open, the gauge worn, `CameraTakeovers.position(partial) == null`
  and not `Paralysis.blocksActions`. `cancel()` lowers at once and latches until the key is released and pressed
  again. Damage cancels (`player.hurtTime > 0 && player.hurtTime == player.hurtDuration`, the idiom in
  `ManipulationChargeInput:114`). A raise and a lower each send `CrasisGlancePacket` once (rate-limited); the server
  relays `PacketSyncCrasisGlance` with `PacketHandler.sendToTrackers`.
- **First person:** while `progress > 0`, the `OFF_HAND` event is cancelled (its item not drawn) and the `MAIN_HAND`
  event draws, before vanilla, the off-hand arm rising by `progress` toward the lower inner view with the bracer and
  its face, lit full bright, as `EquippedMorphlingHandRenderer` draws on an arm. Framing is tuned by eye.
- **Third person:** the off-hand arm raised (x about -1.25 rad, y toward the body about 0.45) and the head tilted down
  about 0.25, blended by progress, sleeves copied as `StaffGripPose` does.

- [ ] **Step 1: Tests** — `CrasisGlanceRulesTest`: `progress` is 0 at 0 ticks raising, 1 at 7, eased between, and
  falls back the same way lowering. GameTests (gauge in slot 9 unless stated): `aRaiseIsRecordedAndALowerClearsIt`
  (`raise(player, true)` → `raised(player)`; `raise(player, false)` → not), `noGaugeNoRaise` (no gauge: refused, not
  raised), `aLateWatcherIsToldItIsRaised` (`packetFor(player).raised()` after a raise), `logoutLowers`
  (`TransientServerStateEvents.endPlayerSession` → not raised). `CrasisGlancePresence` therefore also produces
  `raised(Player) -> boolean` and `packetFor(ServerPlayer) -> PacketSyncCrasisGlance`.
- [ ] **Step 2: Fail** — `./gradlew.bat test --tests "*CrasisGlanceRulesTest"` and `compileGameTestJava`.
- [ ] **Step 3: Implement** everything above.
- [ ] **Step 4: Pass** — `./gradlew.bat test --tests "*CrasisGlanceRulesTest" --tests "*PlayerAnimationGuardrailTest"
  --tests "*PayloadProtocolVersionTest" --tests "*NetworkPackageGuardrailTest" --tests "*SessionStateRegistryTest"
  --tests "*SoundEventDefinitionGuardrailTest" --tests "*HardCodedEnglishGuardrailTest"`, then
  `./gradlew.bat runTemperGameTestServer`.
- [ ] **Step 5: See it** — the onlooker pair (`tools/review/review-onlooker.ps1`) or a scripted still of the raised
  wrist in first person; read the stills.

---

### Task 5: The HUD dial

**Files:**
- Modify: `config/HemoClientConfig.java` (`CRASIS_GAUGE_DISPLAY = defineEnum("crasisGaugeDisplay",
  CrasisGaugeDisplay.WRIST)`, `enum CrasisGaugeDisplay { WRIST, HUD, BOTH }`; remove `SHOW_TEMPER_HUD` and its key;
  lang `hemomancy.configuration.crasisGaugeDisplay`)
- Modify: `client/screen/overlay/BloodHudLayout.java` (`temper` → `dial`; `fileName()` writes `dial_` where it wrote
  `vials_`; `Rect dialRect()` seated on the side opposite the jar, `DIAL = 28` square, with a graft polygon to the
  vessel like the jar's; with no vessel beside the reserve or alone; vial seats, `VialSeat`, `spine`, `VIAL_REACH`
  removed)
- Modify: `client/screen/overlay/bloodhud/HudAssembly.java`, `HudMasks`, `HudMasksLoader` (dial mask pair
  `blood_hud/crasis_dial_back`, `blood_hud/crasis_dial_front`, 28x28; stamped at `dialRect`; no baked vials)
- Modify: `client/screen/overlay/bloodhud/LivingHudRenderer.java` (`drawDial`: back, then `CrasisDial` drawn flat with
  `GuiGraphics` fills inside the face window, then front; `drawStreams` and `drawVials` removed)
- Modify: `client/screen/overlay/BloodVolumeOverlay.java` (`renderDial` in the jar's place in the draw order; dial shown
  when `CrasisGauges.worn` and the display is `HUD` or `BOTH`)
- Modify: `client/screen/overlay/HudVisibilityRules.java` (`showsDial(boolean gauge, CrasisGaugeDisplay mode)`,
  `showsCharmParts(boolean charm)`, `showsAnything(charm, dialShown)`)
- Modify: `client/screen/item/ScryingDiagnosticsScreen.drawConstitutionTab` (its point from `CrasisDial`'s geometry, so
  the views agree)
- Modify: `src/test/.../bloodhud/HudLayoutExport.java` (export `dial` states, no `_vials*` layers), then run
  `./gradlew.bat exportHudLayouts -Pforce`
- Modify: `tools/gui/living_hud_art.py` (`dial()` → `crasis_dial_back.png` and `crasis_dial_front.png`: a lacquered
  iron bezel, bone rim with eight well sockets, vivianite face)
- Remove to `removed_assets/2026-12-03-crasis-gauge/`: `TemperVialArt`, `BakedVials`, `TemperStream`,
  `TemperMarksOverlay`'s tooltip subscriber, `temper_vial_*` and `temper_socket_*` textures, every
  `layouts/*vials*` texture
- Tests: `BloodHudLayoutTest`, `HudAssemblyTest`, `HudVisibilityRulesTest`, `TemperVialArtTest` (removed)

**Interfaces:**
- Consumes: `CrasisDial`, `CrasisGauges.worn`.
- Produces: `BloodHudLayout(boolean blood, Reserve reserve, boolean dial, boolean jar, boolean mirrored)`,
  `dialRect()`.

- [ ] **Step 1: Tests** — `BloodHudLayoutTest`: `aDialStateIsNamedForIt` (`vessel_gourd_dial_jar_right`),
  `theDialSitsOppositeTheJarAndOverlapsNothing` (every one of the 64 states: `dialRect` intersects no other part's
  rect and lies inside the bounds), `mirroringSwapsTheDialSide`. `HudVisibilityRulesTest`:
  `wristModeShowsNoDial`, `hudAndBothShowTheDial`, `noGaugeNoDial`, `charmPartsIgnoreTheGauge`.
- [ ] **Step 2: Fail**, **Step 3: Implement**, draw the dial art, export the layouts.
- [ ] **Step 4: Pass** — `./gradlew.bat test --tests "*BloodHud*" --tests "*Hud*" --tests "*ScreenChromeGuardrailTest"
  --tests "*HudAndWorldDrawingGuardrailTest"`.
- [ ] **Step 5: See it** — `./gradlew.bat runTemperRackReviewClient` with its scenes set to `HUD` display; read the
  stills of the dial with and without the charm, jar and mirroring.

---

### Task 6: Teaching, docs and the full check

**Files:**
- `en_us.json`: `hemomancy.dialogue.event.alchemist_gauge_given` (the Alchemist straps it on: a lancet reads the blood,
  the needle shows the lean, the wells the pools; hold V to look; fit it at the Vanity; how to make one),
  `hemomancy.alchemist.craft.temper.catalysts.line2` (its last sentence names the gauge), the slot and tooltip lines,
  `key.hemomancy.crasis_glance.desc`, the config key; briefs in `dialogue_briefs/alchemist.json`
- Liber: `temperament/pages/temper.json` (the last sentence: the gauge at the wrist), `humoral_constitution.json` (a
  line on reading the needle and that the podium has the detail)
- Docs: `HEMOMANCY_REFERENCE.md` (the Temper HUD lines and a dated section), `CORE_LOOP.md`, `CORE_LOOP_TEACHING_LEDGER.md`,
  `LORE_REFERENCE.md` (the gauge as the Order's instrument), `OPEN_QUESTIONS.md` (rows: the gauge and dial look, the
  glance framing, the default display; UN-46 closed with the vials), wiki pages naming the Bandolier, the spec's status
- Fingerprints: `route-fingerprints.txt` adopted after reading the diff

- [ ] **Step 1: Write** the lines, pages and docs.
- [ ] **Step 2: Full check** — `./gradlew.bat test`, then `./gradlew.bat alphaCheck`. Expected: green, the known
  Slab flake (AT-flake) aside.
