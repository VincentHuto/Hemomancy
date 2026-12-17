# The Cortical Storm Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Enclose each Cortical Drift archipelago in a shader-drawn thunderstorm (deck above, deck below, wall
around, brain in the eye) with lightning that bounces nerve to cloud to nerve.

**Architecture:** One camera-centred box drawn at `AFTER_SKY` whose fragment shader finds where each view ray meets a
fixed world-space cloud shell around the nearest Mind and marches a few noise samples through it. The server tells
each End player where the nearest Drift Mind is and now and then names two synaptic nodes; the client stages the
bounce, draws the bolts with HutosLib and feeds the flashes to the shader as uniforms.

**Tech Stack:** Java 21, NeoForge 21.1.251, GLSL 150 core shaders, HutosLib `BoltRenderer`, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-08-cortical-storm-design.md` (read it first; this plan argues from it).

## Global Constraints

- Read `AGENTS.md` and `docs/architecture/ARCHITECTURE_STANDARDS.md` before writing code. Every guardrail test stays
  green.
- No commits. Leave all work in the working tree; the owner commits himself.
- One Gradle process at a time on this machine, review clients included. Use `./gradlew.bat` from the project root.
- World effects draw only from `WorldEffectDispatcher`; no new `RenderLevelStageEvent` subscriber.
- Never build a `RenderType` per call or per frame. Client time comes from `AnimationTime`.
- Nothing under `common/` names a client class. Client-bound payloads register `ClientPayloadHandlers::dispatch`.
- A payload change bumps `PacketHandler.PROTOCOL_VERSION` (82 to 83) and rewrites
  `src/test/resources/network/payload-registry.txt`.
- No vanilla particles, no red in the palette, no new sound files.
- Player-facing text (config comments excepted) is a lang key; ids go through `Hemomancy.rloc`.
- Palette: body 0x0B0812, lit billow 0x241B3D, rim 0x6B4FA8, flash core 0xFFF2E6, flash falloff 0xC77BFF.
- Source-text tests are for architecture guardrails only; test the pure rules by calling them.

## Review Focus

1. **Where the camera is.** Inside the cavity, inside the cloud, outside the storm, and above the upper deck: each
   must pick a sane ray start and never show a hard seam or an inside-out shell. Pinned by
   `CorticalStormRulesTest.shell_membership` (Task 1) and the review stills from each place (Task 3).
2. **No storm.** No anchor, a relog, leaving the End, config off, render distance under 4 chunks: nothing draws, no
   flash or bolt lingers, fog is untouched. Pinned by `CorticalStormClientStateTest.clears` (Task 2) and
   `CorticalStormRulesTest.presence_range` (Task 1).
3. **Two Minds in reach.** The nearest wins, and changing anchor eases the old storm out before the new one in
   rather than snapping. Pinned by `CorticalMindsTest.nearest_wins` (Task 1) and
   `CorticalStormClientStateTest.anchor_change_eases` (Task 2).
4. **Odd nodes.** A lone node, a node a player placed at Y 250 or Y 0, a second node beyond 128 blocks: the deck point
   stays on a deck face, the bounce ends after the crawl, nothing throws. Pinned by
   `CorticalStormRulesTest.deck_point_*` and `CorticalArcActivityTest.strike_pick_*` (Task 1).
5. **Time.** `/tick freeze` holds the clouds still, and a world at game time 2^31 turns as smoothly as a new one.
   Pinned by `CorticalStormRulesTest.turn_angle_wraps` (Task 1) and a frozen pair of stills (Task 3).

---

### Task 1: Rules, Mind lookup, payloads and server sends

**Files:**
- Create: `src/main/java/com/vincenthuto/hemomancy/common/worldgen/terrain/cortical/CorticalStormRules.java`
- Create: `.../common/worldgen/terrain/cortical/CorticalMinds.java`
- Create: `.../common/worldgen/terrain/cortical/CorticalStormSync.java`
- Create: `.../common/network/cortical/PacketSyncCorticalStorm.java`
- Create: `.../common/network/cortical/CorticalStormStrikePacket.java`
- Modify: `.../common/worldgen/feature/CorticalArchipelagoFeature.java` (use `CorticalMinds`; delete its private copy)
- Modify: `.../common/worldgen/terrain/cortical/CorticalArcManager.java`, `CorticalArcActivity.java`
- Modify: `.../common/network/PacketHandler.java`, `.../common/event/TransientServerStateEvents.java`
- Modify: `src/test/resources/network/payload-registry.txt`
- Test: `src/test/java/com/vincenthuto/hemomancy/common/worldgen/terrain/cortical/CorticalStormRulesTest.java`,
  `CorticalMindsTest.java`, and new cases in `CorticalArcActivityTest.java`. Update
  `CorticalArchipelagoFeatureSourceTest.java` if it pins the moved lookup.

**Interfaces (produces):**

```java
/** Pure: java.lang and java.util only, like CorticalArchipelagoPlan. */
public final class CorticalStormRules {
    public static final int CAVITY_RADIUS = 340, CAVITY_FLOOR_Y = 28, CAVITY_CEILING_Y = 204;
    public static final int SHELL_THICKNESS = 72, THROAT_RADIUS = 70, TURN_TICKS = 9600;
    public static final int FULL_RANGE = 900, FADE_RANGE = 1200, SYNC_RANGE = 1280, SYNC_INTERVAL = 40;
    public static final int STRIKE_ONE_IN = 5, PAIR_RANGE = 128, DECK_JITTER = 18, CRAWL_MAX = 90;
    public static final int FLASH_TICKS = 14, MAX_FLASHES = 8;
    public static final int ENTRY_FLASH_TICK = 2, CRAWL_FROM_TICK = 3, RETURN_TICK = 9, NERVE_ARC_TICK = 11;
    public static final int SHEET_MIN_TICKS = 12, SHEET_MAX_TICKS = 40, CLOUD_BOLT_TICKS = 160;
    public static final float INSIDE_FOG_FAR = 24.0F;

