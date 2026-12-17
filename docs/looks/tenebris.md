# Tenebris look brief

Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`, written 2026-12-07 from the approved design
(`docs/superpowers/specs/2026-12-07-manipulation-looks-design.md`), its appendix, the survey
(`.superpowers/sdd/2026-12-07-manipulation-visuals/school-tenebris.md`, `check-tenebris.md`) and a fresh read of the
code. This brief is the instruction every Tenebris builder follows and the yardstick the Tenebris reviewer judges by.
Where it and the appendix disagree, this brief holds (section 6 says why). Paths are under
`src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/main/resources`, `docs/` or `build/`. Line
numbers are from the tree of 2026-12-07, before the groundwork.

## 1. Identity

**Tenebris is ink and shade.** (owner, 2026-12-07)

Tenebris is the phlegmatic humor, cold and wet (`docs/LORE_REFERENCE.md` 4.2). Its Temper "thins the blood into liquid
darkness with torn, smoky edges", and its Morphling strain is the Ink Cap, the mushroom that digests itself into ink.
So the blood turns to wet ink: it drops, blots, bleeds into a surface in feathered threads, runs and drips, hangs as a
thin wet sheet, and curls like ink let into water. The light it takes "hangs as a field of dark". It has weight and a
wet shine. It is never empty.

**It must not read as:**
- a void hole: a black disc, a portal, a lens of nothing, a black ball, a "well" drawn as a hole in the ground;
- black smoke: soft grey-black puffs, golden-angle wisp clouds, fog standing for the effect;
- violet hairlines: thin violet-cored lines as the only contrast;
- Lux light: white or pale-gold edges, halos or rims (the Gloam lash and the Eclipse dome today);
- red blood where the mechanic is not blood (the Eclipse flash's red pool today);
- a wire cage: thin ribs or rings standing for a dome or a veil;
- Mortem: no mauve residue (`0x80475E`), no mold, no rot;
- Congeatio: no blue-white frost on the sheen; the sheen is lilac-grey and only ever on an ink body.

**The bar** is the ground-blood waking of 2026-12-07 (`docs/GROUND_BLOOD.md`, "The Tenebris ladder"):
`client/render/world/ShadePoolGeometry.java` (ink blooming in wet paper, threads ending in blots, curls lifting),
`ShadeFieldGeometry.java` (fronds that curl at their ends, a ragged edge, a blindfold knotted behind the head) and
`EyeShadowGeometry.java` (ink fingers closed over the eyes, ink running down the face). Read all three before building.
They read as Tenebris because of shape and layering, not tint. Every look below must reach that bar and must still not
look like them: the waking owns the low field of shade with fronds, the shaded pool with curls, the blindfold band and
the clinging shadow with fingers.

**The rule for everything below:** at 16 blocks a Tenebris look reads as a dark wet shape with a feathered edge, a violet
bleed at its fringe and a lilac-grey wet sheen on its body. By day the dark body carries it on a pale floor; by night
the sheen and the bleed carry it.

## 2. Staging for stills

The looks review client (`looksReviewClient -PlooksOnly=tenebris`, Task G2) stages every Tenebris shot this way.

- **Time and light.** Day at 6000 (noon, clear). Night at 18000 (midnight, clear). `gamerule doDaylightCycle false`,
  `weather clear`. No torches or lanterns in frame; the sky is open above the pad.
- **Floor.** A 32 by 32 pad of white concrete, pale as the school needs: dark looks are shot on a pale floor. One strip
  of polished deepslate three blocks wide crosses every cast line from 4 to 7 blocks out from the caster, so each still
  also shows the look on dark ground (the shade step's weakness today).
- **Shade where the mechanic needs it.** Umbral Step, Umbral Reversal, the shade step, the slip and Gloam's ambush need
  dark. Daylight cannot give it, so the scene lays a turned Tenebris pool (the ground-blood `TURN` step, which counts as
  shade through `TenebrisShade.synthetic`) under the landing or under the caster 40 ticks before the shot. Its waking look
  will show; that is accepted. Never use a Black Veil or a hung field as staging in a shot that is not that look's own.
- **Bodies.** Zombies, adult, NoAI, silent, persistent, facing the caster. Line looks: three bodies at 4, 6 and 8 blocks
  along the cast line, offset 1 block left, 0, 1 block right. Area looks (Black Veil, Eclipse Well, the dome, the flash,
  the hung field): four bodies at half the radius and at the edge, two each. The slip: one zombie with AI on that strikes
  the caster from the front left (a real melee hit). Umbral Rend and the seam: the three line bodies are Obscured by the
  scene (`SchoolStates.apply(..., SchoolState.OBSCURED, 200)`) before the cast. Eye looks: bodies face the camera.
- **The caster.** A player in plain clothes (no armour) with the Living Staff, the Cradle Temper set to Tenebris for
  moveset shots, the memory learned and selected for R shots.
- **Cameras.** First person from the caster's eye, crosshair on the middle body. Third person from a fixed observer
  on a circle round the look's middle, 45 degrees off the cast line, at 8 blocks (eye height 2.0) and at 16 blocks (eye
  height 3.5), pitched at the look's middle. Every look is shot at both distances, day and night, in both views.
- **Moments.** Each section names the moments to capture. File names follow the plan:
  `build/looks-review-client/screenshots/tenebris/<id>-<moment>-<1p|3p>-<day|night>-<8|16>.png`.
- **Another player's view.** Task F1 captures, from a second client, the looks other clients rebuild from cues: the Gloam
  lash (tap, whip, crack), the slip, the shade step, the dome and its flash, the Rend's seam, and the Reversal.
- **Budget.** Section 3 gives the quad ceiling. The reviewer counts quads at each look's peak.

## 3. Materials

### Today

- **Material.** `LuxUmbraBatch.Material.UMBRA` (`client/render/world/LuxUmbraBatch.java:11`), drawn in the sorted
  manipulation batch.
- **Render type.** `LuxUmbraRenderTypes.UMBRA` (`LuxUmbraRenderTypes.java:13`), built once through
  `SchoolRenderTypes.create` with the shared Lux and Umbra `Clock`, shader `ShaderInit.MANIPULATION_UMBRA`, vertex format
  `POSITION_TEX_COLOR`, translucent alpha blend, no lightmap. It is unlit: an ink body is as dark at night as by day.
- **Shader files.** `src/main/resources/assets/hemomancy/shaders/core/world/manipulation_umbra.json`, `.vsh`, `.fsh`.
  The fragment shader imports `noise/value_hash.glsl` and `noise/flow_noise.glsl` and has its own four-octave `flow`.
  Colour runs from near-black `(0.008, 0.009, 0.014)` to a dim highlight `(0.095, 0.083, 0.11)`, then is multiplied by
  the vertex colour (a tint can only darken), alpha capped at 0.94. The only bright colour is `SLASH`'s violet core
  `(0.68, 0.32, 1.0)`, that is `#AD52FF`.
- **Shape ids the Umbra shader reads today** (`manipulation_umbra.fsh:36` to `71`; constants in
  `LuxUmbraGeometry.java:16` and `:21`):

  | id | name | what it draws on Umbra |
  | --- | --- | --- |
  | 0 | `RIBBON` | an ink line in a soft smoke halo |
  | 2 | `POOL` | a turning liquid disc (the "void" every old look uses) |
  | 7 | `SLASH` | the ink line with a violet core |
  | 14 | `UMBRA_WISP` | a round puff that thins at its edge |
  | 15 | `UMBRA_FOCUS` | a dense dark core in a violet-lit rim |
  | any other (1 `WISP`, 3, 4 `FOCUS`, 5, 6, 8 to 13) | | soft smoke lobes (the `else` branch) |

- **Textured material.** `ManipulationMaterials.TENEBRIS` (`textures/effect/manipulation/tenebris.png`), used only by
  the expiry motes.
- **What Tenebris borrows today.** The Lux material for the Gloam lash's halo and seam (`StrandRenderer.java:303` to
  `314`), the Gloam crack (`:900` to `911`) and the dome's rims (`:540` to `549`); the Animus material for the flash's pool
  (`:940`); `RenderTypeInit.RITE_BOUNDARY_CORE` for Black Veil's grey ring (`BlackVeilRenderer.java:74` to `93`); HutosLib
  tendril geometry drawn as Umbra `RIBBON`s through `LuxUmbraEffects`/`LuxUmbraFlow` (`voidConfig`, `voidSurfaceConfig`,
  `sutureConfig`); `HemoParticleData.darkGlow` particles (Eclipse Snuff); the umbra mist (`LuxUmbraEffects.mist`).
- **Other users of the Umbra shader** (why it is add-only): Velorum's telegraphs and rime (`VelorumTelegraphPass`,
  `VelorumRimeGeometry`), the Saint gift (`CanonGiftDraw`), `TelegraphCanvas`, the Obscured and Veiled marks
  (`SchoolStateMarks`), Deadly Gaze (`DeadlyGazeGeometry`), the paroxysm surge, the cast impact, the outpouring's mist, and
  the waking. None of them may change.

### New shapes (add-only)

Shapes 16 to 23 are added to `manipulation_umbra.fsh` as new `else if` branches before the final `else`. No existing
branch changes, so ids 0, 2, 7, 14, 15 and the smoke fallback draw exactly as before. Before adding them the builder
greps every Umbra caller for a shape literal of 16 or more (none exists on 2026-12-07); such a caller would change look.
The new branches use only constructs the school shaders already use (`flow`, `noise`, `smoothstep`, `exp`, `mix`,
`length`, `abs`); no new GLSL feature. A client launch proves the shader compiles (glslang misses NVIDIA errors).
Constants go beside `UMBRA_WISP` in the Tenebris looks package (or `LuxUmbraGeometry`, as Task G1 decides).

| id | name | what it draws |
| --- | --- | --- |
| 16 | `INK_STROKE` | A wet ink stroke along U: an opaque core whose edges feather into capillary fingers (noise, reaching about a third of the half width), a thin sheen line down one side and the bleed violet only in the outermost feather; ends taper like `RIBBON`. Cut lips, lash bodies, threads that must read at 16 blocks. |
| 17 | `INK_BLOT` | A flat round blot: opaque body, edge feathered into fingers, the rim darker than the middle as ink pools when it dries, a small sheen crescent off centre. No turning, no hole, no rim light. Replaces `POOL` used as a "void". |
| 18 | `INK_WASH` | A partly clear stain (alpha at most 0.45) that feathers to nothing, fibrous at its edge like ink in paper, the bleed violet tinting the outer fringe. Floor shade, the inside of fields and veils. Replaces `UMBRA_WISP` laid flat. |
| 19 | `BLEED_THREAD` | A thread whose ink core fills about a quarter of the width inside a feathered bleed-violet halo filling the rest. The halo carries the colour, so it reads at 16 blocks where `SLASH`'s hairline does not. Replaces `SLASH` as "the violet thread". |
| 20 | `INK_DROP` | A teardrop silhouette (round at low V, pointed at high V), opaque ink with one sheen dot. Drops, beads, spatter, a knot running down a thread. Replaces `FOCUS` and `UMBRA_FOCUS` cards used as drops. |
| 21 | `INK_SHEET` | A thin wet sheet: partly clear (0.2 to 0.5), streaks running along U as ink slides down it, a feathered top edge, a heavier hem near V = 1 with the sheen along the hem. Veils, shrouds, the dome's skin, curtains. |
| 22 | `INK_PLUME` | Ink curling in water: a dense root at U = 0 that breaks into feathered curls and thins to a clear wash by U = 1. The replacement for every rising "smoke" card. |
| 23 | `INK_SHEEN` | A soft elongated specular streak in the sheen colour with no dark body, alpha at most 0.6. Laid only on top of an ink body, never alone in the air, so wet ink reads at night. |

