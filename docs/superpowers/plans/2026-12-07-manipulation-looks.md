# Manipulation looks: implementation plan

> **For agentic workers:** this plan is executed by workflows the main session runs one after another (groundwork, pilot,
> wave 1, wave 2, finish), with no stop for the owner between them. Steps use checkbox (`- [ ]`) syntax for tracking.
> **Never commit, never branch, never make a worktree.** All work is in the working tree on `neo-1.21.1`. Only the agent
> that holds the build lock runs Gradle or a game client.

**Goal:** every manipulation look in scope, in all eight schools and plain blood, rebuilt to the ground-blood bar toward
its school's identity, with no change to any mechanic.

**Architecture:** the groundwork splits the shared look switches into per-school registrations, splits plain blood from
Animus (material and an on-the-wire plain bit), reserves cue constants per school, and adds one review client that
stages any manipulation by id. Then each school's look work is written in parallel into a staging folder, and applied,
compiled, tested and looped on stills one school at a time under a build lock.

**Tech stack:** Java 21, NeoForge 21.1.251, GLSL core shaders, JUnit 5, NeoForge GameTests, the review-client harness.

**Spec:** `docs/superpowers/specs/2026-12-07-manipulation-looks-design.md` and its appendix
`docs/superpowers/specs/2026-12-07-manipulation-looks-appendix.md`. **Survey:**
`.superpowers/sdd/2026-12-07-manipulation-visuals/` (`school-<school>.md`, `check-<school>.md`, `plans-and-rulings.md`).
**Rules:** `AGENTS.md`, `docs/MANIPULATION_VISUALS.md` (the Riposte standard and "Briefing a look").

## Global constraints

- Looks only: no mechanic, number, timing, input, cooldown, price, damage or targeting changes. Every existing JVM test
  and GameTest that asserts a mechanic stays green unchanged.
- Identity per school, and what it must not read as, is the spec's table. Ferric adds rust (dark oxblood-brown, never
  orange, never copper green) to filings, lodestone and plate.
- Plain blood: today's Animus material is renamed plain blood and keeps its look for every user; Animus gets a new
  material. The plain kit draws plain blood with no Temper or another Temper set, Animus with Animus set; the client
  reads it from a plain bit in the cue.
