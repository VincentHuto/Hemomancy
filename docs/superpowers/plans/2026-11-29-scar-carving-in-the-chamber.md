# Scar Carving in the Chamber: Implementation Plan

> **For agentic workers:** run the tasks in order, one at a time. Read `AGENTS.md`, the spec, this plan's header
> sections and your own task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the Cerebral Scarring Station and the Brazier learn burn with a carve performed inside the player's
Chamber of Will: Mind Spike into the Arbor, a cracked sky, and layered cuts on a brain with the Vivianite Scalpel.

**Architecture:** Scar recipes gain layers (one numbered 8x8 grid, one offering per layer). The Chamber's saved state
gains a cracked-sky fact and four Braziers per room. A server carve session reads the player's look each tick, as
Engram Weaving does, and owns every cut, price and refusal; the client detaches the camera through a small seam beside
the boss-scene camera, swaps in a void sky theme and draws the brain. Finished layers are durable in the scars
attachment.

**Tech stack:** Java 21, NeoForge 21.1.251, JUnit (`src/test`), NeoForge GameTests (`src/gameTest`), Python generators
in `tools/`.

**Spec:** `docs/superpowers/specs/2026-11-29-scar-carving-in-the-chamber-design.md`. Every item it marks (call) is
approved.

Paths: J = `src/main/java/com/vincenthuto/hemomancy/`, R = `src/main/resources/`, T = `src/test/java/com/vincenthuto/hemomancy/`,
G = `src/gameTest/java/com/vincenthuto/hemomancy/gametest/`.

## Global constraints

- No commits. Leave all work in the working tree.
- One Gradle process at a time, review clients included.
- The mod is unreleased: no save migration, no aliases. Deleted assets move to the untracked `removed_assets/` folder.
- Player-facing text is an `en_us.json` key. The Vein-Mason's lines follow his sheet in `docs/NPC_VOICES.md`.
- Blood is paid only through `BloodAccounting.pay` with a named `Source`. Kits go through `OwedRewards`.
- Session maps register their clears and logout removal in `TransientServerStateEvents`. Durable state is an attachment
  or the Chamber's saved data, never `getPersistentData()`.
- A payload added, removed or re-laid-out bumps `PacketHandler.PROTOCOL_VERSION` and rewrites
  `src/test/resources/network/payload-registry.txt`.
- Packages stay by function. Carve code goes in `J/common/encounter/carve/` and `J/client/render/world/scarcarve/`.
- World drawing comes from `WorldEffectDispatcher`; render types are cached; animation time is `AnimationTime`; easing
  is `HemoEasing`; particles are `HemoParticleData`, never vanilla. No bell, brass or copper in sound or art. No thick
  strands or noise-contour lines.
- Every number below is a first value and lives in `ScarCarvingRules`.
- GameTests are deterministic: own templates in the suite's namespace, conditions not delays, seeded rolls.
- After touching guarded code, update the matching allow-list in `src/test/resources/architecture/` and regenerate
  `docs/architecture/evidence/source-text-impact-map.csv` with `python gradle/source-text-impact-map.py`.

## Review focus

1. Logout, the Seat's clock or a starting fight ends a carve mid-layer: finished layers are kept, no offering is
   consumed, the session is gone, and the client's camera and sky are back (Tasks 7, 8).
2. The current layer's offering leaves its Brazier mid-cut (taken back, Brazier broken, burned by another rite): the
   layer cannot close, the carve names the missing offering, nothing is consumed twice (Task 7).
3. The scalpel or the paper leaves the hands mid-carve (hotbar scroll, swap key, scalpel breaks): the carve ends
   cleanly with layers kept (Task 7).
4. A scar recipe with malformed layers (wrong count for its tier, a skipped layer number, a non-8x8 grid): loading
   fails with the recipe's id in the message. Kept layers beyond a recipe's count are clamped (Tasks 1, 7).
5. A second player standing in the owner's room tries the Spike or the cut: refused as not their room, and the
   owner's carve is unaffected (Tasks 5, 7).

---

## Stage 0

### Task 0: Baseline

**Files:**
- Create: `.superpowers/sdd/2026-11-29-scar-carving/baseline.md`
- Create: `src/test/resources/scar/former-catalysts.txt`

- [ ] **Step 1:** Run `./gradlew.bat test`, then `./gradlew.bat runGameTestServer`, then
  `./gradlew.bat runPlaythroughGameTestServer`. Record every failing test name in `baseline.md`. Later failures not on
  this list belong to this work.
- [ ] **Step 2:** Write `former-catalysts.txt`: one line per file in `R/data/hemomancy/recipe/scar/`, as
  `<scar id> <tier> <ingredient2 item id or #tag>`. Task 2's data test reads it.

---

## Stage 1: Layered patterns

### Task 1: `ScarLayers` and the layered recipe

**Files:**
- Create: `J/common/recipe/ScarLayers.java`, `T/common/recipe/ScarLayersTest.java`
- Modify: `J/common/recipe/ScarRecipe.java`, `J/common/recipe/serializer/ScarRecipeSerializer.java`
- Modify: `G/RecipeCodecGameTests.java` (`scarRetainsResultFormatsAndRegistryContext`)

**Interfaces. Produces:**