    /** 1 within FULL_RANGE of the axis, easing to 0 at FADE_RANGE. */
    public static float presence(double horizontalDistance);
    /** dx, dz from the anchor, y absolute: inside the cloud shell, not the cavity and not outside. */
    public static boolean inShell(double dx, double y, double dz);
    /** The point on the nearer deck face ({x, y, z}, y is 204 or 28), at most DECK_JITTER sideways of the node. */
    public static double[] deckPoint(double nodeX, double nodeY, double nodeZ, long seed);
    /** Where the crawl ends: on p1's deck face, toward (towardX, towardZ), at most CRAWL_MAX from p1. */
    public static double[] crawlEnd(double[] p1, double towardX, double towardZ, long seed);
    /** 0 outside 0..FLASH_TICKS; a peak at 0, a dip near 4, a second lower peak near 6, then decay. */
    public static float flashIntensity(float age);
    /** The storm's turn in radians, wrapped to 0..2pi, exact at any game time. */
    public static double turnAngle(long gameTime, float partialTick);
}

public final class CorticalMinds {
    public record Mind(int x, int z) {}
    /** Drift Mind placement candidates within reach of (x, z); never loads a chunk. */
    public static List<Mind> near(ServerLevel level, int x, int z, int reach);
    /** The nearest of candidates within reach, or null. Pure. */
    public static Mind nearest(List<Mind> candidates, double x, double z, int reach);
}

public record PacketSyncCorticalStorm(boolean present, int x, int z) implements CustomPacketPayload {}
public record CorticalStormStrikePacket(BlockPos from, Optional<BlockPos> to, long seed) implements CustomPacketPayload {}

