# The Whale Song and the Living Harpoon Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the Voyagers their whale lore, add The Long Dive quest after The Reef Watch, and reward it with the
Whalesong Scrimshaw fitting, which makes the Staff's flicked weapon form a Living Harpoon with a thrown, chained head
and a whale sin (Mnemonic Drowning) with two atonements.

**Architecture:** One new player attachment holds the quest and the mark. A fitting may declare one bonus; the first
kind overrides the form `FormFlick` gives. The harpoon is a weapon-art item beside the Living Spear, and its thrown
head is its own projectile entity whose chain is drawn by one world renderer. The mark is one row in the manipulation
cost ledger and one multiplier in `SchoolCombatEvents.prepare`.

**Tech Stack:** NeoForge 1.21.1 (21.1.251), Java 21, JUnit unit tests, NeoForge GameTests, Python model generators
under `tools/model_export/`.

**Spec:** `docs/superpowers/specs/2026-12-10-whale-song-and-living-harpoon-design.md`. Read it with `AGENTS.md` and
`docs/architecture/ARCHITECTURE_STANDARDS.md` before any task.

## Global Constraints

- **No commits.** The owner commits. Leave all work in the working tree; every task ends at a green test run.
- **One Gradle process at a time,** review clients included. Windows commands, from the project root.
- Paths below are under `src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/`, `tools/`, `docs/`
  or `gradle/`.
- Function-first packages only. No top-level feature folder.
- Player-facing text is an `en_us.json` key. Spelling is "humor", never "humour".
- Blood is paid only through `BloodAccounting` with a named `Source`. No `getPersistentData()`.
- No new `DialogueEvent` subscriber: events go in `VoyagerDialogueEvents` and `MnemonistDialogueEvents`.
- A payload added or re-laid-out bumps `PacketHandler.PROTOCOL_VERSION` (now `"84"`) and rewrites
  `src/test/resources/network/payload-registry.txt`.
- Custom particles through `HemoParticleData` only. No vanilla particles, no leash-line chain.
- No copper, brass, bronze or silver on any new model or texture. No bell, brass or copper timbre in any new sound.
- Models are generated at 16 pixels a block from a script under `tools/model_export/`.
- Names fixed by the owner or the spec: **The Long Dive** (quest), **Whalesong Scrimshaw** (charm), **Living
  Harpoon** (form), **Mnemonic Drowning** (mark).
- Spec numbers, all first guesses in rules classes: record within 12 blocks for 1200 ticks; hear within 8 blocks;
  range 48 water / 16 land; drag 0.9 water / 0.3 land blocks a tick; chain 5 mL a block; mark ×0.80 damage and ×1.10
  cost; tithe 1,500 mL and one Mnemonic Ambergris.
- Unit tests run with `./gradlew.bat test --tests <ClassName> --offline --console=plain`.
- This plan's GameTests live in one new suite, `whale_song_validation`, run with
  `./gradlew.bat runWhaleSongGameTestServer --offline --console=plain`. A test that fails once and passes on a re-run
  is a defect to fix.

## Review Focus

Each line is pinned by a test in the task named.

1. **The head outlives its owner's state.** Logout, death, dimension change, flicking back, or dropping the harpoon
   while the head is out or a drag is running must remove the head and leave no body in motion. (Task 3)
2. **The lodged creature goes away mid-drag.** It dies, unloads or teleports: the head reels back and the player is
   not pulled toward a stale position. (Task 3)
3. **The charm leaves while the harpoon is out.** The form's stored Staff still carries the charm, so flicking back
   restores a Staff with the charm, and a Staff whose charm is taken off at the Cradle flicks its Temper's form next
   time. (Task 2)
4. **The sin lands twice or at a bad moment.** One sweep hits two whales, or a marked player hits a whale again with
   another weapon: the mark is set once, the Staff is removed once, nothing is refunded, and no exception comes from
   removing the held stack during a strike. (Task 5)
5. **The recording meets the wrong player or stack.** A player not on the quest hears the cylinder, two players stand
   at one Clairaudiograph, or the recorder holds a stack of two blank cylinders: only eligible players are credited,
   each for themselves, and exactly one cylinder is carved. (Task 4)

---

### Task 1: Fitting bonus and the flick override

**Files:**
- Create: `common/item/harbinger/tool/living/FittingBonus.java`
- Modify: `common/item/harbinger/tool/living/LivingStaffFittingItem.java`,
  `common/item/harbinger/tool/living/LivingStaffFittingHelper.java`,
  `common/item/harbinger/tool/living/FormFlickRules.java`, `common/item/harbinger/tool/living/FormFlick.java`,
  `common/item/harbinger/tool/living/LivingStaffWeaponFormRules.java`, `common/init/ItemInit.java` (after the seven
  fittings, about line 454)
- Test: `src/test/java/com/vincenthuto/hemomancy/common/item/harbinger/tool/living/FormFlickRulesTest.java` (extend)

**Interfaces:**
- Produces:
  - `public sealed interface FittingBonus permits FittingBonus.FormOverride` with
    `record FormOverride(String form) implements FittingBonus`.
  - `LivingStaffFittingItem(Properties, int staffVisualId, @Nullable FittingBonus bonus)`; the old two-argument
    constructor stays and passes null. `public Optional<FittingBonus> bonus()`.
  - `LivingStaffFittingHelper.WHALESONG_VISUAL = 16` and
    `@Nullable public static String formOverride(ItemStack staffOrForm)`: the seated fitting's `FormOverride.form()`,
    reading through a weapon form to its stored Staff.
  - `LivingStaffWeaponFormRules.CONJURE_HARPOON = "conjure_harpoon"`, accepted by `isStaffWeaponFormManip`.
  - `FormFlickRules.decide(boolean staff, boolean formOut, boolean planted, boolean seated, long sinceLast,
    @Nullable EnumBloodTemper temper, boolean formLearned, @Nullable String override)`. The old seven-argument
    overload delegates with null.
  - `ItemInit.whalesong_scrimshaw` (id `whalesong_scrimshaw`), built with `new FittingBonus.FormOverride(CONJURE_HARPOON)`.

- [ ] **Step 1: Write the failing tests** in `FormFlickRulesTest`:

