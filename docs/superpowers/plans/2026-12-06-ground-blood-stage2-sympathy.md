# Ground blood, stage 2 (sympathy and the Flammeus pilot): implementation plan

> **For agentic workers:** this plan is executed task by task by Opus agents, one at a time, with the main session
> orchestrating and one fresh reviewer at the end (the owner's standing instruction). Steps use checkbox (`- [ ]`)
> syntax for tracking. **Never commit**: the owner commits. Only the agent holding the current task runs Gradle.

**Goal:** spilled blood wakes for the Harbinger who spilled it, by their lean, with Flammeus's three reactions built
end to end as the pilot, and the game teaches it.

**Architecture:** one server engine (`SympathyService`, driven by `SympathyEvents`) visits each Harbinger's own pools
twice a second, works out the reacting Temper and the step from pure `SympathyRules`, and asks `SympathyReactions` for
the school's reaction. The engine names no Temper: each school registers three `WokenReaction`s from
`ManipulationInit`. A pool turned in place carries that in its record, so it is saved, synced and drawn.

**Tech stack:** Java 21, NeoForge 21.1.251, JUnit 5, NeoForge GameTests.

**Spec:** `docs/superpowers/specs/2026-12-06-ground-blood-design.md`. **Surveys:**
`.superpowers/sdd/2026-12-06-ground-blood/survey-stage2.md` (read the sections your task names) and `survey-stage1.md`.
**Rules:** `AGENTS.md`. **What stage 1 built:** `docs/GROUND_BLOOD.md`.

## Global constraints

- Lean steps: slight from 0.25, middle from 0.45, major from 0.70. A tacky pool reacts one step lower; a dry one never.
- Rolls every 10 ticks for pools within 16 blocks of their spiller: slight 0.08, middle 0.12, major 0.06.
- A pool rolls only for the spiller's step. Middle and major need an enemy within 4 blocks and otherwise wait.
- An enemy: `ManipulationCombatHelper.canHarm(spiller, body)` and (a hostile monster, or it targets the spiller, or the
  two have traded damage in the last 200 ticks). At most four targets a reaction.
- A turned pool lasts at most 200 ticks, spends 2 mL each time it acts on a body, and is gone when its turn ends.
  Middle spends 8 mL a strike and deals about 3 damage. Major spends the whole pool: one target under 16 mL, two from
  16, four from 64; 6 to 12 damage by amount.
- Waking is not a cast: no Temper charged or filled, no mastery, no Temperament shift. Woken damage is the new type
  `hemomancy:woken_blood`, a plain `DamageSource` naming the spiller, dealt with no `SchoolDamage` scope open, so no
  opposite-school reaction or arc fires. States are laid through `SchoolStates.apply`, which keeps boss rules.
  `BloodSpills.woken(source)` is true for it, so it spills nothing.
- A woken pool gives nothing to Absorption. Pools never wake each other.
- The engine package (`common/world/ground/sympathy/`) names no `EnumBloodTemper` constant and no manipulation.
- Every reaction is a focal effect at the bar of `docs/MANIPULATION_VISUALS.md`: its own geometry class, the mod's
  particles only, a sound event of its own. No vanilla particle may arrive in any file.
- **Woken flame is drawn, never a block** (builder's call, from the owner's ruling of 2026-11-29 for Flame Paint and
  survey B6): `CrimsonFlameBlock` spreads and only clings to flammable walls. The pool's footprint burns as crimson
  flame on any surface, places no block and cannot spread.
- New `ManipulationVisuals.Form` constants are appended at the end; `PacketHandler.PROTOCOL_VERSION` goes to 80.
- Player-facing text is a lang key; NPC lines follow the speaker's sheet in `docs/NPC_VOICES.md`.
- No commits. No `git checkout`, `git stash` or `git reset`. Deleted things go to `removed_assets/` with a manifest line.

## Review focus

1. The spiller logs out, dies or changes dimension while a pool is turned or an orb is in flight: nothing throws, the
   effect ends, no orphan session state (Task 1 for the engine, Task 2 for napalm).
2. A Harbinger standing among their own livestock or in a village with a major lean: nothing wakes on the animals
   (Task 1).
3. The spiller's lean changes between spill and roll (a molt, a rite): the roll reads the lean of that moment (Task 1).
4. A burning body walks into water or rain: napalm keeps burning; ordinary Searing from the spurt does not (Task 2).
5. Two Harbingers with different leans beside one another's pools: each wakes only their own (Task 1).

---

### Task 1: the engine

**Read:** survey-stage2 A1 to A5, B8, C10, D14; spec sections 3 and 4.

**Files**
- Modify `common/world/ground/sympathy/SympathyRules.java`, `SympathyFirsts.java`;
  `common/world/ground/pool/BloodPool.java`, `BloodPools.java`, `BloodSpills.java` (share the lean, `woken`);
  `HemoDamageTypes` and its data, lang and frozen id (survey A5); `ManipulationVisuals`, `ManipulationMaterials`,
  `ManipulationVisualRenderer` (one form); `TransientServerStateEvents`; `PacketHandler.PROTOCOL_VERSION`
- Create `common/world/ground/sympathy/Sympathy.java`, `WokenReaction.java`, `SympathyReactions.java`,
  `SympathyService.java`; `common/event/SympathyEvents.java`; `client/render/world/BloodRecoilGeometry.java`;
  `src/test/java/.../architecture/SympathyGuardrailTest.java`;
  `src/gameTest/java/.../gametest/SympathyGameTests.java` (ground suite)

**Produces**

```java
// SympathyRules (pure) gains
int ROLL_TICKS = 10; double RANGE = 16.0, REACH = 4.0; int MAX_TARGETS = 4;
float SLIGHT_CHANCE = 0.08f, MIDDLE_CHANCE = 0.12f, MAJOR_CHANCE = 0.06f;
int TURNED_TICKS = 200, FIGHT_TICKS = 200, RECOIL_GAP_TICKS = 100; float TURNED_TOUCH_ML = 2f, MIDDLE_ML = 8f;
double RECOIL_REACH = 3.0;
static Step lowered(Step step, BloodPoolRules.Age age);          // WET as is, TACKY one lower, DRY and GONE: NONE
static float chance(Step step);
static int majorTargets(float ml);                               // 1, 2 from 16, 4 from 64
static float majorDamage(float ml);                              // 6 at 0, 12 from 64, straight between
static <T> Optional<T> reacting(Collection<T> poolTempers, ToDoubleFunction<T> lean);   // the highest lean; empty for none
static <T> boolean recoils(Collection<T> poolTempers, @Nullable T oppositeOfStrongest); // non-empty and all equal to it

// Sympathy (reads the player)
static double lean(Player player, EnumBloodTemper temper);
static SympathyRules.Step step(Player player, EnumBloodTemper temper);

// WokenReaction
public interface WokenReaction {
    boolean needsEnemy();
    /** Fires. Returns the mL it spent; 0 means it did nothing and the pool is untouched. */
    float wake(Waking waking);
    record Waking(ServerLevel level, ServerPlayer spiller, BloodPool pool, List<LivingEntity> enemies, RandomSource random) {}
}

// SympathyReactions
static void register(EnumBloodTemper temper, WokenReaction slight, WokenReaction middle, WokenReaction major);
static Optional<WokenReaction> of(EnumBloodTemper temper, SympathyRules.Step step);

// SympathyService (server)
static void visit(ServerPlayer spiller, RandomSource random);    // one pass over the spiller's pools; tests seed the random
static List<LivingEntity> enemies(ServerPlayer spiller, Vec3 at, double reach, int most);
static boolean inFight(ServerPlayer spiller, LivingEntity body);
static void traded(LivingEntity a, LivingEntity b);              // called from the damage event, both directions
static DamageSource damage(ServerPlayer spiller);                // hemomancy:woken_blood, naming the spiller

// BloodPool gains two fields at the end of the record, saved and synced
int turned;        // 0, or EnumBloodTemper.ordinal() + 1 of the Temper it turned as
long turnedUntil;
// BloodPools gains
static BloodPool turn(ServerLevel level, BloodPool pool, EnumBloodTemper as, int ticks);   // marks and syncs
static boolean turned(BloodPool pool, long now);
```

- `visit`: for each pool of the spiller within `RANGE`, in the same level, spiller alive and not a spectator: skip a
  turned pool; reacting Temper from the pool's Tempers by `Sympathy.lean`; step lowered by age; at `NONE`, if
  `recoils(...)` and the spiller is within `RECOIL_REACH` and the pool's gap has passed, send the recoil cue; else roll
  `chance(step)`; fetch the reaction; if it `needsEnemy` and `enemies(...)` is empty, wait; call `wake`; take what it
  spent with `Removal.WOKEN`; on any spend greater than 0 call `SympathyFirsts.woke(spiller)`.
- `SympathyEvents`: `PlayerTickEvent.Post` every `ROLL_TICKS` (staggered by entity id) calls `visit` with the level's
  random; `LivingDamageEvent.Post` calls `traded`. A turned pool whose `turnedUntil` has passed is taken whole as
  `WOKEN` by the visit (and by `BloodPools.sweep` for an absent spiller).
- `tryAbsorb` returns nothing from a turned pool. `BloodSpills.tempersOf` uses `Sympathy.step`.
- The recoil look is the one new form, `BLOOD_RECOIL`: the pool's surface draws back from the spiller for 20 ticks.
  Small and quiet. Sound event `ground.blood.recoil`.

- [ ] Step 1: extend `SympathyRulesTest` for every new function, with the constants above (for example
  `majorTargets(15.9f) == 1`, `majorTargets(16f) == 2`, `majorTargets(64f) == 4`, `majorDamage(0f) == 6f`,
  `majorDamage(32f) == 9f`, `majorDamage(200f) == 12f`, `lowered(MAJOR, TACKY) == MIDDLE`, `lowered(SLIGHT, TACKY) ==
  NONE`, `lowered(MAJOR, DRY) == NONE`). Run, see it fail, implement, run green.
- [ ] Step 2: write `SympathyGuardrailTest`: no file in the engine package names an `EnumBloodTemper` constant or a
  manipulation id (copy the `MovesetGuardrailTest` checks, survey A4); `SympathyReactions.register` is called only
  from `ManipulationInit`.
- [ ] Step 3: write `SympathyGameTests` with a test reaction registered under a Temper for the test's duration (and
  removed after), a real player given a Temperament (survey D14), and `visit` called with a seeded random: no lean,
  nothing wakes in 400 visits; a slight lean wakes within the expected visits and spends what the reaction returns; a
  major lean with no enemy never wakes, then wakes once a zombie stands within 4 blocks; a cow and a villager beside
  the pool are never passed as enemies, a zombie is, a cow the player has just hit is; a tacky pool reacts one step
  lower and a dry one never; a pool 17 blocks away never wakes; another Harbinger's pool beside the player never
  wakes for them; a lean changed after the spill is read at the roll; a turned pool is skipped by the roll, returns
  nothing to Absorption and is gone after `turnedUntil`; the recoil cue fires once inside `RECOIL_GAP_TICKS`;
  woken damage has the new type, names the spiller, and a kill by it leaves no pool; the first wake grants Along
  the Red; the spiller logging out mid-turn leaves no session state.