```java
// pure, no Minecraft types
public record ScarLayers(byte[][] grid, int count) {
    public static final int SIZE = 8;
    public static ScarLayers of(byte[][] grid);   // throws IllegalArgumentException: not 8x8, a value < 0, or a layer number in 1..max with no cell
    public int layerAt(int cell);                 // cell = row * 8 + col; 0 = uncut ground
    public long mask(int layer);                  // bit per cell, layers are 1-based
    public byte[][] union();                      // 0/1 grid of every layer
}

// ScarRecipe
public ScarRecipe(ResourceLocation id, int tier, ScarType scarType, List<Ingredient> offerings, byte[][] grid, ItemStack result);
public ScarLayers layers();
public Ingredient offering(int layer);            // 1-based
public List<Ingredient> offerings();
public byte[][] getPattern();                     // now layers().union(); every existing reader keeps working
```

`getIngredient1()` (returns `Ingredient.of(scar_blank)`) and `getIngredient2()` (returns the last offering) stay as
bridges until Task 9 deletes the station. JSON: `"layers": [ingredient, ...]` replaces `ingredient1`/`ingredient2`, and
`"pattern"` holds 0 or a layer number. The serializer throws `JsonSyntaxException` naming the recipe id when
`offerings.size() != layers.count()` or `layers.count() != tier + 1`.

- [ ] **Step 1: Write the failing tests** in `ScarLayersTest`:

```java
@Test void masksSplitTheGridByLayer()        // grid with 1s in row 0 and 2s in row 7: mask(1) == 0xFFL, mask(2) == 0xFFL << 56, count == 2
@Test void unionIsEveryCutCell()             // union()[0][0] == 1, union()[3][3] == 0
@Test void layerAtReadsRowMajor()            // layerAt(56) == 2
@Test void rejectsNonEightByEight()          // assertThrows for 7 rows and for a 9-wide row
@Test void rejectsASkippedLayerNumber()      // cells of 1 and 3 only: assertThrows
```

- [ ] **Step 2:** Run `./gradlew.bat test --tests "*ScarLayersTest"`. Expected: fails to compile (`ScarLayers` missing).
- [ ] **Step 3:** Implement `ScarLayers`, the `ScarRecipe` changes, and both serializer paths (JSON and network; the
  network form writes the offering count, each ingredient, then the grid rows).
- [ ] **Step 4:** Extend `scarRetainsResultFormatsAndRegistryContext` to assert a round-tripped recipe keeps
  `layers().count()` and each `offering(n)`. Add `scarRecipeWithWrongLayerCountIsRejected` (a tier-1 JSON with three
  layers fails to parse and the error names the recipe id) and `scarRecipeWithASkippedLayerIsRejected`.
- [ ] **Step 5:** Run `./gradlew.bat test --tests "*ScarLayersTest"` then `./gradlew.bat compileJava compileTestJava compileGameTestJava`.
  Expected: tests pass; compile is green (the 25 JSON files are converted in Task 2, so do not launch the game yet).

### Task 2: The 25 redrawn patterns

**Files:**
- Modify: all 25 files in `R/data/hemomancy/recipe/scar/`
- Create: `R/data/hemomancy/recipe/scar_template/scar_blood_honed.json` (Runic Motif Paper + enchanted book, same shape as its 24 siblings)
- Create: `tools/model_export/scar_pattern_sheet.py`, `T/data/ScarLayerDataTest.java`
- Modify: `T/.../ScarRecipeTierMetadataTest.java` only if it reads `ingredient2`

**Rules the data must satisfy (spec section 6):** a tier-N scar has N+1 layers. Layer 1 is the scar's Temper enzyme
(ANIMUS vivacious, FLAMMEUS fervent, DUCTILIS neurotic, LUX incandescent, MORTEM ruinous, CONGEATIO frigid, FERRIC
ferric, TENEBRIS umbral; each `hemomancy:<name>_enzyme`). The last layer is the scar's line in `former-catalysts.txt`.
Tier 2's middle layer and tier 3's second layer are `hemomancy:sanguine_formation`. Tier 3's third layer is drafted
per scar: obtainable by D6, no Saint content, no rarer than that scar's catalyst. Each layer is a shape that suits the
scar's name and has at least 4 cells.

- [ ] **Step 1: Write the failing test** `ScarLayerDataTest`, reading files through `support/ResourceReader`:

```java
@Test void everyScarHasTierPlusOneLayers()
@Test void firstLayerIsTheTemperEnzyme()           // Temper per scar from the table ScarRecipeTierMetadataTest already holds, extended with the Temper
@Test void lastLayerIsTheFormerCatalyst()          // against src/test/resources/scar/former-catalysts.txt
@Test void tierTwoAndThreeCarryASanguineFormation()// tier 2: layer 2; tier 3: layer 2
@Test void everyLayerHasAtLeastFourCells()
@Test void bloodHonedHasAPatternPaperRecipe()
```

- [ ] **Step 2:** Run `./gradlew.bat test --tests "*ScarLayerDataTest"`. Expected: every test fails on the old format.
- [ ] **Step 3:** Redraw the 25 patterns and write the Blood-Honed paper recipe.
- [ ] **Step 4:** Write `scar_pattern_sheet.py`: reads the 25 files, writes `build/scar-patterns/contact_sheet.png`
  with each scar's name, its grid coloured by layer, and each layer's offering id. Run it with
  `python tools/model_export/scar_pattern_sheet.py`. This sheet is the owner's review of the shapes and of the eight
  tier-3 items; list those eight in `.superpowers/sdd/2026-11-29-scar-carving/tier3-items.md`.
