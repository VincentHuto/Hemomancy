# Humoral Constitution Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or
> superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Read every D3+ Harbinger's grown alignment as a point on a humoral compass and give a balanced body
(coction) and an unbalanced one (crisis, with the paroxysm) their own way to play, shown on the Scrying podium and
taught at D3.

**Architecture:** One pure rules class computes the reading from grown and scar alignment; a player helper applies
the D3 and active-blood gate. Coction and crisis plug into the existing Temper paths (`TemperRules`, `TemperCharge`,
`TemperEvents.settle`); the paroxysm is a status effect plus a UUID session map in the temperament package, with its
state extras applied in `SchoolStates.apply`. Nothing new is stored and no payload is added.

**Tech Stack:** NeoForge 1.21.1, Java 21, JUnit 5, NeoForge GameTests.

**Spec:** `docs/superpowers/specs/2026-12-01-humoral-constitution-design.md`

## Global Constraints

- Every number lives in `HumoralRules` (or `TemperRules` for the dry-easing ends); no literal elsewhere.
- Nothing applies before Degree 3 (`ProgressionGates.hasDegree(player, HumoralRules.GATE_DEGREE)`) or without active
  blood (`HemoCapabilityAccess.getBloodVolume(player).isActive()`).
- No new attachment, no stored reading, no new network payload.
- Temper never refuses: a vented or empty pool casts dry under the normal rule.
- All new temperament-side classes go in `common/capability/player/harbinger/temperament/`; only that package (and
  `TemperGuardrailTest.POOL_READERS`) may call `getBloodTemper(`.
- A static UUID map is cleared through `TransientServerStateEvents` (`clearTransientState` and `endPlayerSession`);
  `SessionStateRegistryTest` enforces it.
- Player-facing text is `en_us.json` keys (hand-authored), never `Component.literal`; `Hemomancy.rloc(...)` for ids.
- No vanilla particles; client animation reads `AnimationTime`; visuals follow `docs/MANIPULATION_VISUALS.md`.
- GameTests are deterministic (`docs/TESTING.md`): seeded, own entities only, no fixed waits.
- Windows commands from the project root; only one Gradle process at a time.
- The owner keeps work uncommitted: no commit steps; leave everything in the working tree.

## Review Focus

1. Negative or zero alignment (a molt can leave a school negative; Attunement zeroes all): weight 0, no NaN, no humor
   name, no effect. Test in Task 1.
2. The dominant set changing mid-paroxysm (a scar carved or cleared, `/hemo temper`): the paroxysm keeps the schools
   taken at its start and vents those. Test in Task 3.
3. Per-tick Sculpting pulses during a paroxysm: every pulse commits at a full pool, and none may restart or extend it.
   Test in Task 3.
4. A non-dominant school during a paroxysm: unchanged, dry if empty (0.90 strength, no coction for a crisis body).
   Test in Task 3.
5. A player target: paroxysm strength, longer states and extra levels never reach another player. Tests in Task 3.

---

### Task 1: The humoral rules

**Files:**
- Create: `src/main/java/com/vincenthuto/hemomancy/common/capability/player/harbinger/temperament/HumoralRules.java`
- Create: `src/main/java/com/vincenthuto/hemomancy/common/capability/player/harbinger/temperament/HumoralReading.java`
- Test: `src/test/java/com/vincenthuto/hemomancy/common/capability/player/harbinger/temperament/HumoralRulesTest.java`