New looks draw on 16 to 23. `RIBBON` (0) may stay for thin inner lines and `UMBRA_FOCUS` (15) only for the knot of a
stitched thread. No new look uses `POOL` (2) as a hole, `SLASH` (7) as its only colour, or any smoke-fallback id.

**Readable size.** At 16 blocks a block is about 48 pixels high on a 1080p screen at the default field of view. Anything
that must read at 16 blocks is at least 0.12 block across (about 6 pixels): strokes, threads, lips, hems.

**Budget.** A look stays under about 1,500 quads at its peak (spec, "Calls made after the builder check"). The large
looks (Black Veil, the hung field, the dome, the Eclipse Well) are the ones at risk; each section says where to spend.

## 4. Colour

- **Body:** the shader's ink, `#040509` to `#18151C`. Base vertex tint is white (`0xFFFFFF`).
- **Accent pair (Tenebris's own, in place of the Riposte pair):**
  - **Bleed violet `#8E48E0`:** the iron-gall bleed at an ink edge. Darker and wider than `SLASH`'s `#AD52FF` core; it is
    a feathered fringe, never a hairline on its own.
  - **Wet sheen `#B2AAC6`:** a cold lilac-grey specular shine on wet ink. Only ever on an ink body, thin, on its curve.
    Never a halo, never warm white (Lux), never blue-white (Congeatio).
- The shader multiplies the vertex colour in, so a tint cannot add an accent: both accents live in the new shapes, mixed
  the way `SLASH` mixes its violet. `CORE` (`0xFFD2C4`) and `CLOT` (`0x7A1020`) tints on Umbra draw black; no new look
  uses them on Umbra.
- **Where plain blood may show** (drawn on the plain-blood material, `LuxUmbraBatch.Material.PLAIN` after Task G1, never
  as a tint on Umbra), and only where the mechanic is blood:
  - Gloam Laceration's R cut on a body it wounds: a bead in the cut (it lays `blood_loss`, `GloamLacerationManip.java:59`).
  - Umbral Rend's gaping wounds and the spit from them (it lays `blood_loss`, `UmbralRendManip.java:79` to `80`).
  - The Living Baghnakh's blindside: a line of beads along the rake (the tear wounds).
  - Nowhere else. The Eclipse flash's pool, the Snuff's red stream and every other red go.
- **Secondary Tempers** show only as a minor accent at their moment, never as the body:
  - Blood Eclipse (second Temper Lux): a corona of light round the ink blot for 2 ticks at the instant it covers a body's
    eyes (5.14), at the flash's crown (5.13), and the light's last glow drawn out of a snuffed flame for 2 ticks (5.15).
    Drawn on the Lux material with its `POOL` glow card (the Lux lesson: `LUX_SHELL` draws a hard square). These three
    moments are the only Lux material a Tenebris look may use.
  - Every other secondary (Mortem on Gloam, Void Shroud, Black Veil, Umbral Rend and the claws; Ductilis on Umbral Step;
    Animus on Umbral Reversal) shows nothing.
  - Tenebris as another school's secondary (Deadly Gaze, Glacial Grasp, Thread Ripper, Endless Hour) is that school's
    brief, not this one.
- **The sheen is wet gloss, never metal.** Thin, soft-edged, on a curve, never a hard bright edge or a full rim, so it
  can never read as silver (no silver on Harbinger looks).

## 5. The looks

Each section gives the id and kind; the mechanic's moments in ticks read from the code (class and line); what it looks
like today; what it must become; the classes it replaces; and its round. Class names under
`client/render/world/looks/tenebris/` are this brief's; where Task G1 already named a class, G1's name holds. Every new
look authors its own fray (fray, never pop) and is skipped by `ManipulationMotes` (section 5.19).

**G1's classes (in the tree, registered by `TenebrisLooks`).** These names and bindings hold; a look may split its
drawing into helper classes beside it, but the registered class stays G1's:

| G1 class | registered on | draws (this brief) |
| --- | --- | --- |
| `GloamLacerationLook` | `UMBRA_SLASH` | the R cut (5.3) |
| `VoidShroudLook` | `VEIL_SLIP` | the slip (5.10) |
| `PenumbralDriftLook` | `VEIL` today | moves to `TENEBRIS_LOOK_3` with the drift's wake (5.11); `VEIL` then gets a new class, `VoidShroudCastLook`, for Void Shroud's R cast (5.9) |
| `UmbralStepLook` | `SHADE_STEP`, `TELEPORT`, `UMBRA_ARRIVAL` | the R step's tears (5.6) and the shade step (5.7, the old `ShadeStepGeometry` moved beside it as a helper) |
| `BloodEclipseLook` | `UMBRAL_FIELD`, `UMBRA_MIST` | the dome's floor when attached (5.12) and the hung field when a burst (5.15); `UMBRA_MIST` keeps its old drawing unchanged (the outpouring and the cast accent still send it) |
| `EclipseWellLook` | `WELL`, `WELL_CHARGE` | the charge and the well (5.2) |
| `UmbralRendLook` | `UMBRAL_REND` | the Rend's tear and the seam (5.16, 5.17) |
| `LivingClawsLook` | `TENEBRIS_LOOK_1` | the claws' hits (5.18) |
| `UmbralReversalLook` | `TENEBRIS_LOOK_2` | Umbral Reversal (5.8) |

New classes for the remaining reserved forms: `EclipseWellCollapseLook` (`TENEBRIS_LOOK_4`), `EclipseSnuffLook`
(`TENEBRIS_LOOK_5`), `EclipseConeLook` (`TENEBRIS_LOOK_6`), `EclipseFlashLook` (`TENEBRIS_LOOK_7`), `EclipseDomeLook`
(`TENEBRIS_LOOK_8`), and `BlackVeilCovenantLook` (called from `BlackVeilRenderer`, no form).

### Reserved forms

Task G1 appends `TENEBRIS_LOOK_1` to `TENEBRIS_LOOK_8` to `ManipulationVisuals.Form`. Several Tenebris moments share an
old cue today, which the anti-goals forbid ("a shared burst serving as several manipulations' looks"). They are split by
changing only which form the server sends, with the same positions, radius, ticks and count unless the row says. The
numbering follows G1's registrar (claws on 1, Reversal on 2):

| form | moment | sent from today |
| --- | --- | --- |
| `TENEBRIS_LOOK_1` | the Living Baghnakh's hit and its blindside rakes | `common/item/harbinger/tool/living/LivingBaghnakhItem.java:57`, `LivingClawsCombatEvents.java:94` and `:96` (`UMBRA_SLASH`) |
| `TENEBRIS_LOOK_2` | Umbral Reversal's pull back (one burst, from origin to landing) | `UmbralReversalManip.java:55` and `:56`, `ShadeStepMove.java:293` and `:294` (`TELEPORT` and `UMBRA_ARRIVAL`) |
| `TENEBRIS_LOOK_3` | Penumbral Drift's wake (attached, keyed) | `common/manipulation/tenebris/PenumbralDriftManip.java:28`, `ManipulationVisuals.java:270` (`VEIL`) |
| `TENEBRIS_LOOK_4` | the Eclipse Well's collapse (new cue) | none: today the collapse draws nothing (`ManipulationReactiveEvents.java:571`) |
| `TENEBRIS_LOOK_5` | Eclipse Snuff drawing a light in (one burst per light, from the light to the hand) | `EclipseSnuffSculpting.java:120` to `135` (server particles, `UMBRA_MIST`, a blood-flow stream) |
| `TENEBRIS_LOOK_6` | Blood Eclipse's cone (one burst per struck body, and one for the spray) | `BloodEclipseManip.java:78` (`HemomancyTendrilEffects.bloodEclipse`) and `:102` (accents) |
| `TENEBRIS_LOOK_7` | Blood Eclipse's flash | `EclipseDomeSculpting.java:174` (`STRAND_ACCENT` `ERUPTION`) |
| `TENEBRIS_LOOK_8` | Blood Eclipse's dome shell (keyed to the caster) | `EclipseDomeSculpting.java:155` (`STRAND_ACCENT` `DOME`) |

If Task G1 instead routes `STRAND_ACCENT` accents and the strand dress to a school's registrar by the cue's school code,
the dome and the flash keep their strand cues and `TENEBRIS_LOOK_7` and `TENEBRIS_LOOK_8` stay spare. Every new form maps
to `TENEBRIS` in `ManipulationMaterials.forForm` (G1 has done this). The keyed ones (the drift's wake, the dome's shell)
are attached cues, keyed by their entity already (`packet.entityId() >= 0`); no new form needs the renderer's
position-keyed list.

**Counts the looks read.** Only `UMBRA_SLASH` gets a random roll from the six-argument `ManipulationVisuals.burst`
(`ManipulationVisuals.java:197`); every other form gets count 1 there. A sender that moves to a reserved form and needs
a roll or a flag calls the seven-argument `burst` with its own count (5.3, 5.14, 5.18). That is a cue-only change.

### 5.1 Black Veil Covenant (`black_veil_covenant`, R cast)

**Moments.**
- Release: tick 0, the paid cast (`BlackVeilCovenantManip.java:50` to `52`). Refused while the caster's own veil stands
  (`:34` to `38`). Cooldown 900 ticks (`ManipulationInit.java:894`).
- The veil: a sphere of radius 8 round a point one block above the caster's feet (`BlackVeilCovenantManip.java:25`,
  `BlackVeilCovenantManager.java:99` to `104`). On the floor its edge is about 8 blocks out; its crown 9 blocks up. It
  stands for 600 ticks (`BlackVeilCovenantManip.java:26`).
- Contact at the cast: every living thing but the caster in the box round the caster's block (`AABB` inflated by 8, a
  cube 17 wide, not the sphere; allies included) is Obscured for 25 ticks (`:54` to `58`).
