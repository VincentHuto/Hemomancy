# Manipulation looks: every school to the ground-blood bar

Status: **design written 2026-12-07, awaiting the owner's approval. Nothing built.** Lines marked **(owner)** are the
owner's decisions of 2026-12-07; the rest are the writer's proposals. The looks in scope are listed in
[2026-12-07-manipulation-looks-appendix.md](2026-12-07-manipulation-looks-appendix.md). The survey behind it is in
`.superpowers/sdd/2026-12-07-manipulation-visuals/`.

## Why

After the ground-blood waking pass the owner said: "you did an amazing job on the visuals on this pass ... I'm
starting to wonder if we should use some of the information used/styling quality here as a bar for manipulations,
especially on lux and tenbrous they feel so much better than they did". He has since played every Temper's moveset and
every weapon art and accepted them as built.

The survey of all 205 manipulation looks found the same split in every school. What was built since late November (the
stage-3 moveset, the waking) reads as its school. Most R casts and older looks from September and October do not:
- Flammeus's older casts are card rings over orange pools that read as lava.
- Lux's are plain glows and thin beams.
- Tenebris's are void, smoke and violet hairlines.
- Mortem reads as dark blood, not rot.
- Ductilis is hairline yellow bolts.
- Congeatio's are dark clot scatters.
- Ferric's capstone cannot be seen in its stills.
- Animus's cloud family is red smoke.

The held visual plan (09 T11) is mostly out of date: many of its members became moveset moves with new looks.

## What the owner decided (2026-12-07)