**Interfaces:**
- Produces:
  - `HumoralRules` constants: `GATE_DEGREE = 3`, `MATURITY_TOTAL = 100F`, `SCAR_PULL = 0.05F`,
    `EUKRASIA_FULL = 0.15F`, `EUKRASIA_EDGE = 0.35F`, `LEANING_EDGE = 0.55F`, `CRISIS_FULL = 0.85F`,
    `MIN_DIRECTION = 0.02F`, `AXIS_DEGREES = 2F`, `DIAGONAL_DEGREES = 15F`, `DOMINANT_COUNT = 3`,
    `COCTION_FLOOR_SHARE = 0.25F`, `COCTION_REFILL_PER_SECOND = 0.15F`, `COCTION_STATE_CUT = 0.25F`,
    `CRISIS_FILL = 0.5F`, `CRISIS_BURN = 0.25F`, `PAROXYSM_TICKS = 160`, `PAROXYSM_GAP_TICKS = 600`,
    `PAROXYSM_SURGE = 0.3F`, `FULL_MARGIN = 0.5F`, `PAROXYSM_STATE_DURATION = 1.5F`, `PAROXYSM_EXTRA_LEVELS = 1`.
  - `static float angle(EnumBloodTemper t)`: Flammeus 0, Animus 45, Ductilis 90, Tenebris 135, Congeatio 180,
    Mortem -135, Ferric -90, Lux -45.
  - `static HumoralReading read(float[] grown, float[] scar)`: arrays indexed by `EnumBloodTemper.ordinal()`.
  - `static float fillScale(float crisis)` = `1 + CRISIS_FILL * crisis`; `static float burnScale(float crisis)` =
    `1 + CRISIS_BURN * crisis`; `static float surge(float crisis)` = `1 + PAROXYSM_SURGE * crisis`;
    `static float coctionFloor(float cap, float coction)` = `COCTION_FLOOR_SHARE * cap * coction`;
    `static float stateCut(float coction)` = `1 - COCTION_STATE_CUT * coction`.
  - `record HumoralReading(float x, float y, float imbalance, float angle, float maturity, Band band, float coction,
    float crisis, List<EnumBloodTemper> dominant, @Nullable Humor humor, @Nullable Quality running, boolean settled)`
    with `HumoralReading unsettled()` (same point, `coction` and `crisis` 0, `settled` false) and
    `boolean dominates(EnumBloodTemper t)` (`crisis > 0 && dominant.contains(t)`).
  - Nested enums in `HumoralReading`: `Band { EUKRASIA, LEANING, DYSKRASIA }`;
    `Humor { SANGUINE, CHOLERIC, MELANCHOLIC, PHLEGMATIC, CALIDUM, HUMIDUM, FRIGIDUM, SICCUM }`;
    `Quality { HOT, WET, COLD, DRY }`. Each has `String key()` returning its lower-case name.

- [ ] **Step 1: Write the failing tests** in `HumoralRulesTest` (`EPS = 1e-3F`, a helper `grown(Object... pairs)`
  building the ordinal array):
  - `opposedPairAndEvenSpreadReadZero`: Flammeus 100 + Congeatio 100 → imbalance 0, humor null; all eight 50 → 0.
  - `oneSchoolReadsOne`: Flammeus 100 → imbalance 1, humor `CALIDUM`, running null, band `DYSKRASIA`, crisis 1.
  - `referenceReadings`: Flammeus 100 + Lux 100 → 0.924, humor `CHOLERIC`, running `HOT`; Flammeus 100 + Ferric 100 →
    0.707.
  - `saintsLandOnePerQuadrant` (primary 100, secondary 50): Animus+Ferric → x 0.471, y 0.138, imbalance 0.491,
    `SANGUINE`, `HOT`, `LEANING`; Lux+Ductilis → x 0.471, y -0.138, `CHOLERIC`, `HOT`; Mortem+Flammeus → x -0.138,
    y -0.471, `MELANCHOLIC`, `DRY`; Congeatio+Tenebris → x -0.902, y 0.236, imbalance 0.933, `PHLEGMATIC`, `COLD`,
    `DYSKRASIA`.
  - `bandStrengthsAtTheirEdges` (maturity 1, build points at chosen radii): imbalance 0.15 → coction 1; 0.25 → 0.5;
    0.35 → 0 and band `LEANING`; 0.55 → crisis 0; 0.70 → 0.5; 0.85 and 1 → 1.
  - `maturityScalesEffects`: Flammeus 50 alone → maturity 0.5, crisis 0.5; Flammeus 25 + Congeatio 25 → coction 0.5.
  - `scarPullTipsTheBalance`: Flammeus 80 + Congeatio 80, scar Flammeus 3 → imbalance 0.130.
  - `dominantSchoolsAreTheThreeNearest`: Lux 130, Flammeus 60, Ferric 55, rest 2 → dominant {Lux, Flammeus, Ferric},
    humor `CHOLERIC`, running null, imbalance 0.810.
  - `nameRuleEdges`: a point 1° off the hot axis → `CALIDUM`, running null; 14° off the diagonal → running null;
    16° off the diagonal → running set.
  - `negativeAndEmptyAlignmentAreSafe` (Review Focus 1): all zero → imbalance 0, maturity 0, humor null, no NaN;
    Flammeus -40 + Congeatio 60 → reads as Congeatio alone (imbalance 1, `FRIGIDUM`), maturity 0.6.
  - `scalesAndFloors`: `fillScale(1)` 1.5, `burnScale(1)` 1.25, `surge(1)` 1.3, `coctionFloor(80, 1)` 20,
    `stateCut(1)` 0.75; `unsettled()` zeroes coction and crisis and keeps x, y, humor.

- [ ] **Step 2: Run them and watch them fail**

  Run: `./gradlew.bat test --tests "*HumoralRulesTest"` — Expected: compile failure (`HumoralRules` missing).