- Hold: every 5 ticks every body the owner may harm inside is Obscured for 25 ticks again
  (`BlackVeilCovenantManager.java:86` to `93`); while the owner stands inside they hold Resistance II, Fire Resistance
  and Weakness (`:46` to `56`). The veil is synthetic dark for every Tenebris reader (`:58` to `67`).
- End: tick 600 it is removed (`:84` to `85`). Today's look fades in over 8 ticks and out over the last 8
  (`BlackVeilRenderer.java:57` to `58`).
- Cue: its own packet, `PacketHandler.sendBlackVeil` (`SpawnBlackVeilPacket`), drawn by `BlackVeilRenderer` from the
  world-effect pass; and eight HutosLib surface tendrils, `HemomancyTendrilEffects.blackVeil` (`:141` to `153`), each 28
  ticks (`voidConfig` lifecycle 5, 10, 13).

**Today.** A flat turning dark disc on the floor, twelve generic smoke cards placed at the golden angle, a grey rite
ring (`0x767181`) at the edge and thin dark tendrils along the ground. A smoke cloud on a borrowed rite ring; the weakest
look in the school (grade C).

**Becomes.**
- **Spread (0 to 12):** a blot of ink drops from the caster's feet and runs out across the floor to the veil's edge,
  wet and fast, eased out. It does not stop clean: about twenty bleed threads run past the rim, each ending in a blot.
  The floor layer is `INK_WASH` (partly clear, so the floor still reads) under a darker `INK_BLOT` heart round the caster.
- **The hem (6 to 20):** at the edge a hanging curtain of thin wet ink (`INK_SHEET`) is drawn up from the floor to
  between knee and head height, its top ragged and broken into separate falls (never an even band), feathered upward
  into nothing, its hem heavy and sheened on the floor. Above the hem it is partly clear (alpha at most 0.4 at eye
  height), so the world reads through it. It is the veil's edge, seen from outside at 16 blocks as a dark hanging hem
  round a stained floor, never a thin ring line. Above head height nothing but a few `INK_PLUME` curls rising and
  thinning: no dome, no ribs, no wall over the view.
- **Hold (20 to 584):** ink slides slowly down the curtain sheets; curls lift off the stain and thin; the bleed threads
  breathe in and out. A slow 40-tick cycle, so it lives without flicker. From inside, in first person, the curtain reads
  as a dark hem at the horizon and the stain under the feet; nothing crosses the crosshair.
- **End (584 to 600):** the curtain sinks into the floor, the threads draw back and the stain thins to clear. Fray,
  never pop.
- It must read unlike the waking field (`ShadeFieldGeometry`: a low bank of puffs with fronds) by its standing curtain,
  and unlike the Eclipse dome (section 5.12: a skin that moves with the caster) by being fixed to the floor with no crown.
- Budget: the curtain is about 32 sheets of 4 segments; the stain about 40 cards; the threads 20 paths of 8. About 900
  quads.

**Replaces.** The body of `BlackVeilRenderer.collect` and `boundaries` (`BlackVeilRenderer.java:44` to `93`): the `POOL`
disc, the twelve `WISP` cards and the `RITE_BOUNDARY_CORE` ring. The packet and `BlackVeilRenderer`'s place in the
world-effect pass stay; its body calls the new `BlackVeilCovenantLook`. The `HemomancyTendrilEffects.blackVeil` call
(`BlackVeilCovenantManip.java:52`) is removed: the bleed threads replace it. The Loom echo's veil (`EchoFx.veil`, a
radius of about 2 and a life of 60) draws the same look, so the look scales its spread, hem and end to the veil's own
radius and life rather than assuming 8 and 600.

**Stills.** Spread at tick 8, hold at tick 200, end at tick 592; inside and outside; with the four area bodies.

**Round.** Pilot.

### 5.2 Eclipse Well (`eclipse_well`, R charged cast, and the Rend family's form at level 3)

**Moments.**
- **Charge, R cast:** held up to 80 ticks (`EclipseWellManip.java:26`). While the key is held the client sends
  `ManipulationChargeVisualPacket`; the server answers with a `WELL_CHARGE` cue at most every 4 ticks, alive 10 ticks,
  `from` the eyes, `to` the aim 8 to 24 blocks out by progress, radius the progress 0 to 1
  (`ManipulationChargeVisualPacket.java:47` to `57`). The renderer recomputes `to` from the view each frame
  (`ManipulationVisualRenderer.java:271` to `292`).
- **Charge, the Rend family's form:** from hold tick 40 to full at 80 (`UmbralRendFamilyRules.java:22` and `:24`), a
  `WELL_CHARGE` cue attached to the caster, radius the well's progress, life 20, count 2, re-sent every 10 ticks
  (`UmbralRendFamilySculpting.java:149` and `:150`, `UmbralRendFamilyRules.java:30`, `:31` and `:36`). The server sends
  `to` = 12 blocks along the aim (`:26`, `wellPoint`), but the renderer overwrites `to` for every `_CHARGE` cue with
  8 to 24 blocks along the view by progress (`ManipulationVisualRenderer.java:271` to `292`), for both charges. Neither
  is where the well lands: the cast lands 12 blocks along the look, clipped (`EclipseWellManip.java:53`).
- **Release:** radius 2 to 7 and life 40 to 200 ticks by charge (`EclipseWellManip.java:49` and `:50`), at the aim 12
  blocks out, clipped to blocks (`:53`). A suture tendril runs from the eyes to the centre for 12 ticks (`:54`,
  `HemomancyTendrilEffects.umbraRelease`, lifecycle 2, 4, 6). The `WELL` cue is sent keyed by its centre
  (`ManipulationReactiveEvents.java:131`) and re-sent every 20 game ticks with the remaining life (`:434`); a re-send
  refreshes the cue and keeps its age (`ManipulationVisualRenderer.java:61` to `73`).
- **Hold:** every 5 ticks each body the owner may harm in the well's box (an `AABB` inflated by the radius, so the
  corners reach past the drawn circle) is pushed toward the centre and Obscured for 25 ticks
  (`ManipulationReactiveEvents.java:418` to `432`). Every 20 ticks from the start, each Obscured body inside is bitten for
  1.5 (`:416` and `:417`, `EclipseWellManip.java:28` and `:30`). The look can time its bites from its own age (20, 40, ...).
- **End:** at its life's end the well is removed (`ManipulationReactiveEvents.java:411` to `414`). A full-charge well
  collapses: every non-boss enemy within 2 blocks of the centre is flung up to 8 blocks on each axis like a chorus fruit
  (`:571` to `581`, `EclipseWellManip.java:32` to `35`), each with Umbral Step's two tears where it left and landed
  (`EclipseWellManip.java:82` and `:83`). With a well standing, the family's accent lapses it at once, collapsing it if
  full, and sends a zero-life `WELL` that retires the cue (`ManipulationReactiveEvents.java:97` to `108`,
  `UmbralRendFamilySculpting.java:170` to `176`). The natural end sends no retire: the cue runs out on its own life. No
  collapse runs while the owner is offline (`:572` and `:573`).

**Today.** The charge is a black ball in a violet ring 1.15 blocks in front of the eyes (`LuxUmbraGeometry.java:169` to
`172`), in the middle of the first-person view. The well is a flat turning black disc with four violet arcs at its rim,
seven puffs and six thin lines drawn inward (`:138` to `168`): a hole in the ground. The collapse draws nothing. The
Perfectus capstone reads weakest of the school after Black Veil.

**Becomes.**
- **Charge:** at the drawing hand a drop of ink swells and drips (`INK_DROP`, a thread of drips falling to the floor
  every 10 ticks), low in the first-person view, never across the crosshair. At the well's site a preview blot spreads
  on the floor (`INK_WASH`, radius growing with progress toward the cast's 2 to 7), with bleed threads creeping inward.
  The site is where the cast will land: the look works it out itself, 12 blocks along the caster's view clipped to
  blocks as the cast does, and does not use the charge cue's `to` (8 to 24 by progress). At full charge the hand's drop beats once a second and
  the preview's rim darkens. The R charge and the family's form draw the same look.
- **Release (0 to 6):** the ink is thrown: a heavy `INK_STROKE` arc from the hand to the centre (replacing the suture
  tendril), landing as a splash of drops. The first `WELL` cue carries `to` = the caster's eyes for this pour; re-sends
  keep `to` = the centre. A re-send replaces the cue's packet (the cue is keyed by its centre), and one can land inside
  the pour's 6 ticks, so the look keeps the pour's origin from the first packet it saw.
- **Hold:** the well is ink soaking into the ground, not a hole. An `INK_BLOT` heart, wet and sheened, inside a wide
  `INK_WASH` stain to the radius; long feathered streaks on the floor running from the rim inward, ragged and kinked,
  as if the stain were drawing itself in (a reverse bloom). They run straight for the heart: never curving into a
  spiral, never a funnel, a vortex or anything standing up. Each body inside has
  two or three ink fingers clutching at its feet from the floor, trailing back toward the centre (the pull). On each bite
  (every 20 ticks) the fingers on Obscured bodies climb to the knees and clench for 5 ticks, and a drop is wrung off.
  At 16 blocks the well reads as a dark wet stain with streaks pulled toward its heart and bodies held at the ankles.
- **End, not full:** in its last 14 ticks the streaks let go, the fingers sink and the stain thins to clear. A lapse
  retires the cue early; the look plays the same unwind over the retiring fade, never a pop.
- **Collapse (`TENEBRIS_LOOK_4`, new cue, burst at the centre, radius the well's, about 16 ticks):** the whole stain
  drains into the heart in 5 ticks, the heart sinks, then a tongue of ink leaps up out of it (2 to 3 blocks, the waking's
  tongue grown) and falls back as a scatter of heavy drops; the flung bodies show Umbral Step's departure and arrival
  (section 5.6). Sent from `collapseEclipseWell` (`ManipulationReactiveEvents.java:571`), which both the natural end and
  the lapse call.
- Budget: streaks about 24 paths of 10; stain 30 cards; fingers 3 per body. About 1,100 quads with six bodies.

**Replaces.** `LuxUmbraGeometry` cases `WELL` and `WELL_CHARGE` (`:138` to `172`); the `umbraRelease` call
(`EclipseWellManip.java:54`). G1's `EclipseWellLook` (charge, well) and the new `EclipseWellCollapseLook`. Vesper's
`eclipse_well` variant (`VesperManipulationCoverage.java:139`, a `PULL`: one `WELL` burst at the player's middle, `to`
his eyes, radius 1.5, life 18, `VesperManipulationCaster.java:67` to `72`) gets the new look unchanged, so the well look
must also read as a short pull at radius 1.5 with no charge, no pour and no bites. The Loom echo's well (radius about
2.2, life 60, after a 30-tick `WELL_CHARGE`) likewise.

**Stills.** Charge at 40 and 80 (R) and at family hold 60; release at tick 3; hold at tick 30 with a bite at 40; the
collapse at tick 6.

**Round.** Pilot.

### 5.3 Gloam Laceration, R: the cut (`gloam_laceration`, R cast)

**Moments.**
- Release: tick 0 (`GloamLacerationManip.java:43`). The nearest body in a 0.72 dot cone within 7 blocks
  (`:30` to `31`, `:72` to `86`). Ambush in dark or Veiled (`:51` and `:52`): damage 3.5, plus 2.5 in ambush (`:33` and
  `:34`); on a harm, `blood_loss` for 140 ticks (`:59`). Cooldown 35 (`ManipulationInit.java:875`).
- Cue: one `UMBRA_SLASH` burst at the body's chest (or 2.8 blocks ahead on a miss), radius 1.0 or 1.18 in ambush, life
  18 ticks (`:88` to `95`), its count a random roll of 0 to 359 degrees (`ManipulationVisuals.java:197`). The cue does
  not say whether the cut wounded: it is sent hit or miss, and a miss is told apart only by where it sits.
- Two school-state bursts send the same form: the Obscured payoff (`common/damage/SchoolCombatEvents.java:256` and
  `:259`, at the body's feet, radius 1, life 16) and the Tenebris school reaction (`SchoolReactions.java:75`, `:76` and
  `:101`, at the body's middle, radius the reaction's, life 16). Both send `to` = `from`; every Gloam sender sends `to`
  one block along its aim. The spec restyles a school-state payoff to its identity, so they keep `UMBRA_SLASH` and the
  look draws them as its own variant (below).
- Today's timeline (`LuxUmbraGeometry.java:194` to `223`): three strokes across the body, the second 0.65 ticks behind
  the first and the third 1.3 behind; each draws across in 3 ticks (done at 3, 3.65, 4.3); each flashes a cross-tick and
  a puff for 4 ticks after it lands.

**Today.** Three hairline violet strokes and a faint puff; almost gone in daylight, and gone at 16 blocks. It is also
every claws hit today (section 5.15).

**Becomes.**
- **The tear (0 to 4.3):** three cuts, as now, staggered as now, but each a wet ink cut with a lip on each side
  (`INK_STROKE`, at least 0.14 block across at radius 1) and a bleed-violet fringe down its middle (`BLEED_THREAD`). The
  cut leaves the body's far side at its end (follow-through 0.3 block beyond the body).
- **The land (each cut, 0 to 4 ticks after it lands):** ink spatters along the stroke's direction (five to seven
  `INK_DROP`s thrown and falling), and on a body that was wounded a bead of plain blood wells in the middle of the cut
  (plain-blood material, small, from tick 5). For this the sender passes its own count through the seven-argument
  `burst`: the roll (0 to 359) plus 360 when the cut laid `blood_loss` (`GloamLacerationManip.java:57` to `59`); the
  look draws the bead only on a count of 360 or more. Every other `UMBRA_SLASH` sender (entity casts, Drudges, Vesper, the
  Loom echo) sends under 360 and gets no bead.
