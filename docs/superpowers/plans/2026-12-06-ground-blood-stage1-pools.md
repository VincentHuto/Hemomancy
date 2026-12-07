# Ground blood, stage 1 (pools): implementation plan

> **For agentic workers:** this plan is executed task by task by Opus agents, one at a time, with the main session
> orchestrating and one fresh reviewer at the end (the owner's standing instruction). Steps use checkbox (`- [ ]`)
> syntax for tracking. **Never commit**: the owner commits. Only the agent holding the current task runs Gradle.

**Goal:** replace the face-locked `blood_stain` block with free blood pools that a Harbinger's violence spills on any
surface, and move every reader of stains onto them. Nothing wakes in this stage.

**Architecture:** a pool is a record in a synced chunk attachment (`hemomancy:blood_pools`), owned by one server
service (`BloodPools`), spilled by one event class (`BloodSpillEvents` over `BloodSpills`), and drawn by one renderer
called from `WorldEffectDispatcher`. Every number is in a pure rules class. Stages 2 (sympathy and Flammeus) and 3 (the
other seven Tempers) get their own plans, written against what this stage produces.

**Tech stack:** Java 21, NeoForge 21.1.251 (attachment sync is built in: `AttachmentType.Builder.sync(StreamCodec)`,
`IAttachmentHolder.syncData(type)`), JUnit 5, NeoForge GameTests.

**Spec:** `docs/superpowers/specs/2026-12-06-ground-blood-design.md`. **Code survey (read the sections your task
names):** `.superpowers/sdd/2026-12-06-ground-blood/survey-stage1.md`. **Rules:** `AGENTS.md`.

## Global constraints

- Blood spills only through a Harbinger: `HemoCapabilityAccess.getBloodVolume(player).isActive()`.
- Chances: kill 0.35, hit 0.17, bleed 0.25 every 40 ticks at Blood Loss II or worse, own cast 0.10.
- Amounts: kill `min(40, maxHealth * 0.5)`; hit `min(12, 2 + damage * 0.5)`; bleed 4; cast `min(10, paid * 0.1)`.
- Pool: radius `0.125 * sqrt(mL)`, ceiling 400 mL; wet 2,400 ticks, tacky 2,400, dry 4,800, then gone; drawn radius x1,
  x0.75, x0.5; rain ages an exposed pool four times faster; 48 remembered pools a Harbinger.
- Merging only within one spiller, same plane, inside the pool or within 0.5 block of its edge.
- A pool never pays a cost and never fills Temper. Wet blood returns half to Absorption; older blood nothing.
- Blocks changed for a player go through `PlayerBlockEdits`. Session maps register with `TransientServerStateEvents`.
- Player-facing text is a lang key. Custom particles only (`HemoParticleData`, `ManipulationVisuals`). No vanilla
  particle may arrive in any file.
- Function-first packages: `common/world/ground/pool/`, `common/world/ground/sympathy/`, `common/event/`,
  `client/render/world/`. No top-level feature folder.
- The mod is unreleased: no migration. Deleted code, assets and lang keys are stored under `removed_assets/` with a line
  in `removed_assets/MANIFEST.txt`.
- A GameTest is deterministic: own template or `hemomancy:open_room`, seeded rolls, waits on conditions.
- No commits. No `git checkout`, `git stash` or `git reset`.

## Review focus

Each line is pinned by a test in the task named.

1. A kill or hit by a player whose blood is not active, or by no player, leaves nothing (Task 3).
2. A pool whose supporting block is broken, moved by a piston or flooded is removed and never read again (the sweep
   in Task 1, its GameTest in Task 2).
3. Pools survive a chunk save and load with their spiller, Tempers and wet clock, and the owner index is rebuilt (the
   codec test in Task 1, the GameTest in Task 2).
4. The spiller is offline, dead or in another dimension: their pools stay, age and are readable; nothing throws
   (Task 2).
5. A burst of spills (twenty bodies, a many-pulse move) stays bounded: the 10-tick roll gap, merging and the 400 mL
   ceiling hold, and a drop traced toward an unloaded chunk loads nothing (Task 2).

---

### Task 1: rules, the pool record, storage and the service

**Read:** survey B7, B11, B12; spec sections 1 to 3.

**Files**
- Create `common/world/ground/pool/BloodPoolRules.java`, `SpillRules.java`, `BloodPool.java`, `BloodPoolChunk.java`,
  `BloodPools.java`; `common/world/ground/sympathy/SympathyRules.java`
- Modify `HemoAttachmentTypes`, `HemoCapabilityAccess` (and its allow-list if `AttachmentAccessTest` asks),
  `EntityBloodProfile`, `BloodProfileData` only if parsing lives there, `TransientServerStateEvents`
- Data: `data/minecraft/blood_profiles/{skeleton,wither_skeleton,blaze,enderman,shulker,wither}.json`,
  `src/test/resources/blood_profiles/legacy_memberships.json`
- Tests: `src/test/java/.../common/world/ground/pool/BloodPoolRulesTest.java`, `SpillRulesTest.java`,
  `BloodPoolCodecTest.java`, `.../sympathy/SympathyRulesTest.java`, and the existing profile tests

**Produces** (later tasks rely on these exact names)

```java
// BloodPoolRules (pure)
float MAX_ML = 400f; double MERGE_REACH = 0.5; int WET_TICKS = 2400, TACKY_TICKS = 2400, DRY_TICKS = 4800;
int RAIN_SPEED = 4; int OWNER_CEILING = 48; int SWEEP_TICKS = 100;
enum Age { WET, TACKY, DRY, GONE }
static Age age(long wettedAt, long now);
static double radius(float ml);                    // 0.125 * sqrt(ml)
static double drawnRadius(float ml, Age age);      // x1, x0.75, x0.5, 0
static boolean joins(BloodPool pool, Vec3 point, Direction facing, @Nullable UUID spiller, long now);
static boolean covers(BloodPool pool, Vec3 point, long now);   // in plane, inside the drawn radius
static long rained(long wettedAt, int ticksInRain);            // moves the clock back 3 ticks for each tick in rain

// SpillRules (pure)
float KILL_CHANCE = 0.35f, HIT_CHANCE = 0.17f, BLEED_CHANCE = 0.25f, CAST_CHANCE = 0.10f, BLEED_ML = 4f;
int BLEED_CHECK_TICKS = 40, HIT_ROLL_GAP_TICKS = 10, CAST_ROLL_GAP_TICKS = 20, BLEED_CREDIT_TICKS = 600;
double MAX_THROW = 6.0;
static float killMl(float maxHealth); static float hitMl(float damage); static float castMl(double paidMl);
static int drops(float damage, RandomSource random);                      // 1 to 3
static Vec3 throwVelocity(Vec3 awayFromAttacker, float damage, RandomSource random);

// SympathyRules (pure; the engine is stage 2, spills need the lean now)
double SLIGHT = 0.25, MIDDLE = 0.45, MAJOR = 0.70; double FULL_MATURITY = 100.0;
enum Step { NONE, SLIGHT, MIDDLE, MAJOR }
static double lean(double shareOfTemperament01, double totalAlignment);  // share * min(1, total / 100)
static Step step(double lean);

// BloodPool
record BloodPool(long id, Vec3 anchor, Direction facing, float amount, long wettedAt, int tempers,
        ResourceLocation source, @Nullable UUID spiller, int seed)       // tempers: bit = EnumBloodTemper.ordinal()
static int mask(Collection<EnumBloodTemper> tempers); List<EnumBloodTemper> temperList();
Codec<BloodPool> CODEC; StreamCodec<ByteBuf, BloodPool> STREAM_CODEC;    // the spiller is not sent to clients

// BloodPools (server service; reads work on both sides)
enum Removal { ABSORBED, DRUNK, WASHED, WOKEN, FADED, UNSUPPORTED }
static Optional<BloodPool> spill(ServerLevel level, Vec3 point, Direction facing, float ml, int tempers,
        ResourceLocation source, @Nullable ServerPlayer spiller);
static List<BloodPool> near(Level level, Vec3 centre, double range);
static float wetMlNear(Level level, Vec3 centre, double range);
static Optional<BloodPool> at(Level level, Vec3 point);                   // the pool covering a point on its surface
static boolean wetFloorPoolWithin(Level level, BlockPos pos, int blocks);
static float take(ServerLevel level, BloodPool pool, float ml, Removal why);   // returns what was taken
static List<BloodPool> of(ServerLevel level, UUID spiller);              // loaded pools, oldest first
static void sweep(ServerLevel level);                                     // expiry, rain, water, lost support
```

- `spill` merges or creates, clamps to `MAX_ML`, refuses a point with no sturdy surface behind it or no open space in
  front, refuses rite ground (as `GroundNetwork.stain` does today), enforces `OWNER_CEILING` by clearing the oldest
  pool's spiller, adds the mL laid to `BloodSpilledLedger` through `WorldAnswer`, marks the chunk unsaved and calls
  `chunk.syncData(...)`.
- `take` with `ABSORBED`, `DRUNK`, `WASHED` or `WOKEN` takes the amount off the count; `FADED` and `UNSUPPORTED` do not.
- A wet pool removed as `UNSUPPORTED` falls as one drop straight down through `spill`.
- The owner index is a session map filled on chunk load, emptied on unload, cleared through
  `TransientServerStateEvents`.
- `EntityBloodProfile` gains `boolean spills` (JSON `spills`, default true). Profile edits: skeleton `mortem, animus`;
  wither_skeleton `mortem, tenebris`; blaze `flammeus`; enderman `tenebris`; shulker `tenebris, ferric`; wither
  `mortem, tenebris`. Properties and `requires_living_syringe` unchanged.

- [ ] Step 1: write `BloodPoolRulesTest`, `SpillRulesTest`, `SympathyRulesTest` with the constants above. Assert at
  least: `radius(4) == 0.25`, `radius(64) == 1.0`, `radius(400) == 2.5`; ages at 0, 2,399, 2,400, 4,800, 9,599 and
  9,600 ticks; `killMl(20) == 10`, `killMl(200) == 40`, `hitMl(4) == 4`, `hitMl(40) == 12`, `castMl(50) == 5`,
  `castMl(500) == 10`; `lean(1.0, 50) == 0.5`, `lean(0.5, 200) == 0.5`; `step` at 0.24, 0.25, 0.45, 0.70; a drop
  0.4 block outside a pool's edge joins and one 0.6 outside does not; a drop from another spiller never joins.
- [ ] Step 2: run them, see them fail to compile.
- [ ] Step 3: implement the three rules classes. Run the tests green.
- [ ] Step 4: write `BloodPoolCodecTest`: a pool survives `CODEC` and `STREAM_CODEC` round trips (the stream copy has a
  null spiller); a `BloodPoolChunk` of three pools survives both.
- [ ] Step 5: implement `BloodPool`, `BloodPoolChunk`, the synced attachment and its accessors, following B7.
- [ ] Step 6: implement `BloodPools` and its session index.
- [ ] Step 7: add `spills` to the profile, make the six data edits, update `legacy_memberships.json` and any profile
  test the survey lists in B12. Add a test that each of the eight formerly bloodless kinds parses with `spills` true and
  the Tempers above.
- [ ] Step 8: run `./gradlew.bat test --offline --tests "*BloodPool*" --tests "*SpillRules*" --tests "*SympathyRules*"
  --tests "*BloodProfile*" --tests "*architecture*"`. Expected: BUILD SUCCESSFUL.

### Task 2: spill sources

**Read:** survey A1, A2, B13, B14; spec section 1.

**Files**
- Create `common/world/ground/pool/BloodSpills.java`, `common/event/BloodSpillEvents.java`,
  `src/gameTest/java/.../gametest/BloodPoolGameTests.java`
- Modify `GroundNetworkEvents` (its two stain handlers go), `BloodManipulation` (two call sites, B14), the damage-source
  code if a "woken" marker is needed

**Produces**

```java
// BloodSpills (server)
static boolean harbinger(@Nullable Entity entity);                        // a living, non-spectator player with active blood
static int tempersOf(LivingEntity body);                                  // profile Tempers; a Harbinger: every Temper leaned into at SLIGHT or above; else 0
static boolean spills(LivingEntity body);                                 // the profile's flag; true with no profile
static void hit(LivingEntity victim, DamageSource source, float damage); // rolls, throws drops
static void killed(LivingEntity victim, DamageSource source);
static void bleeds(LivingEntity body);                                    // called every BLEED_CHECK_TICKS
static void cast(ServerPlayer caster, double paidMl);
static Optional<BloodPool> land(ServerLevel level, Vec3 from, Vec3 velocity, float ml, int tempers,
        ResourceLocation source, @Nullable ServerPlayer spiller);         // traces the arc to MAX_THROW, never loads a chunk
static boolean woken(DamageSource source);                                // stage 2 marks its damage; false for everything today
```

- The spiller of a hit, kill or bleed is the Harbinger credited (direct attacker, owner of a projectile, summon or
  Drudge; for bleeding, the last Harbinger to hurt the body within `BLEED_CREDIT_TICKS`). A Harbinger victim is their
  own spiller. One spill a hit, never two.
- Damage over time (the survey lists the types in B13) is not a hit. `woken(source)` damage spills nothing.
- Drops leave from the point of the victim's bounding box nearest the attacker at the height struck, falling back to
  the chest. A kill also lays its amount straight down from the body.
- `hit` and `killed` hang off `LivingDamageEvent.Post` and `LivingDeathEvent` in `BloodSpillEvents`. The cast hook is
  one line after payment at the R cast (B14, the post-cast block) and one at a moveset opening (`pulse.index() == 0`).
- The thrown drops and the landing are shown with the existing `BLOOD_SPLASH` and `WOUND` cues.

- [ ] Step 1: write GameTests in `BloodPoolGameTests` (existing ground suite and template namespace, survey C17), each
  with seeded rolls and a real player: a Harbinger's kill leaves a pool under the body with the creature's Tempers; a
  non-Harbinger's kill and a fall death leave none; a hit throws a drop away from the attacker onto a wall three blocks
  behind the victim; a drop lands on a ceiling one block above; a skeleton's kill leaves Mortem and Animus; a
  Harbinger hurt by a zombie leaves their own pool with themselves as spiller; Blood Loss II on a body last hurt by a
  Harbinger drips; twenty hits inside 10 ticks roll once; two spills half a block apart make one pool, and two
  Harbingers' spills on one spot make two; a pool at 400 mL takes no more; breaking the block under a pool removes it
  at the next sweep, and so does water placed in its space; a drop thrown toward an unloaded chunk loads nothing and is
  lost; a chunk's pools written to its attachment tag and read back keep spiller, Tempers and wet clock, and the owner
  index lists them again; with the spiller gone from the server their pools still age, are returned by `near` and pass
  a `sweep` without error.
- [ ] Step 2: run the suite's launcher (C17), see them fail.
- [ ] Step 3: implement `BloodSpills` and `BloodSpillEvents`; delete the two stain handlers from
  `GroundNetworkEvents`; add the two cast hooks.
- [ ] Step 4: run the suite green, then `./gradlew.bat test --offline --tests "*architecture*"`.

### Task 3: readers moved, the stain block and the kits retired

**Read:** survey A1, A3, A4, A5, A6, C15, C16; spec sections 6 and 7.

**Files:** the files A3 to A6 and C15 list. No new production class except
`common/world/ground/sympathy/SympathyFirsts.java`.

- [ ] Step 1: move each reader, keeping its test green or rewriting it to pools:

| Reader | Becomes |
| --- | --- |
| `BloodFedGround.wetStainBeside` and `visiblyFed` | `BloodPools.wetFloorPoolWithin(level, crop, 1)` (client and server) |
| `WorldAnswer` scavengers (3 wet stains within 12) | `BloodPools.wetMlNear(level, at, 12) >= 12` |
| `VampireBatEntity` scent and drink | nearest wet pool within 10 blocks; `take(..., 4, DRUNK)` a sip |
| `ItemDrawSculpting.overBlood` | a wet floor pool covers the item's feet |
| `GroundNetwork.tryAbsorb`, stain branch only | `BloodPools.at` the aim; `take(..., 4, ABSORBED)` every 4 ticks; a wet pool pays half back through the existing `stain_reabsorb` income |
| `GroundNetwork.stain(ServerPlayer, HitResult)` | stays the last link (the guardrail pins its name); it now pays 4 mL and calls `BloodPools.spill` at the hit point with `BloodSpills.tempersOf(player)` |
| `WorldAnswer.stainFaded` (stained sod) | called by `BloodPools.sweep` when a dry floor pool of 4 mL or more goes |
| A gouge cut over a stain | removes a pool anchored in that cell (`UNSUPPORTED` without the falling drop) |

- [ ] Step 2: delete `BloodStainBlock`, its registration, assets and every remaining reference (A3); store them under
  `removed_assets/2026-12-06-ground-blood/`. Update `registry-ids.txt` and the block-edit allow-list (C16).
- [ ] Step 3: retire the kits (A5): `JetRules`, `SprayRules`, `PlantRules`, `Strands.jet`, `spray`, `plant` and `brand`,
  the stain run, the twin's four dead effects, `StrandSkills.quicken` and `QUICKEN_PER_LEVEL`, the 20/15/10 brand set
  ticks, the four unused arm cases, the kit-only accents `DRENCH` and `TELEGRAPH`, their renderers, sounds and tests,
  all to `removed_assets/`. Keep `BrandRules` (`holds`, `ABSORPTION_REACH`, `BRAND_TICKS`) and the `PIERCE` and
  `ERUPTION` accents. If any enum constant sent by position is removed, bump `PacketHandler.PROTOCOL_VERSION` to 79.
- [ ] Step 4: create `SympathyFirsts.woke(ServerPlayer)`: the one `grantIfNotDone(` of `ADV_STAIN_RUN`. Nothing calls it
  until stage 2. Leave `stain_run.json`, its lang and the Mnemonist's `strands.stain` branch as they are (stage 2
  rewrites them).
