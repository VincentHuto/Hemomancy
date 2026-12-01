# Weapon Arts, the Two-Hand Lock, the People's Steeple and the Living Axe: Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (the owner runs plans natively) to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A server-run melee move system with a generic two-hand lock, proven by the People's Steeple (new Unstained
greatsword / sword-spear with ghost-flame wreathing) and the Living Axe (tame one-handed, unleashed two-handed).

**Architecture:** Pure records and rules (`WeaponMove`, `HitShape`, `WeaponArtRules`, `WeaponArtShapes`) in
`common/item/weaponart`, a server session ticked from `ServerTickEvent.Post` that strikes through a full-strength
`Player.attack`, one light-press payload and one cue payload, and a client that plays each move's `WeaponMotion` from
the cue's start tick. Heavy and channel ride vanilla item use (`use` / `onUseTick` / `releaseUsing`), so they need no
payload. The lock is an item interface read from the main hand every time, enforced by event cancels.

**Tech Stack:** NeoForge 1.21.1 (21.1.251), Java 21, Mixin, GLSL 150, Python 3 + Pillow for the model scripts, JUnit 5,
NeoForge GameTests.

**Spec:** `docs/superpowers/specs/2026-11-30-peoples-steeple-design.md`

## Global Constraints

- Leave all work uncommitted in the working tree; never commit unless the owner asks (owner preference).
- Only one Gradle process at a time (review clients included).
- Package by function, never a new top-level feature folder (`PackageLayoutGuardrailTest`).
- Player-facing text is lang keys only (`HardCodedEnglishGuardrailTest`); ids through `Hemomancy.rloc(...)`.
- No `net.minecraft.client` / `hemomancy.client` names under `common/` (`CommonClientIsolationTest`); client calls go through `ClientBridge`.
- Payloads: bump `PacketHandler.PROTOCOL_VERSION` `"75"` → `"76"`, rewrite `src/test/resources/network/payload-registry.txt`, send only through the `PacketHandler` facade, pace serverbound with `ServerboundRateLimiter`, check with `ServerboundGuards.activePlayer`.
- Session maps clear through `TransientServerStateEvents` (`clearTransientState` and `endPlayerSession`).
- Targets pass `ManipulationCombatHelper.canHarm(player, target)` (strict rule).
- A damage amount changes only in a `DamageStages` stage (`DamageStageGuardrailTest`).
- No vanilla particles (`VanillaParticleRatchetTest`); render types are cached constants (`RenderTypeCachingGuardrailTest`); animation time from `AnimationTime` only.
- Steeple palette: white, pale silver, pale blue, copper, verdigris; no blood red. Axe: hematic iron, bone, flesh, tendon; no copper or brass.
- Every Steeple and Axe number lives in its rules class (`PeoplesSteepleRules`, `LivingAxeArtRules`).
- Steeple flame: channel 40 ticks, lasts 600 ticks, ignition ring radius 2.5, lingering ground flame ~60 ticks, no cost.
- Mode / state switch animation: 12 ticks (Steeple), 10 ticks (Axe).
- Keep originals before regenerating models: `PeoplesSteeple.v1.bbmodel`, `living_axe.v1.bbmodel`.

## Review Focus

- The weapon leaves the main hand mid-move (hotbar change, drop, death, dimension change): the session ends at once, no later strike lands and no lunge or run keeps pushing. (Task 4, test `aMoveEndsWhenTheWeaponLeavesTheHand`.)
- Left-click spam faster than the chain: at most one link is queued, no double strike, no target hit twice in one move. (Task 4, test `spamQueuesOneLinkAndHitsOncePerMove`.)
- Greatsword with a shield in the off-hand: plain right-click blocks with the shield, sneak + right-click still channels the flame. (Task 7, test `greatswordLeavesTheShieldItsRightClick`.)
- The Axe aimed at a block mines it, and nothing nearby is hurt by the mining swing. (Task 9, test `miningWithTheAxeHurtsNobody`.)
- A passive off-hand item (Totem of Undying) still saves a two-handed wielder. (Task 3, test `aTotemStillSavesATwoHandedWielder`.)

---

### Task 1: Pure weapon-art model and rules

**Files:**
- Create: `src/main/java/com/vincenthuto/hemomancy/common/item/weaponart/WeaponMove.java`
- Create: `.../common/item/weaponart/HitShape.java`
- Create: `.../common/item/weaponart/WeaponMoveset.java`
- Create: `.../common/item/weaponart/WeaponArtItem.java`
- Create: `.../common/item/weaponart/WeaponArtRules.java`
- Create: `.../common/item/weaponart/WeaponArtShapes.java`
- Test: `src/test/java/com/vincenthuto/hemomancy/common/item/weaponart/WeaponArtRulesTest.java`
- Test: `src/test/java/com/vincenthuto/hemomancy/common/item/weaponart/WeaponArtShapesTest.java`

