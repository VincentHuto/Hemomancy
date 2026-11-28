# Brief: redesign the school-state visuals on a body

Date: 2026-11-24. For a coding agent (Codex) working in this repository. Read `AGENTS.md` first; it overrides
anything here that disagrees with it.

## The job

Every school state a creature carries draws a visual on its body. The eight are wildly inconsistent. Redesign all of
them as one family, so each reads at a glance, each shows its level, and each looks made by the same hand.

This is client drawing only. Do not change what a state does, how long it lasts, how it builds, or what is sent over
the network.

## The owner's verdict on what is there now

These are his words, lightly tidied. Treat them as the acceptance criteria.

| State | School | What he said |
| --- | --- | --- |
| Rime | Congeatio | "Actually decent", but over resolution. Keep the idea, fix the density. |
| Sanguine Pressure | Animus | "Crappy little red balls with bad shading." |
| Searing | Flammeus | "Looks okay but just reads as particles." |
| Illuminated | Lux | The halo is "boringly square" and it "just uses vanilla's glow". |
| Obscured | Tenebris | "Black slashes instead of anything making it feel obscured." |
| Necrosis, Lodestone, Disrupted | Mortem, Ferric, Ductilis | "Just barely visible and bad." |

Veiled (the caster's own Tenebris concealment) shares Obscured's drawing today. Redesign it with Obscured, as its
quieter sibling.

## Where the code is

| What | Path |
| --- | --- |
| The pass that draws all nine states | `src/main/java/com/vincenthuto/hemomancy/client/render/world/SchoolStateVisuals.java` |
| Who calls it, and with which buffers | `ManipulationVisualRenderer.java` in the same package, the `SchoolStateVisuals.collect(...)` line |
| The states | `common/damage/SchoolState.java` (`PRESSURE`, `NECROSIS`, `LODESTONE`, `SEARING`, `RIME`, `DISRUPTED`, `ILLUMINATED`, `OBSCURED`, `VEILED`) |
| What the client knows about a state | `common/damage/SchoolCombatState.Entry`: `levels`, `stored`, `expires`, `lastBuild`, `nextTick` |
| How the client reads it | `SchoolStates.data(living).entries()` |
| The vanilla glow on Illuminated | `mixin/core/MixinSchoolAwareness.java`, `hemomancy$exposedOutline` on `isCurrentlyGlowing` |
| The icon row over the head (new on 2026-11-24, leave it alone) | `SchoolStateIcons.java`, `SchoolStateIconLayout.java` |
| The visual standard | `docs/MANIPULATION_VISUALS.md` |
| The reference effect | `client/render/world/HematicRiposteGeometry.java` |

How the pass runs today:

- `collect` is called twice a frame: once with `solids == true` (only Lodestone draws, into an iron buffer) and once
  with `solids == false` (everything else, into the translucent school batches).
- For each living entity within 48 blocks it translates to the feet, turns to the body yaw, and switches on the state.
- It skips dead bodies, invisible bodies and the first-person player. Keep those rules.

What each state draws today, so you know what you are replacing:

| State | Today |
| --- | --- |
| Pressure | One small `VisceralMesh.drop` per level, orbiting at 60% height, spaced by `2π / max(3, levels)`. |
| Necrosis | `1 + ceil(stored / 2)` short ribbons on each flank. |
| Lodestone | Two small `VisceralMesh.plate`s at shoulder height. |
| Searing | Three `ThermalGeometry.fire` tongues around the feet. |
| Rime | `rime(...)`: five `ThermalGeometry.clot`s per level in bands up the body; the newest band grows in over 8 ticks from `lastBuild`. |
| Disrupted | Two short bent ribbons above the head. It lasts 10 ticks. |
| Illuminated | `ring(...)`: four straight ribbon segments, which is why it is a square. Plus the vanilla outline. |
| Obscured, Veiled | Two thin streams across the upper body. |

## The data you can show

- **Levels.** Pressure and Rime run 1 to 5 (3 without a full Edacious set). Every other state is 1.
- **Stored.** Necrosis banks 0 to 6 damage in `stored`.
- **Time left.** `expires - time`. Searing's remaining burn is what Vitric Combustion spends, so it is worth showing.
- **Newest build.** `lastBuild` is the tick the last level landed. Use it to animate a level arriving.

A state must read as "one more" when its level rises and "deeper" when Necrosis's debt or Searing's time grows.

## Rules that are not negotiable

From `AGENTS.md`, the guardrail tests and the owner's standing feedback:

1. **Use the mod's own materials.** Draw on `LuxUmbraBatch.Material` (`ANIMUS`, `MORTEM`, `FLAME`, `CRUOR`, `RIME`,
   `DUCTILIS`, `LUX`, `UMBRA`) and the iron buffer. No vanilla particles (`VanillaParticleRatchetTest`). No new
   private shader art when an existing material can do it.