- [ ] Step 4: implement the engine, the two record fields, the damage type, the recoil form and geometry.
- [ ] Step 5: run the ground GameTest launcher green, then `./gradlew.bat test --offline`.

### Task 2: the Flammeus ladder, end to end

**Read:** survey-stage2 A5, B6 to B9; spec section 5; `docs/MANIPULATION_VISUALS.md`; `docs/SOUND.md`.

**Files**
- Create under `common/manipulation/flammeus/`: `FlammeusWakingRules.java` (pure), `FlammeusWaking.java` (the three
  reactions and `register()`), `Napalm.java` (session state for burning bodies and orbs in flight)
- Create under `client/render/world/`: `WokenFlameGeometry.java`, `FlameSpurtGeometry.java`,
  `NapalmGeometry.java`; extend `BloodPoolRenderer` so a turned pool hands its footprint to its school's look
- Modify `ManipulationInit` (one `FlammeusWaking.register()` call in the static wiring), `ManipulationVisuals` and its
  client mapping (forms `WOKEN_FLAME`, `FLAME_SPURT`, `NAPALM_BURST`, `NAPALM_ORB`, `NAPALM_CLING`), `SoundInit`,
  `sounds.json`, subtitles, `docs/SOUND_CREDITS.md`, `TransientServerStateEvents`