**Interfaces:**
- Produces:
  - `sealed interface HitShape` with records `Arc(double angleDegrees, double radius)`, `Line(double length, double width)`, `Ring(double radius)`, `Both(HitShape first, HitShape second)`.
  - `record WeaponMove(String id, int windup, int strike, int recovery, int chainWindow, HitShape shape, float damage, float knockback, double lunge, float slow, boolean followsLook, boolean trail)`; `int total()` = windup+strike+recovery; `boolean striking(int tick)` = `tick >= windup && tick < windup + strike`.
  - `record HeldMove(WeaponMove move, int minHold, int fullHold)` (a heavy or channel).
  - `record WeaponMoveset(List<WeaponMove> lights, Optional<HeldMove> heavy, Optional<HeldMove> channel, Optional<WeaponMove> guard, Optional<WeaponMove> movement)`; `Optional<WeaponMove> byId(String id)` over every move.
  - `interface WeaponArtItem { WeaponMoveset moveset(ItemStack stack); default boolean digs(ItemStack s){return false;} default boolean togglesOnFlick(ItemStack s){return false;} default void toggleState(ServerPlayer p, ItemStack s){} default int stateTransitionTicks(ItemStack s){return 0;} }`
  - `WeaponArtRules`: `static int nextLink(int lastLink, int ticksSinceLastEnded, WeaponMove last, int chainLength)` returns 0 to restart; `static float chargeScale(int heldTicks, HeldMove held)` returns 0 when below `minHold`, else lerp 0.5→1.0 over `minHold..fullHold`, clamped; `static boolean claimsSneakUse(WeaponMoveset set)` = channel or guard present; `static boolean claimsMovement(WeaponMoveset set)`.
  - `WeaponArtShapes.contains(HitShape shape, double dx, double dz, double dy, double lookYawDegrees, double targetHalfWidth, double spinDegrees)`: horizontal tests, vertical band `-1.0 <= dy <= 2.5`.

- [ ] **Step 1: Write the failing tests**

```java
// WeaponArtRulesTest
@Test void aPressInsideTheWindowTakesTheNextLink() { assertEquals(1, WeaponArtRules.nextLink(0, 3, move(5), 3)); }
@Test void aPressAfterTheWindowRestartsTheChain() { assertEquals(0, WeaponArtRules.nextLink(0, 6, move(5), 3)); }
@Test void theLastLinkRestartsTheChain() { assertEquals(0, WeaponArtRules.nextLink(2, 0, move(5), 3)); }
@Test void chargeBelowTheMinimumIsNothing() { assertEquals(0f, WeaponArtRules.chargeScale(14, held(15, 30))); }
@Test void chargeRunsFromHalfToFull() {
    assertEquals(.5f, WeaponArtRules.chargeScale(15, held(15, 30)), 1e-4);
    assertEquals(1f, WeaponArtRules.chargeScale(40, held(15, 30)), 1e-4); }
@Test void anEmptyGuardSlotClaimsNothing() { assertFalse(WeaponArtRules.claimsSneakUse(lightsOnly())); }
@Test void aChannelClaimsSneakUse() { assertTrue(WeaponArtRules.claimsSneakUse(withChannel())); }
// WeaponArtShapesTest
@Test void anArcTakesWhatIsInFront() { assertTrue(contains(new HitShape.Arc(150, 3.5), 0, -3, 0, 180)); }   // facing north
@Test void anArcSparesWhatIsBehind() { assertFalse(contains(new HitShape.Arc(150, 3.5), 0, 3, 0, 180)); }
@Test void anArcSparesWhatIsPastItsRadius() { assertFalse(contains(new HitShape.Arc(150, 3.5), 0, -4.5, 0, 180)); }
@Test void aLineIsNarrow() { assertTrue(contains(new HitShape.Line(5, 1), 0, -4.8, 0, 180));
    assertFalse(contains(new HitShape.Line(5, 1), 1.5, -3, 0, 180)); }
@Test void aRingTakesEveryDirection() { assertTrue(contains(new HitShape.Ring(3.5), 0, 3, 0, 180)); }
@Test void farAboveIsOut() { assertFalse(contains(new HitShape.Ring(3.5), 0, 1, 4, 180)); }
```
(`contains(shape, dx, dz, dy, yaw)` is a test helper calling `WeaponArtShapes.contains(shape, dx, dz, dy, yaw, 0.3, 0)`; `move(window)` builds a `WeaponMove` with `chainWindow = window`.)

- [ ] **Step 2: Run to verify they fail**
Run: `./gradlew.bat test --tests "*WeaponArtRulesTest" --tests "*WeaponArtShapesTest"` → FAIL (classes missing).