- **Hang and run (5 to 14):** the lower lip of each cut sags and runs: short drips sliding down from it, one drop falling
  from each by tick 12. The sheen lies along each upper lip.
- **Fray (14 to 18):** the lips widen, thin and curl off as `INK_PLUME`s.
- **Ambush (radius 1.18):** heavier lips and a splash of ink thrown behind the body on the cut's line. Still three cuts.
- **The payoff and the reaction (`to` = `from`):** the shade on the body torn open: the three cuts drawn upright from
  the cue's point (rising from the feet for the payoff, so they cross the legs and body and do not lie on the floor),
  facing the camera, with the spatter and the fray and no plain-blood bead (no `blood_loss` is laid). It must read as
  the Obscured being spent, not as a Gloam cast.
- At 16 blocks it reads as three dark wet slashes across the body with a violet seam in each and ink running off them.

**Replaces.** `LuxUmbraGeometry` case `UMBRA_SLASH` (`:194` to `223`). G1's `GloamLacerationLook`. Until wave 1 moves the
claws to `TENEBRIS_LOOK_1`, their hits draw this new cut.

**Stills.** Tick 2, tick 5, tick 10; a miss and an ambush hit.

**Round.** Pilot.

### 5.4 Gloam Laceration, heavy: the whip's crack (`gloam_laceration`, moveset heavy)

**Moments.**
- The crack: a `STRAND_ACCENT` `CRACK` burst at the tip where the whip reverses or a stroke ends, life 14 ticks
  (`verb/strand/StrandService.java:384` and `:385`, `:772` to `779`); its radius grows with the charge and with each crack
  in a row. The third tap of a chain also cracks, radius 0.8 (`StrandService.java:653`, `LashStyle.CHAIN_WINDOW` 25).
- The shared crack draws first, on the school's material: a flash of two cards, a ring snapping out, seven spurs
  (`StrandRenderer.java:871` to `886`); then the Tenebris branch adds a Lux-material halo, a Lux ring and five cuts edged
  in Lux (`:900` to `911`).

**Today.** A flare of pale cuts and a white ring: a dark tear edged in Lux white. Wrong school colour, and the shared
base on Umbra is smoke.

**Becomes.**
- **Burst (0 to 3):** at the tip a blot of ink is flung open (`INK_BLOT` facing the camera, overshooting), with five cuts
  thrown wide along the stroke as `INK_STROKE`s with bleed-violet seams, each ending in a drop.
- **Throw (3 to 9):** the drops fly on and fall in a short arc; the cuts hang and sag.
- **Fray (9 to 14):** the cuts curl off as plumes; the blot thins.
- No flash card, no ring, no Lux material. Tenebris owns the whole crack: the shared base is not drawn for this school.
- At 16 blocks a crack reads as a dark splash with ink thrown along the stroke.

**Replaces.** The Tenebris branch of `StrandRenderer.crack` (`:900` to `911`) and, for Tenebris, the shared base above
it. New class `GloamCrackLook`. If Task G1 gives strands no school entry point, the Tenebris branches in
`StrandRenderer.crack` and `dress` (5.5) become one-line calls into the Tenebris looks package; that edit is the builder's
and is the one Tenebris edit outside the school's own files besides the senders.

**Stills.** A charged whip's first crack at tick 2 and tick 8; a tap chain's finisher crack.

**Round.** Pilot. The spec's pilot names "Gloam Laceration's cut"; the R cut (5.3) and the whip's crack (5.4) are both
that cut, so both are in the pilot. The lash body and the tap follow in wave 1.

### 5.5 Gloam Laceration, light and heavy: the lash, its charge and the tap (`gloam_laceration`, moveset light and heavy)

**Moments.**
- The lash: `Sculptings.gloamLacerationLash` (`verb/Sculptings.java:258` to `263`): a three-tailed rope, hidden from
  others (they see it at 40%, `StrandRenderer.java:111` and `:249`), dark-aware, pierce 0.6, ambush 1.75.
- Charge: an orb gathers in the hand over 30 ticks (`LashProfile` `chargeTicks` 30, `Sculptings.java:259`); the orb
  (`StrandRenderer.java:143` to `175`) draws on the Umbra material, where its `WISP` and `FOCUS` cards are smoke lobes.
- Throw: 4 ticks across its arc (`LashTuning.DEFAULT`, `LashTuning.java:32`). A lash at rest 6 ticks starts to fade,
  dissolving over 30; a revived lash regrows over 4.
- The tap (the light): a `STRAND_ACCENT` `TAP` burst from the palm to the end, life 11 ticks (`StrandService.java:652`,
  `:776`); tap cooldown 6 ticks (`Sculptings.java:259`); chain window 25, every third tap a finisher crack (5.4). The tap
  runs out over the first 40% of its life, cracks where it lands, and draws back from 60% (`StrandRenderer.java:676` to
  `730`).
- The body's dress (`StrandRenderer.java:303` to `314`): a wide Lux halo (`WISP`, 3x the body), a Lux ribbon (2.1x),
  three Umbra layers (a 3.2x smoke `WISP` and two 1.8x ribbons) and a Lux seam down the middle (0.7x the core) that
  brightens with speed; a Tenebris cut does not taper like the other lashes but widens toward the tip, to about twice
  its width at the hand (`:209` and `:210`).

**Today.** A dark three-tailed cut lying on a pale halo with a white seam: it reads as Lux on a dark floor and barely
shows in third person on a pale one. The charge is a ball of smoke.

**Becomes.**
- **The body:** a wet ink rope (`INK_STROKE`, the current widths) with feathered edges, the bleed violet in its fringe
  and the sheen line down its upper side that brightens with the tip's speed (the "hot" value now drives the sheen, not
  a Lux seam). No Lux material, no halo. The three tails end in drops that swing and fling a spatter when the tails part.
- **The charge:** a drop of ink in the palm, swelling with the charge, its surface running; three or four ink beads
  circle it on tilted paths, dragging short threads (the shape of today's orb, in ink). Full: it beats once a second and
  drips.
- **The tap:** the same rope, coiled out and back as now; where it lands, a short cut and a small spatter (not a crack,
  except on the finisher).
- Others see it at 40% as now (a style on the registration, kept); at 40% it must still read as ink, which the sheen and
  bleed carry.

**Replaces.** The Tenebris branch of `StrandRenderer.dress` (`:303` to `314`) and, for Tenebris, the orb's cards. New class
`GloamLashLook`. See 5.4 for the strand hook.

**Stills.** The orb at 15 and 30 ticks of charge; the whip mid-throw; a tap at its landing; the onlooker's 40% view
(Task F1).

**Round.** Wave 1.

### 5.6 Umbral Step, R (`umbral_step`, R cast), and every tear it lends

**Moments.**
- Release: tick 0 (`UmbralStepManip.java:85`). A landing up to 24 blocks along the look, dark enough or any with full
  Phantasmal Bloodlust (`:60` to `73`). The caster moves the same tick (`:102`). Cooldown 40.
- Cues: `TELEPORT` at the origin, life 18; `UMBRA_ARRIVAL` at the landing, life 22 (`:93` and `:94`); two accents (`:95`,
  `:109`).
- Today's timeline (`UmbralTearGeometry.java:25` to `47`, `:103`): departure opens 0 to 3, the body drained 2 to 10,
  sealed 9 to 14 with a flash at 11 to 15; arrival opens 0 to 4, the body poured out 3 to 12, closed 12 to 16 with a flash
  at 13 to 17.
- The same two cues are sent by the Eclipse Well's scatter (`EclipseWellManip.java:82` and `:83`) and
  `EntityCasts.umbralStep` (`EntityCasts.java:479` and `:481`). Vesper's step (`VesperManipulationCoverage.java:96`, a
  `BLINK`) sends only one: an `UMBRA_ARRIVAL` burst `from` where he stood `to` where he lands, radius 1.2, life 16
  (`VesperManipulationCaster.java:79` to `83`). Umbral Reversal stops sending them (5.8).