- Tests: `src/test/java/.../common/manipulation/flammeus/FlammeusWakingRulesTest.java`,
  `src/gameTest/java/.../gametest/FlammeusWakingGameTests.java` (ground suite), and scenes added to
  `GroundBloodClientReview`

**Produces**

```java
// FlammeusWakingRules (pure)
int FLAME_TICKS = 100, FLAME_BURN_GAP = 20; float FLAME_DAMAGE = 1f; int FLAME_SEARING_TICKS = 80;
int SPURTS = 2; double SPURT_RANGE = 4.0, SPURT_HALF_ANGLE = 25.0; float SPURT_DAMAGE = 3f; int SPURT_SEARING_TICKS = 80;
double BURST_REACH = 2.5; double ORB_SPEED = 0.45; int ORB_LIFE_TICKS = 60;
int NAPALM_TICKS = 120, NAPALM_GAP = 20;
static float burstDamage(float ml);        // half of SympathyRules.majorDamage(ml)
static float napalmPulse(float ml);        // the other half, over NAPALM_TICKS / NAPALM_GAP pulses
```

- **Slight, the turn:** `BloodPools.turn(..., FLAME_TICKS)`; while turned, every `FLAME_BURN_GAP` ticks each enemy whose
  feet or body is within the pool's footprint (1.5 blocks out from its surface) takes `FLAME_DAMAGE` as woken damage
  and Searing, and the pool spends `TURNED_TOUCH_ML`. No block is placed. The pool is gone when the flame ends.