```java
@Test void anOverrideGoesOutWithNoTemper() {
    var d = FormFlickRules.decide(true, false, false, false, 100, null, false, "conjure_harpoon");
    assertEquals(FormFlickRules.Outcome.OUT, d.outcome());
    assertEquals("conjure_harpoon", d.form());
}
@Test void anOverrideBeatsTheTempersFormAndItsUnlearnedRefusal() {
    var d = FormFlickRules.decide(true, false, false, false, 100, EnumBloodTemper.MORTEM, false, "conjure_harpoon");
    assertEquals("conjure_harpoon", d.form());
}
@Test void anOverrideStillObeysPlantedSeatedNoStaffAndLockout() {
    assertEquals(FormFlickRules.PLANTED, FormFlickRules.decide(true, false, true, false, 100, null, false, "conjure_harpoon").reason());
    assertEquals(FormFlickRules.SEATED, FormFlickRules.decide(true, false, false, true, 100, null, false, "conjure_harpoon").reason());
    assertEquals(FormFlickRules.NO_STAFF, FormFlickRules.decide(false, false, false, false, 100, null, false, "conjure_harpoon").reason());
    assertEquals(FormFlickRules.LOCKED, FormFlickRules.decide(true, false, false, false, 1, null, false, "conjure_harpoon").reason());
}
@Test void aFormThatIsOutStillFlicksBack() {
    assertEquals(FormFlickRules.Outcome.BACK, FormFlickRules.decide(true, true, false, false, 100, null, false, "conjure_harpoon").outcome());
}
@Test void noOverrideLeavesTheOldRulesAlone() {
    assertEquals(FormFlickRules.NO_TEMPER, FormFlickRules.decide(true, false, false, false, 100, null, false, null).reason());
}
```

- [ ] **Step 2: Run** `./gradlew.bat test --tests FormFlickRulesTest --offline --console=plain`. Expected: compile
  failure on the eight-argument `decide`.
- [ ] **Step 3: Implement** the Produces list. In `FormFlickRules.decide` the override is consulted where
  `NO_TEMPER` is checked today: with an override, skip `NO_TEMPER`, `NO_FORM` and the unlearned reason and return
  `OUT` with the override as `form`. `FormFlick.decide(Player)` passes
  `LivingStaffFittingHelper.formOverride(heldStaffOrForm)`, and `FormFlick.formFor` returns the override's
  manipulation when there is one.
- [ ] **Step 4: Remove "cosmetic"** from the javadoc of `LivingStaffFittingHelper` and `LivingStaffFittingItem`; say
  a fitting may declare one `FittingBonus`.
- [ ] **Step 5: Run** the same command. Expected: PASS.

---

### Task 2: The Living Harpoon as a form

**Files:**
- Create: `common/item/harbinger/tool/living/LivingHarpoonItem.java`,
  `common/item/harbinger/tool/living/LivingHarpoonArtRules.java`
- Modify, using the Living Spear as the sibling at each site: `common/init/ItemInit.java` (near line 615),
  `common/init/ManipulationInit.java` (near line 430, a `StaffWeaponFormManip` named `conjure_harpoon`),
  `LivingStaffWeaponFormHelper.itemForForm`, `LivingArsenalInventoryGuard` (line 29, `isLivingArsenalItem`),
  `WeaponConjureRules` (lines 12, 66-81), `CreativeTabGroup` (line 71), `ManipulationIconResolver` (line 33),
  `data/hemomancy/tags/item/trade/stained.json`, `src/gameTest/resources/frozen/registry-ids.txt`,
  `src/gameTest/resources/frozen/creative-tab-order.txt`
- Test: `src/test/java/.../common/item/harbinger/tool/living/LivingHarpoonArtRulesTest.java` (create),
  `LivingStaffWeaponFormRulesTest`, `WeaponConjureRulesTest`, `MovesetLoomCoverageTest`,
  `ManipulationTreeCoverageSourceTest`, `LiberPageRegistrationGuardrailTest`, `LivingFormFittingResourceTest`
  (each updated); `src/gameTest/java/com/vincenthuto/hemomancy/gametest/WhaleSongGameTests.java` (create),
  `gradle/game-tests.gradle`