- [ ] **Step 5:** Run `./gradlew.bat test --tests "*ScarLayerDataTest" --tests "*ScarRecipeTierMetadataTest"` then
  `./gradlew.bat runRecipeCodecGameTestServer`. Expected: pass.

### Task 3: Readers show layers

**Files:**
- Modify: `J/client/screen/skilltree/harbinger/ScarsTabView.java` (line 217), `J/client/screen/skilltree/util/MiniRecipeRenderer.java` (lines 103, 346), `J/client/render/item/ScarPatternItemRenderer.java`
- Create: `J/common/encounter/carve/ScarCarvingRules.java` (tints only in this task)

**Interfaces. Produces:**

```java
public final class ScarCarvingRules {
    /** Layer tint: layer 1 takes the Temper's colour; Formation, authored and catalyst layers take fixed tints. */
    public static int tint(int layer, int layerCount, int temperColor);
}
```

- [ ] **Step 1:** Add `T/common/encounter/carve/ScarCarvingRulesTest.java` with `layerOneTakesTheTemperColour()` and
  `theLastLayerIsTheCatalystTintAtEveryTier()` (tint of layer `count` is equal for counts 2, 3 and 4).
- [ ] **Step 2:** Run it; expected: fails to compile.
- [ ] **Step 3:** Implement `tint`. In the three readers, draw each cell in its layer's tint and list the offerings in
  layer order where the catalyst is listed today.
- [ ] **Step 4:** Run `./gradlew.bat test --tests "*ScarCarvingRulesTest" --tests "*ScarTreeLayoutTest" --tests "*ScarsTabStateSelectionTest"`. Expected: pass.

---

## Stage 2: The Chamber

### Task 4: Braziers in every room

**Files:**
- Modify: `J/common/encounter/ChamberExpansionRules.java`, `J/common/encounter/ChamberOfWillManager.java` (`buildRoom` 476-529, `save` 818, `load` 918)
- Create: `G/ScarCarvingGameTests.java` (holder namespace `scar_carving_validation`), a template `scar_carving_validation:open_room`
- Modify: `gradle/game-tests.gradle` (add `'scar_carving_validation': [alpha: true, run: 'scarCarvingGameTestServer', directory: 'build/scar-carving-gametest']`)
- Test: `T/common/encounter/ChamberExpansionRulesTest.java` (create or extend)

**Interfaces. Produces:**

```java
// ChamberExpansionRules
public static List<int[]> brazierOffsets(int radius);   // four {dx, dz} from the room centre
// ChamberOfWillManager: Set<UUID> brazierRooms, saved as "brazierRooms" in the keyholeRooms layout
```

Offsets must lie inside the round room, off the `markerOffsets` cells, off the line from the centre to the gate (+z),
and at least 2 blocks from the Arbor. A Brazier is a standing `iron_brazier` one block above the floor, placed only into
air, once per room: `if (brazierRooms.add(owner)) placeBraziers(...)`. Follow the `chamber_gateway_validation` suite for
putting a real player in a Chamber room.

- [ ] **Step 1: Write the failing tests.** JUnit: `brazierOffsetsAreFourAndInsideTheRoom()`,
  `brazierOffsetsAvoidMarkersGateLineAndArbor()`, each for radius 3 through 10. GameTests: `newRoomHasFourBraziers`,
  `roomBuiltBeforeBraziersGetsThemOnce` (remove the owner from `brazierRooms`, rebuild, count 4),
  `brokenBrazierIsNotReplaced` (break one, rebuild at a larger radius, count 3).
- [ ] **Step 2:** Run `./gradlew.bat test --tests "*ChamberExpansionRulesTest"`. Expected: fails to compile.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run the JUnit test, then `./gradlew.bat runScarCarvingGameTestServer`. Expected: pass.

### Task 5: The Mind Spike and the cracked sky

**Files:**
- Modify: `J/common/encounter/ChamberOfWillManager.java`, `J/common/network/capa/harbinger/PacketSyncChamberOfWill.java`, `J/client/data/ChamberOfWillClientData.java`, `J/common/network/PacketHandler.java` (version), `src/test/resources/network/payload-registry.txt`
- Modify: `J/common/entity/utility/ArborOfWillEntity.java` (`interact` 74-81, synced data), `J/client/render/entity/misc/ArborOfWillRenderer.java`
- Modify: `J/common/item/harbinger/scar/ItemMindSpike.java`, `J/common/event/TransientServerStateEvents.java`, `R/assets/hemomancy/lang/en_us.json`
- Create: `J/common/encounter/carve/MindSpikePlanting.java`, `J/common/encounter/carve/ChamberCrackRules.java`

**Interfaces. Produces:**