- [ ] **Step 3: Implement the records and the two rule classes** with the signatures above. Yaw follows Minecraft (0 = south, 180 = north); the forward vector is `(-sin(yaw), cos(yaw))`. An arc accepts a point whose angle from forward is ≤ half its angle (plus the target half-width's angle) and whose distance ≤ radius + half-width. A line projects onto forward (0..length) and lateral (≤ width/2 + half-width).

- [ ] **Step 4: Run to verify they pass.** Same command → PASS.

---

### Task 2: Extract `WeaponMotion` from the Living strokes

**Files:**
- Create: `src/main/java/com/vincenthuto/hemomancy/client/player/WeaponMotion.java`
- Modify: `.../client/player/LivingWeaponPlayerPose.java` (drop the private `Motion` record; strokes build `WeaponMotion`)

**Interfaces:**
- Produces: `public record WeaponMotion(SwingCurve armX, armY, armZ, twist, offX, offY, float plane, SwingCurve x, y, z, roll, pitch, float jolt)` with `public static Builder builder()` (the same builder methods as today's `Motion.Builder`, now public); `public UnstainedWeaponPlayerPose.ArmPose thirdPerson(float progress, boolean right, SwingCurve weight)`; `public void firstPerson(PoseStack poses, float progress, float equip, boolean right, SwingCurve weight)`; `public static float jolt(float progress, float contact)`.

- [ ] **Step 1: Move the record and builder** out of `LivingWeaponPlayerPose` unchanged in behaviour; `LivingWeaponPlayerPose.thirdPerson/firstPerson` delegate to it.
- [ ] **Step 2: Run** `./gradlew.bat test --tests "*PlayerAnimation*" --tests "*LivingWeapon*"` → PASS (behaviour unchanged).

---

### Task 3: The two-hand lock

**Files:**
- Create: `.../common/item/TakesBothHands.java`
- Create: `.../common/item/TwoHandLock.java`
- Create: `.../common/event/TwoHandLockEvents.java`
- Create: `src/main/resources/data/hemomancy/tags/item/passive_offhand.json` (`minecraft:totem_of_undying`, `minecraft:map`, `minecraft:filled_map`, `minecraft:compass`, `minecraft:recovery_compass`, `minecraft:clock`)
- Modify: `.../mixin/core/MixinPlayerItemInHandLayer.java` (cancel the off-hand arm while locked)
- Create: `.../client/event/TwoHandedHandEvents.java` (`RenderHandEvent`: hide the off-hand item and draw the off arm on the grip while locked; copy `HematicMicroscopeClientEvents.renderArm`)
- Test: `src/test/java/com/vincenthuto/hemomancy/common/item/TwoHandLockTest.java`
- Test: `src/gameTest/java/com/vincenthuto/hemomancy/gametest/WeaponArtGameTests.java` (new suite, see Task 4 for the suite row)

**Interfaces:**
- Produces: `interface TakesBothHands { boolean takesBothHands(ItemStack stack); }`; `TwoHandLock.locked(LivingEntity e)` = main-hand item is `TakesBothHands` and answers true; `TwoHandLock.passiveOffhand(ItemStack s)` = empty or tagged `hemomancy:passive_offhand`; tag key `HemoTags.PASSIVE_OFFHAND` (add beside the mod's other item tags).
- Events (both sides where they fire): cancel `PlayerInteractEvent.RightClickItem`, `RightClickBlock`, `EntityInteract`, `EntityInteractSpecific` with `OFF_HAND` while locked; cancel `LivingEntityUseItemEvent.Start` when the used item is the off-hand stack while locked; cancel `LivingSwapItemsEvent.Hands` while locked. Nothing moves the off-hand stack.
- Verified moot: a verb conjures its cell hand only into the empty **main** hand (`VerbSelection`), which a two-handed weapon fills, so no cell-hand hook is needed.

- [ ] **Step 1: Write the failing unit test** `TwoHandLockTest`: `aTotemIsPassive`, `aShieldIsNotPassive`, `emptyIsPassive` (assert `TwoHandLock.passiveOffhand`). Bootstrap items the way existing item unit tests in `src/test` do.
- [ ] **Step 2: Write the failing GameTests** in `WeaponArtGameTests`:
  - `theShieldStaysAndIsRefusedWhileTwoHanded`: Steeple in spear mode in main hand, shield in off-hand; fire an off-hand `RightClickItem` and a `startUsingItem(OFF_HAND)`; assert the player is not using an item, the swap event is cancelled, and the off-hand still holds the same shield stack (count, components equal).
  - `theShieldWorksAgainOnRetract`: toggle to greatsword; `startUsingItem(OFF_HAND)` succeeds and `isBlocking()` after 5 ticks.
  - `aTotemStillSavesATwoHandedWielder`: spear mode, totem off-hand, deal lethal damage; assert alive and totem consumed.
- [ ] **Step 3: Run** `./gradlew.bat test --tests "*TwoHandLockTest"` → FAIL; then implement; → PASS. GameTests run in Task 4's suite command.

---

### Task 4: Server sessions, strikes and payloads

**Files:**
- Create: `.../common/item/weaponart/WeaponArtSessions.java` (UUID map; `clearSessionState()`, `logout(ServerPlayer)`)
- Create: `.../common/item/weaponart/WeaponArtService.java`
- Create: `.../common/item/weaponart/WeaponArtStrikes.java`
- Create: `.../common/event/WeaponArtEvents.java` (`ServerTickEvent.Post` → `WeaponArtService.tickAll(server)`)
- Create: `.../mixin/core/LivingEntityAttackStrengthAccessor.java` (`@Accessor("attackStrengthTicker")` setter) and list it in `hemomancy.mixins.json`
- Create: `.../common/network/weaponart/WeaponArtPressPacket.java` (serverbound, unit payload, rate key `"weapon_art_press"`, 2 ticks)
- Create: `.../common/network/weaponart/WeaponArtCuePacket.java` (clientbound: `int entityId, String moveId, long startTick, int link, float charge`; handler `ClientPayloadHandlers::dispatch` → `client/network/ClientboundWeaponArtHandlers`)
- Create: `.../common/network/weaponart/WeaponStateTogglePacket.java` (serverbound unit payload, rate key `"weapon_state_toggle"`, 10 ticks)
- Modify: `.../common/network/PacketHandler.java` (register the three; `PROTOCOL_VERSION = "76"`)
- Modify: `src/test/resources/network/payload-registry.txt`
- Modify: `.../common/event/TransientServerStateEvents.java` (`WeaponArtSessions.clearSessionState()` and `.logout`)
- Modify: `.../common/damage/DamageStages.java` (`attackers`: add `WeaponArtStrikes.applyStrike(event)`)
- Modify: `gradle/game-tests.gradle` (row `'weapon_art_validation': [alpha: true, run: 'weaponArtGameTestServer', directory: 'build/weapon-art-gametest']`)
- Create: `src/gameTest/resources/data/weapon_art_validation/structure/empty.nbt` (copy of `strand_validation`'s)
- Test: `WeaponArtGameTests` (`@GameTestHolder("weapon_art_validation")`, `@PrefixGameTestTemplate(false)`, template `"empty"`, `CapturedPlayer.create(helper)`)

**Interfaces:**
- Consumes: Task 1 records; Task 3 lock.
- Produces:
  - `WeaponArtService.press(ServerPlayer)` (light); `beginHold(ServerPlayer, boolean channel)`; `releaseHold(ServerPlayer, int heldTicks)`; `channelTick(ServerPlayer, int heldTicks)` (fires the channel's move at `fullHold`); `toggle(ServerPlayer)`; `busy(Player)`; `tickAll(MinecraftServer)`.
  - Session state: weapon item + slot index at start, move, link, start tick, targets already hit (`IntOpenHashSet`), queued link flag, charge, switching-until tick, last move end tick.
  - `WeaponArtStrikes.strike(ServerPlayer, LivingEntity, WeaponMove, float charge, float bonus)`: resets `target.invulnerableTime = 0`, sets the attack-strength ticker full through the accessor, records the active strike in a static field, calls `player.attack(target)`, clears it. `applyStrike(LivingDamageEvent.Pre)` multiplies `getNewDamage()` by `move.damage() * (charge == 0 ? 1 : charge)` and adds `bonus` when the source entity is the striking player and the victim is the current target.
  - Cue sent through `PacketHandler.sendToPlayerAndTrackers` on every move start.
  - The session ends (no strike, no push) the tick the main-hand stack is no longer the session's item in the same slot, the player is dead or removed, or the level changed.
  - Lunge: `setDeltaMovement` along the start look at the end of wind-up, `hurtMarked = true`. A run (the spear charge) re-applies it each strike tick. Slow: `AttributeModifiers.sync` on `MOVEMENT_SPEED` with id `hemomancy:weapon_art_slow` during wind-up, removed after.
  - `WeaponArtPressPacket.handle`: `ServerboundGuards.activePlayer`, not using an item, main hand `WeaponArtItem`, rate limit → `WeaponArtService.press`.
  - `WeaponStateTogglePacket.handle`: same guards, `togglesOnFlick` → `WeaponArtService.toggle` (finishes no new move during `stateTransitionTicks`).

- [ ] **Step 1: Write the failing GameTests** (with a test-only `WeaponArtItem` is not allowed in main; use the Steeple once Task 7 lands, so write these tests against `ItemInit.peoples_steeple` and run them after Task 7; until then they are expected to fail to compile and are written now to pin behaviour):
  - `anArcHitsTheZombieInFrontAndSparesTheOneBehind`: player at room centre facing north, greatsword; zombie 2 blocks north, zombie 2 blocks south; `press`; after the move's `total()` ticks the north zombie is hurt, the south one isn't.
  - `spamQueuesOneLinkAndHitsOncePerMove`: five `press` calls in one tick; over the first move the target takes exactly one hit; the next move started is link 1, never link 2.
  - `aHeavyGrowsWithItsHold`: two equal husks; `releaseHold` at 15 and at 30 ticks; damage at 30 > damage at 15.
  - `aMoveEndsWhenTheWeaponLeavesTheHand`: `press`, change selected slot during wind-up; the target is never hurt and `busy` is false next tick.
- [ ] **Step 2: Implement** the service, strikes, events, payloads, accessor, stage hook, transient registration, suite row and template.
- [ ] **Step 3: Run** `./gradlew.bat test --tests "*PayloadRegistry*" --tests "*NetworkPackageGuardrail*" --tests "*DamageStageGuardrail*" --tests "*TransientServerState*"` → PASS; `./gradlew.bat weaponArtGameTestServer` after Task 7 → PASS.

---

### Task 5: Client input, playback and two-handed posing

**Files:**
- Create: `.../client/player/WeaponArtClientState.java` (per entity id: move id, start tick, link, charge; `predict(LocalPlayer)` for the press; cleared on level leave)
- Create: `.../client/network/ClientboundWeaponArtHandlers.java`
- Create: `.../client/event/WeaponArtInput.java` (`InputEvent.InteractionKeyMappingTriggered`: attack with a `WeaponArtItem` in main hand, not using an item, and not (`digs` and crosshair on a block) → cancel, `setSwingHand(false)`, predict, send `WeaponArtPressPacket`)
- Modify: `.../client/event/MovesetFlickInput.java` (main hand `WeaponArtItem` with `togglesOnFlick` → send `WeaponStateTogglePacket` instead of `FormFlickPacket`)
- Create: `.../client/player/WeaponArtMotions.java` (move id → `WeaponMotion`; per-weapon registration methods called from client setup)
- Create: `.../client/player/WeaponArtPose.java` (`thirdPerson(Player, HumanoidModel, float partialTick)`, `firstPerson(PoseStack, Player, HumanoidArm, ItemStack, float equip)`; progress = `(AnimationTime.gameTime(level, partial) - start) / move.total()`; when idle and `TwoHandLock.locked`, a held two-handed rest pose with the off arm on the grip)
- Create: `.../client/player/WeaponStateTween.java` (per entity id + item: eases an `extension` 0..1 toward the stack's state over `stateTransitionTicks`, read by renderers)
- Modify: `.../client/player/PlayerAnimationRegistry.java` (add `claims("weapon_art", WeaponArtPose::thirdPerson)` directly above `unstained_weapon_swing`; update the order list in `AGENTS.md` and `PlayerAnimationGuardrailTest`)
- Modify: `.../common/util/ClientBridge.java` only if common code needs a client call (it should not)

**Interfaces:**
- Consumes: `WeaponMotion` (Task 2), `WeaponArtCuePacket` (Task 4), `TwoHandLock` (Task 3).
- Produces: `WeaponArtMotions.register(String moveId, WeaponMotion motion)`; `WeaponStateTween.extension(Entity holder, ItemStack stack, float partialTick)`.

- [ ] **Step 1: Run** `./gradlew.bat test --tests "*PlayerAnimationGuardrail*" --tests "*AnimationTimeGuardrail*" --tests "*CommonClientIsolation*" --tests "*HudAndWorldDrawing*"` → PASS after the edits.
- [ ] **Step 2: Verify visually in Task 11's review client** (no unit test drives a frame).

---

### Task 6: The Steeple's model

**Files:**
- Create: `outputs/peoples-steeple/PeoplesSteeple.v1.bbmodel` (byte copy of the current file, first)
- Create: `outputs/peoples-steeple/build_peoples_steeple.py` (reads v1, writes `PeoplesSteeple.bbmodel` + `peoples_steeple.png`)
- Create: `tools/model_export/peoples_steeple.py` (bakes the Java mesh, `textures/entity/unstained_weapons/peoples_steeple.png` and `peoples_steeple_glow.png`)
- Create (generated): `.../client/model/item/unstained/PeoplesSteepleModel.java` (with `LAYER_LOCATION`, `createBodyLayer`, parts `upper_grip`, `lower_assembly`, `sleeve_outer`, `sleeve_inner`, `butt_spike`, `guard`, `blade`, `stones`)
- Create: `.../client/model/item/unstained/PeoplesSteeplePose.java` (`apply(PeoplesSteepleModel m, float extension)`: offsets from the baker's constants)
- Modify: `.../client/event/LayerEvents.java`

**Model facts (from the spec):** grip Y 0-16 splits into fixed upper grip (upper grip Y10-15 + ferrule Y15-16) and moving lower assembly (pommel point Y0-1, bell pommel 1-4, crown 4-5, lower grip 5-9, binding 9-10). Two nested verdigris sleeves with pale-silver end bands, outer 2.5x2.5, inner 2x2 cross-section, each ~10 px, hidden inside the upper grip at extension 0; at 1 the lower assembly sits 20 px lower. Pommel point slides 3 px further as the butt spike. Flame group hidden, excluded from the bake. Animations `extend` and `retract`, 12 ticks: quarter turn 0-3, outer then inner sleeve 3-10 with ~1 px overshoot, binding pop and spike 10-12.

- [ ] **Step 1: Copy v1**, then write and run `python outputs/peoples-steeple/build_peoples_steeple.py`; open the `.bbmodel` previews written beside it (front, side, mid-extend) and check the sleeves nest with no z-fighting.
- [ ] **Step 2: Run** `python tools/model_export/peoples_steeple.py`; then `./gradlew.bat compileJava` → BUILD SUCCESSFUL.

---

### Task 7: The Steeple item, modes and moves

**Files:**
- Create: `.../common/item/unstained/tool/PeoplesSteepleItem.java` (`extends Item implements WeaponArtItem, TakesBothHands`; Unstained tier durability; epic; stacks to 1)
- Create: `.../common/item/unstained/tool/PeoplesSteepleRules.java` (every number: the tables in spec §3 "Moves", purity bonus `purity/100 * 1.5` flat, flame numbers)
- Modify: `.../common/init/DataComponentInit.java` (`steeple_form` as a `SteepleForm` enum codec, default `GREATSWORD`; `steeple_flame_until` as `long`)
- Create: `.../common/item/unstained/tool/SteepleForm.java` (`GREATSWORD`, `SPEAR`, `StringRepresentable`)
- Modify: `.../common/init/ItemInit.java` (`peoples_steeple` in `HANDHELDITEMS`), `.../common/init/CreativeTabInit.java` (WIP list)
- Create: `.../client/render/item/unstained/PeoplesSteepleItemRenderer.java` (base pass + `RenderType.eyes` glow pass, extension from `WeaponStateTween`, scale ~0.42 in hand like `UnstainedWarhammerItemRenderer`)
- Modify: `.../client/item/ItemClientExtensions.java` (`BY_CLASS` entry; `applyForgeHandTransform` → `WeaponArtPose.firstPerson`)
- Create: `.../client/player/PeoplesSteepleMotions.java` (the eight `WeaponMotion`s, registered into `WeaponArtMotions`)
- Create: `src/main/resources/assets/hemomancy/models/item/peoples_steeple.json` (`builtin/entity`)
- Modify: `src/main/resources/assets/hemomancy/lang/en_us.json` (name, tooltip lines per mode, flame line, advancement title/description)
- Create: `src/main/resources/data/hemomancy/advancement/hemomancy/peoples_steeple.json` (parent `hemomancy:hemomancy/unstained`, `minecraft:inventory_changed` on `hemomancy:peoples_steeple`, `"hidden": true`, frame `challenge`)

**Interfaces:**
- Consumes: Tasks 1, 3, 4, 5, 6.
- Behaviour:
  - `moveset(stack)` returns the greatsword or spear set from `PeoplesSteepleRules`; `takesBothHands` = form is `SPEAR`; `togglesOnFlick` true; `stateTransitionTicks` 12; `toggleState` flips the form.
  - `use`: sneaking → `startUsingItem` and `WeaponArtService.beginHold(player, true)`; not sneaking → in `GREATSWORD` with a non-passive off-hand, return `PASS` so the off-hand item takes the click; otherwise `startUsingItem` and `beginHold(player, false)`. `getUseDuration` 72000, `getUseAnimation` `NONE`. `onUseTick` → `channelTick`; `releaseUsing` → `releaseHold`.
  - Pale Humor coating: `hurtEnemy` calls `PaleHumorFlaskItem.consumeCoatingHit(stack)` as the other Unstained weapons do.

- [ ] **Step 1: Write the failing GameTests** in `WeaponArtGameTests`: `greatswordLeavesTheShieldItsRightClick` (shield off-hand, plain use → player is using the shield; sneak use → using the Steeple), `theGreatswordIsOneHandedAndTheSpearTwo` (`TwoHandLock.locked` false then true after `toggle`), `noMoveStartsMidSwitch` (`toggle` then `press` at tick 5: no cue, `busy` false).
- [ ] **Step 2: Implement** the item, component, form enum, rules, registration, renderer, motions, model JSON, lang and advancement.
- [ ] **Step 3: Run** `./gradlew.bat weaponArtGameTestServer` → all tests from Tasks 3, 4 and 7 PASS; `./gradlew.bat test --tests "*HardCodedEnglish*" --tests "*CreativeTab*" --tests "*UnstainedWeaponRendererResource*"` → PASS.

---

### Task 8: Ghost-flame wreathing

**Files:**
- Modify: `.../common/item/unstained/tool/PeoplesSteepleItem.java` (the channel's move: on fire, set `steeple_flame_until = gameTime + 600`, strike the ignition ring 2.5)
- Create: `.../common/item/unstained/tool/SteepleFlame.java` (`lit(ItemStack, long gameTime)`, `ignite(ItemStack, long gameTime)`, `purifyingBonus(LivingEntity target)`: `PeoplesSteepleRules.FLAME_BONUS` doubled against a blood-active player (`HemoCapabilityAccess.getBloodVolume(p).isActive()`) or an entity in `#hemomancy:purifiable` (new tag: the mod's fungal and infected mobs, reuse an existing tag in it by `#` reference if one exists))
- Create: `.../common/entity/unstained/PurifyingFlameEntity.java` (+ `EntityInit` entry, no-op renderer that draws ghost-flame tongues; 60-tick life, 1 damage per 20 ticks to `canHarmFor` targets inside radius 1.2, never touches blocks)
- Modify: `.../common/init/ParticleInit.java` (`ghostflame_ember`: `HemoParticleType<ColorParticleOptions>`; `steeple_ash`: `SimpleParticleType`)
- Create: `.../client/particle/GhostflameEmberParticle.java`, `.../client/particle/SteepleAshParticle.java`, sprite JSON + textures under `assets/hemomancy/particles` and `textures/particle`
- Modify: `.../client/registry/ParticleProviderRegistrar.java`
- Modify: `src/main/resources/assets/hemomancy/shaders/core/world/manipulation_flame.fsh` (shape 4 = ghost palette: edges `vec3(.92,.96,1.0)`, hearts `vec3(.55,.75,.95)`, haze `vec3(.78,.80,.84)`, soot mixes to ash grey `vec3(.42,.43,.46)` not black; untinted by vertex colour like the torch shape)
- Create: `.../client/render/world/WeaponTrailRenderer.java` (samples `HeldWeaponPose.held(...).grip()` and `HeldWeaponPose.top(...)` each frame while a cue's move is striking and `trail` is set; ribbon of up to 12 samples fading over 8 ticks, drawn with `ThermalRenderTypes.FLAME` through `MaterialQuads`, shape 4; called from `WorldEffectDispatcher`)
- Create: `.../client/render/item/unstained/SteepleBladeFlame.java` (thin tongues along the blade edge while lit, same material; drawn by the item renderer)

**Interfaces:**
- Consumes: Tasks 4, 7. `WeaponArtStrikes.strike(..., bonus)` receives `SteepleFlame.purifyingBonus(target)` when lit.
- Produces: `SteepleFlame.lit(ItemStack, long)`.

- [ ] **Step 1: Write the failing GameTests**: `theFlameSurvivesAModeChange` (channel 40 ticks via `channelTick`, `toggle`, still `lit`), `theFlameEndsOnTime` (`lit` false at ignition + 600), `earlyReleaseLightsNothing` (release at 30: not lit), `litHitsHurtTheInfectedMore` (same hit on a husk vs a `#hemomancy:purifiable` mob of equal health: the tagged one loses more), `groundFlameTouchesNoBlock` (after a lit slam, every block in a 5-block box is unchanged).
- [ ] **Step 2: Implement.**
- [ ] **Step 3: Run** `./gradlew.bat weaponArtGameTestServer` → PASS; `./gradlew.bat test --tests "*VanillaParticleRatchet*" --tests "*RenderTypeCaching*" --tests "*ParticleData*" --tests "*MaterialQuad*" --tests "*ShaderNoiseInclude*"` → PASS. The shader is proven in Task 11's client launch.

---

### Task 9: The Living Axe on weapon arts

**Files:**
- Create: `src/main/resources/assets/hemomancy/models/item/bbmodel/living_axe.v1.bbmodel` (byte copy first)
- Modify: `outputs/living-axe-longhaft/build_living_axe.py` (living haft split into sinew segments with 3 bone rings; `unleash` / `rest` animations, 10 ticks; tame = rear grip and heel ride up under the forward grip, haft drawn in)
- Modify: `tools/model_export/living_axe.py` (parts `rear_assembly`, `haft_sinew`, `bone_ring_0..2`; emits pose constants) and regenerate `LivingAxeModel.java`
- Create: `.../client/model/item/LivingAxePose.java` (`apply(LivingAxeModel, float extension)`; sinew scales on Y, rings part, rear assembly translates)
- Modify: `.../client/render/item/harbinger/LivingAxeItemRenderer.java` (extension from `WeaponStateTween`)
- Create: `.../common/item/harbinger/tool/living/LivingAxeArtRules.java` (spec §4 table)
- Modify: `.../common/item/harbinger/tool/living/LivingAxeItem.java` (`implements WeaponArtItem, TakesBothHands`; `moveset` by `isUnleashed`; `takesBothHands` = `isUnleashed`; `digs(stack)` true; `stateTransitionTicks` 10; delete the `onEntitySwing` area hit; `use` keeps `FormGuard.use` first, then the toggle)
- Modify: `.../client/player/LivingWeaponPlayerPose.java` (remove the `AXE` stroke and its `stroke()` mapping)
- Create: `.../client/player/LivingAxeMotions.java` (six motions; tame L1 starts from today's `AXE` curves)
- Modify: `.../client/item/ItemClientExtensions.java` (`RenderPropLivingAxe.applyForgeHandTransform` → `WeaponArtPose.firstPerson`)
- Modify: `.../common/manipulation/moveset/FormGuard.java` (`use`: return null, so the item answers, when the main hand is a `WeaponArtItem` whose moveset defines a `guard`; none does yet)
- Create: `src/test/java/com/vincenthuto/hemomancy/architecture/WeaponArtGuardrailTest.java` (no `WeaponArtItem` class is named in `LivingWeaponPlayerPose.stroke` or `UnstainedWeaponPlayerPose`; `common/item/weaponart` names no manipulation, Temper or moveset class)

- [ ] **Step 1: Write the failing tests**: `WeaponArtGuardrailTest`; GameTests `theUnleashedAxeIsTwoHanded`, `anUnleashedAxeHitStillRipsNeedles` (lodge needles with `LodgedNeedles`, unleashed L1 on the target → needles spent and `AXE_RIP` damage landed), `theAxesSneakUseStillRaisesTheTempersGuard` (sneak use with the Axe → `FormGuard.channelling` true), `miningWithTheAxeHurtsNobody` (zombie adjacent, break a log with the Axe aimed at it → zombie unhurt).
- [ ] **Step 2: Run** them → FAIL.
- [ ] **Step 3: Implement**; run `python outputs/living-axe-longhaft/build_living_axe.py` then `python tools/model_export/living_axe.py`.
- [ ] **Step 4: Run** `./gradlew.bat weaponArtGameTestServer` and `./gradlew.bat test --tests "*WeaponArtGuardrail*" --tests "*Moveset*"` → PASS.

---

### Task 10: Sounds

**Files:**
- Modify: `.../common/init/SoundInit.java` and `assets/hemomancy/sounds.json`: `item.peoples_steeple.extend`, `.retract`, `.swing_heavy`, `.poke`, `.ignite`, `.flame_loop`, `.burst`; `item.living_axe.haft_stretch`, `.haft_draw`
- Create: the `.ogg` files under `assets/hemomancy/sounds/item/`, edited from `game_audio_pro/` per `docs/SOUND.md`, mono; rows in `docs/SOUND_CREDITS.md`
- Modify: the moves' cue handling plays the swing sound per move (`WeaponMove` gains nothing: the item maps move id → sound in its rules class)

- [ ] **Step 1: Run** `./gradlew.bat test --tests "*SoundCredits*"` → PASS.

---

### Task 11: Docs, review client, full check

**Files:**
- Modify: `docs/HEMOMANCY_REFERENCE.md` (weapon arts + lock section; Steeple in the Unstained weapons section; Axe in the Living forms section)
- Modify: `docs/MANIPULATIONS_AND_CASTING.md` (Axe moves; weapon guard claims sneak-use only when defined)
- Modify: `docs/architecture/ARCHITECTURE_STANDARDS.md` (`WeaponArtGuardrailTest`)
- Modify: `docs/OPEN_QUESTIONS.md` (how the Steeple is won and who may wield it; flame cost; tune every number; weapon guards and movements per weapon; stage 2 forms; stage 3 Unstained weapons)
- Modify: `AGENTS.md` (one bullet: weapon arts and the lock; the third-person order list gains `weapon_art`)
- Create: `src/gameTest/java/com/vincenthuto/hemomancy/gametest/WeaponArtClientReview.java` + a row in `gradle/review-clients.gradle` (`weaponArtReviewClient`): stills of the Steeple at rest, mid-extend, spear, lit, a trail mid-swing; the Axe tame, mid-unleash, unleashed; third and first person
- Regenerate: `python gradle/source-text-impact-map.py`

- [ ] **Step 1: Launch** `./gradlew.bat weaponArtReviewClient`, skip the Accessibility screen, drop `{"op":"create","name":"weaponart","seed":"1"}` into the inbox after the startup journal line; read every still; fix and relaunch until the shader compiles and the shots read right.
- [ ] **Step 2: Run** `./gradlew.bat alphaCheck` → BUILD SUCCESSFUL.
- [ ] **Step 3: Leave everything uncommitted** and report to the owner with the stills.