**Today.** An upright black lens with violet lips: a portal standing in the air. The class names its core `VOID`.

**Becomes.**
- **Departure (0 to 18):** the body pours down into its own shadow. Ink runs down the body from the head as a wet sheet
  (`INK_SHEET` wrapped round the body's column, 0 to 6), the body's outline sinks into an `INK_BLOT` on the floor (2 to
  10), the blot gulps once (a spatter of drops thrown up at 10) and thins (12 to 18). Nothing stands in the air after
  tick 10.
- **Arrival (0 to 22):** a blot spreads at the landing (0 to 4), ink wells up out of it into the body's column (3 to
  12), the sheet slides off the body from the head down and drips back into the blot (12 to 18), the blot thins (18 to
  22).
- Vertical and still: it must read unlike the shade step (a run along the ground, 5.7) and unlike the Reversal (a pull
  between two points, 5.8). No lens, no portal, no violet lips.

**Replaces.** `UmbralTearGeometry` as the cue's drawing. G1's `UmbralStepLook`, registered for `TELEPORT` and
`UMBRA_ARRIVAL`. `UmbralTearGeometry` itself is not deleted or moved: Velorum's telegraph pass draws his arrival with it
directly (`VelorumTelegraphPass.java:2043` to `2054`), and Saint fights are out of scope, so its body and its `HEIGHT`
and `ARRIVE_TICKS` stay exactly as they are; only the `ManipulationVisualRenderer` and `ManipulationMotes` calls go. Vesper's
single arrival (`from` his origin, life 16) draws the arrival at `to` and a short departure blot at `from`, scaled to its
life.

**Stills.** Departure at 4 and 10; arrival at 6 and 14; on the deepslate strip and on concrete.

**Round.** Wave 1.

### 5.7 Umbral Step, move: the shade step (`umbral_step`, moveset move)

**Moments.**
- Press: `ShadeStepMove` blinks the caster 2 to 8 blocks along the look (5 along a strafe) to a dark landing, behind
  the first body on the line when there is room (`ShadeStepRules.java:14` to `24`); bodies the line crosses are Obscured
  40 ticks, at most three (`:38`, `:39`); cooldown 24 (`:35`).
- Cue: one `SHADE_STEP` burst from origin to landing, life 14, count a side and a crossed flag (`ShadeStepMove.java:260`
  and `:261`, `ShadeStepRules.java:175` to `185`).
- Timeline (`ShadeStepRules.java:57` to `62`): sink 0 to 3, the run's head 1 to 5 and its tail 2 ticks behind, rise 3
  to 7, fray 7 to 14. In first person the run draws only beyond 3 blocks.

**Today.** A low dark smear on the floor and a small dark spot at the landing: right idea, small and dark, lost on dark
floors and at 16 blocks. The pools are `POOL` "voids".

**Becomes.** Keep the stage-3 structure and timing (the owner accepted the moveset as built); bring it to the bar.
- The run is one broad `INK_STROKE` lying on the floor (half width 0.5 as now, the bulge at its head 0.45), its fringe
  bleeding violet and its spine sheened, so it reads on deepslate and at night.
- The origin and landing pools are `INK_BLOT`s, the landing's at least 1.2 blocks across with a splash of drops as the
  head arrives (tick 5).
- The rise draws two ink sheets climbing the legs (`INK_SHEET`), not smoke.
- The split round a passed body keeps its cut, as a `BLEED_THREAD` across that body's shade.
- The fray is `INK_PLUME`, not wisps.

**Replaces.** The shapes inside `ShadeStepGeometry` (`VOID`, `UMBRA_WISP`, `UMBRA_FOCUS`); the class moves to
`looks/tenebris/` as a helper of G1's `UmbralStepLook` (which holds `SHADE_STEP`), its timeline unchanged.

**Stills.** Tick 3 and tick 6; across the deepslate strip; through a body (crossed flag set).

**Round.** Wave 1.

### 5.8 Umbral Reversal (`umbral_reversal`, R cast, the shade step's back press, Vesper's swap)

**Moments.**
- R cast, tick 0 (`UmbralReversalManip.java:37`): a dark landing 8 to 2 blocks straight back along the flat look
  (`:64` to `79`); every body the caster may harm in the box 4 blocks round the origin's block is Obscured 80 ticks
  (`:50` to `52`); then the caster moves (`:57`). Cooldown 100.
- Back press of the movement key (`ShadeStepMove.java:273` to `300`): the same, when Reversal is known, ready and a foe
  is within 4 blocks (`ShadeStepRules.java:48`, `:53`); its own search (8 to 2 back) and its Obscured 80.
- Cues today: Umbral Step's `TELEPORT` (18) at the origin and `UMBRA_ARRIVAL` (22) at the landing (`UmbralReversalManip.java:55`
  and `:56`, `ShadeStepMove.java:293` and `:294`). Vesper's variant (`VesperManipulationCoverage.java:116`, a `SWAP`)
  draws `UMBRA_SLASH` instead: one burst `from` his spot `to` the player's, radius 1.2, life 16, and the two trade places
  (`VesperManipulationCaster.java:84` to `90`).

**Today.** Umbral Step's portal, played twice; nothing joins the two ends; Vesper's is a slash.

**Becomes (`TENEBRIS_LOOK_2`, one burst `from` the origin `to` the landing, radius 4, life about 18).**
- **Throw (0 to 3):** ink splashes out of a blot at the origin in a low fan of thrown sheets out to 4 blocks, landing on
  each near body as a splatter over its face (the Obscured), drops falling from it.
- **Pull (2 to 6):** a taut ink cord (`INK_STROKE`, 0.16 across, sheened) snaps from the origin blot to the landing
  and the caster's outline is yanked back along it as a smear of ink, low, arriving into a blot at the landing.
- **Recoil (6 to 18):** the cord goes slack, sags to the floor and breaks into drips; both blots thin.
- It must read unlike Umbral Step (vertical, still) and the shade step (a forward run): this one is a backward yank on a
  cord with a splash left at the start.

**Replaces.** The two tears for every Reversal sender (the call sites above, Vesper's swap and the Loom echo's reversal
switch to one `TENEBRIS_LOOK_2` burst). G1's `UmbralReversalLook`. The look scales to the cue's radius and life: Vesper's
swap (radius 1.2, life 16) throws a smaller splash and no body splatter.

**Stills.** Tick 2, tick 5, tick 12; with two bodies at the origin.

**Round.** Wave 1.

### 5.9 Void Shroud, R (`void_shroud`, R cast)

**Moments.**
- Release: tick 0 (`VoidShroudManip.java:47`). The caster is Veiled 100 ticks (so `isInvisible` is true from tick 0,
  `mixin/core/MixinSchoolConcealment.java:18`), with Speed II and Night Vision for 100 (`:52` to `54`). Cooldown 20.
- Cue: `VEIL` attached to the caster, life 18 (`:59`). The renderer draws it though the caster is hidden (the
  `LuxUmbraGeometry` path has no hidden check; the body-anchored path does, so the new look must not be routed through
  it, or it vanishes the tick the caster is Veiled). The same cue is sent by `EntityCasts.voidShroud`
  (`EntityCasts.java:447`, life 18), Vesper (`VesperManipulationCoverage.java:112`, a `SELF_BUFF`: attached, radius 1.5,
  life 100, `VesperManipulationCaster.java:58` to `61`), the Loom echo (`LuxUmbraEchoCasts.java:150` to `153`, life 18)
  and, after 5.19, the Drudge's shroud.
- Today's drawing (`LuxUmbraGeometry.java:173` to `193`): six smoke puffs round the body, two thin helical ink bands,
  one violet glint climbing.

**Today.** A thin wire helix and a smoky smear beside the body.

**Becomes.**
- **Climb (0 to 6):** ink wells from a blot at the feet and climbs the body as a wet sheet (`INK_SHEET`) wrapped round
  its column, hem first, sliding up to the shoulders.
- **Close (6 to 9):** the sheet closes over the head; for a moment the body is an ink figure with the sheen on its
  shoulders.
- **Gone (9 to 18):** the sheet thins from the top down to clear, as the body is hidden, and drips back into the blot,
  which thins by 18. What remains is nothing: the Veil is the point.
- First person: only the blot under the feet and ink creeping in at the bottom of the view (on the hands) for ticks 0 to
  9.
- It must read unlike the slip's sheath (5.10), which hangs on the shoulders while drawn and peels toward a blow.

**Replaces.** `LuxUmbraGeometry` case `VEIL` (`:173` to `193`) for Void Shroud. New class `VoidShroudCastLook`,
registered on `VEIL` once the drift's `PenumbralDriftLook` moves to `TENEBRIS_LOOK_3` (G1's `VoidShroudLook` is the
slip). The timeline is played in the first 18 ticks of any life; Vesper's 100-tick cue holds nothing after it.

**Stills.** Tick 3, tick 8, tick 14.

**Round.** Wave 1.

### 5.10 Void Shroud, guard: the slip (`void_shroud`, moveset guard)

**Moments.**
- Drawn: while the guard is held in shade, a `VEIL_SLIP` cue `CUE_DRAWN` attached to the caster, life 40, refreshed
  every 20 (`VeilSlip.java:287`, `VeilSlipRules.java:42`, `:46` and `:47`); the sheath closes in 6 ticks (`:60`). Upkeep
  every 10 ticks.
- Slipped: a direct blow is taken off whole (a boss's by half, a dry pulse's by its work share, never under 0.75); the
  striker is Obscured 80 and, if a creature that is not a boss, forgets the caster for 40; the caster is Veiled 40
  (`VeilSlip.java:194` to `204`, `VeilSlipRules.java:27` to `35`). Cue `CUE_SLIPPED`, `to` where the blow came
  from, life 60 (`VeilSlip.java:207` and `:208`). It draws while the caster is hidden
  (`VeilSlipGeometry.showsWhileHidden`).
- Slipped timeline (`VeilSlipRules.java:52` to `58`): struck 0 to 2, hang 2 to 8, fray 8 to 16, re-form 16 to 60.

**Today.** Struck: dark strips peel off toward the blow, right; but at the contact a black disc ringed in violet sits
like a hole, and the drawn sheath is faint.

**Becomes.** Keep the stage-3 structure, timeline and pose (accepted as built).
- The contact knot becomes a splash: an `INK_BLOT` flung open toward the blow with drops thrown back along it (struck 0
  to 2), never a disc in a ring.
- The cut through the shed shade is a `BLEED_THREAD` gash with ink lips, not a pale core over a void.
- The shed strips are `INK_SHEET` strips (wider, so they read at 8 blocks), still rooted on the body's outline.
- The drawn sheath is denser at the hem with the sheen along the shoulders, so it reads at 8 blocks in third person;
  still partly clear, still absent in first person.