- [ ] **Step 3: Implement `HumoralRules.read` and `HumoralReading`**

  Weights: `max(0, grown[i]) + SCAR_PULL * max(0, scar[i]) * total`, where `total` is the sum of `max(0, grown)`.
  Point is the weighted mean of the unit vectors (0 when the weight sum is 0). `maturity = min(1, total /
  MATURITY_TOTAL)`. `coction = maturity * clamp((EUKRASIA_EDGE - r) / (EUKRASIA_EDGE - EUKRASIA_FULL), 0, 1)`;
  `crisis = maturity * clamp((r - LEANING_EDGE) / (CRISIS_FULL - LEANING_EDGE), 0, 1)`. Band by the two edges.
  Dominant: the `DOMINANT_COUNT` Tempers nearest the direction by angular distance (ties broken by enum order). Name:
  below `MIN_DIRECTION` none; within `AXIS_DEGREES` of an axis the quality's humor (`CALIDUM`, `HUMIDUM`,
  `FRIGIDUM`, `SICCUM`) and no running; else the quadrant's humor, plus the nearer axis's `Quality` unless the point is
  within `DIAGONAL_DEGREES` of the quadrant's diagonal. `settled` is true from `read`.

- [ ] **Step 4: Run the tests and watch them pass**

  Run: `./gradlew.bat test --tests "*HumoralRulesTest"` — Expected: all pass.

---

### Task 2: Coction and crisis in the Temper pool

**Files:**
- Create: `…/temperament/HumoralConstitution.java`
- Modify: `…/temperament/TemperRules.java` (`Kind`, `costMultiplier`, `strength`, a `refillTowardFloor` overload)
- Modify: `…/temperament/TemperCharge.java` (`Charge`, `plan`, every `fillFrom*`)
- Modify: `…/temperament/TemperEvents.java` (`settle`)
- Test: `src/test/java/…/temperament/TemperRulesTest.java` (add)
- Test: `src/gameTest/java/com/vincenthuto/hemomancy/gametest/HumoralConstitutionGameTests.java` (create)

(`…` is `src/main/java/com/vincenthuto/hemomancy/common/capability/player/harbinger`.)

**Interfaces:**
- Consumes: `HumoralRules`, `HumoralReading` (Task 1).
- Produces:
  - `HumoralConstitution.of(Player player) -> HumoralReading`: grown = `getBaseAlignment(t)`, scar =
    `getAlignmentByTemper(t) - getBaseAlignment(t)`; `.unsettled()` when blood is inactive or below `GATE_DEGREE`.
    Works on the client (the Scrying screen uses it).
  - `HumoralConstitution.fillScale(Player, EnumBloodTemper) -> float` and `burnScale(Player, EnumBloodTemper) ->
    float` (1 unless `reading.dominates(t)`).
  - `TemperRules.Kind(double dryCost, float dryStrength, double easedCost, float easedStrength)`: `CAST(1.25, 0.9,
    1.10, 0.95)`, `SCULPTING(1.5, 0.75, 1.25, 0.85)`; `double dryCostMultiplier(float coction)` and
    `float dryStrength(float coction)` lerp between the ends; the no-argument accessors stay (coction 0).
  - `TemperRules.costMultiplier(Kind, Plan, float coction)` and `strength(Kind, Plan, float coction)`; the old
    two-argument forms delegate with 0.
  - `TemperRules.refillTowardFloor(float pool, float floor, float ratePerSecond, float seconds) -> float`.
  - `TemperCharge.Charge` gains components `float coction, float surge`; `costMultiplier()` uses coction;
    `strength()` returns `TemperRules.strength(kind, plan, coction) * surge`. `plan(...)` passes `surge` 1 here
    (Task 3 sets it).

- [ ] **Step 1: Write the failing unit tests** in `TemperRulesTest`:
  `dryEasingLerps` (CAST at coction 0 → 1.25 / 0.90, at 1 → 1.10 / 0.95, at 0.5 → 1.175 / 0.925; SCULPTING at 1 →
  1.25 / 0.85) and `refillTowardFloorOverload` (`(0, 20, 0.15, 10)` → 1.5; `(19.9, 20, 0.15, 10)` → 20; `(25, 20,
  0.15, 10)` → 25).