2. **No render type built per call or per frame** (`RenderTypeCachingGuardrailTest`). A static constant, a
   `SchoolRenderTypes` material, or a `SeededRenderTypes` holder.
3. **Material vertices go through `MaterialQuads`** (`MaterialQuadGuardrailTest`). Wrap seeds with
   `MaterialQuads.seedTile`.
4. **Time comes from `AnimationTime`**, and every animation freezes under `/tick freeze`
   (`AnimationTimeGuardrailTest`). The pass already receives `time` and `partial`; use them.
5. **Easing comes from `HemoEasing`** (`EasingCopyGuardrailTest`). Never `Mth.smoothstep`.
6. **16 pixels to the block.** Any textured detail matches block and item texel density. This is the Rime complaint.
7. **No copper, brass or bronze** on blood-side visuals. Hematic iron, bone and lacquer.
8. **These are overlays on a body, so they stay partly clear.** No thick strands wrapping the model and no
   noise-contour lines. The owner has rejected that look twice as "spaghetti". Bold is for attacks and impacts, not
   for a status sitting on a mob for six seconds.
9. **The geometry carries the effect.** It must read with particles set to Minimal. That is the Searing complaint.
10. **Colour follows the Riposte standard:** white base tint, the school material supplies the hue, and exactly two
    accents, a pale hot core and a dark clot. See `docs/MANIPULATION_VISUALS.md`, "Colour".
11. **Scale with the creature.** Every size is a multiple of `getBbWidth()` or `getBbHeight()`. Check a chicken and
    an iron golem as well as a cow.
12. **Give repeated parts their own seeded flicker** so they never pulse in lockstep (`living.getId()` plus an index).
13. **Nothing under `common/` may name a client class** (`CommonClientIsolationTest`).
14. **Player-facing text is an `en_us.json` key.** This job should need none.

## One grammar for all eight

Build every state from the same four parts, so they look like a family:

1. **A mark on the body.** It sits on the creature's surface at a fixed place for that state, not orbiting it.
2. **A count.** The mark repeats or grows once per level (or per unit of debt, or per second of burn).
3. **An arrival.** The newest unit grows in over about 8 ticks from `lastBuild`, eased, as Rime's newest band does now.
4. **A leaving.** In the last 10 ticks the mark frays: widths grow, alpha falls, pieces drift. It does not pop.

Give each state its own zone on the body so states stack without hiding each other:

| Zone | States |
| --- | --- |
| Head and above | Illuminated (crown), Obscured (across the eyes), Disrupted (around the skull) |
| Torso | Pressure, Necrosis |
| Shoulders and flanks | Lodestone |
| Legs and feet upward | Rime (from the shins), Searing (from the feet) |

Rime and Searing never stand together (one cancels the other), so they can share the legs.

## Direction for each state

These are starting designs, written by the previous builder and not yet seen by the owner. Follow the grammar and the
owner's verdict over these details where they conflict.

**Sanguine Pressure (Animus).** Blood under strain, not balls in orbit. One swollen bead per level, seated on the
torso, each joined to the next by a taut vein thread. Draw each bead in three layers: a translucent shell, the glossy
Animus droplet (`FOCUS` sprite, shape 4) for the body, and a small pale highlight offset toward the camera's upper
left, with a dark clot crescent on the opposite side. The beads throb together on the heartbeat
(`pow(max(0, sin(time * 0.6)), 4)`), each a little out of phase. At 4 and 5 levels the threads visibly tighten and
the beads crowd, so it looks about to burst.