- **Middle, the spurt:** `SPURTS` jets from the pool, the first at the nearest enemy and the rest in seeded random
  directions over the surface; a jet hits the enemies in its cone once for `SPURT_DAMAGE` and Searing. Spends
  `SympathyRules.MIDDLE_ML`.
- **Major, the burst:** enemies within `BURST_REACH` take `burstDamage`; an orb leaves for each of the
  `majorTargets(ml)` nearest enemies in reach, homing at `ORB_SPEED` for at most `ORB_LIFE_TICKS`; an orb that arrives
  sticks: the body burns for `NAPALM_TICKS`, `napalmPulse` every `NAPALM_GAP`, and water or rain does not put it out.
  Spends the whole pool.
- Napalm and orbs are session state on the server (no new entity), ticked from the level tick, cleared through
  `TransientServerStateEvents`; an orb whose target dies or leaves the level is dropped.
- Sounds: `ground.woken.flammeus.turn`, `.spurt`, `.burst`, `.cling`. Reuse the library fire files already in the mod
  where they fit (survey B9); a new file follows `docs/SOUND.md` and gets its credit row.

- [ ] Step 1: write `FlammeusWakingRulesTest` (`burstDamage(64f) == 6f`, `burstDamage(0f) == 3f`, six napalm pulses of
  `napalmPulse(64f) == 1f`), fail, implement, pass.