- [ ] Step 5: rewrite or delete every test C15 lists. A test of a deleted mechanic is deleted with it; a test of a
  moved reader asserts the reader on a pool.
- [ ] Step 6: `./gradlew.bat test --offline`, then the ground, strand, daily-loop and sculpting GameTest launchers
  (C17). Expected: all green. `grep -rn "blood_stain\|BloodStainBlock\|isWetStain\|leaveStain" src` returns nothing.

### Task 4: the renderer and the review client

**Read:** survey B10, C17; `docs/MANIPULATION_VISUALS.md`; spec sections 2 and 8.

**Files**
- Create `client/render/world/BloodPoolRenderer.java`, `client/render/world/BloodPoolFootprint.java` (pure geometry,
  unit tested), `src/gameTest/java/.../gametest/GroundBloodClientReview.java`
- Modify `WorldEffectDispatcher` (one ordered entry), `gradle/review-clients.gradle` (row `groundBloodReviewClient`,
  dir `build/ground-blood-review-client`, user `GroundBlood`)
- Test: `src/test/java/.../client/render/world/BloodPoolFootprintTest.java`

**Produces**

```java
// BloodPoolFootprint (pure): the cells of a pool's plane it covers, clipped to supported, open surface
record Cell(BlockPos support, Direction facing, double minU, double minV, double maxU, double maxV)
static List<Cell> cells(BloodPool pool, double drawnRadius, Predicate<BlockPos> sturdyBehind, Predicate<BlockPos> openInFront);
```