**Replaces.** The shapes inside `VeilSlipGeometry` (`VOID`, `UMBRA_FOCUS`, the `CORE` and `CLOT` tints); the class moves
to `looks/tenebris/` as a helper of G1's `VoidShroudLook` (which holds `VEIL_SLIP`), its timeline and its
`showsWhileHidden` rule unchanged.

**Stills.** Drawn (third person, 8); struck at ticks 1 and 5; re-form at 30.

**Round.** Wave 1.

### 5.11 Penumbral Drift (`penumbral_drift`, R cast, continuous)

**Moments.**
- Channel: each pulse, every 20 ticks (`ManipulationChannelManager.java:21`, `:91`), Veils the caster for 25 and gives
  Speed II for 25 (`PenumbralDriftManip.java:28` and `:29`). Cooldown 60.
- Cue: `VEIL` attached, life 25, re-sent each pulse (`:28`); retired at the end of the channel (`ManipulationVisuals.java:270`).
  Vesper's drift sends `UMBRA_MIST` (`VesperManipulationCoverage.java:138`, a `BLINK`: one burst `from` where he stood
  `to` where he lands, radius 1.2, life 16, `VesperManipulationCaster.java:79` to `83`; no channel); the Loom echo sends
  `VEIL` for 40 at its feet, not attached (`LuxUmbraEchoCasts.java:37`, `:150` to `153`).

**Today.** Void Shroud's veil again, re-sent: no drift.

**Becomes (`TENEBRIS_LOOK_3`, attached, keyed).**
- A wake on the floor behind the hidden caster: the client samples the caster's last 40 ticks of position and lays a
  low ink trail along it (`INK_WASH` with blots every 0.8 blocks at the footfalls), widest at the feet and thinning to
  clear behind.
- Round the ankles, a low wet shade (`INK_WASH`, 0.6 across) that drags behind with the motion, and two or three drips
  left on each blot.
- No body shape: the caster is hidden, and the look reveals no more than today's cue does (where they are, not their
  figure). It is an overlay: partly clear, never a wall.
- End of channel: the wake stops being laid and the trail thins over 20 ticks.
- It must read unlike the shade step's single fast run and Void Shroud's climb.

- With no keyed entity (Vesper's burst, the echo's cue) there is no history to sample: the trail is laid straight from
  `from` to `to` (Vesper) or as a short wake behind the echo's feet, and thins over the cue's life.
- The caster is invisible throughout, so like 5.9 the look must not go through the body-anchored path's hidden skip.

**Replaces.** `VEIL` for Penumbral Drift (all four senders switch to `TENEBRIS_LOOK_3`, Vesper's from `UMBRA_MIST`, and
`endChannel` retires `TENEBRIS_LOOK_3`). G1's `PenumbralDriftLook`, moved from `VEIL` to `TENEBRIS_LOOK_3`.

**Stills.** Mid-channel walking in a curve (third person 8 and 16); end of channel at +10.

**Round.** Wave 1.

### 5.12 Blood Eclipse, heavy hold: the dome and its field (`blood_eclipse`, moveset heavy)

**Moments.**
- Opens at hold tick 6, the end of the quick window (`MovesetTuning.DEFAULT`, the last field 6;
  `EclipseDomeSculpting.java:130` to `139`). Inside the window nothing shows.
- Grows by the whole hold, radius 2 + 6 x held / 60 (`EclipseDomeRules.java:10` to `12`, `:30` to `36`): it opens at
  2.6 at hold tick 6 and is full (8) at hold tick 60. The caster walks at 0.8 pace under it.
- Pulse every 10 ticks (`VerbSculpting.DEFAULT_CADENCE`): bodies inside Obscured 30 (`EclipseDomeSculpting.java:146` to
  `148`); the field (`UMBRAL_FIELD` attached) and the shell (`STRAND_ACCENT` `DOME` attached) re-sent, life 18 (`:63`,
  `:149` to `156`). The field also carries the caster's shade (`DarkFields.carry`, `:133`).
- End on release: both cues retired (`:183` to `192`). A release inside the window is the cone (5.14).

**Today.** A cage of twelve thin dark ribs with white Lux rings at the floor and a third of the way up
(`StrandRenderer.java:499` to `550`); from outside the field is a faint smudge.

**Becomes (`TENEBRIS_LOOK_8` for the shell; `UMBRAL_FIELD` attached for the floor).**
- **The skin:** a dome of thin wet ink (`INK_SHEET` panels, about 16 round by 4 up) drawn up from the floor round the
  caster, partly clear (0.25 to 0.4) so the room reads through it; ink slides down its panels; its hem is heavy on the
  floor with the sheen along it. No ribs, no rings, no Lux.
- **The floor:** under it an `INK_WASH` stain to the radius, darker at the hem, with bleed threads running past the hem.
- **Growth:** as the dome grows the hem steps outward, leaving a broken trail of blots where it stood a moment before
  (scattered, never an even circle), so the growth reads in a still.
- **Pulse:** each 10 ticks a slow shiver runs down the skin (a darker band sliding from crown to hem).
- **First person:** the skin is drawn only beyond 1.5 blocks; from inside it reads as a dark hem at the horizon and faint
  streaks above.
- **End:** on release the skin falls to the floor in 4 ticks and thins.

**Replaces.** `StrandRenderer.dome` (`:499` to `550`) and `LuxUmbraGeometry` case `UMBRAL_FIELD` for the attached (carried)
field. New class `EclipseDomeLook` (the shell, `TENEBRIS_LOOK_8`); the floor is drawn by G1's `BloodEclipseLook` on an
attached `UMBRAL_FIELD`.

**Stills.** Hold ticks 10, 30 and 66 (full); outside at 8 and 16; inside, first person.

**Round.** Wave 1.

### 5.13 Blood Eclipse, accent: the flash (`blood_eclipse`, moveset heavy accent)

**Moments.**
- The attack button with a dome up (`EclipseDomeSculpting.java:160` to `181`): every body the caster may harm inside is
  struck for 3 to 8 by growth (`EclipseDomeRules.java:18`) and Obscured 100 (`:20`); a burst at the caster's feet,
  radius the dome's, life 24 (`EclipseDomeSculpting.java:174` and `:175`); the dark is spent for 40 ticks (`:177`).

**Today.** The shared eruption every school without a branch gets: a ring, a red Animus pool and spikes
(`StrandRenderer.java:931` to `980`). Not a Tenebris look, and red where nothing bleeds.

**Becomes (`TENEBRIS_LOOK_7`).**
- **Fall (0 to 3):** the dome's skin collapses inward onto everything inside.
- **Slam (3 to 6):** ink slams down on each body inside as a sheet over its head and shoulders; at the crown, for 2
  ticks, the Lux accent: a corona of light round an `INK_BLOT` (the eclipse, a wet blot, never a black disc or a hole),
  the corona on the Lux material's `POOL` card.
- **Splash (4 to 14):** a crown of heavy drops thrown out from the caster and falling, no ring line.
- **Run (10 to 24):** ink runs down the struck bodies and pools at their feet; the floor stain thins.
- No red, no Animus pool.

**Replaces.** The shared eruption for Tenebris. New class `EclipseFlashLook`.

**Stills.** Tick 3, tick 6, tick 16; with the four area bodies.

**Round.** Wave 1.

### 5.14 Blood Eclipse, R and quick release: the cone (`blood_eclipse`, R cast)

**Moments.**
- Release: tick 0 (`BloodEclipseManip.java:50`); also a quick release of the heavy inside 6 ticks, cast through the R path
  with its own price and cooldown (`EclipseDomeSculpting.java:183` to `188`, `:199` to `208`). Cooldown 45.
- Every body the caster may harm and sees within 18 blocks (times the Sanguine reach multiplier) inside a 30 degree half
  angle is struck for 3 and Obscured 100 ticks (`BloodEclipseManip.java:37` to `41`, `:64` to `76`). The 100 is the hit's
  school-state application (`ManipulationCombatHelper.hurt`'s duration), not vanilla Blindness, whatever the field's
  name `BLINDNESS_TICKS` says.
- Cues today: a HutosLib void tendril to each of the first six bodies, 28 ticks each (`:77` to `79`, lifecycle 5, 10,
  13); eight umbra-mist accents at random in the cone (`:92` to `103`).

**Today.** Black hairline tendrils to each target and loose smoke puffs: a particle cloud, no eclipse moment.

**Becomes (`TENEBRIS_LOOK_6`: one burst for the spray, `from` the eyes `to` one block along the look, radius the
cast's range, count 1; and one per struck body, `from` the eyes `to` the body's middle, count 2 + its index, at most
six; both through the seven-argument `burst`).** The look roots each on the caster's drawn hand when it can find the
caster, else on `from`.
- **Spray (0 to 4):** a fan of thrown ink leaves the hand: three or four `INK_SHEET` tongues opening to the 30 degree
  cone, breaking into drops by 6 blocks. No tendrils.
- **Strike (per body, travel by distance, 2 to 8):** a heavy `INK_STROKE` gob flies to the body on a slight arc.
- **Eclipse (on arrival, 2 ticks):** a blot of ink slaps over the body's eyes (`INK_BLOT`, head-wide); the Lux corona
  flares round it for 2 ticks.
- **Cover (arrival to arrival + 40):** the ink holds over the eyes and runs down the face in streaks, a drop falling each
  20 ticks; then it slides off and thins (the Obscured lasts 100, the look 40; the Obscured mark, 5.20, carries the
  rest).
- It must read unlike the waking's eye shadow (fingers closing round the skull from behind): this is a thrown splat over
  the eyes, from the front.

**Replaces.** `HemomancyTendrilEffects.bloodEclipse` and the eight accents in `BloodEclipseManip`, and in
`EntityCasts.bloodEclipse` (`EntityCasts.java:496`; its cone is 35 degrees and it sends no spray today, so it sends the
per-body bursts only). New class `EclipseConeLook`.

**Stills.** Tick 3, the eclipse on the nearest body, cover at +20.

**Round.** Wave 1.

### 5.15 Blood Eclipse, held Absorption: Eclipse Snuff and the hung field (`blood_eclipse`, held Sculpting)

**Moments.**
- Pulse every 10 ticks, 5 mL, reach 1.5x (`EclipseSnuffSculpting.java:46` to `48`): lights in the 5-block cube round the
  aimed block (candles, candle cakes, campfires, Lux traces, lit gouge runs) are put out, nearest first, two at full
  work (`ceil(2 x work)`, at least one; `:96` to `112`).
- Each light taken (`:119` to `137`): 21 `darkGlow` particles at the light, an `UMBRA_MIST` burst of 30 ticks, a red
  blood-flow `EXTRACTION` stream to the hand, and up to 14 `darkGlow` motes running to the hand.
- The light taken hangs as a field of dark centred on the aimed block, not on each light (`DarkFields.feed`, `:110`):
  radius 3 to 8 by the time left
  (`DarkFieldRules.java:18`, `:50`), up to 2,400 ticks (`:16`); every 10 ticks the mobs inside are Obscured 30
  (`DarkFields.java:33`, `:35`, `:168` to `170`); its `UMBRAL_FIELD` cue (a burst keyed by its centre) is re-sent every 20
  ticks with the life left (`:37`, `:172`, `:176` to `178`) and retired when it lifts (`:182` and `:183`).

**Today.** A puff of dark particles where the light was and a red blood stream to the hand: the light drawn in reads as
blood. The hung field from outside is a faint floor smudge with a few wisps and a broken violet rim
(`LuxUmbraGeometry.java:234` to `273`), invisible at 16 blocks.

**Becomes.**
- **The snuff (`TENEBRIS_LOOK_5`, one burst per light, `from` the light `to` the hand, about 14 ticks):** a drop of ink
  falls onto the flame and pinches it out (0 to 2); the light's last glow is drawn out of it as a pale thread at least
  0.12 across (the Lux accent, 2 ticks) that blackens into ink as it runs to the hand (2 to 10), one thread, never a
  funnel of streams; a small blot is left where the light burned (to 14). Replaces the particles, the mist and the red
  stream.
- **The hung field (`UMBRAL_FIELD` as a burst with no entity):** ink hung in the air over the place the light was taken:
  an `INK_WASH` stain on the floor to the radius, a knee-high hanging curtain of thin wet ink at its edge (as Black Veil's
  hem but lower, lighter and more broken), and slow `INK_PLUME` curls lifting and leaning toward the centre (never a
  spiral), where a sheened blot marks it. Partly clear throughout: an overlay, never a wall. Seen from 16 blocks it reads
  as a low broken hem of hanging ink on a stained floor, never a ring line. As the radius shrinks with the time left, the
  hem draws in.
- It must read unlike Black Veil (larger, centred on the caster, a taller curtain, bleed threads running out) and the
  waking field (a bank of puffs with fronds).

**Replaces.** `EclipseSnuffSculpting.drawIn`'s particles, mist and stream (`:119` to `137`, a cue-only change on the
server); `LuxUmbraGeometry` case `UMBRAL_FIELD` for the hung field. New class `EclipseSnuffLook` (`TENEBRIS_LOOK_5`); the
hung field is drawn by G1's `BloodEclipseLook` on a `UMBRAL_FIELD` burst (a `DarkFieldLook` helper beside it if the
builder likes).