**Interfaces:**
- Consumes: Task 1's `CONJURE_HARPOON`, `whalesong_scrimshaw`, `formOverride`.
- Produces:
  - `ItemInit.living_harpoon` (id `living_harpoon`).
  - `public class LivingHarpoonItem extends LivingToolItem implements WeaponArtItem, TakesBothHands`;
    `takesBothHands` true.
  - `LivingHarpoonArtRules.MOVESET`: four lights, `JAB`, `DRIVE`, `GAFF_HOOK`, `BUTT_SWEEP` (ids prefixed as the
    Spear's are), heavy, channel, guard and movement all `Optional.empty()`. Shapes are the Spear's family
    (`HitShape.Line` thrusts, one `HitShape.Arc` sweep) with their own numbers.
  - The harpoon's hits carry the Cradle Temper: the form stack is stamped with `Moveset.cradleTemper` when
    `FormFlick.out` makes it, and `TemperWeaponHelper.getWeaponTemper` reads that stamp for a `LivingHarpoonItem`.
  - The flick out burns the Cradle Temper too: `FormFlick.out` plans its `TemperCharge` against the Cradle Temper
    for the harpoon, and against none when there is no Temper. GameTest `flickingTheHarpoonBurnsTheCradleTemper`:
    with Cradle Temper Ferric and a filled pool, Ferric Temper falls after the flick; with no Temper nothing falls.
  - A GameTest suite row in `gradle/game-tests.gradle`:
    `'whale_song_validation': [alpha: true, run: 'whaleSongGameTestServer', directory: 'build/whale-song-gametest']`,
    with an all-air `empty` template in the `whale_song_validation` namespace, and
    `@GameTestHolder("whale_song_validation") @PrefixGameTestTemplate(false) public final class WhaleSongGameTests`.

**Requirement on visibility.** `conjure_harpoon` is a registered form that is never a memory: it must not appear in
`ReliquaryPool`, the radial, the manipulation tree, a Loom recipe, or a Liber Manipulations page. The guardrail tests
listed above are taught that exemption by name, each with a one-line reason.

- [ ] **Step 1: Write the failing unit test** `LivingHarpoonArtRulesTest`: the moveset has exactly four lights and
  empty heavy, channel, guard and movement; no move object is one of `LivingSpearArtRules`'s; every move id starts
  with the weapon-art light prefix and contains `harpoon`.
- [ ] **Step 2: Write the failing GameTests** in `WhaleSongGameTests` (real player, `empty` template):
  - `theCharmFlicksTheHarpoonWithNoTemper`: Staff with the charm fitted, no Cradle Temper; `FormFlick.press` returns
    true and the main hand is `living_harpoon`.
  - `theCharmBeatsATempersLearnedForm`: Cradle Temper Lux with the Spear known; the main hand is `living_harpoon`,
    not `living_spear`.
  - `theCharmBeatsAVeiledForm`: Cradle Temper Mortem, Sickle unknown; the main hand is `living_harpoon`.
  - `flickingBackRestoresAStaffThatStillCarriesTheCharm` (Review Focus 3): press twice (past `LOCKOUT_TICKS`); the
    main hand is the Staff and `LivingStaffFittingHelper.fittingItem` is the scrimshaw.
  - `aStaffWithoutTheCharmFlicksItsTempersForm` (Review Focus 3): unfit the charm; Lux gives `living_spear`.
  - `harpoonHitsCarryTheCradleTemper`: Cradle Temper Ferric; a light stroke on a zombie produces a
    `SchoolHitContext` whose primary is Ferric. With no Temper the hit carries no school.
  - `theHarpoonIsOnNoMemorySurface`: `conjure_harpoon` is absent from `ReliquaryPool` for a player who knows
    everything.
- [ ] **Step 3: Run** `./gradlew.bat runWhaleSongGameTestServer --offline --console=plain`. Expected: FAIL (no item).
- [ ] **Step 4: Implement** the item, its rules and every registration in the Files list. `use` asks `FormGuard.use`
  first, as `LivingSpearItem.use` does; the rest of `use` and `releaseUsing` is Task 3. No riptide lunge.
- [ ] **Step 5: Update the listed guardrail tests** and the two frozen lists.
- [ ] **Step 6: Run** `./gradlew.bat test --offline --console=plain`, then the GameTest command. Expected: both PASS.

---

### Task 3: The thrown head, the drag and the chain's price

**Files:**
- Create: `common/item/harbinger/tool/living/HarpoonRules.java` (pure),
  `common/entity/projectile/HarpoonHeadEntity.java`, `common/item/harbinger/tool/living/HarpoonHeads.java` (session
  service)
- Modify: `LivingHarpoonItem.java`, `common/item/weaponart/WeaponArtItem.java`,
  `common/item/weaponart/WeaponArtService.java` (its `press`), `common/init/EntityInit.java` (beside
  `sanguis_lancea`, line 1046), `common/event/TransientServerStateEvents.java`
- Test: `src/test/java/.../common/item/harbinger/tool/living/HarpoonRulesTest.java` (create), `WhaleSongGameTests`

**Interfaces:**
- Consumes: `MoveService.push(ServerPlayer, Vec3)`, `WokenForce.movable(LivingEntity)`,
  `WokenForce.pull(LivingEntity, Vec3, double)`, `ManipulationCombatHelper.canHarm(Player, LivingEntity)`,
  `BloodAccounting.canPayInFull` and `pay`.
- Produces:

```java
public final class HarpoonRules {
    public static final double WATER_RANGE = 48, LAND_RANGE = 16, WATER_DRAG = 0.9, LAND_DRAG = 0.3, CHAIN_ML_PER_BLOCK = 5;
    public enum Lodge { PLAYER_TO_BLOCK, AWAIT_PULL, PLAYER_TO_BODY }
    public static double range(boolean throwerInWater);
    public static double dragSpeed(boolean draggedBodyInWater);
    public static double chainPrice(double blocksPaidOut);            // blocks * 5
    public static Lodge lodge(boolean hitBlock, boolean bodyMovable); // block → PLAYER_TO_BLOCK; movable body → AWAIT_PULL; else PLAYER_TO_BODY
}
public class HarpoonHeadEntity extends AbstractArrow   // synced: OWNER (int), LODGED_IN (int, -1 none), STATE (byte)
    public enum State { FLYING, LODGED_BLOCK, LODGED_BODY, HAULING, REELING }
public final class HarpoonHeads {
    public static final BloodAccounting.Source CHAIN = BloodAccounting.Source.of("living_harpoon_chain", Category.TOOL, false);
    public static boolean throwHead(ServerPlayer player, float draw);   // false when one is already out
    @Nullable public static HarpoonHeadEntity headOf(Player player);
    public static boolean pull(ServerPlayer player);      // right click again: starts dragging a lodged, movable body
    public static boolean recall(ServerPlayer player);    // left click: reel back, free
    public static void logout(Player leaving);
    public static void clearSessionState();
}
// WeaponArtItem gains:
default boolean claimsPress(ServerPlayer player, ItemStack stack) { return false; }
```

- `EntityInit.harpoon_head` (id `harpoon_head`, `MobCategory.MISC`, sized 0.5 × 0.5, `clientTrackingRange(8)`,
  `updateInterval(2)`). The entity is never saved.

**Behaviour the tests and signatures do not settle**

- `LivingHarpoonItem.use`: after `FormGuard.use` declines, if a head is out call `HarpoonHeads.pull` and consume;
  otherwise start the draw (`UseAnim.SPEAR`). `releaseUsing` calls `throwHead`.
- `WeaponArtService.press` asks `claimsPress` first; the harpoon returns true and calls `recall` while a head is out,
  so no light stroke starts.
- The head flies without gravity in water and with it on land, and reels when it has travelled
  `range(thrower was in water at the throw)`.
- Each tick the head charges `chainPrice` for the new whole blocks of chain since the last charge. It checks
  `canPayInFull` first; when that fails it charges nothing and goes to `REELING`.
- A body the owner may not harm (`canHarm` false) is passed through.
- On `LODGED_BODY` the hit is one full player attack with the thrown damage, as `SanguisLanceaEntity` does it.
- Dragging the player uses `MoveService.push` toward the head at `dragSpeed(player in water)` each tick; dragging a
  body uses `WokenForce.pull` at `dragSpeed(body in water)`. Arrival is within 1.5 blocks; the head then reels.
- The head is discarded when its owner is gone, dead, in another level, or no longer holds a `LivingHarpoonItem` in
  the main hand.

- [ ] **Step 1: Write the failing unit test** `HarpoonRulesTest`:

```java
assertEquals(48, HarpoonRules.range(true));   assertEquals(16, HarpoonRules.range(false));
assertEquals(0.9, HarpoonRules.dragSpeed(true)); assertEquals(0.3, HarpoonRules.dragSpeed(false));
assertEquals(240, HarpoonRules.chainPrice(48)); assertEquals(0, HarpoonRules.chainPrice(0));
assertEquals(Lodge.PLAYER_TO_BLOCK, HarpoonRules.lodge(true, false));
assertEquals(Lodge.AWAIT_PULL, HarpoonRules.lodge(false, true));
assertEquals(Lodge.PLAYER_TO_BODY, HarpoonRules.lodge(false, false));
```

- [ ] **Step 2: Write the failing GameTests** (each builds its own water or air inside the template, waits with
  `thenWaitUntil`, counts only its own entities):
  - `aBlockHitDragsThePlayerToTheBlock`: throw at a stone wall 8 blocks away; the player ends within 2 blocks of it
    and no `HarpoonHeadEntity` of theirs remains.
  - `aCreatureHitWaitsThenASecondUseDragsItIn`: throw at a zombie 8 blocks away; it has not moved after 10 ticks;
    after `HarpoonHeads.pull` it ends within 2.5 blocks of the player.
  - `aBodyTooHeavyPullsThePlayerToIt`: throw at an iron golem made immovable by the mass rule (or a `hemomancy:bosses`
    entity); the player moves, the target does not.
  - `landRangeIsAThirdOfWaterRange`: a throw in air at nothing reels by 16 blocks travelled; the same throw fully
    submerged reaches past 16.
  - `theChainIsPaidByTheBlock`: after a 10-block flight to a wall, blood volume fell by 50 mL more than the flick's
    price (tolerance 5).
  - `theChainStopsWhenBloodRunsOut`: set blood volume to 12 mL after the flick; the head reels within 3 blocks and
    blood never goes below 2 mL.
  - `leftClickRecallsAndStartsNoStroke`: with the head lodged in a wall before the drag completes (hold the player
    with a barrier), `WeaponArtService.press` leaves no head and no active weapon-art session.
  - `theHeadDiesWithItsOwnersState` (Review Focus 1): head out, then in turn flick back, drop the item, kill the
    player; after each, no head remains and the player's velocity is not driven by a drag.
  - `aLodgedCreatureThatVanishesReelsTheHead` (Review Focus 2): lodge in a zombie, `pull`, then discard the zombie;
    the head goes to `REELING` and is gone within 40 ticks; the player has not been moved toward the zombie's old
    position.
  - `sneakUseIsStillTheGuardWhileTheHeadIsLodged`: sneak and use raises the guard and does not call `pull`.
- [ ] **Step 3: Run** the unit test and the GameTest command. Expected: FAIL.
- [ ] **Step 4: Implement.** Register `HarpoonHeads.logout` and `clearSessionState` with
  `TransientServerStateEvents`.
- [ ] **Step 5: Run** both. Expected: PASS.

---

### Task 4: The Long Dive: state, recording, playback proof, hand-in, the ship's Clairaudiograph

**Files:**
- Create: `common/capability/player/harbinger/voyager/WhaleSongProgress.java`,
  `common/mission/voyager/WhaleSongRules.java` (pure), `common/mission/voyager/LongDive.java`,
  `common/mission/voyager/LongDiveProgress.java`, `common/tile/harbinger/functional/WhaleSongPlayback.java`,
  `src/main/resources/data/hemomancy/advancement/hemomancy/long_dive_complete.json`
- Modify: `common/capability/HemoAttachmentTypes.java` (beside `COURT_PROGRESS`, line 258),
  `common/capability/HemoCapabilityAccess.java`, `common/item/component/AncientRecordings.java`,
  `common/tile/harbinger/functional/ClairaudiographBlockEntity.java` (beside `observations.tick`, line 133),
  `common/worldgen/structure/voyager/ActiveHarbingerVoyagerNpcSpawner.java`,
  `common/capability/player/shared/knowledge/discovery/LiberEntryDefinitions.java`
- Test: `src/test/java/.../common/mission/voyager/WhaleSongRulesTest.java` (create), `WhaleSongGameTests`

**Interfaces:**
- Consumes: `VoyagerIntroduction.progress(player).reported()`, `VoyagerIntroduction.eligibleForReferral`,
  `CylinderMedia.blank(ItemStack)`, `OwedRewards.give`, `HarbingerAdvancementGranter.grantIfNotDone`,
  `LiberKnowledgeHelper.unlockEntry`, Task 1's `whalesong_scrimshaw`.
- Produces:

```java
public class WhaleSongProgress implements INBTSerializable<CompoundTag> {   // attachment "whale_song", serializable, copyOnDeath
    // NBT keys: "Accepted", "RecordTicks", "Recorded", "Heard", "CharmEarned", "Drowning"
    boolean accepted, recorded, heard, charmEarned, drowning; int recordTicks;   // with getters and setters
}
// HemoCapabilityAccess
public static WhaleSongProgress whaleSong(Player player)

public final class WhaleSongRules {
    public static final double RECORD_RANGE = 12; public static final int RECORD_TICKS = 1200; public static final double HEAR_RADIUS = 8;
    public enum Reason { QUEST, ATONE, REPLACE, NONE }
    /** Why this player may record now. QUEST: accepted, not yet recorded. ATONE: drowning. REPLACE: charm earned and gone. */
    public static Reason mayRecord(boolean accepted, boolean recorded, boolean charmEarned, boolean drowning, boolean hasCharm);
    public static boolean recordsThisTick(Reason reason, boolean inWater, boolean holdsBlankAmbergrisCylinder, double distanceToWhale);
    public static boolean mayHear(boolean accepted, boolean recorded, boolean heard);
}
public record LongDiveProgress(boolean offered, boolean accepted, boolean recorded, boolean heard, boolean complete) {}

public final class LongDive {
    public enum HandIn { FIRST, ATONED, REPLACED, REFUSED }
    public static LongDiveProgress progress(ServerPlayer player);
    public static boolean canOffer(ServerPlayer player);                 // Reef Watch reported, eligibleForReferral, not accepted
    public static boolean accept(ServerPlayer player, Entity voyager);   // sets Accepted, owes one blank Ambergris Cylinder
    public static boolean hasCharm(ServerPlayer player);                 // carried, owed, or LivingStaffFittingHelper.carriesFitted
    public static void heard(ServerPlayer player);                       // sets Heard when WhaleSongRules.mayHear
    public static HandIn handIn(ServerPlayer player, Entity voyager);    // Task 5 adds ATONED's mark lift
    public static final ResourceLocation ADV_COMPLETE = Hemomancy.rloc("hemomancy/long_dive_complete");
}
// AncientRecordings
public static final Program WHALE_SONG   // id "whale_song", duration 600; NOT in ALL; byId and get resolve it
```

**Behaviour the tests and signatures do not settle**

- `LongDive` is an `@EventBusSubscriber`. On `PlayerTickEvent.Post`, every 20 ticks for a living, non-spectator
  server player whose `mayRecord` is not `NONE`, it looks for a living `MnemonicWhaleEntity` within 12 blocks and,
  when `recordsThisTick`, adds 20 to `RecordTicks`. At 1200 it shrinks one held blank Ambergris Cylinder by one and
  gives one `AncientRecordings.cylinder(WHALE_SONG)` (replacing the stack in hand when the stack was a single
  cylinder, through `OwedRewards.give` otherwise), sets `Recorded`, resets `RecordTicks`, and tells the player. The
  motes and the song heard while recording are Tasks 7 and 8.
- `Program.sound()` returns `hemomancy:voyager.whale_song` for `WHALE_SONG`. The cylinder's display name is its own
  key, not a "Weathered" one.
- `WhaleSongPlayback.tick(ClairaudiographBlockEntity)` runs from the block entity's server tick. While
  `machine.program() == WHALE_SONG` and playback has run at least 200 ticks, it calls `LongDive.heard` for each
  living, non-spectator player within 8 blocks.
- `handIn` requires a `HarbingerVoyagerEntity` within the usual NPC distance and one whale-song cylinder in the
  inventory. `FIRST`: `Accepted`, `Recorded` and `Heard` are set and `CharmEarned` is not. `REPLACED`:
  `CharmEarned`, not drowning, `Recorded`, `!hasCharm`. Each consumes one cylinder, owes one scrimshaw through
  `OwedRewards.give` before any flag changes, then sets `CharmEarned`, clears `Recorded` and `Heard`. `FIRST` also
  grants `ADV_COMPLETE` and unlocks the Liber page `LiberEntryDefinitions.LIVING_HARPOON` (a literal `entry("...")`
  constant beside the other Living weapon pages, registered with `HemomancyDiscoverySource.DIALOGUE`).
- `ActiveHarbingerVoyagerNpcSpawner.spawnForActiveVessel` also places one Clairaudiograph on a deck floor found by
  `findDeckFloor` near `center.offset(-1, 0, -1)`, through a new private
  `placeClairaudiograph(WorldGenLevel, BoundingBox, BlockPos)`. No deck floor means no block and no error.

- [ ] **Step 1: Write the failing unit test** `WhaleSongRulesTest`:

```java
assertEquals(Reason.QUEST, mayRecord(true, false, false, false, false));
assertEquals(Reason.NONE, mayRecord(false, false, false, false, false));     // not on the quest
assertEquals(Reason.NONE, mayRecord(true, true, false, false, false));      // already recorded
assertEquals(Reason.ATONE, mayRecord(true, false, true, true, false));
assertEquals(Reason.REPLACE, mayRecord(true, false, true, false, false));
assertEquals(Reason.NONE, mayRecord(true, false, true, false, true));       // still has the charm
assertTrue(recordsThisTick(Reason.QUEST, true, true, 12.0));
assertFalse(recordsThisTick(Reason.QUEST, false, true, 3.0));               // not in water
assertFalse(recordsThisTick(Reason.QUEST, true, false, 3.0));               // no blank cylinder
assertFalse(recordsThisTick(Reason.QUEST, true, true, 12.5));               // too far
assertTrue(mayHear(true, true, false)); assertFalse(mayHear(true, false, false)); assertFalse(mayHear(false, true, false));
```

- [ ] **Step 2: Write the failing GameTests:**
  - `theVoyagerOffersOnlyAfterTheReefWatchIsReported`.
  - `acceptingOwesOneBlankAmbergrisCylinder`.
  - `swimmingBesideAWhaleCarvesOneCylinder`: water, a whale 6 blocks off, a stack of **two** blank cylinders in
    hand; after 1200 ticks of `LongDive` ticking (drive the counter by setting `RecordTicks` to 1180 first) the
    player holds exactly one blank and one whale-song cylinder (Review Focus 5).
  - `recordingStopsOutOfWaterOrOutOfRange`: the counter does not rise on land or at 14 blocks.
  - `aPlayerNotOnTheQuestRecordsNothing` (Review Focus 5).
  - `playingTheSongCreditsEachEligibleListener` (Review Focus 5): two players at one Clairaudiograph, one on step 3,
    one never offered the quest; after 200 ticks of playback only the first has `Heard`.
  - `handInBeforeHearingIsRefused`, then `handInOwesTheCharmOnceAndCompletes`: `HandIn.FIRST`, one scrimshaw
    delivered, advancement held, the cylinder gone; a second `handIn` with another recording returns `REFUSED`.
  - `aLostCharmIsReplacedForAFreshRecording`: charm earned and removed from the world; record again; `REPLACED`.
  - `progressSurvivesDeath`: the attachment's flags are equal after a respawn copy.
  - `theVesselSpawnerPlacesOneClairaudiograph`: a 7 × 7 plank deck in the template; after `spawnForActiveVessel`
    exactly one Clairaudiograph block stands in the box.
- [ ] **Step 3: Run** both test commands. Expected: FAIL.
- [ ] **Step 4: Implement.**
- [ ] **Step 5: Run** both. Expected: PASS.

---

### Task 5: The whale sin, Mnemonic Drowning and the two atonements

**Files:**
- Create: `common/mission/voyager/WhaleSin.java`, `common/mission/voyager/MnemonicDrowningRules.java` (pure), a
  `MobEffect` `mnemonic_drowning` in the mod's existing effect registry class
- Modify: `common/item/weaponart/WeaponArtItem.java`, `common/item/weaponart/WeaponArtService.java` (near line 229),
  `LivingHarpoonItem.java`, `HarpoonHeadEntity.java`, `LongDive.java`,
  `common/capability/player/harbinger/manip/ManipulationCostLedger.java`, `common/damage/SchoolCombatEvents.java`
  (near line 176)
- Test: `src/test/java/.../common/mission/voyager/MnemonicDrowningRulesTest.java` (create), `WhaleSongGameTests`

**Interfaces:**
- Consumes: Task 4's `WhaleSongProgress`, `LongDive`; Task 3's `HarpoonHeads.headOf`;
  `LivingStaffWeaponFormHelper.isTransformedStaffWeapon`.
- Produces:

```java
public final class MnemonicDrowningRules {
    public static final double COST_MULTIPLIER = 1.10, DAMAGE_MULTIPLIER = 0.80, TITHE_ML = 1500;
    public static double cost(boolean drowning);     // 1.10 or 1.0
    public static double damage(boolean drowning);   // 0.80 or 1.0
    public static boolean canTithe(boolean drowning, boolean hasAmbergris, boolean canPayInFull);
}
public final class WhaleSin {
    public static final BloodAccounting.Source TITHE = BloodAccounting.Source.of("mnemonic_drowning_tithe", Category.WORLD, false);
    public static boolean drowning(Player player);
    public static void commit(ServerPlayer player);                      // idempotent
    public static boolean tithe(ServerPlayer player, Entity mnemonist);  // lifts the mark, gives no charm
    static void lift(ServerPlayer player);
}
// WeaponArtItem gains:
default void struck(ServerPlayer player, ItemStack stack, LivingEntity target) {}
```

**Behaviour the tests and signatures do not settle**

- `WeaponArtService` collects the bodies a strike landed on and calls `struck` for each **after** its loop over
  bodies ends, so an item may remove itself safely. `LivingHarpoonItem.struck` calls `WhaleSin.commit` when the
  target is a `MnemonicWhaleEntity`. `HarpoonHeadEntity` does the same after its hit on a whale. The hit's damage is
  dealt first.
- `commit`, when the player is not already drowning and holds or has thrown the harpoon: discard the head; remove
  the main-hand form stack outright (no `keepOnDispel`, no refund, no `dispelled` income); leave any fitting already
  kept in `ILivingStaffProgress` alone; set `Drowning`; apply the effect; send the sin message. When the player is
  already drowning it does nothing.
- The effect is infinite, shows an icon, has no cure items, and is re-applied from the attachment once a second by a
  subscriber in `WhaleSin`, so milk and death do not clear it. `lift` removes it.
- `ManipulationCostLedger.collect` gains one row in the shape of `clotted_vein`: id `mnemonic_drowning`, label
  `message.hemomancy.manipulation_cost_ledger.mnemonic_drowning`, `Category.OTHER`,
  `MnemonicDrowningRules.cost(WhaleSin.drowning(player))`.
- `SchoolCombatEvents.prepare` multiplies `damage` by `MnemonicDrowningRules.damage(WhaleSin.drowning(player))` for
  every hit whose owner is a player, outside the `fixedPayoff` guard.
- `LongDive.handIn` returns `ATONED` for a drowning player with a recording: it consumes the cylinder, owes a new
  scrimshaw, calls `WhaleSin.lift`, clears `Recorded`. A drowning player without `CharmEarned` cannot exist.
- `tithe` requires a `HarbingerMnemonistEntity` nearby and `canTithe`; it removes one Mnemonic Ambergris, pays
  1,500 mL with `BloodAccounting.pay(player, TITHE_ML, TITHE)` only after `canPayInFull` passed, and calls `lift`.

- [ ] **Step 1: Write the failing unit test** `MnemonicDrowningRulesTest`:

```java
assertEquals(1.10, cost(true)); assertEquals(1.0, cost(false));
assertEquals(0.80, damage(true)); assertEquals(1.0, damage(false));
assertTrue(canTithe(true, true, true));
assertFalse(canTithe(false, true, true)); assertFalse(canTithe(true, false, true)); assertFalse(canTithe(true, true, false));
```

- [ ] **Step 2: Write the failing GameTests:**
  - `aMeleeStrokeOnAWhaleIsTheSin`: after the stroke the whale has lost health, the main hand is empty, no scrimshaw
    is carried, owed or kept for the next conjure, blood volume did not rise (no refund), and `drowning` is true.
  - `aThrownHeadOnAWhaleIsTheSin`: the same asserts, and no head remains.
  - `oneSweepAcrossTwoWhalesSinsOnce` (Review Focus 4): two whales inside one arc; no exception, one mark, the Staff
    removed once.
  - `aMarkedPlayerHittingAWhaleWithAnotherWeaponChangesNothing` (Review Focus 4).
  - `aWhaleHitByAnotherWeaponIsNoSin`: an iron sword on a whale leaves `drowning` false.
  - `theMarkSurvivesDeathAndMilk`.
  - `theMarkRaisesCostByATenthAndCutsDamageByAFifth`: `ManipulationCostLedger.collect` for `blood_shot` is 1.10 times
    the unmarked snapshot; one school-tagged hit on a fresh zombie deals 0.80 of the unmarked hit (seeded, same
    target type, tolerance 0.01).
  - `aVoyagerLiftsTheMarkForAFreshRecordingAndCarvesANewCharm`: `HandIn.ATONED`, `drowning` false, one scrimshaw.
  - `theMnemonistLiftsTheMarkForTheTitheAndGivesNoCharm`: blood fell by 1,500, one ambergris gone, no scrimshaw.
  - `theTitheIsRefusedWholeWhenBloodIsShort`: with 1,400 mL, `tithe` is false, blood and ambergris are unchanged.
  - `afterTheTitheAVoyagerStillReplacesTheCharm`: `HandIn.REPLACED`.
- [ ] **Step 3: Run** both test commands. Expected: FAIL.
- [ ] **Step 4: Implement.**
- [ ] **Step 5: Run** both. Expected: PASS.

---

### Task 6: Dialogue, the ledger, text

**Files:**
- Create: `common/entity/npc/dialogue/WhaleSongDialogue.java`
- Modify: `common/entity/npc/harbinger/HarbingerVoyagerEntity.java` (`progressionDialogue`),
  `common/entity/npc/harbinger/HarbingerMnemonistEntity.java` (`progressionDialogue`),
  `common/entity/npc/dialogue/HarbingerVotaryWayfarerDialogueTrees.java`,
  `common/entity/npc/dialogue/route/VoyagerDialogueEvents.java`,
  `common/entity/npc/dialogue/route/MnemonistDialogueEvents.java`,
  `common/entity/npc/dialogue/DialogueEventSpeakers.java`,
  `common/network/mission/OpenHarbingerAssignmentLedgerPacket.java`,
  `common/item/harbinger/HarbingerAssignmentLedgerItem.java`,
  `client/screen/item/HarbingerAssignmentLedgerScreen.java`, `common/network/PacketHandler.java`
  (`PROTOCOL_VERSION` to `"85"`), `src/test/resources/network/payload-registry.txt`,
  `src/main/resources/assets/hemomancy/lang/en_us.json`
- Test: `src/test/java/.../common/entity/npc/dialogue/WhaleSongDialogueTest.java` (create); the fingerprints of
  `dialogue_route_validation`; `WhaleSongGameTests`

**Interfaces:**
- Consumes: `LongDive.canOffer / accept / handIn / progress`, `WhaleSin.drowning / tithe`,
  `MnemonicDrowningRules.canTithe`.
- Produces:

```java
public final class WhaleSongDialogue {
    public static final String VOYAGER_ACCEPT = "voyager_long_dive_accept";
    public static final String VOYAGER_HAND_IN = "voyager_long_dive_hand_in";
    public static final String MNEMONIST_TITHE = "mnemonist_drowning_tithe";
    public record View(boolean canOffer, boolean accepted, boolean recorded, boolean heard, boolean charmEarned,
            boolean drowning, boolean hasCharm, boolean carriesSong) { public static View of(ServerPlayer player); }
    public static DialogueTree withWhales(DialogueTree tree);                       // the standing lore topic, node "whales"
    public static DialogueTree withLongDive(DialogueTree tree, View view);          // offer, reminders, hand-in, atonement, replacement
    public static DialogueTree withMnemonistTithe(DialogueTree tree, View view, boolean canPay);
}
```

- `OpenHarbingerAssignmentLedgerPacket` gains `LongDiveProgress longDive` directly after `voyagerIntroduction`; the
  screen gains `AssignmentSection.LONG_DIVE(3, AssignmentCategory.SIDE, LONG_DIVE_HEIGHT)` after
  `VOYAGER_INTRODUCTION`, with four step rows (take the cylinder, record the song, hear it aboard, return it).

**What the tree must do**

- `withWhales` and `withLongDive` are applied in the Voyager's Harbinger branch only, after `withFieldObservation`
  and before `withVoyager`. The purifying and Clarity trees are untouched.
- The whale topic covers the seven subjects in spec section 5. It states the belief about Harbingers adrift as
  belief. It never says "hivemind".
- `withLongDive` shows, by `View`: the offer (`canOffer`) with the accept event; a reminder of the current step;
  the hand-in option when `carriesSong` and a hand-in would succeed; for a drowning player without a song, what to
  bring; for a drowning player with one, the atonement hand-in whose lines include the Voyager hoping the price paid
  in blood was worth it and a warning to be more careful; for a lost charm, the replacement without the scolding.
- `withMnemonistTithe` adds its topic only when `view.drowning()`. Its line states the price (1,500 mL and one
  Mnemonic Ambergris). When `canPay` is false the option is shown and leads to a refusal line with no event.
- Both hand-in cases use the one event `VOYAGER_HAND_IN`; `VoyagerDialogueEvents` calls `LongDive.handIn` and
  `setRewardDelivered(result != REFUSED)`.
- The Wayfarer gets two new lines on the whales in its Harbinger degree trees.
- Every new line follows its speaker's sheet in `docs/NPC_VOICES.md`, written one speaker at a time. The mark's
  effect description and the sin message say the whales are loud in the player's blood and how to atone.
- Lang also carries: the item names (Whalesong Scrimshaw, Living Harpoon, the whale-song cylinder), the effect name
  Mnemonic Drowning, the cost-ledger label, the ledger section and its steps, the Liber page, the recording
  messages, and the flick readiness text for the harpoon.

- [ ] **Step 1: Write the failing unit test** `WhaleSongDialogueTest`: the offer appears only when `canOffer`; the
  hand-in option carries `VOYAGER_HAND_IN` only when `carriesSong` and (step complete, or drowning, or charm lost);
  the tithe topic is absent when not drowning, carries `MNEMONIST_TITHE` when `canPay`, and carries no event when
  not; `SourceAssertions.assertNotShowsEnglish` for "hivemind" across every new key.
- [ ] **Step 2: Write the failing GameTests:** `theVoyagersTreeHasTheWhaleTopicForAHarbinger`,
  `thePurifyingTreeHasNoWhaleTopic`, `theAcceptEventRunsOnlyAtAVoyager`, `theTitheEventRunsOnlyAtAMnemonist` (the
  two speaker checks in `DialogueEventSpeakers`).
- [ ] **Step 3: Run** both test commands. Expected: FAIL.
- [ ] **Step 4: Implement,** bump the protocol version, rewrite `payload-registry.txt`, and add the three events to
  the `dialogue_route_validation` fingerprints.
- [ ] **Step 5: Run** `./gradlew.bat test --offline --console=plain` and both GameTest suites
  (`runWhaleSongGameTestServer`, then the `dialogue_route_validation` launcher from `gradle/game-tests.gradle`).
  Expected: PASS.

---

### Task 7: The look

**Files:**
- Create: `tools/model_export/living_harpoon.py` (with its `.bbmodel` source, as `living_spear.py` has),
  `client/model/.../LivingHarpoonModel.java` and `client/render/item/harbinger/LivingHarpoonItemRenderer.java`
  (generated or written as the Spear's are), `client/render/entity/projectile/HarpoonHeadRenderer.java`,
  `client/render/world/HarpoonChainRenderer.java`, `client/player/LivingHarpoonMotions.java`,
  `src/gameTest/java/com/vincenthuto/hemomancy/gametest/HarpoonClientReview.java`, textures
  `textures/item/living_harpoon.png`, `textures/item/whalesong_scrimshaw.png`,
  `textures/item/living_staff_whalesong_scrimshaw.png`, the whale-song cylinder's item texture
- Modify: `client/item/ItemClientExtensions.java` (lines 151, 561, 1001), `client/event/LayerEvents.java` (line 68),
  `client/event/TwoHandedHandEvents.java` (line 103), `client/render/.../LivingStaffMorphRenderer.java` (line 110),
  `client/registry/WeaponArtMotionRegistrar.java` (lines 36, 54, 70), `client/registry/ItemPropertiesRegistrar.java`
  (line 132), `client/registry/EntityRendererRegistrar.java`, `client/render/world/WorldEffectDispatcher.java`,
  `client/render/HemoRenderTypes.java`, `assets/hemomancy/models/item/living_staff.json` (a `staff_visual` 16
  override), the whale's glow texture `model_mnemonic_whale_glow.png`, `common/mission/voyager/LongDive.java` (the
  recording motes), `gradle/review-clients.gradle`, `LivingFormFittingResourceTest`
- Test: stills from the review client; the resource tests that enumerate form and fitting models

**Interfaces:**
- Consumes: `HarpoonHeadEntity`'s synced `OWNER`, `LODGED_IN`, `STATE`.
- Produces: review row
  `harpoonReviewClient: [dir: 'build/harpoon-client', user: 'HarpoonReview', size: review, props: ['hemomancy.harpoonReview': 'true']],`

**Requirements**

- Read `docs/MANIPULATION_VISUALS.md` first. Hematic Riposte is the bar.
- **The harpoon:** rusted hematic iron, plainly alive: a barbed head, living tissue at the socket, the charm's red
  runes on the shaft. The model's head is a separate part the renderer hides while a head entity is out.
- **The chain:** drawn link by link from the owner's chest to the head by `HarpoonChainRenderer`, called from
  `WorldEffectDispatcher`, for every client that tracks the head. The newest links by the player are wet blood and
  cool to dark iron toward the head. One static render type in `HemoRenderTypes`. It sags a little when slack and is
  taut while hauling.
- **The Staff's head** with the charm seated is the carved pale-ambergris whale with emissive red runes
  (`staff_visual` 16). The harpoon needs no `form_fitting` collar models and the charm needs none for the other
  eight forms; `LivingFormFittingResourceTest` is told so with a one-line reason.
- **Motions:** four light strokes of its own, a two-handed carry `ArmPose`, a draw-and-throw, and a braced hauling
  pose, registered beside the Spear's in `WeaponArtMotionRegistrar`. Follow-through on every stroke.
- **The whale:** its glow texture is repainted as engram patterns. No code reads it.
- **Recording:** while `RecordTicks` rises, fine custom glow motes drift from the whale to the cylinder
  (`HemoParticleData`, sent to players near the recorder).
- **The review client** places and captures: the Staff with the charm (first and third person), the harpoon held, a
  stroke mid-swing, the head in flight with the chain, lodged in a wall, lodged in a zombie under water, and a whale
  by night.

- [ ] **Step 1: Generate** the model and textures; run `./gradlew.bat test --offline --console=plain`. Expected: the
  asset and frozen-list tests PASS.
- [ ] **Step 2: Build** the renderers, motions and registrations.
- [ ] **Step 3: Run** `./gradlew.bat runHarpoonReviewClient`. After a new `"kind":"startup"` line appears in
  `build/harpoon-client/operator/journal.jsonl`, drop `{"op":"create","name":"HarpoonReview","seed":"1"}` into
  `build/harpoon-client/operator/inbox/`. Confirm it got past the first-load Accessibility screen. Expected: the log
  prints `HARPOON_REVIEW captured 8` and the client stops with no shader compile error.
- [ ] **Step 4: Read every still.** Fix what is blobby, off-scale, or under the bar, one look at a time, and re-run
  Step 3 until each still stands on its own.

---

### Task 8: Sound

**Files:**
- Create: the edited `.ogg` files under `assets/hemomancy/sounds/`
- Modify: `common/init/SoundInit.java`, `assets/hemomancy/sounds.json`, `en_us.json` (subtitles),
  `docs/SOUND_CREDITS.md`, `LivingHarpoonItem.java`, `HarpoonHeadEntity.java`, `LongDive.java`
- Test: `SoundCreditsTest`

**Requirements**

- Events: `item.living_harpoon.throw`, `.lodge`, `.chain` (paying out, looped by distance), `.reel`, and
  `voyager.whale_song` (30 seconds, the cylinder's playback and, quieter, the bed heard while recording).
- Follow `docs/SOUND.md`: edited from the Game Audio Pro library, mono when positional, one credit row each. Iron
  may ring dull. Nothing takes a bell, brass or copper timbre.

- [ ] **Step 1: Add** the events, files, subtitles and credit rows, and play them from the throw, the lodge, the
  chain's pay-out, the reel and the recording.
- [ ] **Step 2: Run** `./gradlew.bat test --tests SoundCreditsTest --offline --console=plain`. Expected: PASS.

---

### Task 9: Docs and the full check

**Files:**
- Modify: `docs/HEMOMANCY_REFERENCE.md` (The Reef Watch and The Long Dive; the Voyager, Wayfarer and Mnemonist
  entries; the fitting section, removing "A fitting is cosmetic"; the weapon forms; the whale; the Survey Cog's
  Clairaudiograph), `docs/LORE_REFERENCE.md` (the whale entry and the Voyager creed, spec section 2),
  `docs/NPC_DIALOGUE_AND_TRADE.md`, `docs/NPC_VOICES.md` if a sheet changed, `docs/MANIPULATIONS_AND_CASTING.md`,
  `docs/TESTING.md` (the new suite and review client), `docs/README.md` if a doc was added, `AGENTS.md` (a fitting
  may declare a `FittingBonus`; `FormFlick` asks the fitting before the Cradle Temper; the harpoon, its head and
  `HarpoonHeads`; `WhaleSongProgress`, `LongDive`, `WhaleSin`), `docs/architecture/ARCHITECTURE_STANDARDS.md` for
  any guardrail changed, `docs/OPEN_QUESTIONS.md`
- Regenerate: `docs/architecture/evidence/source-text-impact-map.csv` with `python gradle/source-text-impact-map.py`

**Requirements**

- `docs/OPEN_QUESTIONS.md` gains one play-and-tune row for each number in the spec's section 14, one row for the
  harpoon's look and motion, one for the chain, one for the Staff head, one for the whale's engram glow, one for the
  new lines of each speaker, and one for the sounds. It gains no second list anywhere else.

- [ ] **Step 1: Update the docs.**
- [ ] **Step 2: Run** `./gradlew.bat alphaCheck --offline --console=plain`. Expected: BUILD SUCCESSFUL. Report any
  failure that already fails on the untouched tree as pre-existing, with its name, and fix every other one.