- One continuous pool across block edges: UVs come from world position, not from the cell.
- Wet has a sheen, tacky is darker and matte, dry is a cracked crust; the source profile's properties tint it (one
  tint a property, cosmetic). The outline comes from the pool's seed.
- Render types come from the existing cached holders (`HemoRenderTypes.bloodPool` or a `SeededRenderTypes` holder);
  seeds fold into a small fixed set. Never build a `RenderType` per pool or per frame. Time from `AnimationTime`.
- Pools within 48 blocks of the camera are drawn, from the client chunks' synced attachment.

- [ ] Step 1: write `BloodPoolFootprintTest`: a 1-block-radius floor pool centred on a block corner covers four cells;
  a missing floor block removes its cell; a wall pool's cells face its `facing`; a ceiling pool works; a cell with a
  block in front is skipped.
- [ ] Step 2: implement the footprint, then the renderer and its dispatcher entry.
- [ ] Step 3: write `GroundBloodClientReview`: stills of a small and a large pool on a floor, a wall and a ceiling; one
  pool across a block edge and a missing block; wet, tacky and dry side by side; the eight formerly bloodless kinds'
  blood in a row; a kill in front of the camera. It logs `GROUND_BLOOD_REVIEW captured N` and stops the client.
- [ ] Step 4: run `./gradlew.bat runGroundBloodReviewClient --offline`, drive it through `operator/inbox`
  (`AGENTS.md`, "A review client"), and look at every still. Fix what reads wrong. Report the still paths.