- [ ] **Step 2: Write the failing GameTests** in `HumoralConstitutionGameTests`
  (`@GameTestHolder("temper_validation")`, `@PrefixGameTestTemplate(false)`, template `"bastion/mobs/empty"`,
  `batch = "humoral"`, a real player via `try (CapturedPlayer captured = CapturedPlayer.create(helper))`, blood made
  active as `TemperValidationGameTests` does, Degree set with
  `HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(n)`, alignment with
  `getBloodTemperament(player).setTemperAlignment(t, v)`):
  - `coctionRefillsGrownSchoolsToTheFloor`: D3, Flammeus 100 + Congeatio 100, pools 0; `TemperEvents.settle(player,
    10F)` → Flammeus 1.5, Ductilis 0; `settle(player, 200F)` → Flammeus 20 (cap 80), Ductilis 0.
  - `belowDegreeThreeNothingApplies`: same at D2 → after `settle(player, 200F)` Flammeus 0; a dry
    `TemperCharge.plan(player, FLAMMEUS, Kind.CAST, 2F)` has `costMultiplier()` 1.25.
  - `coctionEasesDryCasting`: D3 balanced, pools 0 → dry CAST plan `costMultiplier()` 1.10, `strength()` 0.95.
  - `crisisFillsAndBurnsFasterInDominantOnly`: D3, Flammeus 120 alone → `fillFromFood(player, FLAMMEUS, 10F)` adds
    15, `fillFromFood(player, LUX, 10F)` adds 15, `fillFromFood(player, CONGEATIO, 10F)` adds 10;
    with full pools, `plan(player, FLAMMEUS, CAST, 2F).plan().burn()` 2.5 and Congeatio's 2.0.
  - `crisisHasNoCoctionFloor`: D3, Flammeus 120, pools 0, `settle(player, 200F)` → Flammeus 0.
  - `inactiveBloodNothingApplies`: D3, Flammeus 120, blood left inactive → `HumoralConstitution.of(player).settled()`
    false and `fillFromFood(player, FLAMMEUS, 10F)` adds 10.

- [ ] **Step 3: Run and watch them fail**

  Run: `./gradlew.bat test --tests "*TemperRulesTest"` (compile failure), then `./gradlew.bat runTemperGameTestServer`
  (compile failure).

- [ ] **Step 4: Implement**
  - `HumoralConstitution` as above.
  - `TemperRules.Kind` ends and the overloads.
  - `TemperCharge.plan`: read the reading once; `cost = scarred(baseCost, tier) * HumoralConstitution.burnScale`;
    a found catalyst's worth times `fillScale` before `TemperRules.plan`; build `Charge` with `reading.coction()` and
    surge 1.
  - Every `fillFrom*`: the amount passed to `BloodTemper.add` is multiplied by `fillScale(player, school)`.
  - `TemperEvents.settle`: per school, floor and rate start at the scar's (`scarFloor(tier)`,
    `FLOOR_REFILL_PER_SECOND_PER_TIER * tier`); when `reading.coction() > 0` and `getBaseAlignment(school) >= 1`,
    take the higher of that floor and `HumoralRules.coctionFloor(cap, coction)` and the faster of that rate and
    `COCTION_REFILL_PER_SECOND`; then the new `refillTowardFloor` overload.

- [ ] **Step 5: Run and watch them pass**

  Run: `./gradlew.bat test --tests "*TemperRulesTest" --tests "*TemperGuardrailTest"`, then
  `./gradlew.bat runTemperGameTestServer` — Expected: all pass, the existing `temper_validation` tests included.

---

### Task 3: The paroxysm

**Files:**
- Create: `…/temperament/HumoralParoxysm.java` (session map, start, tick, vent, death, logout)
- Create: `…/temperament/HumoralStates.java` (state duration and level extras)
- Create: `src/main/java/com/vincenthuto/hemomancy/common/effect/ParoxysmEffect.java` (empty `extends MobEffect`,
  like `WellRestedEffect`)
- Modify: `common/init/EffectInit.java` (`paroxysm`, `BENEFICIAL`, `0xC8401E`)
- Modify: `…/temperament/TemperCharge.java` (`plan`: free burn and surge; `commit`: start)
- Modify: `…/temperament/TemperEvents.java` (`onPlayerTick` calls `HumoralParoxysm.tick` every tick, before the
  settle gate; `onPlayerClone` on death calls `HumoralParoxysm.endWithoutVent`)
- Modify: `common/event/TransientServerStateEvents.java` (`HumoralParoxysm.clearSessionState()` in
  `clearTransientState`; `HumoralParoxysm.logout(serverPlayer)` in `endPlayerSession`)
- Modify: `common/damage/SchoolHitContext.java` (`MAX_STRENGTH = 1.5F`; the clamp becomes `[0, MAX_STRENGTH]`;
  `static float strengthAgainst(boolean playerTarget, float strength)` returns `min(1, strength)` for a player)
- Modify: `common/damage/SchoolCombatEvents.java:188` (`damage *= SchoolHitContext.strengthAgainst(target instanceof
  Player, hit.strength());`; if a guardrail pins the old line, update the pin)
- Modify: `common/damage/SchoolStates.java` (core `apply`: duration and extra levels through `HumoralStates`)
- Modify: `common/event/HarbingerAdvancementGranter.java` (`ADV_PAROXYSM = Hemomancy.rloc("hemomancy/paroxysm")`,
  one line, in the core-loop firsts block)