**Necrosis (Mortem).** Rot that spreads, sized by the banked debt. Dark blotches on the torso and flanks, one for the
state and one more for each 1.5 of `stored` (that is the depth scale the code already uses,
`SchoolStateRules.depth`). Each blotch has a soft dark edge, a wet darker centre, and one or two thin threads of
mycelium creeping outward. A blotch grows in from its centre when debt is added. No ribbons standing off the body.

**Lodestone (Ferric).** Iron pulled out through the skin. A cluster of short iron filings bristling from each
shoulder and along the spine, drawn in the solid pass on the iron buffer as now. The filings lean together along a
field line, and twitch toward the nearest owned Iron Pillar if one is close (`EntityIronPillar`), otherwise they
settle downward. Dark hematic iron with a pale edge highlight. No bronze.

**Searing (Flammeus).** A body that is burning, not a cloud near one. Start from the skin: a band of glowing cracks
round the lower body on the `MOLTEN` or `FLAME` material, with low flame tongues rising out of the cracks. One tongue
per second of burn left (1 to 4, `SchoolStateRules.depth` for Searing), so the fire visibly dies down as the state
runs out. The cracks are the shape; the tongues are the motion. It must still read with particles off.

**Rime (Congeatio).** Keep the design: frozen cruor crusting the body in bands from the shins up, the newest band
growing in. Fix the density: fewer, larger facets, sized so a clot's surface detail is about a sixteenth of a block.
Five clots per band is too many small ones on a small mob; scale the count with the body's girth. Keep bands for up to
five levels within 90% of the body height (`Math.min(.3, .9 / levels)` spacing is already there).

**Disrupted (Ductilis).** Half a second, so it can be sharp. A cage of nerve-lightning snapping shut round the head:
three or four jagged arcs from crown to jaw on the `DUCTILIS` material, bright for the first 3 ticks and gone by 10.
A creature that cannot be Disrupted (a boss) never has the state, so no special case is needed.

**Illuminated (Lux).** A round crown of light, not a square. Either enough ring segments that it reads as a circle
(sixteen or more), or better, a corona: a thin bright ring with short rays of uneven length standing up from it,
turning slowly. Add a faint rim of light down the body's lit side so the whole creature reads as picked out.
The vanilla outline comes from `MixinSchoolAwareness.hemomancy$exposedOutline`. It also does a job: it shows an
exposed creature through its concealment. Do not remove that hook without the owner saying so. You may make the
mod's own drawing strong enough that the outline is no longer the main cue, and you may tint the outline a warm
pale gold if that can be done without changing who can see it. Report what you chose.

**Obscured (Tenebris).** The creature should look hard to see. A band of shadow across the eyes and brow, built from
soft `UMBRA_WISP` puffs (shape 14) that drift and thin, with a few wisps trailing down over the shoulders. The head
should look dimmed and smudged, with no hard edges and nothing that reads as a cut. Slashes are an attack shape;
this is a blindfold of smoke.

**Veiled (Tenebris, on the caster).** The same smoke, thinner and over the whole silhouette, so the caster looks
half-dissolved. It must stay faint: Veiled is concealment, and a loud visual would give the caster away.

## How to build it

1. Read `SchoolStateVisuals.java`, `ManipulationVisualRenderer.java` near the `collect` call, `HematicRiposteGeometry.java`
   and `docs/MANIPULATION_VISUALS.md`.
2. Put the numbers in a pure class with no Minecraft types, `client/render/world/SchoolStateVisualRules.java`: counts by
   level, zone heights as fractions of the body, arrival and leaving curves, sizes as fractions of width. Cover it with
   a JVM test beside it under `src/test/java/.../client/render/world/`.
3. Give each state its own small package-private drawing method or class in `client/render/world/`. Keep
   `SchoolStateVisuals.collect` as the one entry point and the one loop over entities. Do not add a second
   `RenderLevelStageEvent` subscriber (`HudAndWorldDrawingGuardrailTest`).
4. Reuse the primitives already there: `LuxUmbraGeometry.ribbonPath`, `card`, `stream`; `VisceralMesh.drop` and
   `plate`; `ThermalGeometry.fire` and `clot`; `FerricDuctilisGeometry.ribbon` and `plate`. Add a primitive only when
   none of these can make the shape.
5. Anything you delete goes into the untracked `removed_assets/<date>-<name>/` folder, not into the bin.
6. Update the docs listed below.
7. Do not commit. The owner commits when he asks.