- [ ] Step 2: write `FlammeusWakingGameTests` with a real player at each lean and seeded visits: slight turns the pool,
  a zombie standing in it burns and carries Searing, a zombie beside it does not, no block changes, the pool is gone
  after `FLAME_TICKS`; the same on a wall pool; middle hits the zombie in front and not the cow behind, spends 8 mL
  and leaves the rest; major damages the near zombie, sends two orbs from a 20 mL pool and four from a 70 mL one, an
  orb sticks, the body keeps burning in water for `NAPALM_TICKS`, the pool is gone; an orb whose target dies is
  dropped; woken kills leave no pool; a boss keeps its Searing immunity; the spiller logging out clears napalm.
- [ ] Step 3: implement the rules, the reactions, `Napalm` and the registration. Suite green.
- [ ] Step 4: build the looks: the turned pool as low crimson flame over its whole footprint on any surface; the spurt
  as a jet with a lick and embers; the burst as a blood-and-flame bloom; the orb as a burning clot with a trail; the
  cling as flame hugging the body. Wire the sounds.
- [ ] Step 5: add review scenes to `GroundBloodClientReview` (turned pool on floor, wall and ceiling; a spurt; a burst
  with orbs in flight; a clinging body; the recoil from Task 1), launch it, look at every still, fix what reads
  wrong. Report the still paths.
- [ ] Step 6: `./gradlew.bat test --offline`, then the ground GameTest launcher. Both green.

### Task 3: teaching, stale text, docs and the full runs

**Read:** survey-stage2 C10 to C13; `docs/NPC_VOICES.md` (the sheet of each speaker whose lines you touch);
`AGENTS.md` "Documentation contract".

- [ ] Step 1: **Along the Red.** `stain_run.json` keeps its `task` frame; its lang title stays, its description
  becomes the first wake; its icon and parent move off the strand branch; its Liber opener points at the new page.
- [ ] Step 2: **The Liber.** Two pages registered in `LiberEntryDefinitions` with openers the guardrail accepts: the
  main page (what spills, that spilled blood is dead, that it wakes for the one who spilled it by their lean; opened at
  the first spill the player causes) and the Flammeus ladder (opened at the first Flammeus wake). Page counts in the
  tests move to match.
- [ ] Step 3: **The Mnemonist's lesson.** The `strands.stain` row and its two lines, option and three briefs are
  rewritten to teach sympathy, in his voice (no question marks, no dashes, no Degree shorthand); the row opens the
  main page; `route-fingerprints.txt` is regenerated the way its test describes.
- [ ] Step 4: **Stale stain text** (survey C13): the Liber pages `the_ground_network`, `fed_ground`,
  `the_world_answers` and `strands`, `wiki/Blood-Systems.md`, and the lang keys that still describe stains or the
  stain run, one speaker at a time on that speaker's sheet. Old lines are stored in `removed_assets/`.
- [ ] Step 5: **Docs.** `docs/GROUND_BLOOD.md` (the engine, the Flammeus ladder, the builder's calls with their
  numbers, the drawn-flame call), `docs/LORE_REFERENCE.md` (the sympathy passage: clot does not answer the will, the
  instruction that sleeps in it answers its own kind), the dated sections of `docs/CORE_LOOP.md`,
  `docs/HEMOMANCY_REFERENCE.md` and `docs/CORE_LOOP_TEACHING_LEDGER.md`, `AGENTS.md` (the engine rule and
  `SympathyGuardrailTest`), `docs/OPEN_QUESTIONS.md` (CQ-45, "03 T2" and "16 T5" closed and recorded; play-and-tune
  rows for the engine's and Flammeus's numbers and looks; counts recounted).
- [ ] Step 6: full runs, each alone: `./gradlew.bat test --offline`; `./gradlew.bat runGameTestServer --offline`;
  `./gradlew.bat alphaCheck --offline`. Report the counts.