// CorticalArcActivity, package-private and pure:
record StrikePick(int from, int to) {}          // to is -1 with no partner in PAIR_RANGE
static StrikePick strikePick(List<BlockPos> nodes, long roll);   // null when the 1-in-5 roll misses or nodes is empty
```

- [ ] **Step 1: Write the failing rules tests.** In `CorticalStormRulesTest`:
  - `presence_range`: `presence(0)` and `presence(900)` are 1, `presence(1050)` is strictly between 0 and 1,
    `presence(1200)` and `presence(5000)` are 0.
  - `shell_membership`: `inShell(0, 118, 0)` false (cavity); `inShell(0, 240, 0)` true (upper deck);
    `inShell(0, -10, 0)` true (lower deck); `inShell(375, 118, 0)` true (wall); `inShell(413, 118, 0)` false;
    `inShell(0, 277, 0)` false; `inShell(0, -45, 0)` false.
  - `deck_point_picks_the_nearer_face`: a node at Y 150 gives y 204, a node at Y 90 gives y 28, and for 200 seeds
    the sideways offset is at most 18.
  - `deck_point_survives_odd_heights`: nodes at Y 250, Y 0 and Y 116 (the midpoint) each give y 204 or 28.
  - `crawl_end_stays_in_reach`: for 200 seeds the result shares p1's y and lies at most 90 from p1; with a target
    300 blocks east it lies east of p1.
  - `flash_double_flicker`: `flashIntensity(0)` is 1; `flashIntensity(4)` is less than both `flashIntensity(0)` and
    `flashIntensity(6)`; `flashIntensity(14)` and `flashIntensity(-1)` are 0.
  - `turn_angle_wraps`: results at game time 0, 9600 and 2147483648L + 9600 * 3 agree within 1e-6, all in 0..2pi;
    game time 4800 gives pi within 1e-6.
- [ ] **Step 2:** Run `./gradlew.bat test --tests "*CorticalStormRulesTest"`. Expected: compile failure, class missing.
- [ ] **Step 3:** Implement `CorticalStormRules`. Seeds go through `new java.util.Random(seed)`.
- [ ] **Step 4:** Run the same command. Expected: PASS.
- [ ] **Step 5: Lift the Mind lookup.** Write `CorticalMindsTest.nearest_wins` (of Minds at (0,0), (700,0) and
  (2000,0), `nearest(list, 400, 0, 1280)` is (700,0); `nearest(list, 400, 0, 100)` is null; an empty list gives
  null). Move the candidate loop of `CorticalArchipelagoFeature.mindCandidates` into `CorticalMinds.near` (the feature
  passes `level.getLevel()` and its own reach) so one copy remains. Run
  `./gradlew.bat test --tests "*Cortical*"`. Expected: PASS, including the existing archipelago tests.
- [ ] **Step 6: Strike pick.** Add to `CorticalArcActivityTest`: `strike_pick_misses_four_in_five` (over rolls 0..999
  with two nodes, between 150 and 250 picks are non-null), `strike_pick_lone_node` (one node: every non-null pick has
  `to == -1`), `strike_pick_far_partner` (two nodes 200 apart: `to == -1`), `strike_pick_empty` (null). Implement
  `strikePick`.
- [ ] **Step 7: Payloads.** Add both records under `common/network/cortical/` with `TYPE` and `STREAM_CODEC`,
  register each `playToClient` with `ClientPayloadHandlers::dispatch`, bump `PROTOCOL_VERSION` to 83 and rewrite
  `payload-registry.txt` (sorted as the file already is).
- [ ] **Step 8: Server sends.** `CorticalStormSync` is a `LevelTickEvent.Post` subscriber for the End: every
  `SYNC_INTERVAL` ticks per player (staggered by entity id as `CorticalArcActivity.shouldScan` does) it sends
  `PacketSyncCorticalStorm` for `CorticalMinds.nearest(near(...), x, z, SYNC_RANGE)` when a `LastSent` says it
  changed; its `clearSessionState()` and logout `forget` are registered in `TransientServerStateEvents`. A player
  outside the End is sent `present = false` once (same `LastSent`). In `CorticalArcManager.arc`, collect nodes, then
  call `strikePick` with a roll from the level's random before the existing pair loop (which still needs two nodes)
  and send `CorticalStormStrikePacket` to that player only with `PacketHandler.sendToPlayer`.
- [ ] **Step 9:** Run `./gradlew.bat test`. Expected: PASS (payload registry, guardrails, cortical tests).

### Task 2: Client state, shader, renderer, lightning, air

**Files:**
- Create: `.../client/data/CorticalStormClientState.java`
- Create: `.../client/render/world/cortical/CorticalStormRenderer.java`
- Create: `.../client/render/world/cortical/CorticalStormLightning.java`
- Create: `.../client/event/CorticalStormAir.java`
- Create: `src/main/resources/assets/hemomancy/shaders/core/world/cortical_storm.{json,vsh,fsh}`
- Modify: `.../client/render/shader/ShaderInit.java`, `.../client/render/HemoRenderTypes.java`
- Modify: `.../client/render/world/WorldEffectDispatcher.java` (one call in the `AFTER_SKY` block, after
  `renderBloodMoonSky`)
- Modify: `.../client/event/ClientSessionEvents.java` (clear), the client tick class that calls
  `RiteSkyWound.tick` (add the storm's tick beside it), a `client/network/Clientbound*Handlers` class (both
  payloads), `.../config/HemoClientConfig.java`
- Test: `src/test/java/com/vincenthuto/hemomancy/client/data/CorticalStormClientStateTest.java`

**Interfaces:**
- Consumes: everything Task 1 produces.
- Produces:

```java
public final class CorticalStormClientState {
    public record Flash(double x, double y, double z, float strength, float age) {}
    /** What the shader reads this frame. Positions are relative to the anchor (anchor y is 0). */
    public record Uniforms(float time, float turn, float camX, float camY, float camZ, float presence, int detail,
            float[] flashes /* MAX_FLASHES * 4: x, y, z, intensity */) {}
    public static void setAnchor(boolean present, int x, int z);   // from the payload, and from the review client
    public static boolean active();                                // an anchor is held and presence > 0
    public static void addFlash(double x, double y, double z, float strength);  // replaces the weakest when full
    public static void tick(double camX, double camZ);             // once a client tick: ease presence, age flashes
    public static Uniforms uniforms(double camX, double camY, double camZ, long gameTime, float partialTick);
    public static float flashNear(double x, double y, double z, double range);  // 0..1, for the fog
    public static void clear();
}
public final class CorticalStormLightning {
    public static void strike(BlockPos from, BlockPos toOrNull, long seed);     // stages the bounce of the spec
    public static void tick(Minecraft mc);                                      // runs staged beats, sheet and cloud bolts
    public static void clear();
}
public final class CorticalStormRenderer { public static void render(RenderLevelStageEvent event); }
```

  `CorticalStormClientState` holds no Minecraft type, so its test is plain JVM.

- [ ] **Step 1: Write the failing state tests.** `clears` (after `setAnchor(true, 0, 0)`, ticks and flashes,
  `clear()` leaves `active()` false and `uniforms(...)` with presence 0 and every flash intensity 0);
  `anchor_change_eases` (with presence at 1 on anchor A, `setAnchor(true, 5000, 0)` keeps drawing A while presence
  falls to 0 over later ticks, then holds the new anchor and rises; presence never jumps by more than 0.1 a tick);
  `weakest_flash_is_replaced` (nine flashes of rising strength leave the eight strongest);
  `flashes_expire` (a flash is gone `FLASH_TICKS` ticks after it was added);
  `far_camera_has_no_presence` (camera 1,300 blocks from the anchor: `active()` false).
- [ ] **Step 2:** Run `./gradlew.bat test --tests "*CorticalStormClientStateTest"`. Expected: compile failure.
- [ ] **Step 3:** Implement the state. Presence eases 0.05 a tick toward `CorticalStormRules.presence(distance)`.
- [ ] **Step 4:** Run it again. Expected: PASS.
- [ ] **Step 5: Shader and render type.** Register `ShaderInit.CORTICAL_STORM` beside `CARDINAL_RITE_SKY_WOUND`. Add
  one static `HemoRenderTypes.CORTICAL_STORM` (translucent, no depth test, colour write only, no cull) whose
  texturing shard sets the uniforms from a `Uniforms` the renderer stores just before it draws. The shader follows
  the spec's "Cloud rendering" section: ray start by camera case, `Detail` steps through the shell front to back
  with early out, density from `fbm3` in turned coordinates with a log-spiral arm term and edge erosion, light from
  the throat, a cavity-side rim and each flash. The shell numbers reach the shader as uniforms set from
  `CorticalStormRules`, not as literals typed twice. Mind the `AFTER_SKY` trap in the spec (pass the view rotation).
  Check every name against `ShaderReservedWordTest` and avoid shadowing GLSL built-ins (`distance`, `offset`,
  `packed`).
- [ ] **Step 6: Renderer.** `CorticalStormRenderer.render` returns unless the stage is `AFTER_SKY`, the config is on,
  the level is the End and the state is active; it then draws one camera-centred box through the buffer source and
  ends the batch. Add `renderCorticalStorm` (default true) and `corticalStormDetail` (3 to 8, default 5) to
  `HemoClientConfig`.
- [ ] **Step 7: Lightning.** `CorticalStormLightning.strike` stages the spec's table from `CorticalStormRules`
  (`deckPoint`, `crawlEnd`, the tick constants); bolts are `BoltRenderer.INSTANCE.add(LightningTestBoltFactory
  .create(...))` outer and inner pairs with a `LightningTestConfig` in the nerve palette (start from
  `CorticalArcManager.NERVE_ARC_CONFIG`'s numbers; size it to read over 60 to 120 blocks). Each beat that touches
  cloud calls `CorticalStormClientState.addFlash`. `tick` also runs the client-only sheet flashes and the
  cloud-to-cloud bolt on the spec's intervals, on a `RandomSource` of its own, only while the state is active.
  Thunder follows the spec's "Sound" section: an existing event that fits `docs/SOUND.md`, delayed by distance,
  or silence and an `OPEN_QUESTIONS` row.
- [ ] **Step 8: Air.** `CorticalStormAir` handles `ViewportEvent.ComputeFogColor` and `ViewportEvent.RenderFog` the
  way `RiteAirLayer` does: inside the shell (`CorticalStormRules.inShell`) terrain fog closes toward
  `INSIDE_FOG_FAR` and takes the body colour lifted by `flashNear`; in the cavity a strike within 96 blocks lifts the
  fog colour by at most 12 percent toward the flash falloff colour. Both scale with presence.
- [ ] **Step 9: Wire it.** Handlers for both payloads (`setAnchor`, `CorticalStormLightning.strike`), the tick calls,
  the dispatcher call, and `clear()` for state and lightning in `ClientSessionEvents`.
- [ ] **Step 10:** Run `./gradlew.bat test`. Expected: PASS. Fix any guardrail it trips (render-type caching,
  animation time, dispatcher, shader noise includes, client isolation) by following the rule, not by allow-listing.

### Task 3: Review client, the still loop, and the real biome

**Files:**
- Create: `src/gameTest/java/com/vincenthuto/hemomancy/gametest/CorticalStormClientReview.java`
- Modify: `gradle/review-clients.gradle` (row `corticalStormReviewClient`, dir `build/cortical-storm-review`, user
  `StormReview`, size `review`, props `hemomancy.corticalStormReview` and `hemomancy.corticalStormReviewOnly` from
  `-PcorticalStormOnly`)

**Interfaces:** consumes `CorticalStormClientState.setAnchor`, `CorticalStormLightning.strike` and the config.

- [ ] **Step 1: The staged scene.** Model the class on an existing `*ClientReview` that teleports and captures (for
  example `VisualFixesClientReview`); it must get past the Accessibility onboarding screen as
  `BrinedOutpostClientReview` does. In the End, far from any real Mind, it builds three small platforms of Drift
  blocks at Y 100, 118 and 140 with a `synaptic_node` each, joins two with a `nerve_fiber` line, forces an anchor
  with `setAnchor`, and captures, each still named:
  `cavity_wall`, `throat_up`, `lower_deck_down`, `bounce_entry` (tick 2), `bounce_crawl` (tick 6), `bounce_return`
  (tick 9), `quiet` (no live flash), `inside_deck` (camera at Y 240), `outside_600` (600 blocks out, looking back),
  `above_deck` (Y 300 looking down), and `frozen_a` / `frozen_b` (two stills 40 ticks apart under `/tick freeze`,
  which must match).
- [ ] **Step 2: Launch and prove the shader compiles.** Run `./gradlew.bat runCorticalStormReviewClient`; after a new
  `"kind":"startup"` line in `build/cortical-storm-review/operator/journal.jsonl`, drop exactly one
  `{"op":"create","name":"StormReview","seed":"1"}` into `operator/inbox/`. Check `logs/latest.log` for
  `Couldn't compile` (must be absent) and for `CORTICAL_STORM_REVIEW captured 12`. Confirm from the first still that
  the world loaded, not a menu.