**Stills.** A candle at tick 1 and tick 6; the hung field at 8 and 16, day and night; staged with three lit candles and a
campfire on the pad.

**Round.** Wave 1.

### 5.16 Umbral Rend, R (`umbral_rend`, R cast, and the family's quick and seamed release)

**Moments.**
- Release: tick 0 (`UmbralRendManip.java:62`); refused with no Obscured body in front (`:54` to `59`). Up to six
  Obscured bodies within 14 blocks in a 0.35 dot cone (`:39` to `41`, `:103` to `117`). Damage 5, 7 on a seamed body;
  `blood_loss` 100, 160 seamed (`:42` to `44`, `:79` and `:80`). Cooldown 80.
- Per body: a suture tendril from the eyes, 12 ticks (`:72`); an `UMBRAL_REND` burst at the body's middle, `to` the
  caster's eyes, radius 0.55 of its height, life 20, count a seeded tilt and mirror (`:75` to `77`).
- Timeline (`UmbralRendRules.java:10` to `13`, `:39` to `58`): gather 0 to 3, the three rends tear 3 to 7 (each one tick
  behind the last), gape 7 to 10, fray 10 to 20. The same burst is the claws' blindside tear (5.18).

**Today.** Graded A, and the gather and lips work. But the gape is a void card (`POOL`), the "thin line of blood"
(`RIBBON` tinted `CLOT`) and the blood spit draw black on Umbra, the tip cards (`FOCUS`) are smoke lobes, and the fray is
smoke (`UmbralRendGeometry.java:72` to `116`).

**Becomes.** Keep the structure and timeline.
- **Gather:** the ink threads are pulled from the caster toward the body (from `to`), not a HutosLib tendril.
- **Tear:** the lips are `INK_STROKE`s at least 0.14 across at a body's size, with a `BLEED_THREAD` seam; the tips are
  `INK_DROP`s.
- **Gape:** the wounds open on plain blood, not a hole: a line of plain-blood material inside each gape, and the spit
  toward the caster in plain blood (drops). No `POOL` behind.
- **Fray:** the lips curl off as `INK_PLUME`s.

**Replaces.** The burst half of `UmbralRendGeometry` (`:39` to `117`); the `umbraRelease` call (`UmbralRendManip.java:72`)
and the Loom echo's (`LuxUmbraEchoCasts.java:207`). G1's `UmbralRendLook`. Vesper's rend (`VesperManipulationCoverage.java:145`,
a `STRIKE`: a burst with `to` = `from`, radius 1.5, life 20, count 1, `VesperManipulationCaster.java:46` to `49`) has no
caster direction: the look then faces the camera and takes the count's tilt as given.

**Stills.** Tick 2, tick 6, tick 9, tick 15; three bodies.

**Round.** Wave 1.

### 5.17 Umbral Rend, heavy hold: the seam (`umbral_rend`, moveset heavy)