```java
// ChamberOfWillManager
public boolean skyCracked(UUID owner);
public boolean crackSky(UUID owner);                  // false when already cracked; saved as "crackedSkies"
public static boolean inOwnRoom(ServerPlayer player); // in the Chamber dimension, inside their own cell's built radius or corridor
public static boolean encounterRunning(ServerPlayer player); // the ordeal/finale/fight test ChamberOfWillEvents.onBlockPlace already applies

// PacketSyncChamberOfWill gains a trailing boolean skyCracked; ChamberOfWillClientData.skyCracked()

// ArborOfWillEntity: synced boolean SPIKED, set by ensureArborOfWill from skyCracked(owner)

// MindSpikePlanting, modelled on TerrestrialSpeculumPlantingManager
public static Optional<Component> refusal(ServerPlayer player);
public static boolean start(ServerPlayer player, ArborOfWillEntity arbor, InteractionHand hand);
public static void logout(ServerPlayer player);
public static void clearSessionState();

// ChamberCrackRules (pure)
public static final float YAW = 180.0F;       // -z: beyond the Arbor as seen from the gate
public static final float PITCH = -30.0F;     // above the horizon
public static final float CONE_DEGREES = 12.0F;
public static boolean aimed(float yaw, float pitch);
```

Refusals, in order, each with key `message.hemomancy.mind_spike.refusal.<name>`: `not_own_room`, `observational`
(`ChamberVisitService.isObservational`), `encounter`, `degree` (below D4, through `ProgressionGates`), `inactive_blood`,
`already_cracked`. `start` sends `PacketCardinalRiteStaffPlanting` with the Spike stack. At
`CardinalRitePlantingSequence.IMPACT_TICK`, if the player still holds the Spike within 4 blocks of the Arbor: shrink the
stack by one, `crackSky`, set `SPIKED`, and call `syncTo(player)`. The client plays the tear when `skyCracked` turns
true (Task 6).

- [ ] **Step 1: Write the failing tests.** JUnit `ChamberCrackRulesTest`: `aimedAtTheCrack()` (180, -30 true),
  `aimedWrapsAcrossTheYawSeam()` (-178, -30 true), `notAimedAtTheFloor()` (180, 60 false). GameTests:
  `spikeCracksTheSkyOnceAndIsConsumed`, `secondSpikeIsRefusedAndKept`, `spikeRefusedDuringAnObservationalVisit`,
  `spikeRefusedInAnotherPlayersRoom`, `crackedSkySurvivesSaveAndLoad` (round-trip `save`/`load`),
  `spikeAbandonedBeforeImpactChangesNothing` (move the player 8 blocks away before the impact tick).
- [ ] **Step 2:** Run the JUnit test. Expected: fails to compile.
- [ ] **Step 3:** Implement. Give the Mind Spike a tooltip key. Draw the lodged Spike on the Arbor from `SPIKED`.
- [ ] **Step 4:** Run `./gradlew.bat test --tests "*ChamberCrackRulesTest" --tests "*PayloadRegistry*"` then
  `./gradlew.bat runScarCarvingGameTestServer` and `./gradlew.bat runChamberGatewayGameTestServer`. Expected: pass.

### Task 6: Drawing the crack

**Files:**
- Create: `J/client/render/world/chamberofwill/ChamberSkyCrack.java`, `G/ScarCarveClientReview.java`
- Modify: `J/client/render/world/chamberofwill/ChamberOfWillEffects.java`, `ChamberSkyThemeRegistry.java`, `gradle/review-clients.gradle`

**Interfaces. Produces:**

```java
// ChamberSkyThemeRegistry
public static boolean showsCrack();   // false for the fight, nursery and Ringmaster themes, and while withTheme(...) draws another room
// ChamberSkyCrack
public static void render(ChamberThemeRenderContext context);   // called after activeEffects().renderSky(context)
public static void open(float amount);                           // 0 resting .. 1 open; Task 8 drives it
```

The crack sits at `ChamberCrackRules.YAW`/`PITCH`. It has three looks: tearing (plays once when `skyCracked` turns
true, with a camera shake), resting, and open. One jagged tear with lit edges, built from the mod's existing sky
materials; bold, since this is a focal moment.

Review row: `scarCarveReviewClient: [dir: 'build/scar-carve-review', user: 'ScarCarve', size: review, props: ['hemomancy.scarCarveReview': 'true']]`.

- [ ] **Step 1:** Implement the crack and the review client's first four stills: resting crack under `will_default`,
  resting crack under `mnemonic_lowtide`, mid-tear, and the `vesper_fight` sky with a cracked state set.
- [ ] **Step 2:** Run `./gradlew.bat runScarCarveReviewClient`. After the startup line, drop
  `{"op":"create","name":"ScarCarve","seed":"1"}` in `build/scar-carve-review/operator/inbox/`. Confirm the client got
  past the Accessibility screen. Expected: log line `SCAR_CARVE_REVIEW captured 4`, four stills in
  `build/scar-carve-review/screenshots`, and no shader compile errors in the log.
- [ ] **Step 3:** Look at the stills. The crack must read at a glance against both ordinary skies and must be absent
  from the fight sky.

---

## Stage 3: The carve

### Task 7: Rules, kept layers and the server session

**Files:**
- Modify: `J/common/encounter/carve/ScarCarvingRules.java`, `T/common/encounter/carve/ScarCarvingRulesTest.java`
- Modify: `J/common/capability/player/harbinger/scar/IScars.java`, `ScarsContainer.java`
- Create: `J/common/capability/player/harbinger/scar/ScarLearning.java`
- Create: `J/common/encounter/carve/ScarCarveSession.java`, `ScarCarving.java`
- Create: `J/common/network/scar/ScarCarveStatePacket.java`; modify `PacketHandler.java`, `payload-registry.txt`
- Modify: `J/common/item/harbinger/tool/VivianiteScalpelItem.java`, `J/common/encounter/ChamberVisitService.java` (`tick`, before line 312), `J/common/event/TransientServerStateEvents.java`, `G/ScarCarvingGameTests.java`, `en_us.json`