- [ ] **Step 3: Read every still and iterate.** Two to four rounds. Judge against the spec's anti-goals and beside
  the rite fog and sky wound: torn billow edges and fine wisps, light and shade with depth, flashes that light a
  volume from inside, a quiet storm that still reads as cloud, no seams at the deck and wall joins, no banding, no
  contour lines, no red. Do not answer a weak still by making shapes bigger, thicker or more opaque. Keep each
  round's stills in `build/cortical-storm-review/rounds/<n>/`.
- [ ] **Step 4: The real biome.** A second pass (`-PcorticalStormOnly=real`) locates a real Drift Mind
  (`/locate structure hemomancy:vagrant_mind`, or a known seed and position from `CorticalDriftGameTests`), stands on
  an island with generated nerve cables in view, and captures `real_island_across`, `real_nerve_strike` (a bounce
  from a generated node) and `real_from_the_mind`. Check that no island, cable or part of the Mind pokes into cloud;
  if one does, change the numbers in `CorticalStormRules` (and the tests that pin them) and the spec's figure.
- [ ] **Step 5: Frame cost.** In the staged scene, read the debug frame time with the storm on and off
  (`renderCorticalStorm`) at detail 5 and at 8, and record the four numbers in the report.
- [ ] **Step 6:** Report: the final stills' paths, what each round changed, the frame numbers, and an honest list of
  what still reads weak.

### Task 4: Docs and the full check

**Files:**
- Modify: `docs/HEMOMANCY_REFERENCE.md` (§28.5), `wiki/Cortical-Drift.md`, `docs/OPEN_QUESTIONS.md`,
  `docs/architecture/ARCHITECTURE_STANDARDS.md` (only if a guardrail was added or changed),
  `docs/architecture/evidence/source-text-impact-map.csv` (regenerate with `python gradle/source-text-impact-map.py`
  if any test's reads changed), `AGENTS.md` (one bullet: where the storm lives and its rules)

- [ ] **Step 1:** Write the storm into the reference and the wiki page in the docs' own voice (what a player sees,
  the two config entries). Spell "humor" style American where it comes up.
- [ ] **Step 2:** Add play-and-tune rows `CS-1` onward to `docs/OPEN_QUESTIONS.md`: the builder's numbers (deck
  heights, turn rate, strike rate), thunder sound, anything Task 3 listed as weak.
- [ ] **Step 3:** Run `./gradlew.bat test`. Expected: PASS. Then one last
  `./gradlew.bat runCorticalStormReviewClient` if any shader or renderer line changed since Task 3's final round.