- Shaders are add-only: no existing shape id changes how it draws.
- Out of scope: the cast outpouring, cast impacts, casting animations, sounds, Saint and boss fights, Unstained looks,
  the ground-blood waking looks, the RV-23 basics (Blood Rush, Sanguine Ward, Sanguine Mending, the conjures, the
  avatar's manifest) beyond the plain re-material, the infusion veins, item and weapon models. HutosLib is not edited.
- Entity casts (Vesper, Wills, Drudges, Loom echoes) send the same cues and get the new looks.
- A secondary Temper shows only as a minor accent at its mechanic's moment. Each school has its own accent pair; plain
  blood shows only where the mechanic is blood.
- `AGENTS.md` visual rules: render types built once, `MaterialQuads` and `seedTile`, shared noise includes,
  `WorldEffectDispatcher` only, `AnimationTime`, custom particles only (no vanilla particle arrives in any file),
  function-first packages, no copper, brass, bronze, bell or silver on Harbinger looks.
- Done per look: reads as its school at 8 and 16 blocks, day and night, first and third person; its own geometry class on
  its school's material; a source-contract test of its hook; JVM tests for any pure timing; no vanilla particle; under
  about 1,500 quads at its peak; old drawing stored in `removed_assets/2026-12-07-manipulation-looks/` with a manifest
  line.
- Budget: a scene of four casters and twelve bodies holds 100 frames a second on the owner's machine.
- One Gradle process and one client at a time. A shader change is proven by a client launch. A GameTest that fails
  once and passes on a re-run is a defect.

## Review focus

1. A caster switches Temper at the Staff Cradle while a plain-kit look is live, or an onlooker joins mid-cue: the plain
   bit is read per cue, so the look never flips mid-draw and an onlooker draws the caster's case (Task G1 tests).
2. A cue with a school's new form reaches a client that is out of range or reloads its level: no crash, nothing drawn
   from a stale registration (Task G1 source-contract and dispatch tests).
3. `/tick freeze`, a paused game, and a resource reload while looks are live: every new look freezes and survives the
   reload with its render types rebuilt once (each school's builder checks one still under freeze; the
   `RenderTypeCachingGuardrailTest` and `AnimationTimeGuardrailTest` stay green).
4. Many casters at once: the budget scene holds 100 frames a second after every school lands (Task F2).
5. A shader that compiles on the owner's NVIDIA card but uses a construct other drivers reject: each school's builder
   keeps shader code to the constructs the existing school shaders already use (no new GLSL features), and the final
   review checks it.

---

## Groundwork

### Task G1: per-school look registration, plain blood split, the plain bit, reserved cues

**Files:**
- Create: `src/main/java/com/vincenthuto/hemomancy/client/render/world/looks/ManipulationLook.java`,
  `LookContext.java`, `SchoolLooks.java`, and one registrar per school
  `client/render/world/looks/<school>/<School>Looks.java` (animus, flammeus, ductilis, lux, mortem, congeatio, ferric,
  tenebris, plain)
- Create: a class per in-scope look named `<Name>Look` under its school's `looks/<school>/` package, whose body for now
  calls the existing drawing unchanged
- Modify: `ManipulationVisualRenderer` (dispatch through `SchoolLooks` for every in-scope form),
  `ManipulationVisuals` (reserved forms), `ManipulationMaterials`, `AnimusMortemRenderTypes` (split into plain, Animus and
  Mortem holders), `LuxUmbraBatch.Material` (add `PLAIN`, keep `ANIMUS` as the new material), the plain-kit cue senders
  (`StrandCue` school code for plain, the spare bit on `RUSH`, the impact and Living Land cues), `PacketHandler`
  (protocol bump), `src/test/resources/network/payload-registry.txt`
- Create: `assets/hemomancy/shaders/core/world/manipulation_plain.{json,vsh,fsh}` (a byte-for-byte copy of today's
  Animus shader, renamed), and keep `manipulation_animus.*` as the Animus material's shader (add-only from here)
- Test: `src/test/java/.../client/render/world/looks/SchoolLooksTest.java`,
  `src/test/java/.../architecture/ManipulationLookGuardrailTest.java`,
  `src/test/java/.../common/manipulation/PlainBloodCueTest.java`,
  a GameTest `PlainBloodCueGameTests` in the strand suite

**Interfaces:**
- Produces:

```java
public interface ManipulationLook { void draw(LookContext ctx); }
public record LookContext(ManipulationVisualPacket packet, PoseStack poses, MultiBufferSource buffers,
        Vec3 camera, float partialTick, double time, float age, float opacity, @Nullable Entity source,
        boolean plain /* the cue's plain bit */) {}
public final class SchoolLooks {
    public static void register(ManipulationVisuals.Form form, ManipulationLook look);   // from a <School>Looks.register() only
    public static Optional<ManipulationLook> of(ManipulationVisuals.Form form);
    public static void registerAll();                                                       // one call site, client setup
}
// common side
public static boolean PlainBlood.drawsPlain(Player caster);   // no active Temper or a Temper other than ANIMUS
// reserved forms: <SCHOOL>_LOOK_1 .. <SCHOOL>_LOOK_8 for each of the nine, appended at the end of ManipulationVisuals.Form
```

- `LookContext` carries exactly what the dispatch passes today; add a field only if a current call needs it.
- `PlainBlood.drawsPlain` reads `Moveset.activeTemper`. The bit is set by the server when the cue is sent, for the plain
  kit only (Blood Lash, the Tendon Line, Venous Cling, Blood Rush, Living Land, the Riposte parry).

- [ ] **Step 1:** Write `ManipulationLookGuardrailTest`: every in-scope form (the appendix rows, as constants in the
  test) dispatches through `SchoolLooks`; `SchoolLooks.register(` is called only from `looks/<school>/<School>Looks`
  classes; no look class names another school's material; `manipulation_animus` shader files are not edited by the
  groundwork (hash pinned against `HEAD`).
- [ ] **Step 2:** Write `PlainBloodCueTest`: `drawsPlain` is true with no Temper, true under Flammeus, false under Animus;
  a strand cue encoded with the plain code decodes to plain; the rush, impact and Living Land cues round-trip the plain
  bit. Write `PlainBloodCueGameTests`: a real player with no Temper sends a plain lash cue, the same player after
  `CradleMoveset` sets Animus sends an Animus one, and an onlooker's client decodes the same.
- [ ] **Step 3:** Run both and see them fail. Implement. Every look must draw exactly as before: plain-kit looks under
  Animus still draw today's liquid look on the new Animus material until the Animus school rebuilds them.
- [ ] **Step 4:** Prove no look changed: run the looks review client (Task G2) is not yet available, so run
  `movesetTuningClient` with `-PmovesetOnly=animus,ferric-flick,ductilis-command` and compare against the stills in
  `build/moveset-stage3-stills/`; read both.
- [ ] **Step 5:** `./gradlew.bat test --offline` and `./gradlew.bat runGameTestServer --offline`, both green.

### Task G2: the looks review client and the "before" stills

**Files:**
- Create: `src/gameTest/java/com/vincenthuto/hemomancy/gametest/LooksClientReview.java` and a scene class per school
  `Looks<School>Scene.java`; a row `looksReviewClient` in `gradle/review-clients.gradle` (dir
  `build/looks-review-client`, user `LooksReview`, props `hemomancy.looksReview` and `hemomancy.looksReview.only` from
  `-PlooksOnly`)
- Test: a JVM test that every in-scope look id has a shot in some scene

**Interfaces:**
- Produces: `-PlooksOnly=<school|id>[,...]`; stills at `build/looks-review-client/screenshots/<school>/<id>-<moment>-<view>-<light>-<dist>.png`
  where view is `1p|3p`, light `day|night`, dist `8|16`; a log line `LOOKS_REVIEW frame <scene> <ms>` per budget scene and
  `LOOKS_REVIEW captured <n>` at the end. A scene `budget` with four casters and twelve bodies casting in turn.

- [ ] **Step 1:** Write the coverage test, run, fail.
- [ ] **Step 2:** Build the client: each shot stages the school's brief (floor, time, bodies, distances), learns the
  memory, sets the Cradle Temper (plain kit shots run twice: no Temper, Animus), fires the R cast, the held verb, the
  moveset slot or the weapon form by id, and captures each mechanic moment named in the brief in both views. It skips
  the Accessibility onboarding screen.
- [ ] **Step 3:** Capture the "before" set for every in-scope look; copy it to `build/looks-review-client/before/`.
- [ ] **Step 4:** Coverage test green; `./gradlew.bat test --offline --tests "*architecture*"` green.

### Task G3: the nine briefs

**Files:** `docs/looks/README.md`, `docs/looks/<school>.md` for the eight schools and `plain.md`.

Each brief, per the spec's section 3: identity and must-not; staging; materials and the new shader shapes the school
needs (add-only, named and numbered); accent pair; for every look in scope: the mechanic's moments in ticks from the
code, today's look, the target in one or two sentences, the classes it replaces, its pilot or wave; corrections to the
appendix (a look at the bar dropped, a missed look added).

- [ ] **Step 1:** Write the nine briefs (read-only on code).
- [ ] **Step 2:** A second reader per brief checks the moments against the code and the looks against the identity, and
  the brief is corrected.

## Schools (pilot, then waves)

### Task S (per school, per round): author, build, review, fix

Rounds: **pilot** (the spec's section 8 looks), **wave 1** (Lux, Tenebris, Flammeus, Mortem: the rest of their briefs),
**wave 2** (Ferric, Congeatio, Ductilis, Animus with plain blood: the rest).

**Files:** only the school's own: `client/render/world/looks/<school>/`, its shader files, its render-type holder, its
`<School>Looks` registrar, its scenes in the looks client, its tests, and the Frozen Cruor block art for Congeatio.

- [ ] **Step 1 (author, parallel, no Gradle):** write the round's looks into the staging mirror
  `.superpowers/sdd/2026-12-07-manipulation-visuals/staging/<school>/<repo-relative path>`, with their source-contract
  and timing tests, following the brief. Touch no file outside the school's own.
- [ ] **Step 2 (builder, under the build lock):** copy the staging files into the tree, compile, fix, run the school's
  JVM tests, run the school's GameTest suites unchanged, launch `looksReviewClient -PlooksOnly=<school>`, read every
  still, iterate two to four rounds until each look reads as its school at 8 and 16 blocks by day and night in both
  views and stays under budget; store each old drawing in `removed_assets/`.
- [ ] **Step 3 (reviewer, read-only):** an adversarial reviewer reads the brief, the code and the stills and tries to
  show each look reads as another school, vanishes at distance, breaks a rule, costs too much or changes a mechanic.
- [ ] **Step 4 (builder, under the lock):** fix what holds up; record each look's final stills in the brief.
- [ ] **Step 5 (pilot only):** a sheet per school, before and after, both views, day and night, 8 and 16 blocks, at
  `build/looks-review-client/sheets/<school>-pilot.png`. The waves do not wait for the owner.
- [ ] **Step 6 (end of each school's last round):** `./gradlew.bat test --offline` and
  `./gradlew.bat runGameTestServer --offline`, both green.

## Finish

### Task F1: another player's view
- [ ] For each school, the looks other clients rebuild from cues (strands, moveset, held forms) are captured from a
  second client with `tools/review/review-onlooker.ps1`; anything that draws differently is fixed.

### Task F2: the budget scene
- [ ] `looksReviewClient -PlooksOnly=budget`: four casters and twelve bodies hold 100 frames a second; a look over budget
  is thinned.

### Task F3: docs and rows
- [ ] `docs/MANIPULATION_VISUALS.md`: the identity table and each school's shapes and accent pair. `AGENTS.md`: the
  per-school look registration rule and `ManipulationLookGuardrailTest`. `docs/MANIPULATIONS_AND_CASTING.md`: the
  rulings of 2026-12-07. `docs/OPEN_QUESTIONS.md`: close 09 T11, 09 T7, VX-17, NQ-09-2 D, the visual half of HD-3 and the
  touched A-4/VX-4/VX-5 rows; add a play row per school; recount.

### Task F4: final review and full runs
- [ ] A cross-school adversarial review (two schools never read alike; no rule breach; no mechanic changed: diff of
  every `common/` file against `HEAD` limited to cues and the plain bit).
- [ ] `./gradlew.bat test --offline`, `./gradlew.bat runGameTestServer --offline`, `./gradlew.bat alphaCheck --offline`.