- **All eight schools at once**, not only Lux and Tenebris. (owner)
- **Each school is upgraded toward one identity line** (owner, accepting the writer's proposal):

  | School | Identity | Must not read as |
  | --- | --- | --- |
  | Animus | muscle, vessel and tendon | red smoke, generic red spray, plain liquid blood |
  | Flammeus | blood that burns: crimson flame rising out of blood | orange fire on lava, a vanilla fire recolour |
  | Ductilis | nerve and live current | hairline yellow lightning |
  | Lux | light the body secretes, shaped by lens and prism | a plain glow, a white bar, a laser |
  | Mortem | rot, mold and fruiting fungus | dark blood, red drips |
  | Congeatio | frozen blood: crimson under a clear glaze, frosted and cracked white (corrected by the owner 2026-12-07) | plain snow or white/pale-blue ice with no blood, dark clot lumps, raspberry red |
  | Ferric | iron that rusts, scales and crusts dry | Animus blood streams, Ductilis glow, thin floating plates |
  | Tenebris | ink and shade | a void hole, black smoke, violet hairlines |

  The "must not" column is the writer's, from the survey.
- **Plain blood is split from Animus.** Plain blood stays liquid blood with no Temper: wet, glossy, red. Only Animus
  memories get the muscle, vessel and tendon shapes, so a player in plain blood and an Animus player look different at a
  glance. (owner)
- **Approach A:** groundwork first, then a pilot of the weakest looks in every school, then the rest in waves. (owner)
- **Plain or Animus follows the active Temper.** With no Temper set at the Staff Cradle the plain kit draws as liquid
  blood; with Animus set, the same moves (and the Riposte parry) draw muscle and tendon. Other players' clients are told
  which, by one small signal added in the groundwork. (owner)
- **Everything is done on the current branch, `neo-1.21.1`, in the working tree. Nothing is committed and no other
  branch or worktree is made. The build does not stop and wait for the owner between waves.** (owner) The pilot's
  sheets are made for him, and the waves go on without waiting for his verdict; he can redirect at any time.
- **The machine is kept for this pass**: no other session builds Hemomancy or HutosLib while it runs. (owner)

## Goals, non-goals, anti-goals

**Goals.** Every look in scope reads as its school and no other, at play distance, in daylight and at night, in first
and third person. Each is layered geometry at the Riposte standard, built by the "Briefing a look" recipe
(`docs/MANIPULATION_VISUALS.md`). The plain kit reads as plain blood.

**Non-goals.** No change to any mechanic, number, timing, input, cooldown or price: the owner accepted the movesets as
built. Also out of scope:
- the cast outpouring and the cast impacts (ruled to stay as built, RV-23 and D-20);
- casting animations;
- sounds;
- Saint and boss fights (08 T10 to T14);
- Unstained looks;
- the ground-blood waking looks, which are the bar (their weak spots are play rows GB-8 to GB-16).

**Anti-goals.**
- One look restyled eight ways.
- A recolour of another school's kit.
- Particle clouds standing in for geometry.
- Overlays that wall off the view.
- Detached constructs beside a caster.
- Hairlines that vanish at play distance.
- A shared burst serving as several manipulations' looks.
- Anything that changes what a manipulation does.

## Constraints

- `AGENTS.md`'s visual rules hold:
  - render types are built once (`RenderTypeCachingGuardrailTest`);
  - vertices go through `MaterialQuads` with `seedTile`;
  - shared shader noise comes from `include/noise`;
  - world effects draw only from `WorldEffectDispatcher`;
  - time comes from `AnimationTime`, and everything freezes under `/tick freeze`;
  - Mod particles come before vanilla. `VanillaParticleRatchetTest` and `ManipulationVanillaParticleSourceTest` keep vanilla particles out, and no new vanilla particle may arrive.
- `docs/MANIPULATION_VISUALS.md` holds:
  - the Riposte standard;
  - fray, never pop;
  - no rings, funnels or vacuum shapes on blood;
  - hand looks on the real palm, conjures on the real weapon;
  - focal effects bold, overlays subtle (no thick strands, no contour lines);
  - server owns timing and visual timing never gates play;
  - a source-contract test for each renderer hook, and JVM tests for pure rules.
- Harbinger looks take no bell, brass, bronze, copper or silver.
- The mod is unreleased: no migration. Deleted art goes to `removed_assets/` with a manifest line.
- A shader change needs a client launch to prove it compiles; glslang misses NVIDIA errors.
- One Gradle process and one review client at a time per copy of the mod.

## Approaches

- **A. Groundwork, then a pilot, then the rest, schools in parallel (chosen by the owner).** The groundwork makes
  parallel authoring safe and the briefs exact. The pilot builds each school's weakest and most-seen looks first, so its lessons
  shape the rest.
- **B. The same without the pilot.** One gate faster, but a whole school could go the wrong way unseen.
- **C. One school at a time**, as ground blood's stage 3 was. No copies or merges, but the slowest, and not what the
  owner asked.

## The design

### 1. Scope

- The 191 looks the survey flagged across the eight schools (appendix), plus the plain kit's looks under the new
  material (section 2).
- A look counts as in scope by the bar, not its date: a recent moveset look the survey flagged is rebuilt too (the Lux
  moveset reads as red-cored lasers in daylight).
- **Shared bursts are in scope where they stand in for a manipulation's own look.** Examples: Animus's
  `ANIMUS_IMPACT` / `ANIMUS_CONJURE` / Pressure `RUPTURE` tier for the Living Land strike and the Living Blade finisher;
  Flammeus's `IGNITION` clump; Mortem's eight-streak burst. Each manipulation gets its own look; a burst kept as a
  school-state payoff is restyled to its identity.
- Each school's brief re-reads the code and may correct the appendix. A look found at the bar is dropped from the build,
  and a missed look is added; both are recorded in the brief.

### 2. Plain blood

- Today's Animus shader is liquid red blood, and many things outside this pass use it as "blood": rites, Hemorath, the
  cast impact, the cell hands and verbs, chum, the recoil. So **the current Animus material becomes the plain-blood
  material** under a new name, and every one of those users keeps its look. **Animus gets a new material** with the
  liquid shapes plus the fibrous ones (section 4). (writer's call)
- What draws on which:
  - Animus memories (its heavy families, the slab, its R casts) draw Animus.
  - The plain kit (Blood Lash, the Tendon Line, Venous Cling, Blood Rush, Living Land, the Riposte parry) draws plain
    blood with no Temper set, and Animus with Animus set (owner). Under another Temper it draws plain blood.
  - Another school's look draws plain blood where it means "blood" (a wound, a drip at the source), never Animus.
- **Hematic Riposte keeps its sinew-and-arm look** as the Animus version and the reference. Its plain version is the same
  arm in plain blood.
- The client learns the caster's case from the cue itself: one bit for "plain" in the cues the plain kit sends (the strand
  cue has spare school codes; the rush, impact and Living Land cues carry a spare bit), set from the caster's active
  Temper on the server. Added once in the groundwork, with the one protocol bump.
- The plain kit gets its own check in the pilot (section 8).

### 3. Each school's brief (groundwork)

One brief a school, written before anything is built, at `docs/looks/<school>.md`:
- the identity line and what it must not be;
- staging: time of day, floor, target bodies, camera distances, both views;
- the school's materials and shapes, including what the groundwork adds;
- for every look in scope:
  - the mechanic's moments in numbers, read from the code (charge, release, travel, contact, hold, end, by tick);
  - what it looks like today;
  - what it must become, in one or two sentences;
  - the classes it replaces.

The brief is the agent's instructions and the reviewer's yardstick. The plain-blood brief is the ninth.

### 4. Materials and shaders (groundwork)

Each school gets the shapes its identity needs, in its own shader and render types, proven by a client launch.
- **Animus:** fibrous shapes (striated muscle, a vessel wall with a lumen, tendon banding). Today every shape is liquid.
- **Ferric:** rust, scale and dried crust, and its own glow pass. Today it has a single plate shape and borrows Ductilis's
  translucent pass.
- **Lux:** a secreted, beaded luminous fluid; facets and caustics. The waking's Lux shapes are the start.
- **Tenebris:** wet ink, feathered ink edges, bleeding threads. The waking's shapes are the start.
- **Congeatio:** frozen blood: a crimson body under a clear glaze, with white frost and cracks (owner, 2026-12-07). The waking's shards were dark.
- **Flammeus:** flame that rises out of blood, crimson to near white, never lava orange.
- **Ductilis:** wide nerve ribbons with a glow sheath that hold up in daylight; myelin banding.
- **Mortem:** the mold and cap shapes the waking added are used by the rest of the school.
- **Plain blood:** the new material (section 2).

The exact shape list per school is the brief's to fix.

### 5. Splitting the shared switches (groundwork)

Today a look often lives in one case of a shared class: `AnimusMortemGeometry`, `ThermalGeometry`,
`LuxUmbraGeometry`, the `FerricDuctilisGeometry` tier, and the dispatch in `ManipulationVisualRenderer`. The groundwork:
- moves the dispatch to a per-school registration, so a school adds or replaces a look in its own files;
- gives each manipulation in scope its own geometry class name (the class body can stay the old drawing until the school
  rebuilds it);
- reserves a block of `ManipulationVisuals.Form` constants for each school, appended once, so the parallel authors never
  edit the enum. `PROTOCOL_VERSION` is bumped once here.

Behaviour and looks are unchanged by the groundwork. The suites prove it.

### 6. The looks review client (groundwork)

No tool today casts each R-cast memory with its real geometry one at a time; the stale drivers of BM-8 cannot. The
groundwork adds one review client that can stage any manipulation by id:
- the R cast from the radial;
- the held verb in the open grip;
- each moveset slot in the weapon grip;
- the weapon form.

For each, it stages the school's brief (floor, time, bodies, distances) and captures several moments in both views.

- Filter: `-PlooksOnly=<school or id>`.
- It works from any copy of the mod, each with its own run directory.
- It replaces the stale drivers' role for this pass; they are not repaired.

### 7. How it is built: one copy, authors in parallel, one hand on the build

- All work happens in the working tree on `neo-1.21.1`. No commits, no branches, no worktrees (owner).
- Because there is one copy, there is one Gradle process and one review client at a time. So:
  - **Authoring runs in parallel**: after the groundwork each school's looks live in their own files, so one agent per
    school can write its code at the same time without touching another's.
  - **Building, testing and stills run one school at a time**: one agent holds Gradle and the review client, compiles,
    runs the school's tests, captures its stills, reads them and iterates, then hands over to the next school.
  - Agents that write code never run Gradle or a client themselves.
- HutosLib is frozen for this pass: no school edits it. Ductilis replaces HutosLib's hairline bolts with its own geometry
  in Hemomancy. (writer's call)
- The machine is kept for this pass (owner).

### 8. The pilot

The weakest looks of each school, together with each school's most-seen everyday look; a family counts as one:

| School | Pilot looks |
| --- | --- |
| Animus | the Blood Cloud family (Sanguine Tempest), Blood Binding and its variants, Vital Effusion |
| Flammeus | Pyretic Forge, Cauterizing Rebuke, Crimson Flame Conjuration's R cast |
| Ductilis | Thread Ripper, Axonal Transduction, Synaptic Jolt's R cast and the arc tap |
| Lux | Lumen Suture, Hematic Beacon, Prismatic Reproof, and the moveset's glint and searchlight |
| Mortem | Lignum Mortis and its forms, Exsanguinate's R cast (and Blackhearted's rupture), Carrion Communion |
| Congeatio | Cryogenic Pulse, Absolute Stillness, Glacial Rampart (with the Frozen Cruor blocks) |
| Ferric | Ironhearted, Iron Retort's R cast, Iron Choir |
| Tenebris | Black Veil Covenant, Eclipse Well, Gloam Laceration's cut |
| Plain blood | Blood Lash (light and heavy) and the Riposte parry, under no Temper and under Animus |

- Each look is built and looped on its stills until it reads; the builder lists what still reads weak.
- One sheet per school is made for the owner: before and after, both views, day and night, at 8 and 16 blocks.
- **The build does not wait for his verdict** (owner). Lessons from the pilot go into each school's brief, and the waves
  follow. If he redirects a school, its remaining work follows the new direction.

### 9. The waves

The remaining looks, school by school, authoring in parallel and building one school at a time:
- **Wave 1:** Lux, Tenebris, Flammeus and Mortem, the schools furthest from the bar.
- **Wave 2:** Ferric, Congeatio, Ductilis, and Animus with plain blood.

For each school:
1. The school's author writes the rest of its brief.
2. The builder compiles, tests and loops on stills.
3. An adversarial reviewer checks each look against the brief and the rules, and tries to show it reads as another
   school, vanishes at play distance, breaks a rule, costs too much or changes a mechanic.
4. What holds up is fixed.
5. The JVM suite and the combined GameTests run green before the school is called done.

### 10. When a look is done

- It reads as its school and no other in its stills, in both views, by day and by night, at play distance.
- It is its own geometry class on its school's material, with a source-contract test of its hook and JVM tests for any
  pure timing it adds.
- It brings no vanilla particle and no rule breach.
- Its stills are recorded in the school's brief.
- Its old drawing is deleted (stored in `removed_assets/`).

### 11. Docs and rows

- `docs/MANIPULATION_VISUALS.md` gains the identity table and each school's shapes.
- `docs/MANIPULATIONS_AND_CASTING.md` records the rulings above.
- `docs/OPEN_QUESTIONS.md`:
  - closes 09 T11, 09 T7 and VX-17, the visual half of HD-3, and A-4/VX-4/VX-5 where touched;
  - closes NQ-09-2 D: the prism art it named is deleted, so Prismatic Reproof gets fresh prism art to the Lux identity
    (writer's call);
  - adds one play row per school for the owner's look in game.

## Calls made after the builder check (the writer's, for the owner to check)

- **Scope follows the non-goals where the appendix disagrees.** Out: the ground-blood waking rows, the cast impact and
  outpouring rows, the body-anchored basics RV-23 keeps as built (Blood Rush, Sanguine Ward, Sanguine Mending, the
  conjures, the avatar's manifest) and the infusion veins. Blood Rush is only re-materialed by the plain split, so it left
  the pilot. In: the Saint gift memories when a player holds them, if the survey flagged them.
- **Entity casts share the new look.** Vesper, the Wills, the Drudges and the Loom echoes send the same cue, so the old
  drawing can be deleted.
- **Ferric's identity adds rust to filings, lodestone and plate**, not instead of them. Rust is dark oxblood-brown like
  dried blood: never orange (Flammeus) and never copper green (Unstained).
- **A secondary Temper may show only as a minor accent at its mechanic's moment** (Blood Rush's heel flame), never as the
  body of the look.
- **Colour:** each school gets its own accent pair in its brief, in place of the Riposte rule's one pair for all. Plain
  blood shows only where the mechanic is blood. This ends Lux's red-cored lasers and Congeatio's raspberry red.
- **Shaders are add-only.** No existing shape id changes how it draws, so the accepted moveset looks, the waking, and the
  Saint, boss and rite looks on the same shaders stay as they are. A fix is a new shape.
- **Blocks that are a manipulation's look are in scope** (the Frozen Cruor rampart and cage blocks); item models and
  weapon looks are not, since the owner accepted them.
- **Play distance is 8 and 16 blocks**, by day and by night.
- **Another player's view** is captured once a school is built, for the looks other clients rebuild from cues (strands,
  moveset, held forms), with the existing two-client harness.
- **A budget:** the review client logs frame time. A scene of four casters and twelve bodies holds 100 frames a second on
  the owner's machine, and the reviewer flags a look over about 1,500 quads at its peak. Both are starting values.

## Left to the builder

- Class and package names, within the function-first layout and the per-school registration.
- The exact shader shapes per school, fixed in each brief.
- How each look is layered and timed within its mechanic's moments.
- The wave a school lands in, if a dependency calls for a swap.
- The review client's scene layout.
