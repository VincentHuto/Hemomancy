# Ground blood, stage 3 (the other seven Tempers): implementation plan

> **For agentic workers:** this plan is executed task by task by Opus agents, one at a time, with the main session
> orchestrating and one fresh reviewer at the end (the owner's standing instruction). Steps use checkbox (`- [ ]`)
> syntax for tracking. **Never commit**: the owner commits. Only the agent holding the current task runs Gradle or
> launches a client.

**Goal:** Animus, Ferric, Mortem, Congeatio, Ductilis, Lux and Tenebris each wake in three steps, as the approved table
says, built the way Flammeus was.

**Architecture:** no new engine. Each school adds a rules class, a waking class with three `WokenReaction`s (and a
`TurnedTouch` where its turned pool acts by contact), session state for whatever outlives a call, its looks and sounds,
and one registration in `ManipulationInit`. Task 1 adds the three small shared hooks the schools need.

**Spec:** `docs/superpowers/specs/2026-12-06-ground-blood-design.md`, section 5 (the table is the owner's).
**Survey:** `.superpowers/sdd/2026-12-06-ground-blood/survey-stage3.md` (read your schools' sections and items 8 to 10).
**The model to copy:** `common/manipulation/flammeus/FlammeusWaking.java`, `FlammeusWakingRules.java`, `Napalm.java`,
`FlammeusWakingGameTests`, and the "how to add a school" list in `docs/GROUND_BLOOD.md`. **Rules:** `AGENTS.md`.

## Global constraints

- Everything in stage 2's "Global constraints" holds: reach 4 blocks, four targets, enemies only, woken damage through
  `SympathyService.damage(spiller)` with no `SchoolDamage` scope, states through `SchoolStates.apply`, a clear line from
  the pool to the body, no Temper or mastery from waking, the engine names no Temper.
- Middle spends `SympathyRules.MIDDLE_ML` and deals about 3 damage a strike. Major spends the whole pool, takes
  `SympathyRules.majorTargets(ml)` targets and deals `SympathyRules.majorDamage(ml)` in all to each. A turned pool's
  touch spends `TURNED_TOUCH_ML`.
- Woken damage is a plain `DamageSource`, so no existing payoff fires on it (survey, shared facts): a major that spends
  a state works out its own payoff and clears the state itself.
- No reaction spawns a construct, pillar or other entity that carries a cast's identity or deals school damage. What
  outlives a call is server session state, ticked from the server tick, cleared through `TransientServerStateEvents`
  with logout removal, and dropped when its body dies or leaves the level.
- A body is moved only through the shared `WokenForce` (Task 1): bosses, players other than a PvP enemy's own client
  rules, and bodies the mod's mass rules call immovable are not moved.
- Bosses keep every immunity they have today (survey item 9). A reaction that cannot act on a boss does its damage and
  nothing else.
- No reaction is another's kit or its recolour: each look is its own geometry class; each school gets its own sound
  events (`ground.woken.<temper>.turn|strike|major`), reusing library files already in the mod where they fit.
- New `ManipulationVisuals.Form` constants are appended at the end. Task 1 bumps `PROTOCOL_VERSION` to 81 once.
- Each school gets a Liber ladder page opened at its first wake, the way stage 2 built Flammeus's.
- No commits. No `git checkout`, `git stash` or `git reset`.

## Review focus

1. A reaction's target dies, unloads or changes dimension mid-effect (a heart in flight, a fruiting body riding, plates
   folding, an eye up): the effect ends cleanly (each school's GameTests).
2. A boss in reach: damage lands, no pull, no set-solid, no blinding, no interrupt (each school's GameTests).
3. A reaction beside the spiller's own livestock, pets and allies: none is moved, marked or blinded (Task 1's
   `WokenForce` test and each school's GameTests).
4. Many turned pools of one school at once (twenty): the per-tick services stay bounded and nothing scans a large area
   every tick for each pool (each school's rules: a cap on live effects a spiller).
5. A turned Tenebris or Ductilis pool counting for that school's own moves: it counts only while turned, on both the
   server and the owner's client (Tasks 4 and 5).

---

### Task 1: shared hooks

**Read:** survey items 8 to 10 and "Shared facts".

**Files:** `common/world/ground/sympathy/WokenForce.java` (new), `TurnedHost.java` (new), `SympathyReactions`,
`SympathyService`, `common/world/ground/pool/BloodPools.java`, `PacketHandler.PROTOCOL_VERSION` (81),
`SympathyGameTests`, `SympathyRulesTest`.

**Produces**

```java
// WokenForce: the one way woken blood moves a body
static boolean movable(LivingEntity body);                                  // no boss, and the mod's mass rules (survey item 8)
static boolean pull(LivingEntity body, Vec3 toward, double speed);          // false and no motion when not movable
static boolean shove(LivingEntity body, Vec3 direction, double speed);
static void loseTarget(Mob mob);                                            // target and brain attack target cleared

// TurnedHost: what a turned pool does for its own spiller standing in it (optional, like TurnedTouch)
public interface TurnedHost { void stands(ServerLevel level, ServerPlayer spiller, BloodPool pool); }
// SympathyReactions gains
static void host(EnumBloodTemper temper, TurnedHost host);                  // called beside register, from ManipulationInit only
static Optional<TurnedHost> host(EnumBloodTemper temper);

// BloodPools gains (both sides, from the synced pools)
static boolean turnedCovers(Level level, Vec3 point, EnumBloodTemper temper);
static boolean turnedCovers(Level level, BlockPos cell, EnumBloodTemper temper);
```

- The visit calls a turned pool's `TurnedHost` each pass while the spiller's own body touches it (`SympathyRules.touches`).
- `pull` and `shove` respect knockback resistance (scale the speed by one minus it) and set `hurtMarked`.

- [ ] Step 1: tests first (`SympathyGameTests`): a zombie is pulled toward a point; a Wither, an iron golem over the
  mass limit and a body with full knockback resistance are not; a turned pool's host is called while the spiller stands
  in it and not when they step out; `turnedCovers` is true inside a turned pool of that Temper and false for another
  Temper, an unturned pool and a point outside.
- [ ] Step 2: implement. Ground suite and `./gradlew.bat test --offline --tests "*Sympathy*" --tests "*architecture*"` green.

### Tasks 2 to 5: the schools

Each school follows the same eight steps; its row gives what is specific.

- [ ] Step 1: `<Temper>WakingRules` (pure, every number) and its JVM test.
- [ ] Step 2: GameTests in the ground suite, modelled on `FlammeusWakingGameTests`: each step at its lean with seeded
  visits; what is hit and what is not (an enemy, a cow, a body behind a wall, a boss); what the pool spends; the state
  laid and, for the major, spent; the effect ending when its body dies or the spiller logs out; no block changed unless
  the row says so.
- [ ] Step 3: `<Temper>Waking` (the three reactions, the touch, the host if any) and its session state; registration
  in `ManipulationInit`. Suite green.
- [ ] Step 4: the looks: a turned-pool look in `BloodPoolRenderer`'s `TURNED_LOOKS`, and a geometry class for the middle
  and for the major, at the bar of `docs/MANIPULATION_VISUALS.md`.
- [ ] Step 5: sounds, subtitles, frozen ids, credit rows for any new file.
- [ ] Step 6: the school's Liber ladder page and its first-wake opener, as Flammeus's.
- [ ] Step 7: review scenes in `GroundBloodClientReview` (turned pool, middle, major), launched, every still looked at,
  what reads wrong fixed.
- [ ] Step 8: `./gradlew.bat test --offline` and the ground GameTest launcher, both green.

**Task 2: Animus and Ferric** (each lays a state, moves bodies by it, then spends it)

| | Slight (turn) | Middle | Major |
| --- | --- | --- | --- |
| Animus | touch: one level of Pressure | tendons from the pool seize the two nearest enemies and reel them toward each other (`WokenForce.pull`; one enemy alone is reeled to the pool); 3 damage each | a crawling heart leaves the pool for the nearest enemy under Pressure (else the nearest enemy), travelling as napalm's orbs do; arriving, it ruptures: `majorDamage` plus `SchoolStateRules.ruptureDamage(levels)`, and the Pressure is cleared |
| Ferric | touch: a burr (`LodgedNeedles.lodge(spiller, body, null)`) and Lodestone | filings snap the two nearest enemies carrying Lodestone together (`WokenForce.pull` each at the other; with fewer than two marked, the nearest enemy is marked and pulled to the pool); bodies that meet within 10 ticks take 3 each | plates close on the nearest marked enemy (an unmarked one is marked first), fold over 40 ticks and crush: `majorDamage`, Lodestone cleared; further targets by `majorTargets` |

Animus's tendons copy the heave's reel maths (`BloodBindingHeaveRules`), not its cast. The heart needs its own geometry.
Ferric spawns no construct.

**Task 3: Mortem and Congeatio** (each lays a state and then turns it on the body)

| | Slight (turn) | Middle | Major |
| --- | --- | --- | --- |
| Mortem | touch: Necrosis | mold takes the nearest enemy for 100 ticks: the next hit it takes from anyone reopens (3 woken damage the tick after, and Necrosis), once; the mark is read through a `DamageStages.reader` registered in `ManipulationInit` | a fruiting body rides the nearest enemy for 120 ticks, dealing `majorDamage` over six pulses; if the host dies while ridden, up to `majorTargets` enemies within 4 blocks take Necrosis and 3 damage, once: a seeded body never seeds |
| Congeatio | the pool is a slick: an enemy in it keeps its horizontal speed and cannot stop or turn sharply while it stays in the pool (a per-tick session service; players and bosses are not slid) | frost climbs the two nearest enemies: one level of Rime and 3 damage each | a frost front advances from the pool over 30 ticks to `REACH`; each enemy it passes takes `majorDamage` and a level of Rime; a body at three levels (`RimeSet`) is set solid for 60 ticks (`Paralysis.apply` and the preserve look); bosses are never set |

Mortem's on-death seeding is new session state with a generation limit of one. Congeatio lays no ice block.

**Task 4: Ductilis and Lux**

| | Slight (turn) | Middle | Major |
| --- | --- | --- | --- |
| Ductilis | touch: one level of Disrupted (`SchoolHitHelper.charge`); a turned pool counts as a conductor for Ductilis's own moves (`BloodPools.turnedCovers` OR-ed into `ConductionManager.isConductor`, `touchesConductor` and the predicate in `graph`) | an arc from the pool to the nearest enemy, jumping on to one more within 4 blocks of the first; 3 damage and a level of Disrupted each; a body carrying Lodestone or charge passes the arc one jump further | an impulse jumps enemy to enemy, up to three (never more than `majorTargets`), `majorDamage` each, and breaks each one's attack (`SchoolStates.interrupt`; a body at full stack is paralysed briefly; bosses are exempt from both) |
| Lux | the pool glows: a Lux trace is laid on its anchor cell for the spiller through `PlayerBlockEdits` (make the trace's placement helper reachable; it fades by itself, so nothing leaks), and touch lays Illuminated | a prism sweep: every enemy in reach is Illuminated and takes 3 damage, and invisibility is stripped as the Reveal does it | a faceted eye stands over the pool for 120 ticks: it Illuminates every enemy in reach at once, and each hostile shot that comes within 4 blocks of it (a projectile whose owner is an enemy) is destroyed and answered with a beam to its shooter for `majorDamage`, at most `majorTargets` times; the catch maths is `SpecularPaneRules`' |

Ductilis starts no `ConductionManager` network (they deal school damage and take the spiller's network slots); the arcs
are looks from `DuctilisLightningEffects` over woken damage. Lux's eye scans only its own small box each tick.

**Task 5: Tenebris**

| | Slight (turn) | Middle | Major |
| --- | --- | --- | --- |
| Tenebris | the pool is shade: it counts as synthetic dark for Tenebris's own moves (`BloodPools.turnedCovers` as the first clause of `TenebrisShade.synthetic`, server and client), its host lays Veiled on the spiller standing in it, and touch lays Obscured | a low dark field rises for 60 ticks: each enemy in reach loses the spiller as its target (`WokenForce.loseTarget`) and cannot take them as a target again until it ends | a shadow tears loose for the nearest enemy and clings to its eyes for 120 ticks: it takes `majorDamage` over six pulses, loses the spiller as its target for the whole time, and is Obscured; further shadows by `majorTargets` |

Perception inside 4 blocks cannot be broken by Obscured, Veiled or `DarkFields` (survey, Tenebris), so the middle and
the major take the target away directly: a session set of blinded bodies for each spiller, enforced in one
`LivingChangeTargetEvent` subscriber that refuses the spiller as a new target while the body is in the set. It does not
touch `SchoolAwareness.canPerceive`. Bosses are never blinded. `DarkFields` is not used.

### Task 6: docs, counts and the full runs

- [ ] Step 1: `docs/GROUND_BLOOD.md` (the seven ladders as built, every number read from the code, the builder's
  calls: Tenebris takes targets rather than sight, Lux lays a real trace, Ductilis starts no network, Congeatio lays no
  ice, Mortem's reopening); the dated sections of `docs/CORE_LOOP.md`, `docs/HEMOMANCY_REFERENCE.md` and the teaching
  ledger; `AGENTS.md` if a rule changed; `wiki/` pages that describe ground blood.
- [ ] Step 2: `docs/OPEN_QUESTIONS.md`: a play-and-tune row for each school's ladder (numbers, looks, sounds) and one
  for the whole system's balance; the stage's remaining-work rows closed; counts recounted from the rows.
- [ ] Step 3: the spec's status line becomes "built" with the date, and its section 5 gains a note pointing at the
  builder's calls recorded in `docs/GROUND_BLOOD.md`.
- [ ] Step 4: full runs, each alone: `./gradlew.bat test --offline`; `./gradlew.bat runGameTestServer --offline`;
  `./gradlew.bat alphaCheck --offline`. Report the counts.