- [ ] Step 5: `./gradlew.bat test --offline --tests "*BloodPoolFootprint*" --tests "*architecture*"`.

### Task 5: docs, bookkeeping and the full runs

**Read:** `AGENTS.md` "Documentation contract"; `docs/README.md`; spec.

- [ ] Step 1: `AGENTS.md`: the ground-mark bullet (a stain is no longer a `GroundMarkBlock`; describe pools, `BloodPools`,
  `BloodSpills`, the synced attachment, the renderer, the retired kits) and the firsts count (28).
- [ ] Step 2: new topic doc `docs/GROUND_BLOOD.md` (what spills, what a pool is, what reads it, rulings that bind,
  builder's calls with their numbers) listed in `docs/README.md`; the dated sections of `docs/CORE_LOOP.md`,
  `docs/HEMOMANCY_REFERENCE.md` and `docs/CORE_LOOP_TEACHING_LEDGER.md` that describe stains, the stain run or the kits.
- [ ] Step 3: `docs/OPEN_QUESTIONS.md`: CQ-25/UN-4 and VX-18 answered and removed (recorded under "Rulings that bind"
  in `docs/GROUND_BLOOD.md` and `docs/MANIPULATIONS_AND_CASTING.md`); the "05 dead kits" row removed; CQ-45, "03 T2"
  and "16 T5 the stain branch" rewritten as waiting on stage 2 of ground blood; play-and-tune rows added for the
  pools' numbers and looks; section counts recounted from the rows.
- [ ] Step 4: correct the spec where the survey found it wrong: (the kill shift now follows the profiles, built 2026-12-06 in
  `BloodTemperamentEvents.determineTemperFromKill`: record it in `docs/GROUND_BLOOD.md` and the reference); the firsts
  number 28; the formerly bloodless kinds cannot carry Blood Loss, so they never drip; sync is the built-in
  attachment sync.
- [ ] Step 5: `removed_assets/MANIFEST.txt` lines for everything stored in Tasks 3 and 4.
- [ ] Step 6: full runs, each alone: `./gradlew.bat test --offline`; `./gradlew.bat runGameTestServer --offline`;
  `./gradlew.bat alphaCheck --offline`. Report the counts. A GameTest that fails once and passes on a re-run is a
  defect to find, not to re-run away.