- Create: `src/main/resources/data/hemomancy/advancement/hemomancy/paroxysm.json` (`minecraft:impossible`, frame
  `task`, parent `hemomancy:hemomancy/degree_3_initiate`, icon `hemomancy:fervent_enzyme`)
- Modify: `src/main/resources/assets/hemomancy/lang/en_us.json` (`effect.hemomancy.paroxysm`,
  `advancements.hemomancy.paroxysm.title` / `.description`)
- Create: `src/main/resources/assets/hemomancy/textures/mob_effect/paroxysm.png` (18x18 RGBA: a blood drop with
  surge rays, blood red to ember)
- Modify: `src/test/java/com/vincenthuto/hemomancy/architecture/CoreLoopTeachingGuardrailTest.java:126` (27 → 28)
- Test: `HumoralConstitutionGameTests` (add), `src/test/java/com/vincenthuto/hemomancy/common/damage/SchoolHitStrengthTest.java`
  (create)

**Interfaces:**
- Consumes: `HumoralConstitution.of`, `HumoralRules` constants, `TemperCharge.Charge(…, coction, surge)`.
- Produces:
  - `HumoralParoxysm.active(Player, EnumBloodTemper) -> boolean` (active and the school is in the set taken at the
    start); `surge(Player, EnumBloodTemper) -> float` (`HumoralRules.surge(crisisAtStart)` when active, else 1).
  - `HumoralParoxysm.tryStart(ServerPlayer, EnumBloodTemper school, TemperRules.Outcome outcome, float before,
    float cap, long now) -> boolean`: starts when not active, `now - lastStart >= PAROXYSM_GAP_TICKS` (or never
    started), outcome `TEMPERED`, `before >= cap - FULL_MARGIN`, and `HumoralConstitution.of(player).dominates(school)`.
    On start it records the dominant set and crisis, `endTick = now + PAROXYSM_TICKS`, `lastStart = now`; adds
    `EffectInit.paroxysm` for `PAROXYSM_TICKS`; grants `ADV_PAROXYSM`; and calls the cue hook Task 4 fills in
    (`HumoralParoxysm.cue(ServerPlayer, boolean start)`, a no-op until then).
  - `HumoralParoxysm.tick(ServerPlayer, long now)`: at or after `endTick`, vents every school in the set (pool to 0
    through `BloodTemper.set`), removes the effect, ends the cue, keeps `lastStart`.
  - `HumoralParoxysm.endWithoutVent(Player)`, `logout(ServerPlayer)` (vents if active, then removes the entry),
    `clearSessionState()`.
  - `HumoralStates.ticks(@Nullable LivingEntity caster, LivingEntity target, SchoolState state, int ticks) -> int`:
    times `PAROXYSM_STATE_DURATION` when the caster is a player in a paroxysm of `SchoolStates.school(state)` and the
    target is neither a player nor the caster; times `HumoralRules.stateCut(coction)` when the target is a player and
    the caster is not a player (null counts as not a player).
  - `HumoralStates.extraLevels(@Nullable LivingEntity caster, LivingEntity target, SchoolState state) -> int`:
    `PAROXYSM_EXTRA_LEVELS` under the same paroxysm condition and `SchoolStateRules.stacks(state)`, else 0.
  - In `SchoolStates.apply` (core overload): after `ticks` is worked out, `ticks = HumoralStates.ticks(...)`; for the
    level, `PRESSURE` uses `build(count, 1 + extra, cap)` when `extra > 0` (else the existing `pressure(...)`), `RIME`
    passes `added + extra`, `DISRUPTED` uses `max(1, added) + extra`.
  - `TemperCharge.plan`: when `HumoralParoxysm.active(player, school)`, cost is 0 (so the plan is `TEMPERED` with no
    burn, even from an empty pool) and `surge = HumoralParoxysm.surge(player, school)`.
  - `TemperCharge.commit`: after the pool is set and before the `TEMPERED` early return,
    `HumoralParoxysm.tryStart(player, school, plan.outcome(), before, charge.cap(), level game time)`. The starting
    cast itself was planned before the paroxysm and lands at normal strength.