**Interfaces. Produces:**

```java
// ScarCarvingRules (pure)
public static final double LAYER_BLOOD = 25.0D, STRAY_BLOOD = 5.0D;
public static final int LAYER_DURABILITY = 2, STRAY_DURABILITY = 1, OPEN_TICKS = 30, STRAY_CLOSE_TICKS = 20;
public static final float YAW_SPAN = 40.0F, PITCH_SPAN = 40.0F;   // the whole window, centred on the look at opening
public static float[] tip(float yaw0, float pitch0, float yaw, float pitch);   // {u, v} in 0..1, clamped, yaw wrapped
public static int cell(float u, float v);                                       // 0..63, row * 8 + col
public static long stroke(int fromCell, int toCell);                            // every cell on the line, both ends included
public enum Cut { CUT, ALREADY, STRAY }
public static Cut classify(ScarLayers layers, int layer, long opened, int cell);
public static boolean closed(ScarLayers layers, int layer, long opened);

// IScars
int carvedLayers(ResourceLocation scarId);                 // 0 when none; NBT key "CarvedLayers"
void setCarvedLayers(ResourceLocation scarId, int layers);

// ScarLearning
public static void learn(ServerPlayer player, ResourceLocation scarId);   // addKnownCerebralScar, clear carved layers, grant ADV_VEIN_MASON_FIRST_SCAR_LEARNED, sync

// ScarCarving
public enum Refusal { SKY_UNCRACKED, OBSERVATIONAL, NOT_OWN_ROOM, ENCOUNTER, DEGREE, INACTIVE_BLOOD, NO_PAPER, KNOWN, DEEP_INSCRIPTION, OFFERING_UNLIT, BLOOD }
public static Optional<Refusal> check(ServerPlayer player);              // in this order
public static Component message(ServerPlayer player, Refusal refusal);   // key message.hemomancy.scar_carving.refusal.<name>; OFFERING_UNLIT names the item
public static boolean begin(ServerPlayer player);                        // after OPEN_TICKS of held use aimed at the crack
public static void cut(ServerPlayer player);                             // each use tick while a session is open
public static void lift(ServerPlayer player);                            // use released
public static void tick(ServerPlayer player);                            // ends the session when its conditions fail
public static void withdraw(ServerPlayer player);
public static boolean active(Player player);
public static void logout(ServerPlayer player);
public static void clearSessionState();

// ScarCarveStatePacket (to the owner only, sent on change)
record ScarCarveStatePacket(boolean open, ResourceLocation scarId, int layer, int carvedLayers, long opened, long strays, float yaw0, float pitch0)
```

Behaviour the tests below pin:

- `NO_PAPER` covers an off hand that is not a pattern paper naming exactly one Cerebral Scar.
- The current layer is `carvedLayers(scar) + 1`. Its offering is a lit `IronBrazierBlockEntity` inside the owner's room
  whose `getOfferingForMatching()` passes the layer's ingredient.
- `cut` reads the look, maps it through `tip` and `cell`, and applies `stroke` from the last cell. `CUT` cells join
  `opened`. Each `STRAY` cell pays `STRAY_BLOOD` through a reserve-protected `Source` (`scar_carve_stray`), costs
  `STRAY_DURABILITY`, and is shown for `STRAY_CLOSE_TICKS`.
- When `closed`: re-find the offering; if it is gone, send `OFFERING_UNLIT` and wait. Otherwise pay `LAYER_BLOOD`
  (`Source` `scar_carve`); if it cannot be paid in full, send `BLOOD` and wait. Then `consumeForRite(true)`, cost
  `LAYER_DURABILITY`, `setCarvedLayers(scar, layer)`. On the last layer call `ScarLearning.learn` and close the session.
- The session ends, keeping finished layers, when the player sneaks, leaves the Chamber, the visit ends, an encounter
  starts, the scalpel leaves the main hand or breaks, or the paper leaves the off hand.
- `ChamberVisitService.tick` does not count the clock down while `ScarCarving.active(player)`.
- `carvedLayers` above the recipe's layer count is read as the count.

- [ ] **Step 1: Write the failing JUnit tests** in `ScarCarvingRulesTest`:

```java
@Test void tipIsCentredAtTheOpeningLook()          // tip(90, 10, 90, 10) == {0.5, 0.5}
@Test void tipClampsAtTheWindowEdge()              // tip(90, 10, 150, 10)[0] == 1.0
@Test void tipWrapsAcrossTheYawSeam()              // tip(179, 0, -179, 0)[0] == 0.5 + 2 / 40f
@Test void cellMapsCorners()                       // cell(0, 0) == 0, cell(0.999f, 0.999f) == 63, cell(1, 1) == 63
@Test void strokeFillsADiagonal()                  // Long.bitCount(stroke(0, 63)) == 8
@Test void strokeOfOneCellIsThatCell()             // stroke(9, 9) == 1L << 9
@Test void classifyTellsCutAlreadyAndStray()
@Test void closedNeedsEveryCellOfTheLayer()
```