**Moments.**
- From hold tick 6 (the quick window's end) one Obscured body nearest the aim within 14 blocks and a 0.9 dot is stitched
  every 6 ticks, at most six (`UmbralRendFamilyRules.java:13` to `16`, `:70` to `76`). Each stitch is an `UMBRAL_REND`
  cue attached to the body, `to` the caster's eyes, radius 0.55 of its height, life 20, count its order, re-sent every 10
  (`UmbralRendFamilySculpting.java:154` to `165`, `:233` to `236`). At tick 40 with the Well available the stitches are let
  go (`:141` to `146`, `:239` to `248`) and the Well's charge takes over (5.2).
- The seam draws in 4 ticks (`UmbralRendGeometry.java:136`).

**Today.** Black threads from the caster to the bodies with violet scratches: inky and right, but thin and small at play
distance.

**Becomes.** Keep the structure. The thread is an `INK_STROKE` 0.16 across at the body end tapering to 0.12 at the
caster end (never under the readable 0.12: the caster's end is 16 blocks from a third-person camera too), sagging,
sheened along its top; the knot running down it is an `INK_DROP`; the seam's lip is wider (0.18) and
its cross-stitches `BLEED_THREAD`s; the clot line (`POOL` tinted `CLOT`, which draws black) becomes an ink line. It
reads at 16 blocks as dark threads from the caster's hand to each body with a stitched seam on each.

**Replaces.** The stitch half of `UmbralRendGeometry` (`:123` to `177`). Drawn by G1's `UmbralRendLook` on an attached
`UMBRAL_REND` (a `RendSeamLook` helper beside it if the builder likes).

**Stills.** Hold tick 12 (one body), tick 24 (three); third person 8 and 16.

**Round.** Wave 1.

### 5.18 The Living Baghnakh's hits (`conjure_claws`, weapon form)

**Moments.**
- Each hit with the claws (weapon-art strikes call `hurtEnemy`): an `UMBRA_SLASH` burst at the body's chest, radius
  0.82, life 18 (`LivingBaghnakhItem.java:54` to `59`).
- The blindside (a rake from behind on an Obscured body the raker may harm, made a critical; the Obscured is spent when
  it lands, `LivingClawsCombatEvents.java:45` to `79`): on top of the hit's own cue, two `UMBRA_SLASH` rakes across its
  back, life 16, rolls 55 to 74 and 106 to 125 degrees (`:94` to `97`, `LivingClawsRules.java:20` and `:22`); the
  Tenebris cast impact (`:98`, out of scope); an `UMBRA_MIST` of 24 ticks (`:100`); an `UMBRAL_REND` tear (`:102` to
  `104`).

**Today.** Every hit is Gloam's hairline R cut, the weakest cut in the school.

**Becomes (`TENEBRIS_LOOK_1`; count carries the roll as now, plus 360 for a blindside rake).** The hit's sender
(`LivingBaghnakhItem.java:57`) passes its own roll (0 to 359) through the seven-argument `burst`, since the reserved
form gets no random roll there; the blindside's two senders already pass their own rolls and add 360 to them.
- **A hit:** four short parallel rakes (the claws), curved, drawn across in 2 ticks, each an `INK_STROKE` with a spatter
  of drops flung off its end; they hang for 6 and fray by 18. Short, many and curved: it must read unlike Gloam's three
  long straight cuts.
- **The blindside:** the two crossing rakes, heavier, with a line of plain-blood beads along each (the tear wounds),
  under the Rend's tear (5.16). The `UMBRA_MIST` burst is removed.

**Replaces.** `UMBRA_SLASH` for the claws (three senders switch to `TENEBRIS_LOOK_1`); the mist at
`LivingClawsCombatEvents.java:100`. G1's `LivingClawsLook`. The flick conjure (`WEAPON_CONJURE`), the Loom echo's
`EchoFx.claw` and the weapon-art swing are not touched.

**Stills.** A light chain's hit at tick 3; a blindside at tick 3 and tick 10.

**Round.** Wave 1.

### 5.19 Entity casts, Drudges, Loom echoes and the shared layers (entity-only and other)

**Entity casts and Vesper.** They send the same cues and get the new looks: `EntityCasts.voidShroud` (`:441`),
`gloamLaceration` (`:453`), `umbralStep` (`:469`), `bloodEclipse` (`:486`, its tendrils switch to `TENEBRIS_LOOK_6`).
Vesper (`VesperManipulationCoverage.java:96` to `145`, drawn by `VesperManipulationCaster.variant`): his Reversal switches
from `UMBRA_SLASH` to `TENEBRIS_LOOK_2`, his Drift from `UMBRA_MIST` to `TENEBRIS_LOOK_3`; the rest send the forms above,
but with his own shapes, which the looks must take: the step one `UMBRA_ARRIVAL` burst `from` to `to` (life 16), the
shroud an attached `VEIL` of life 100, the well a 1.5-radius `WELL` burst of 18 ticks, the rend a `UMBRAL_REND` burst with
`to` = `from` (sections 5.2, 5.6, 5.8, 5.9, 5.11, 5.16). Gloam and Blood Eclipse are his `castable`s and go through
`EntityCasts`. Every look must draw from a cue with no keyed player (a burst, an echo) rooted on the cue's points.

**Drudges.** Their four Tenebris actions draw nothing today (`DrudgeActions.java:272`, `:393`, `:399`, `:411`). Each gets
the player cue, added after its effect and with no other change: the step's two tears (5.6, the origin read before the
teleport); `VEIL` for the shroud (5.9); `UMBRA_SLASH` at the target's middle for the cut (5.3), with `to` one block
from the Drudge toward the target so it never reads as the payoff; a `TENEBRIS_LOOK_6` burst per struck mob, at most
six (5.14; the Drudge's eclipse strikes every monster in its area, the cue cap is the look's only).
`DrudgeActions` is shared by every school; the builder merges the four additions.

**Loom echoes** (`client/render/tile/harbinger/crafting/echo/LuxUmbraEchoCasts.java:34` to `42`, `:140` to `210`): the
drift's `VEIL` becomes `TENEBRIS_LOOK_3`; the Reversal's tears become `TENEBRIS_LOOK_2`; the eclipse's void flows become
`TENEBRIS_LOOK_6`; Black Veil's surface flows are dropped (its veil draws them); the well's suture flow is dropped and its
first `WELL` cue carries the pour; the Rend's suture flows are dropped; the laceration's extra `ClawSlashRenderer` claw is
dropped (the cut carries it). `LuxUmbraEchoCasts` is shared with Lux; the builder merges.

**The cast accent.** Tenebris R casts call `ManipulationParticles.accent` (Void Shroud, Umbral Step twice, Black Veil,
Reversal, the cone eight times), drawn by the Tenebris branch of `ManipulationAmbientParticles.emit` (`:121` to `125`) as
umbra-mist smoke puffs. Where a new look covers the moment, the accent call is removed from the sender (the cone's eight,
Void Shroud's, the Step's two, Reversal's, Black Veil's, and `EntityCasts.voidShroud`'s at `:448`). The branch itself
stops calling `LuxUmbraEffects.mist` and lays three or four small `INK_DROP` specks instead, for its remaining callers
(the Loom echoes' `EchoFx.accent` calls and any other caller that passes Tenebris). `LuxUmbraEffects.mist` and
`UMBRA_MIST` themselves are not changed: the outpouring uses them.

**The ambient and formation puffs.** `ManipulationAmbientParticles` also puffs umbra mist round a live `WELL` and `VEIL`
every 12 ticks (`ambient`, `:48` to `82`, the well's orbiting its rim) and 1.1 blocks in front of the eyes when a
`WELL_CHARGE` cue arrives (`formation`, `:35` to `46`, in the middle of the first-person view). Those are the old looks'
smoke: the Well and Void Shroud looks author their own, so `WELL`, `VEIL` and `WELL_CHARGE` are dropped from both
switches (and the moved drift's `TENEBRIS_LOOK_3` is never added). Other schools' forms there are left alone.

**Cues that feed the client's shade guess.** `client/player/ShadeMirror` reads the `WELL` and `UMBRAL_FIELD` cues
(`from`, radius, life) and the `VEIL_SLIP` slipped cue, and Black Veil's packet through `ShadeMirror.veil`, to guess
shade for the shade step on the owner's client (`ShadeStepRules.predictsRush`). None of their positions, radii, lives
or counts change in this pass; the first `WELL` cue's new `to` is not read there.

**The expiry motes.** `ManipulationMotes` puffs a mist as every `LuxUmbraGeometry` cue expires (`:77` to `81`, including
`VEIL`, `WELL`, `WELL_CHARGE`, `UMBRA_SLASH`, `UMBRAL_FIELD`), and gives other Tenebris forms Mortem's mauve residue
(`:89`, `:96`, `case MORTEM,TENEBRIS`). Every Tenebris form a new look draws (`VEIL`, `WELL`, `WELL_CHARGE`,
`UMBRA_SLASH`, `UMBRAL_FIELD`, `UMBRAL_REND`, `TELEPORT`, `UMBRA_ARRIVAL`, `SHADE_STEP`, `VEIL_SLIP` and every
`TENEBRIS_LOOK_*`) is skipped there, as the stage-3 and waking forms already are (`:64` to `68`): each look authors its
own fray. `UMBRA_MIST` is not skipped: it keeps its old drawing and its expiry for the outpouring. The
`MORTEM,TENEBRIS` cases are split so Tenebris no longer takes Mortem's colour; Mortem's line is the Mortem builder's.

**Round.** Wave 1, each with the look it follows.

### 5.20 The Obscured and Veiled marks (`SchoolStateMarks`, school state overlay)

**Moments.** Drawn on every body carrying the state, for as long as it lasts (`client/render/world/SchoolStateMarks.java:237`
to `269`, called from `SchoolStateVisuals.java:86` and `:87`). Obscured is laid by almost every Tenebris look above (25 to
100 ticks).

**Today.** Obscured: seven smoke puffs round the brow; Veiled: six smoke puffs on the skin. Black smoke.

**Becomes.** Still a subtle overlay (no thick strands, partly clear): Obscured is a thin smear of ink across the eyes with
two short runs below it, the sheen on the smear; Veiled is a faint wet sheen sliding over the skin in two or three
streaks. Both are a third of the alpha of the looks above and must not hide the body. They must read unlike the waking's
blindfold band (a knotted band with tails) and its clinging shadow.

**Replaces.** The `smoke` cards in `SchoolStateMarks.obscured` and `veiled`. `SchoolStateMarks` is shared by every
school's marks; the builder edits only these two methods.

**Round.** Wave 1, last.

### Stills (filled by the builder)

For each look above, the builder records here the final stills (one line each: file and what it shows) and what still
reads weak. Those lines go to the Tenebris play row in `docs/OPEN_QUESTIONS.md`.

## 6. Corrections to the appendix

**Dropped (out of scope by the spec's calls, not rebuilt):**
- *shared cast layers*, its outpouring half: the outpouring fog (`screen/cast_umbra.fsh`), `OutpouringAccents`' mist, the
  violet veins, and `TenebrisTracks` (casting animation): RV-23 and the non-goals.
- *shared cast layers*, its impact half: `CastImpactGeometry`'s Tenebris puff (RV-23, D-20). The claws' blindside keeps
  sending it.
- *conjure_claws*, the flick conjure (`WEAPON_CONJURE`): an RV-23 conjure. The model and the weapon-art swing are weapon
  looks the owner accepted.
- *tenebris waking*: the bar (as the appendix says). Its weak spots are play row GB-16.
- No look was found at the bar and dropped: Umbral Rend's R cast (graded A) keeps its structure but still has a void
  gape and black "blood", so it is rebuilt lightly (5.16).

**Changed:**
- *gloam_laceration* is one row in the appendix ("moveset heavy") but three looks in the code: the R cut (5.3), the whip
  and its crack (5.4, 5.5) and the tap (5.5). The R cut and the crack are the pilot's "cut". The whip's charge orb, a
  ball of smoke on Umbra, was missed and is in 5.5.
- *blood_eclipse* is one row in the appendix (the dome) but four looks: the cone (5.14), the snuff and its hung field
  (5.15), the dome (5.12) and the flash (5.13).
- *eclipse_well* (family form) is not a separate look: it sends the R cast's `WELL_CHARGE` and `WELL`, so 5.2 covers
  both. Its grade "B" is the R cast's; the form (2026-11-28) was never graded.
- *penumbral_drift:* its cue is re-sent every 20 ticks (the channel pulse, `ManipulationChannelManager.java:21`) with a
  25-tick life, not "every 25 ticks".
- *black_veil_covenant:* the look is from 2026-09-11 (`fa30de5ae`), not June; and it draws the generic `WISP` (1), not
  `UMBRA_WISP` (14), as `docs/OPEN_QUESTIONS.md` A-4/VX-4 says. The code holds.
- *shared cast layers*, the half kept: the cast accent branch and the expiry motes are in scope (5.19); `UMBRA_MIST`
  itself is not restyled because the outpouring uses it.
- *entity casts:* adds Vesper's two wrong forms (Reversal as a slash, Drift as mist) and the Loom echoes.

**Added (missed by the appendix):**
- *Umbral Reversal as the shade step's back press* (`ShadeStepMove.java:273` to `300`): a use of its own; it gets the
  Reversal look (5.8).
- *Eclipse Snuff* (`EclipseSnuffSculpting`): its red blood-flow stream and particle puff (5.15).
- *The hung field of dark* (`UMBRAL_FIELD` from `DarkFields`), seen from outside (5.15).
- *The Eclipse Well's collapse*, which draws nothing today (5.2).
- *The Obscured and Veiled marks* (5.20): every Tenebris look leaves one, and both are smoke.
- *The Obscured payoff and the Tenebris school reaction* (5.3): both send `UMBRA_SLASH`, so they draw whatever the R cut
  draws; they get the cut's payoff variant.
- *Vesper's own cue shapes* (5.19): his step, shroud, well, rend, swap and drift come through
  `VesperManipulationCaster.variant` with radii, lives and points of their own, which every look must take.

**Kept, not deleted:** `UmbralTearGeometry` stays as it is for Velorum's arrival (5.6).

## 7. Out of scope, for this school

- The ground-blood waking (`ShadePoolGeometry`, `ShadeFieldGeometry`, `EyeShadowGeometry`, `TenebrisWaking*`): the bar,
  not touched, and its forms (`WOKEN_SHADE`, `SHADE_FIELD`, `SHADE_BLIND`, `EYE_SHADOW`) keep drawing exactly as now.
- The cast impact (`CastImpactGeometry` Tenebris puff) and the cast outpouring (`cast_umbra`, `OutpouringAccents`,
  `OutpouringBrushes`, the violet veins), and the umbra mist they use.
- The RV-23 basics: Blood Rush, Sanguine Ward, Sanguine Mending, the conjures (the claws' flick included), the avatar's
  manifest.
- Saint and boss fights: Velorum and Deadly Gaze (Ductilis, Tenebris second) keep their Umbra looks; Vesper's fight beyond
  the cue forms in 5.19.
- Items and weapon looks: the Living Baghnakh's model and its weapon-art moves.
- Casting animations and poses (`TenebrisMovesetPlayerPose`, `ShadeMirror`) and sounds, including Blood Eclipse's vanilla
  `WITHER_SHOOT` and `ENDERMAN_AMBIENT` (`BloodEclipseManip.java:83` and `:84`, `EclipseDomeSculpting.java:136`).
- Mechanics: no number, timing, input, cooldown, price, damage, reach, state or target changes. The only common-side edits
  are which form a sender uses (the table in section 5), the cues added where a Drudge drew nothing, the new collapse cue,
  the cue-only changes in `EclipseSnuffSculpting.drawIn` and `BlackVeilCovenantManip`, the removed tendril and accent
  calls, the first `WELL` cue's `to`, and the counts senders now pass themselves (Gloam's roll with its wounded flag,
  5.3; the claws' hit roll, 5.18; the cone's spray and body indices, 5.14). The cues `ShadeMirror` reads keep their
  points, radii, lives and counts (5.19).
- HutosLib is frozen. Its tendrils leave the Tenebris looks by being replaced in Hemomancy, not by an edit there.
- Entity casts share the new looks (Vesper, the Wills, the Drudges, the Loom echoes): build each look so a cue with no
  keyed player still draws, rooted on the cue's points.