- [ ] **Step 1: Write the failing tests**
  - `SchoolHitStrengthTest`: `strengthAgainst(true, 1.3F)` 1.0; `strengthAgainst(false, 1.3F)` 1.3; a
    `SchoolHitContext` built with strength 2 holds 1.5.
  - GameTests (D3, blood active, Flammeus 120 alone so the dominant set is Flammeus, Animus, Lux; pools filled with
    `TemperFixtures.carry(player)` unless stated; `now` from the level's game time):
    - `paroxysmStartsOnAFullDominantCast`: plan and commit a Flammeus CAST → `active(player, FLAMMEUS)`, the effect is
      present, `HarbingerAdvancementGranter.hasAdvancement(player, ADV_PAROXYSM)`.
    - `paroxysmBurnsNothingAndSurges`: while active, a Flammeus plan burns 0 with `strength()` 1.3; Lux pool set to
      0 → its plan is `TEMPERED`, `strength()` 1.3.
    - `nonDominantSchoolIsUntouched` (Review Focus 4): while active, Congeatio pool 0 → plan is dry, `strength()` 0.90.
    - `paroxysmVentsAtTheEnd`: `tick(player, start + 159)` leaves pools; `tick(player, start + 160)` → Flammeus,
      Animus, Lux 0, Congeatio unchanged, not active, effect gone.
    - `pulsesDoNotRestartIt` (Review Focus 3): while active, `tryStart(..., start + 10)` is false and the vent still
      comes at `start + 160`.
    - `gapHoldsBetweenParoxysms`: after the vent, refill; `tryStart` at `start + 300` false, at `start + 600` true.
    - `dominantSetIsFixedAtTheStart` (Review Focus 2): active, then set alignment to Congeatio 120 alone → Flammeus
      still plans free; the vent at `start + 160` empties Flammeus, Animus, Lux and not Congeatio.
    - `deathEndsItWithoutAVent`: active → `endWithoutVent(player)` → pools unchanged, not active.
    - `logoutVents`: active → `TransientServerStateEvents.endPlayerSession(player)` → Flammeus 0.
    - `paroxysmStatesLastLongerAndStack`: active; a cow spawned in the template; `SchoolStates.apply(player, cow,
      SEARING, 0)` → Searing effect duration 120; `SchoolStates.apply(player, cow, PRESSURE, 0)` → 2 levels.
    - `paroxysmLeavesPlayersAlone` (Review Focus 5): a second `CapturedPlayer` as target → `HumoralStates.ticks(player,
      other, SEARING, 80)` 80 and `extraLevels(...)` 0.
    - `coctionShortensStatesFromCreaturesOnly`: a balanced D3 player (Flammeus 100 + Congeatio 100) →
      `HumoralStates.ticks(cow, player, RIME, 120)` 90; `ticks(player, player, VEILED, 120)` 120;
      `ticks(other, player, RIME, 120)` 120; `ticks(null, player, RIME, 120)` 90.

- [ ] **Step 2: Run and watch them fail**

  Run: `./gradlew.bat test --tests "*SchoolHitStrengthTest"`, then `./gradlew.bat runTemperGameTestServer`.

- [ ] **Step 3: Implement** the classes and edits listed above.

- [ ] **Step 4: Run and watch them pass**

  Run: `./gradlew.bat test --tests "*SchoolHitStrengthTest" --tests "*CoreLoopTeachingGuardrailTest" --tests
  "*SessionStateRegistryTest" --tests "*TemperGuardrailTest" --tests "*DamageStageGuardrailTest"`, then
  `./gradlew.bat runTemperGameTestServer` — Expected: all pass.

---

### Task 4: The surge seen and heard

**Files:**
- Modify: `common/manipulation/ManipulationVisuals.java` (append `PAROXYSM_SURGE` as the last `Form`)
- Modify: `client/render/world/ManipulationMaterials.java` (`forForm` case for `PAROXYSM_SURGE`, an existing
  material)
- Create: `client/render/world/ParoxysmSurgeGeometry.java` (wired like `FlamePaintHeldGeometry` in
  `ManipulationVisualRenderer`)
- Modify: `…/temperament/HumoralParoxysm.java` (`cue`)
- Modify: `common/init/SoundInit.java` (`PAROXYSM = registerSoundEvent("humoral.paroxysm")`)
- Modify: `src/main/resources/assets/hemomancy/sounds.json` (`humoral.paroxysm`: `"type": "event"` pointing at an
  existing `hemomancy:manipulation.<id>.cast` event with a burst feel; subtitle
  `subtitle.hemomancy.humoral.paroxysm`) and `en_us.json` (that subtitle)
- Test: `src/test/java/…/temperament/HumoralCueTest.java` (create)

**Interfaces:**
- Consumes: `HumoralParoxysm` start and end (Task 3).
- Produces: `HumoralParoxysm.cueMask(Collection<EnumBloodTemper>) -> int` (bit `1 << ordinal` per school) and
  `cueSchools(int mask) -> List<EnumBloodTemper>`. `cue(player, true)` calls
  `ManipulationVisuals.attached(player, Form.PAROXYSM_SURGE, 1.0D, PAROXYSM_TICKS, cueMask(schools))` and plays
  `SoundInit.PAROXYSM` at the player; `cue(player, false)` calls `attached(player, Form.PAROXYSM_SURGE, 1.0D, 0, 0)`.
  The geometry draws the caster's veins surging in the colours of `cueSchools(count)` on a heartbeat, from existing
  materials, at the `docs/MANIPULATION_VISUALS.md` bar; no new shader, no vanilla particles. A watcher who arrives
  mid-surge does not get it resent (8 seconds; recorded in Task 7's open rows).

- [ ] **Step 1: Write the failing test** `HumoralCueTest.maskRoundTrips`: `{FLAMMEUS, ANIMUS, LUX}` → a mask whose
  `cueSchools` gives the same set; an empty set gives 0.
- [ ] **Step 2: Run and watch it fail** — `./gradlew.bat test --tests "*HumoralCueTest"`.
- [ ] **Step 3: Implement** the form, material case, geometry, cue and sound.
- [ ] **Step 4: Run and watch it pass** — `./gradlew.bat test --tests "*HumoralCueTest" --tests
  "*VanillaParticleRatchetTest" --tests "*RenderTypeCachingGuardrailTest" --tests "*MaterialQuadGuardrailTest"`, then
  `./gradlew.bat build` — Expected: green; the client compiles with the exhaustive `forForm` switch.

---

### Task 5: The Constitution tab on the Scrying podium

(The spec puts the compass on the Temper tab and leaves the layout to the builder. The Temper tab has only a 37 px
strip free, so the compass gets its own tab beside it.)

**Files:**
- Modify: `client/screen/item/ScryingDiagnosticsTabs.java` (`CONSTITUTION("screen.hemomancy.scrying_diagnostics_tabs.constitution",
  0xFFC8401E)` after `TEMPER`)
- Modify: `client/screen/item/ScryingDiagnosticsScreen.java` (dispatch, `drawConstitutionTab(GuiGraphics,
  LocalPlayer, int x, int y)`)
- Create: `client/screen/item/HumoralLabels.java` (`static Component label(HumoralReading)`)
- Modify: `en_us.json`
- Test: `src/test/java/com/vincenthuto/hemomancy/client/screen/item/HumoralLabelsTest.java` (create)

**Interfaces:**
- Consumes: `HumoralConstitution.of(player)` on the `LocalPlayer` (Task 2).
- Produces lang keys: `humoral.hemomancy.label.eukrasia` "Eukrasia", `.label.leaning` "Leaning: %s",
  `.label.crisis` "Dyskrasia: %s crisis", `.label.running` "%s, running %s", `humoral.hemomancy.humor.<humor key>`
  (Sanguine, Choleric, Melancholic, Phlegmatic, Calidum, Humidum, Frigidum, Siccum),
  `humoral.hemomancy.quality.<quality key>` (hot, wet, cold, dry), `screen.hemomancy.scrying_diagnostics_tabs.constitution`
  "Constitution", `screen.hemomancy.scrying.constitution.unsettled` "Not yet settled: the body shows its humor from
  the third Degree.", `.imbalance` "Imbalance %s, maturity %s", `.dominant` "Dominant: %s", `.coction` "Coction %s:
  pools refill to %s of cap; dry casting eased", `.crisis` "Crisis %s: dominant schools fill %s faster, burn %s
  faster; a paroxysm waits at a full pool".
- The tab draws, inside the 322x230 panel: a compass about 120 px across (rings at 0.35 and 0.55 of its radius as
  1-px dots, the eight Tempers as 4x4 squares in their `EnumBloodTemper` colours, the point as a 3x3 white mark), and
  beside it the label, the imbalance line, the dominant line (crisis only) and the coction or crisis line, or the
  unsettled line below D3. Chrome comes from `ScreenDrawUtils`.

- [ ] **Step 1: Write the failing test** `HumoralLabelsTest` reading `en_us.json` through `support/EnglishText`:
  a Velorum-like reading gives "Dyskrasia: Phlegmatic crisis, running cold"; the Hemorath-like one "Leaning: Sanguine,
  running hot"; a balanced one "Eukrasia"; pure Flammeus "Dyskrasia: Calidum crisis".
- [ ] **Step 2: Run and watch it fail** — `./gradlew.bat test --tests "*HumoralLabelsTest"`.
- [ ] **Step 3: Implement** the tab, the labels and the lang.
- [ ] **Step 4: Run and watch it pass** — `./gradlew.bat test --tests "*HumoralLabelsTest" --tests
  "*HardCodedEnglishGuardrailTest" --tests "*ScreenChromeGuardrailTest" --tests "*TemperGuardrailTest"`.
- [ ] **Step 5: See it** — launch the screen-chrome review client (`hemomancy.screenChromeReview`, see
  `docs/TESTING.md`) or `./gradlew.bat runClient` with `/hemo temper flammeus 120` at D3, open the Scrying podium's
  Constitution tab, and capture a still into the session's screenshots. Expected: the compass, the point near
  Flammeus and "Dyskrasia: Calidum crisis".

---

### Task 6: Teaching

**Files:**
- Modify: `common/capability/player/shared/knowledge/discovery/LiberEntryDefinitions.java`
  (`HUMORAL_CONSTITUTION = entry("temperament/pages/humoral_constitution")`, added to `CORE_LOOP_PAGES`)
- Modify: `…/discovery/LiberKnowledgeHelper.java` (the D3 block unlocks it)
- Create: `src/main/resources/data/hemomancy/books/libersanguinium/temperament/pages/humoral_constitution.json`
  (`hutoslib:page`, the next free `ordinality` after `temper.json`'s 12, title "Humoral Constitution", subtitle "What
  your blood is becoming", icon `hemomancy:vivacious_enzyme`, text teaching the compass, the four humors and four
  qualities, the bands, coction, crisis and the paroxysm, the D3 gate and the Saints' four readings)
- Modify: `common/entity/npc/dialogue/CoreLoopLessons.java` (two rows):
  `lesson(ALCHEMIST, "alchemist", "constitution", 3, ANY, 2, List.of(b("balance", 2), b("crisis", 2),
  b("saints", 2)), LiberEntryDefinitions.HUMORAL_CONSTITUTION)` and `lesson(VEIN_MASON, "anchorite", "lean", 4, ANY,
  2, List.of(b("scar", 2), b("unmade", 2)), LiberEntryDefinitions.HUMORAL_CONSTITUTION)`
- Modify: `en_us.json` (every option and line key those rows need, in each speaker's `docs/NPC_VOICES.md` sheet) and
  the speakers' brief files under `src/main/resources/assets/hemomancy/dialogue_briefs/` (the files those speakers'
  existing rows use)
- Modify: `src/test/java/com/vincenthuto/hemomancy/architecture/CoreLoopTeachingGuardrailTest.java:191` (29 → 30)

**Interfaces:**
- Consumes: nothing new in code; the page id above.
- Produces: the page id `hemomancy:libersanguinium/temperament/pages/humoral_constitution`.
- Content: the Alchemist's root explains the compass (opposites cancel), `balance` what coction feels like, `crisis`
  the paroxysm and the vent, `saints` the four readings. The anchorite's `scar` says a carved scar leans the body
  toward its school; `unmade` that clearing it lets the body settle back. No number is spoken unless the code holds it
  (`CoreLoopLessonsTest`).

- [ ] **Step 1: Run the teaching tests to see them fail after adding only the entry constant** —
  `./gradlew.bat test --tests "*CoreLoopTeachingGuardrailTest" --tests "*CoreLoopLessonsTest" --tests
  "*LiberPageRegistrationGuardrailTest"`. Expected: failures naming the missing page file, lesson and count.
- [ ] **Step 2: Implement** the page, unlock, rows, lang and briefs.
- [ ] **Step 3: Run and watch them pass** — the same command, then `./gradlew.bat runCoreLoopGameTestServer` (the
  `core_loop_validation` suite holding `CoreLoopLessonGameTests`). Expected: green.

---

### Task 7: Docs and the full check

**Files:**
- Modify: `docs/CORE_LOOP.md` (Temper section: the constitution, coction, crisis, the paroxysm, the D3 gate)
- Modify: `docs/HEMOMANCY_REFERENCE.md` (§9 and §9.1, plus a dated "Humoral constitution (2026-12-01)" section near
  the other core-loop dated sections)
- Modify: `docs/CORE_LOOP_TEACHING_LEDGER.md` (the page, the two lessons, the 28th first)
- Modify: `docs/LORE_REFERENCE.md` (the compass mapping, the Saints' readings, Eukrasia and Dyskrasia, coction and
  crisis as the Order's words)
- Modify: `docs/MANIPULATIONS_AND_CASTING.md` (the dry rule's coction easing)
- Modify: `docs/OPEN_QUESTIONS.md`: play-and-tune rows `HC-1` every `HumoralRules` number, `HC-2` the paroxysm's look
  and a bespoke sound from the Game Audio Pro library, `HC-3` the Constitution tab's look, `HC-4` resending the surge
  to a watcher who arrives mid-paroxysm; remaining-work rows for the doctrine's projects 2 to 4 (doctrine text,
  school reframes, new content: Osseous Bloom to Ferric and the eight adjacent reactions; Lux's Magister stays D-26)
- Modify: `docs/superpowers/specs/2026-12-01-humoral-constitution-design.md` (status: built)

- [ ] **Step 1: Write the docs** above.
- [ ] **Step 2: Full check** — `./gradlew.bat test`, then `./gradlew.bat alphaCheck`. Expected: both green. A
  GameTest that fails once and passes on a re-run is a defect to fix, not to re-run away.