- [ ] **Step 2:** Run `./gradlew.bat test --tests "*ScarCarvingRulesTest"`. Expected: fails to compile.
- [ ] **Step 3:** Implement the rules, `IScars`/`ScarsContainer`, and `ScarLearning`. Run the JUnit test. Expected: pass.
- [ ] **Step 4: Write the failing GameTests** (drive the look by setting the player's rotation, then call `cut`):
  one test per `Refusal` value asserting `check` returns it; `tierOneCarveLearnsTheScar` (asserts known, the
  advancement, 2 Braziers out, 2 x 25 mL paid, durability down 4); `tierTwoCarve`; `tierThreeCarveNeedsDeepInscription`;
  `strayCostsBloodAndDurabilityAndClosesNothing`; `strayAtTheReserveFloorCostsDurabilityOnly`;
  `fastStrokeLeavesNoGaps`; `nextLayerWaitsForItsOffering`; `offeringTakenBackMidLayerBlocksTheClose`;
  `layerWaitsWhenBloodIsShort`; `withdrawKeepsFinishedLayers`; `keptLayersSurviveRelog` (attachment NBT round trip);
  `keptLayersBeyondTheRecipeAreClamped`; `scalpelBreakingEndsTheCarve`; `paperLeavingTheOffHandEndsTheCarve`;
  `seatClockHoldsWhileCarving` (`REMAINING` unchanged over 40 ticks); `visitorCannotCarveInTheOwnersRoom`;
  `logoutMidCarveClearsTheSession`; `encounterStartingEndsTheCarve` (layers kept, a closing
  `ScarCarveStatePacket` sent).
- [ ] **Step 5:** Run `./gradlew.bat runScarCarvingGameTestServer`. Expected: the new tests fail.
- [ ] **Step 6:** Implement the session, the service, the packet and the scalpel's `use` / `onUseTick` /
  `releaseUsing` (`getUseDuration` 72000). Rewrite the scalpel's tooltip: drop the Visceral Mirror line, name the carve.
- [ ] **Step 7:** Run `./gradlew.bat runScarCarvingGameTestServer`, then
  `./gradlew.bat test --tests "*PayloadRegistry*" --tests "*Guardrail*"`. Expected: pass.

### Task 8: The view

**Files:**
- Create: `J/client/render/cinematic/CameraTakeover.java`, `CameraTakeovers.java`
- Modify: `J/mixin/core/MixinCamera.java`, `J/client/render/cinematic/BossSceneClientEvents.java` (`shotPosition`, `turnCamera`), `J/mixin/core/MixinMouseHandler.java`
- Create: `J/client/data/ScarCarveClientData.java`, a handler in `J/client/network/` registered through `ClientPayloadHandlers::dispatch`
- Create: `J/client/render/world/scarcarve/ScarCarveView.java`, `ScarCarveRenderer.java`, `J/client/render/world/chamberofwill/ScarVoidChamberEffects.java`
- Create: `tools/model_export/cortex_brain.py` and its output model and texture
- Modify: `ChamberSkyThemeRegistry.java` (`activeTheme`), `WorldEffectDispatcher.java`, `J/client/player/PlayerAnimationRegistry.java`, `G/ScarCarveClientReview.java`

**Interfaces. Consumes:** `ScarCarveStatePacket`, `ScarCarvingRules.tip/cell/tint`, `ChamberSkyCrack.open`,
`ChamberCrackRules`.

**Produces:**

```java
public interface CameraTakeover {
    @Nullable Vec3 position(float partialTick);          // null: not mine
    @Nullable float[] angles(float partialTick);         // {yaw, pitch, roll}
}
// CameraTakeovers: an ordered list, boss scenes first, the carve second; MixinCamera and the angle handler ask it
// ScarCarveView
public static double[] turn(double yaw, double pitch);   // clamps the turn so the look stays inside the carve window
// ScarCarveClientData.isActive(); cleared on open=false, on player clone, on logout and on level unload
```

- The brain is a model registered the way `LowtideRuinObjModels` registers its pieces, generated by
  `cortex_brain.py` at 16 pixels per block. It hangs 48 blocks out along the crack's direction from the room centre.
- The camera glides from the eye to a point above the brain over `OPEN_TICKS` and back when the carve ends.
- `activeTheme()` returns the void theme while `ScarCarveClientData.isActive()`, after the fight checks.
- `MixinMouseHandler` passes `LashCamera.split`'s result through `ScarCarveView.turn`.
- Movement input is zeroed while active; sneak passes through. The hotbar and crosshair hide; the blood HUD stays.
- Drawn on the brain: the stencil (current layer in its tint, later layers dim, finished layers lit), opened cells,
  stray flashes, the scalpel tip, and the current offering's item floating beside the cortex.
- The kneeling pose is a new entry in `PlayerAnimationRegistry.THIRD_PERSON`, placed directly before the warp chair;
  update the order `PlayerAnimationGuardrailTest` pins. It reads `ScarCarveClientData`, so only the owner's own body
  takes it.

- [ ] **Step 1:** Build the camera seam and move the boss-scene camera onto it. Run
  `./gradlew.bat compileJava compileGameTestJava` and one existing boss-scene review client to confirm scenes still
  frame correctly.
- [ ] **Step 2:** Write `T/client/data/ScarCarveClientDataTest.java`: `closingPacketClearsTheView()`,
  `playerCloneClearsTheView()`, `levelUnloadClearsTheView()` (each asserts `isActive()` is false afterwards). Run it;
  expected: fails to compile. Then build the client data, the void theme, the brain, the renderer, the mouse clamp and
  the pose, and run it again; expected: pass.
- [ ] **Step 3:** Extend `ScarCarveClientReview` with stills: the cut opening, the brain with a tier-1 stencil, a
  layer half cut, a stray flash, layer two lit after layer one closed, a tier-3 scar finished, and the body kneeling
  seen from third person.
- [ ] **Step 4:** Run `./gradlew.bat runScarCarveReviewClient` as in Task 6. Expected: `SCAR_CARVE_REVIEW captured 11`,
  no shader errors.
- [ ] **Step 5:** Look at every still. The grid must be readable, each layer's tint distinct, and nothing drawn with
  vanilla particles. Then run `./gradlew.bat test --tests "*Guardrail*"`. Expected: pass.

---

## Stage 4: Removal and the Vein-Mason

### Task 9: Remove the station, the blank and the learn burn

**Files, deleted (assets to `removed_assets/`):**
- `ScarStationBlock`, `ScarStationBlockEntity`, `ScarStationMenu`, `ScarStationSlot`, `ScarPatternSlot`, `ScarStationScreen`, `ScarButton`, `ScarActionButton`, `ScarButtonGlowRenderer`, `ScarStationRenderer`, `G/ScarStationClientReview.java` and its `review-clients.gradle` row
- `J/common/network/capa/harbinger/scars/PacketScarCraftingEvent.java`, `PacketUpdateScarPattern`
- `R/data/hemomancy/recipe/cardinal_rite/working/runic_chisel_station.json`, `R/data/hemomancy/npc_trade/cicatrix_anchorite/scar_blank.json`
- the `vein_mason_first_scar_carved` advancement and its granter constant
- the eight `R/data/hemomancy/dialogue_inquiry/cicatrix_anchorite/hemomancy/scar_*.json` files and every `scar_blank.json` inquiry

**Files, modified:**
- `ItemInit` (drop `scar_blank`), `BlockInit` and the block entity, menu and screen registries (drop the station)
- `ScarRecipe` (drop `getIngredient1`/`getIngredient2`), `ScarBrazierRite` and `ScarBrazierInteractionRules` (drop `LEARN`, `LEARN_BLOOD_COST`), `BrazierSpecialOfferingEffects.java:62`
- `MachineAccessEvents` (the station gate at 231 and `isSupervisedScarLesson`)
- `compat/jei/JEIPlugin.java` and `ScarStationRecipeCategory` (becomes `ScarCarvingRecipeCategory`: layers in order with their offerings, the scalpel as its catalyst)
- `HarbingerRecipeMapDefinitions.java` (21, 85, 200-204), `WorkingCraftRosterDataTest.java:40`
- `CreativeTabGroup.java` (53, 57-61: drop the blank and the cerebral scar items), `ScarSkillBranch.java` (20, 32: icon becomes the scar pattern), `MaterialsData.java:647`, `MaterialAtlasSpec.java:207`
- loot tables `chests/harbinger_outpost.json:173`, `chests/mausoleum.json:158` (drop the blank)
- the five `R/data/hemomancy/recipe/memory_weaving/memory_*_scarred.json`: the scar item becomes that scar's last-layer offering
- `src/gameTest/resources/frozen/registry-ids.txt`, `creative-tab-order.txt`, `payload-registry.txt`, `PacketHandler.PROTOCOL_VERSION`
- `docs/NPC_DIALOGUE_AND_TRADE.md` (retire PT-30)

**Tests rewritten to the new flow** (carve through `ScarCarving`, not the station or the learn burn):
`PlaythroughAdeptGameTests` (`supervisedCarveAtTheRespiteStation`, `scarLearnedAtLitBrazier`, `lostBlankBeforeCarve`,
`scarRefusalNamesTheScar`), `HarbingerRepairGameTests` (`rejectedScarPreservesInputsAndTraceSurvivesReload`,
`scarSupervisionIsLocalAndDoesNotGrantMastery`), `ScarBrazierInteractionRulesTest`, `NpcTradeCatalogueDataTest:113`,
`VeinMasonTeachingResourceTest:23`. A test whose subject no longer exists is deleted, and the deletion is listed in
`.superpowers/sdd/2026-11-29-scar-carving/ledger.md` with the new test that covers its intent.

- [ ] **Step 1:** Add `T/data/ScarredLoomRecipeDataTest.java`: `noLoomRecipeTakesAScarItem()` (no `memory_weaving`
  recipe names an item whose id starts with `hemomancy:scar_` other than `scar_pattern`). Run it. Expected: fails on
  the five recipes.
- [ ] **Step 2:** Delete and modify as listed. Rewrite the tests.
- [ ] **Step 3:** Run `./gradlew.bat compileJava compileTestJava compileGameTestJava`. Expected: green, with no
  reference to the deleted classes left (`Grep` for `ScarStation`, `scar_blank`, `first_scar_carved`, `Burn.LEARN`
  returns only `removed_assets/` and archived docs).
- [ ] **Step 4:** Run `./gradlew.bat test`. Expected: only baseline failures.

### Task 10: The Respite Seat and the Vein-Mason's lesson

**Files:**
- Modify: `tools/worldgen/masons_respite.py` (`yard()` 341-342: a `somnolent_seat` facing west with `somnolent_seat_filler` above, in the station's place; `problems()` 455-468), the regenerated structure files, `J/.../MasonsRespiteStructure.java` (`afterPlace`), `G/.../PlaythroughSites.java:163-188`
- Modify: `J/common/entity/npc/dialogue/.../VeinMasonScarLesson.java`, `route/VeinMasonDialogueEvents.java` (57-161), `HarbingerCicatrixAnchoriteDialogueTrees.java`, `en_us.json`
- Modify: `G/PlaythroughAdeptGameTests.java`, `G/PlaythroughSanctifiedGameTests.java`, `G/AnchoriteGameTests.java`, the `dialogue_route_validation` fingerprints

**Interfaces. Produces:**

```java
// VeinMasonScarLesson.Lesson
public List<ItemStack> offerings(Level level);   // one stack per layer of the lesson's scar, read from its recipe
public ItemStack catalyst(Level level);          // the last layer's offering
```

- First kit: `patternStack()`, a Mind Spike, every stack of `offerings(level)`, and a Vivianite Scalpel when the player
  carries none. No blank, no knapper.
- Continuation, D5 and D6 kits: what they give today, minus the blank, with `catalyst(level)` in place of the
  hard-coded item.
- A new dialogue event on his own `VeinMasonDialogueEvents` class replaces a lost Mind Spike: only after
  `first_lesson`, while `skyCracked` is false, and when the player carries none.
- New and changed lines: the first lesson (sit, drive the Spike, light the offerings, cut), the carve reminder, the
  Spike inquiry, the Seat. Remove the blank-scar inquiry lines. Write them to his voice sheet.

- [ ] **Step 1: Write the failing GameTests:** `firstLessonKitCarriesSpikePaperOfferingsAndScalpel`,
  `firstLessonKitSkipsTheScalpelWhenOneIsCarried`, `tierThreeKitCarriesItsOwnCatalyst` (the D6 kit's catalyst passes
  the tier-3 recipe's last-layer ingredient), `lostSpikeIsReplacedOnlyBeforeTheSkyCracks`,
  `respiteSeatSendsAD4PlayerToTheirOwnChamber`, and rewrite `commitLoadoutCompletesVeinMason` and
  `relogThroughTheVeinMasonChapter` to reach "scar learned" through a real carve from the Respite Seat.
- [ ] **Step 2:** Run `./gradlew.bat runPlaythroughGameTestServer`. Expected: the new tests fail.
- [ ] **Step 3:** Change the generator and regenerate the Respite; run its own `problems()` check. Implement the kits,
  the replacement event and the dialogue.
- [ ] **Step 4:** Run `./gradlew.bat runPlaythroughGameTestServer`, `./gradlew.bat runDialogueRouteGameTestServer` and
  `./gradlew.bat test --tests "*VeinMason*" --tests "*OfferedDialogues*" --tests "*EnglishLiteral*"`. Expected: only
  baseline failures.

---

## Stage 5: Teaching, sound and the full run

### Task 11: Teaching, docs, sound, final verification

**Files:**
- Liber: `scar_station.json` becomes `scar_carving.json` (registered in `LiberEntryDefinitions` at its D4 floor); rewrite `scar_practice.json`; update `VeinMasonTeachingResourceTest` to assert the page teaches Spike, offerings and cut
- Sound: eight events in `SoundInit` (`scar_carving.spike_impact`, `.rumble`, `.sky_crack`, `.cut_open`, `.blade_drag`, `.stray`, `.layer_close`, `.complete`), their files edited from the Game Audio Pro library, mono, each with a row in `docs/SOUND_CREDITS.md`; played from `MindSpikePlanting`, `ScarCarving` and the client view
- Docs: create `docs/SCARS.md` (the cycle as built, and "Rulings that bind" holding every decision in the spec's Approaches and (call) items, dated 2026-11-29); add it to `docs/README.md`; update `docs/HEMOMANCY_REFERENCE.md` §13.1 and §5.7a, `docs/LORE_REFERENCE.md` §4.1, the scar-teaching bullet in `AGENTS.md`, and the teacher ledger
- `docs/OPEN_QUESTIONS.md`: delete DC-38 if the tier-3 mismatch lived only in the station screen, and PT-30; add play-and-tune rows for blade sensitivity and window, the stray and layer prices, grid readability on the brain, the eight tier-3 items, and the 25 redrawn shapes
- Regenerate `docs/architecture/evidence/source-text-impact-map.csv`

- [ ] **Step 1:** Write the Liber pages, tooltips and sounds. Run
  `./gradlew.bat test --tests "*Liber*" --tests "*SoundCredits*" --tests "*VeinMasonTeachingResourceTest"`. Expected: pass.
- [ ] **Step 2:** Write the docs.
- [ ] **Step 3:** Run `./gradlew.bat alphaCheck`, then `./gradlew.bat runPlaythroughGameTestServer`. Expected: no
  failure outside `baseline.md`.
- [ ] **Step 4:** Run `./gradlew.bat runScarCarveReviewClient` once more and check all eleven stills against the
  finished sounds and art.
- [ ] **Step 5:** Write `.superpowers/sdd/2026-11-29-scar-carving/ledger.md`: what was built, every deleted test and
  its replacement, the first-value numbers awaiting play, and anything left open (mirrored as rows in
  `docs/OPEN_QUESTIONS.md`, which stays the only list).