## How to see what you made

There is a review client that stands five mobs on a stone floor with states on them and takes stills.

- Scene: `src/gameTest/java/com/vincenthuto/hemomancy/gametest/SchoolStateIconClientReview.java`
- Row: `schoolStateIconReviewClient` in `gradle/review-clients.gradle`
- Run it from the project root:

```powershell
./gradlew.bat runSchoolStateIconReviewClient
```

- When a line containing `"kind":"startup"` appears in `build/school-state-icon-review/operator/journal.jsonl`, drop
  one file into `build/school-state-icon-review/operator/inbox/` containing exactly:

```json
{"op":"create","name":"StateIconReview","seed":"1"}
```

- It writes stills to `build/school-state-icon-review/screenshots/`, logs `SCHOOL_STATE_ICON_REVIEW captured 3` and
  closes.
- Before a rerun, delete `build/school-state-icon-review/saves/StateIconReview` and the old `operator/journal.jsonl`,
  or the scene's mobs pile up on top of the last run's.

Extend that scene for this job. Add stills that show:

- each state alone on a cow, close;
- Pressure at 1, 3 and 5 side by side, and Rime at 1, 3 and 5;
- Necrosis at debt 0, 3 and 6 (set `SchoolStates.data(mob).get(SchoolState.NECROSIS).stored` on the server);
- every state that can stand together on one creature;
- a small creature (chicken) and a large one (iron golem; it is bloodless, so it takes no Pressure);
- the scene once with particles set to Minimal.

Lessons already paid for in that scene, keep them:

- Give the scene a floor. A camera hanging in the air falls out of its shot.
- Wait on what the client can see, not on a tick count. A fresh world's server runs far behind the client.
- Only one Gradle process at a time. A test run and a client launch together corrupt each other's build.
- A review row's user name is 16 characters or fewer.

Look at every still yourself before you report. Judge each state against the owner's verdict in the table at the top.

## Checks to run

```powershell
./gradlew.bat test
```

```powershell
./gradlew.bat runGameTestServer
```

These failures exist before your change. They are not yours and you should not chase them:

- Unit: `EasingCopyGuardrailTest`, `EnglishLiteralAllowListTest` (both name a Naeglerophaeon model file),
  `CircusTextureUvTest`.
- GameTest (required): `circussuccessionrunnercompletesatdegreefour`, `everydialogueroutekeepsitsoutcome`,
  `everycardinalritesurvivesjsonandnbtroundtrips`, `ninepomespreventpuppeteertrialbeforemanifestation`.

Any other failure is yours. In particular `EasingCopyGuardrailTest` must not gain a new entry from your files.

A shader edit, if you make one, is proved only by a client launch. Offline validators miss driver errors.

## Docs to update when it is built

- `wiki/School-Combat.md`: a short paragraph on what each state looks like.
- `docs/HEMOMANCY_REFERENCE.md`: the same, where the school states are described.
- `docs/MANIPULATIONS_AND_CASTING.md`: a line under "Visuals and particles" in "Rulings that bind" recording the
  owner's verdict of 2026-11-24, and an entry under "Calls made without the user" for every design choice you made.
- `docs/OPEN_QUESTIONS.md`, section 4: one play-and-tune row for the new visuals. Do not start another list anywhere.

## Do not touch

- `common/damage/*`: the rules, the caps, the reactions, the switch reward. All of it was built on 2026-11-24 and is
  uncommitted in the working tree. Do not revert or reformat it.
- `SchoolStateIcons` and `SchoolStateIconLayout`: the icon row over the head. The owner approved it as built.
- `textures/mob_effect/*.png`: the icon row draws them.
- The states' gameplay, durations and sync.

## Done means

- All eight states, and Veiled, are redrawn on the one grammar: a mark on the body, a count, an arrival, a leaving.
- Each of the owner's six complaints is answered, and you can say how for each.
- Pressure and Rime show 1 to 5; Necrosis shows its debt; Searing shows its time left.
- Every state reads on a chicken, a cow and an iron golem, and with particles at Minimal.
- No new guardrail failures, and the baseline failures above are unchanged.
- The review stills exist, you have looked at them, and your report lists each state with one sentence on what
  changed and anything you are not sure the owner will like.
- Nothing is committed.
