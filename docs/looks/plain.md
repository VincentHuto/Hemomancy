# Look brief: Plain blood

Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`, written 2026-12-07 from the approved design
(`docs/superpowers/specs/2026-12-07-manipulation-looks-design.md`, section 2) and a fresh read of the code. This brief is
the instructions every builder of the plain kit follows and the yardstick its reviewer judges by. Where it and the
appendix disagree, this brief wins (section 6 says why). Plain blood has no appendix section of its own: its looks are
the plain kit, which the appendix files under Animus.

## 1. Identity and must-not

**Identity (owner, 2026-12-07):** plain blood is liquid blood with no Temper: wet, glossy, red. It runs, beads, drips,
stretches and splashes the way blood does, and it shines like the spilled pools on the ground. A player in plain blood
and an Animus player look different at a glance.

**When a look draws plain (owner):** the plain kit draws plain blood with no Temper set at the Staff Cradle, and with any
Temper other than Animus set. With Animus set, the same moves draw Animus; that look is the Animus brief's
(`docs/looks/animus.md`), never this one's. The client learns the case from the plain bit the server sets when it sends
the cue (`PlainBlood.drawsPlain`, Task G1).

**The bar:** the spilled pools of ground blood (`BloodPoolRenderer` on `HemoRenderTypes.GROUND_BLOOD`,
`shaders/core/world/ground_blood.fsh`): a wet dark red surface that mirrors the sky in a soft sheen, with a sharp glint,
going tacky and dry with age. Plain blood in the air must look like the same stuff as plain blood on the floor.

**Must not read as:**
- Animus: no muscle fibre, no vessel wall or lumen, no tendon banding, no sinew wound round a body, no vein net. All of
  that is Animus's now. The Animus waking looks (`WokenPulseGeometry`, `WokenTendonGeometry`, `CrawlingHeartGeometry`)
  are what plain must never resemble.
- Red smoke or mist: no `WISP` puff as the body of anything.
- A flat stroke, a glowing laser or a neon line: plain blood is a lit liquid, not light.
- Any school's material or colour: no flame, frost, iron, nerve yellow or Lux light. The one exception is Blood Rush's
  heel flame, kept by RV-23 as its secondary Temper's minor accent.
- A ring, funnel or vacuum shape (`docs/MANIPULATION_VISUALS.md`). The one exception is Blood Rush's kept ground ripple
  (RV-23).
- Ferric's rust: rust is matte, dry and oxblood-brown; plain blood is glossy, wet and red.

## 2. Staging for stills

The looks review client (`looksReviewClient -PlooksOnly=plain`, Task G2) stages every plain shot the same way.

- **Floor:** smooth stone, a 24 by 24 pad, so dark red reads against pale grey.
- **Walls:** a smooth stone wall 6 wide and 6 tall. For Venous Cling it stands 1 block in front of the caster. For the
  Tendon Line it stands 12 blocks ahead, with the aimed face 4 blocks up.
- **Time and weather:** day at 6000 and night at 18000, clear weather, no torches or other block light within 16
  blocks. Every shot is taken at both.
- **Target bodies:** husks with no AI, which are pale enough for red to read on.
  - Blood Lash: two husks at 5 and 7 blocks straight ahead, facing the caster, the far one a block to the left.
  - Riposte parry: one husk at 1.5 blocks facing the caster that swings once (the melee parry), and one skeleton at 8
    blocks that looses one arrow (the projectile swat).
  - Plain guard: one husk at 2 blocks facing the caster that swings once while the guard is up (the struck moment).
  - Tendon Line leash: one cow at 6 blocks.
  - A husk with no AI does not swing and a skeleton with no AI does not shoot: the review client scripts the blow (a
    hurt from that husk) and the arrow (an arrow spawned at the skeleton, aimed at the caster).
- **The caster:** at the pad's centre facing +Z, holding the Living Staff in the weapon grip (the open grip for the
  creature leash, 5.7, which is held Projection on the cow), with the plain kit known and no Cradle Temper. Each plain shot is also taken under Animus (the Animus brief judges those) and once under a
  Temper with nothing of its own known (Ferric, no Ferric memory known), which must draw exactly as no Temper does.
- **Cameras:** first person (the caster's own eyes), and third person from 8 and from 16 blocks, 45 degrees off the
  caster's right, 2 blocks above the caster's eyes, looking at the point between the caster and the target. The Blood
  Lash heavy also gets a side-on third-person shot at 8 blocks (90 degrees off the caster's right), since a whip reads
  from the side.
- **Onlooker:** once the kit is built, the strand, guard, cling and tendon shots are taken again from a second client
  (`tools/review/review-onlooker.ps1`, Task F1). The onlooker must draw the caster's case, plain or Animus.
- **Freeze:** one still per look is taken under `/tick freeze` to show it holds still.

Moments to capture are named per look in section 5, in ticks after the input.

## 3. Materials

### What there is today

- Every plain-kit look draws on the Animus material: `LuxUmbraBatch.Material.ANIMUS` (and `OutpouringBrushes.Mat.ANIMUS`
  for the world-pass renderers), flushed into `AnimusMortemRenderTypes.ANIMUS` ("living_blood", shader
  `ShaderInit.MANIPULATION_ANIMUS`), clocked by `AnimusMortemRenderTypes.begin`. `ANIMUS_DEPTH` and `AVATAR` are the
  same shader with depth and the entity format.
- Shader: `src/main/resources/assets/hemomancy/shaders/core/world/manipulation_animus.{json,vsh,fsh}`. Its colour ramps
  from dark (0.20, 0.012, 0.042) to crimson (0.78, 0.045, 0.13), with a pink shine (1.0, 0.38, 0.43). It is unlit: the
  format is `POSITION_TEX_COLOR` with no lightmap, so it draws full bright by day and by night.
- Shape ids it draws: 0 `RIBBON` (a bent strip; its opaque band covers only about a third of the quad's width), 1 `WISP`
  (a noisy puff), 2 `POOL` (a spinning liquid disc), 6 `RIPPLE` (a thin ring), 9 `LUX_SHELL` (a full quad with shine), 12
  `ANIMUS_FOCUS` (a hot core in a halo), 13 `ANIMUS_SLASH` (a tapered cut). Every other id falls back to the glossy
  droplet, and the Riposte and the plain guard rely on that for 4 `FOCUS` and 7 `SLASH`.
- Other materials the plain kit borrows today:
  - The Ductilis material: Venous Cling's limb sinews and Living Land's cord sinew go through `OutpouringBrushes.sinew`,
    which is `FerricDuctilisGeometry.ribbon` on `Mat.DUCTILIS` with the `BLOOD` tint `0x9C263B`. That is another
    school's shader.
  - The infusion vein shader (`HemoRenderTypes.bloodInfusionVeins`): Venous Cling's patches and Living Land's net.
  - The flame material: Blood Rush's heel flame (`ThermalGeometry.flameRibbon` on `FLAME`).

### What the groundwork makes (Task G1)

- `manipulation_plain.{json,vsh,fsh}`: a byte-for-byte copy of today's Animus shader, renamed. It draws exactly what the
  Animus shader draws today, shape for shape.
- `LuxUmbraBatch.Material.PLAIN` and its render type in the plain holder split out of `AnimusMortemRenderTypes`.
  `Material.ANIMUS` becomes the new Animus material.
- Every plain look in this brief draws on `PLAIN`. None draws on `ANIMUS`, `DUCTILIS` or the infusion veins.
- Plain looks may also draw on `HemoRenderTypes.GROUND_BLOOD` (the existing ground-blood surface, used as is): it is lit
  by the world and already looks like spilled blood. A print drawn on it is one quad on the face with a seed, a radius
  and an age of 0 (wet), encoded the way `BloodPoolRenderer` encodes a pool, drawn with `GROUND_BLOOD_CLOCK` set for the
  frame. That shader was written for pools on floors: a print on a wall or under a ceiling (the cling, the Tendon
  Line's root) is unproven, so the first wall still proves it. If it fails there, the print becomes a flat
  `PLAIN_SPLASH` card laid on the face under the light rule; `ground_blood.fsh` is never edited.

### New shapes on `manipulation_plain.fsh` (add-only)

Ids 0 to 15 are spoken for across the toolkit (several fall back to the droplet and existing callers rely on that), so
the new shapes start at 16. No existing id changes how it draws. The shader code uses only the constructs the school
shaders already use, `#version 150`, and the `noise/value_hash` and `noise/flow_noise` includes it already imports.

| Id | Name | What it draws |
| --- | --- | --- |
| 16 | `PLAIN_ROPE` | A strip shaded as a round wet cord: its opaque body fills at least 80 percent of the quad's width, dark at both edges, a crisp off-centre glint line, a pale sky-sheen band beside it, and flow noise running along U so the blood moves along the cord. |
| 17 | `PLAIN_DROP` | A bead or teardrop: a dark meniscus rim, a sharp near-white glint high on one side and a pale sky-sheen crescent low on the other; stretched along the quad's V by the geometry when it falls fast. |
| 18 | `PLAIN_SPLASH` | A splash crown on a card: ragged fingers of blood thrown out from a centre, each ending in a bead, with gaps between them and a broken edge. Seen side-on it is a crown, seen from above a spatter; never a closed ring. |
| 19 | `PLAIN_SHEET` | A thin film of running blood: translucent through the middle, rivulets running down V, thicker and beading along the bottom edge, the sky sheen across its face. |

`PLAIN_DROP` replaces the old droplet fallback in every new plain look; the fallback stays as it is for the old callers.

The copied shader ends every shape the same way: it mixes toward a pink shine `(1.0, 0.38, 0.43)` and multiplies by the
vertex tint, so a tint can only darken. The new shapes therefore carry their own highlight colour, near the pools' sheen
`(1.0, 0.80, 0.80)`, in their own branch; the shared ending stays exactly as copied for ids 0 to 15, so no existing id
changes how it draws.

### Light rule

The plain material is unlit and plain blood must not glow. Each new plain look reads the packed light at its anchor once
a frame (`LevelRenderer.getLightColor`) and scales the tint of its body layers by that brightness, never below 0.55, so
blood is dark and wet at night and still reads at 16 blocks. Glint layers are not scaled: they are the moon catching a
wet surface. The Riposte parry is exempt (section 5.4).

## 4. The accent pair

The Riposte rule's one pair for all schools ends with this pass. Plain blood's pair, as vertex tints on the plain
material:

- **Glint `0xFFE6E0`:** the wet highlight: the rope's glint line, the drop's highlight, the tip bulb's shine. On screen it
  should come out near the pools' sheen (`ground_blood.fsh` line 183, colour 1.0, 0.80, 0.80). The shader's own
  highlight on the new shapes makes it pale (section 3); the tint alone cannot.
- **Venous `0x5A0614`:** the depth of wet blood: the underside of a rope, the dark of a drop's rim, a print's centre. On
  screen it should come out near a wet pool's deep colour (`ground_blood.fsh` line 125, colour 0.24, 0.005, 0.018).

The body itself takes the white tint (`0xFFFFFF`) and lets the shader give the red. Where plain blood may show: the plain
kit is the mechanic of blood itself, so every plain look is plain blood end to end. No plain look carries another
school's colour, except the RV-23 heel flame on Blood Rush. The Riposte parry keeps its old pair (`0xFFD2C4`, `0x7A1020`),
because it is the same arm.

## 5. The looks

Classes named here as `<Name>Look` live in `client/render/world/looks/plain/` and register through `PlainLooks`
(Task G1). Strands and the three world-pass renderers (the Tendon Line, the cling, the guard) are not dispatched by
`ManipulationVisuals.Form`: G1 routes the strand's plain school code and the world renderers' per-player plain flag to
these classes. Every new look draws back to front, ends by fraying, never by popping, takes its time from
`AnimationTime`, and freezes under `/tick freeze`. Drops and beads any look throws are kept in the look's own client list,
seeded from the cue, and capped (each section gives the cap); the list is cleared with the level.

**Sizes:** every width and size in this section is what the eye sees across: the visible width of a rope's opaque body,
a drop's diameter. `ribbonPath` and `card` take half-widths of the quad, so a 0.18 `PLAIN_ROPE` (80 percent fill) is a
half-width of about 0.11, and a 0.2 drop is a card of half-size 0.1. No rope or thread drawn is under 0.05 visible.

### 5.1 Blood Lash, heavy: the charged whip (`blood_lash`, moveset heavy; PILOT)

**Kind:** the weapon grip's held heavy (`MovesetSlot.HEAVY`), plain blood's base kit (`ManipulationInit` line 136, the
kit from `lashKit` line 1190). A held strand drawn on every client from the keyed `STRAND` cue
(`StrandService.cue`, line 758) and run by the shared `LashRules`.

**Moments, from the code:**
- **Charge:** the orb gathers while the heavy is held, full at 20 ticks (`Sculptings.bloodLash` line 199,
  `LashProfile.chargeTicks` 20; `LashRules` lines 252 to 253). A full orb beats once a second.
- **Release, two ways:**
  - **The flick:** a whip-aim turn of 6 degrees or more in a tick (`flickTurn`) throws the orb at any charge. The throw
    takes 4 ticks across a 60 degree arc (`throwTicks` 4, `arcDegrees` 60; `LashRules` lines 246 to 268).
  - **The snap:** the attack button lets the orb go once it holds half its charge, tick 10 (`LashRules.maySnap` line
    531, `releaseMinCharge` 0.5 in `LashTuning.DEFAULT` line 32; `StrandService.snap` line 199). There is no throw: the
    lash is laid out straight down the look at full length at once (`LashRules.release` line 503) and cracks at the
    first body on that line, else where it ends. Snaps are at least 10 ticks apart (`SNAP_COOLDOWN`).
- **Contact:**
  - The throw cracks at the first body or block the strand meets on its arc, else at the arc's end (`StrandService`
    lines 283 to 290).
  - Live, it cracks on every reversal or stroke end fast enough, at most once every 20 ticks (`LashRules.CRACK_COOLDOWN`,
    line 38), and on every snap of the attack button (which on a live lash pays and brings the whip back to the look).
  - A live sweep fast enough hurts what it crosses without a crack (`sweepDamage`).
  - Each crack is a `CRACK` accent (`StrandService.crack` line 384), life 14 ticks (`accentLife` line 772). It roots
    what it hits for up to 40 ticks by charge (`LashStyle.root(40)`).
- **Hold:** live, following the whip aim. A pulse every 10 ticks refreshes the cue, and every phase change resends it
  (`StrandSpec.CADENCE`, line 20; the cue lives 16 ticks, `StrandCue.LIFE` line 15).
- **End:**
  - After 6 ticks at rest the lash fades back into the hand over 48 ticks (`restTicksToFade` 6, `fadeTicks` 30 times the
    style's fade 1.6; `LashRules` line 297).
  - A flick in the fade makes it live again and it regrows to full length in 4 ticks (`regrowTicks`).
  - A fade that runs out leaves an empty orb in the palm, and the charge starts again from nothing while the heavy is
    held (`LashRules.toOrb`, line 388).
  - Letting go of the heavy ends the strand: the client fades it over 4 ticks (`StrandClientState.FADE_TICKS`, line 44).
- **Second Strand:** with the skill the off hand draws a twin of the same lash (`StrandCue` twin bit), a little slacker.

**Today:** `StrandRenderer.orb` (lines 143 to 173) draws the charge as a glow card with beads riding two tilted rings,
each dragging a thread: a magic orb, not liquid. `StrandRenderer.lash` (lines 180 to 246) and `dress` (the last branch,
lines 315 to 323) draw the body as a `WISP` sheath, a `RIBBON` body of half-width 0.13 at the hand to 0.065 at the tip,
and a pale core, with a glow knot at the tip and a `SLASH` swish behind it. Because `RIBBON` fills only about a third of
its quad, the drawn stroke is under 0.1 block wide: in the still `build/strand-client-review/screenshots-prev/strand-10-
blood-lash-crack-35.png` it is one flat red stripe with nothing of a whip or a liquid.

**Must become:**
- **Charge:** a ball of liquid blood welling in the palm, held by its own surface tension. It is one large
  `PLAIN_DROP` with a glint, growing from 0.08 to 0.24 blocks across over the 20 ticks and wobbling (squash and
  stretch along the look) faster as it fills. At full charge it trembles on the 20-tick beat and lets one drop fall from
  its underside every 5 ticks. A thin `PLAIN_ROPE` rivulet runs from the ball down over the wrist. There are no orbiting
  beads and no rings.
- **Snap from the orb:** the ball bursts forward and is the whole rope laid down the look within 1 tick, with the crack
  (5.3) at its end.
- **Throw and live body:** on a flick the ball stretches out into the rope along the throw's arc. The rope is
  `PLAIN_ROPE`, drawn 0.18 blocks wide at the hand and 0.08 at the tip, with a `Venous` underside strip and a `Glint`
  line that slides along it with the blood's flow. The tip is a heavy bulb of blood (a `PLAIN_DROP` of 0.2) that stretches into a teardrop with
  tip speed. On fast bends (`hot` above 0.4) drops shed off the outside of the curve and fall under gravity for 8 to 12
  ticks; at most 24 drops a strand. There is no `WISP` sheath and no glow knot.
- **Crack:** see 5.3.
- **Fade and end:** fading, the rope thins and breaks into a string of beads that run back into the palm, the way a
  stream of liquid breaks up, and they gather into the palm ball at its smallest (0.08), which then grows with the new
  charge. On release of the heavy the rope goes slack, drops and breaks into falling drops that land within 10 ticks,
  kept in the look's own list after the strand is gone.
- **Twin:** the Second Strand twin is drawn by the same look from the off hand; the drop cap is per strand.
- **At 16 blocks** it reads as a whip of wet, shining red cord with a weighted tip and a spray of drops on every
  stroke, by day and by night, unlike any other school's lash.
- **First person:** the near metre of the rope is drawn at 60 percent width, and no drop card larger than 0.1 is drawn
  within 1 block of the camera.

**Replaces:** the non-school branch of `StrandRenderer.dress`, `StrandRenderer.orb` and the tip and swish parts of
`StrandRenderer.lash` for the plain school code. The Tenebris, Flammeus and Congeatio branches are not touched. New class
`PlainLashLook`.

**Stills:** charge at 10 and 20 ticks; a snap from the orb at tick 1; a flick throw at tick 2; a live sweep mid-stroke;
a crack at its tick 2; fade at tick 20; 1 tick after release. Side-on at 8 blocks for the sweep and the crack.

### 5.2 Blood Lash, light: the tap (`blood_lash`, moveset light; PILOT)

**Kind:** the weapon grip's click (`MovesetSlot.LIGHT`), the lash's tap through `LashTapStrike`
(`ManipulationInit` line 1192). A `STRAND_ACCENT` burst of accent `TAP`.

**Moments, from the code:** `StrandService.tap` (lines 598 to 657) strikes the first body on the line and sends the
`TAP` accent from the hand to the end point (line 652), life 11 ticks (`accentLife`). The tap waits 12 ticks between
strikes (`LashProfile.tapCooldown` 12). Blood Lash has no tap chain (`LashStyle.PLAIN`, `tapChain` 0), so there is no
finisher crack. In `StrandRenderer.tap` (lines 676 to 744): the coil unrolls from tick 0 to tick 4.4 (`life * 0.4`); the
tip lands at 4.4 and its crack plays from 4.4, at 0.7 scale; the strand is drawn back in from the hand end from tick 6.6
to tick 11.

**Today:** the coil that unrolls is good motion. The body is the same thin `RIBBON` dress as the heavy, the tip is a
glow card, and the landing is the crack at 0.7 scale with its ring.

**Must become:**
- Keep the coil's motion exactly (the kinematics in `tap` lines 689 to 712), on a `PLAIN_ROPE` body 0.16 wide at the hand
  and 0.07 at the tip, with the tip bulb of 5.1.
- At the landing the tip throws a small `PLAIN_SPLASH` crown (0.5 across) and 3 to 5 drops along the stroke.
- Drawn back, the rope leaves 2 or 3 drops falling from where its middle was, so a tap at 16 blocks reads as a flicked
  string of blood that spattered, not a red stroke that vanished. At most 8 drops a tap.

**Replaces:** the plain school code's path through `StrandRenderer.tap`. New class `PlainLashTapLook`.

**Stills:** ticks 2, 4, 5 and 8.

### 5.3 The crack (`STRAND_ACCENT`, accent `CRACK`, plain school code; PILOT)

**Kind:** the heavy's crack (5.1); it also serves a tap chain's finisher, which Blood Lash does not have.

**Moments, from the code:** sent by `StrandService.crack` line 384, life 14 ticks, its radius `(1 + 0.5 x charge)` for
this lash (1.0 to 1.5; Blood Lash has no heat row and no burst). In `StrandRenderer.crack` (lines 871 to 912) a flash
fades over 4 ticks, a ring grows from 0.25 to 1.55 blocks and 7 spurs fly along the stroke, all at fixed sizes: today's
crack ignores the packet's radius. The accent grows over the first 35 percent of its life and fades over the last 60
percent (`drawAccent` lines 396 to 398).

**Today:** a flash card, a ring of `RIBBON` and seven `SLASH` spurs, all on the Animus material. The ring breaks the
no-rings rule for blood.

**Must become:**
- A burst of liquid: a `PLAIN_SPLASH` crown facing along the stroke, sized by the packet's radius (which carries the
  charge).
- A cone of 8 to 14 drops (more with charge) flung forward along the stroke. Each is a `PLAIN_DROP` that stretches as it
  flies, then arcs down under gravity and is gone by tick 14.
- Two or three droplet strings: short `PLAIN_ROPE` threads, 0.06 wide, that break into beads by tick 6.
- A short white-hot `Glint` flash of 2 ticks at the centre, the only light in it. No ring.
- At 16 blocks it reads as blood bursting off the whip's end.

**Replaces:** the plain school code's path through `StrandRenderer.crack`. New class `PlainCrackLook`.

**Stills:** ticks 1, 3 and 8.

### 5.4 Hematic Riposte, the parry (`hematic_riposte`, plain guard parry and R cast; PILOT)

**Kind:** plain blood's guard parry. Raising the plain guard opens the window through the `GuardParry` registered in
`ManipulationInit` line 1184; the R cast opens it too. The arm is the keyed `RIPOSTE` cue and the hit is a
`RIPOSTE_STRIKE` burst.

**Moments, from the code:**
- `HematicRiposteEvents.arm` (lines 83 to 91) retires and resends the `RIPOSTE` cue for 16 ticks
  (`HematicRiposteRules.VISUAL_TICKS`, line 20), its count the side and tilt (`encodeSeed`, values 1 to 10).
- The server window is ticks 0 to 8 (`PARRY_CLOSE`, line 17).
- The arm emerges over ticks 0 to 2, sweeps over 2 to 6, strikes over 6 to 8 and dissolves over 8 to 16
  (`EMERGE_END`, `SWEEP_END`, `STRIKE_END`, lines 21 to 23).
- A landed parry sends `RIPOSTE_STRIKE` at the contact for 10 ticks, radius 1.0 (0.8 for a shot), count 1 for a melee
  hit and 2 for a swatted shot (`feedback`, line 194), with the claw slash (melee only) and Hemomancy hit-glow and
  blood-cell particles. `HematicRiposteGeometry` draws this burst too (line 33).
- A raised guard opens the window only when Riposte is known, off its 40-tick cooldown and payable
  (`GuardService.armParry`, line 307), so on the guard the arm plays at most once every 40 ticks and the shield (5.5)
  shows alone between.

**Today:** `HematicRiposteGeometry` (the reference look): a clawed arm of blood with shell, sinew, knots and trail,
drawn on the Animus material by `ManipulationVisualRenderer` line 797.

**Must become:** **the same arm on the plain material**, line for line (spec section 2: "Its plain version is the same
arm in plain blood"). The plain version draws `HematicRiposteGeometry` unchanged through `FLOWS.vertices(PLAIN)`, keeps
its old accent pair and is exempt from the light rule, so a plain parry looks exactly as the parry does today. The
Animus version is the Animus brief's.

The pilot work here is the routing, not art:
- The `RIPOSTE` count carries the plain bit above its seed (bit 4; the seed never exceeds 10), and every reader of the
  side and tilt (`HematicRiposteRules.side` and the tilt decode) masks it off.
- The `RIPOSTE_STRIKE` count (1 or 2) carries the same bit, from both its senders: the parry's `feedback` and the plain
  guard's blocked-hit flash (`GuardService.struck`, line 256).
- The plain case dispatches to the plain material.
- Stills prove the plain arm is pixel-identical in shape to today's "before" stills, and that an onlooker draws the
  caster's case.

**Replaces:** nothing drawn. New class `RiposteParryLook` (plain), which calls `HematicRiposteGeometry` on `PLAIN`.

**Stills:** ticks 1, 4, 7 and 12 of the arm; ticks 2 and 6 of a melee strike and of a swat. Third person at 8 blocks
from the front as well, since the arm crosses the front.

### 5.5 The plain guard (moveset guard hold; WAVE 2, added)

**Kind:** plain blood's guard hold, which raises whenever no school guard claims the hold (`GuardService.standIn`). It
is drawn from what every client sees, with no cue: `GuardService.guarding` (line 137) on the bearer, the bearer's
`getTicksUsingItem` and `hurtTime`. Drawn by `BloodGuardGeometry.collect`, called from `ManipulationVisualRenderer`
line 214 on the Animus material.

**Moments, from the code:** `GuardRules`: raise 3 ticks (`RAISE_TICKS`, line 12), hold while the button is held, struck
6 ticks after a blocked hit (`STRUCK_TICKS`, line 14), lower 5 ticks after letting go (`LOWER_TICKS`, line 16). A guard
that ran dry cannot rise again for 10 ticks (`DROP_LOCKOUT_TICKS`). A blocked hit also sends a small `RIPOSTE_STRIKE`
burst at the shield (`GuardService.struck`, line 256: radius 0.6, 0.5 for a shot, life 8) with a few blood cells.
`GuardService.guarding` also counts a school guard's hold that cannot answer at the aim as this plain block, so the
shield shows under any Temper whose guard claims nothing there.

**Today:** the off forearm hardens into an open fan of blood: a translucent membrane with `WISP` cards, three sinew
strands wound round the forearm, knots at elbow, boss and wrist, and five ribs drawn like the Riposte's claws. The
sinew and knots are Animus anatomy, and in the still
`build/moveset-stage3-stills/animus/moveset-19-animus-guard-at-husk-third-person-0.png` it is a small red cell hand.

**Must become:**
- The forearm carries a held shield of liquid blood: a convex `PLAIN_SHEET` raised across the chest from the off
  forearm, about 0.9 blocks tall and 0.7 wide, its top edge a thick `PLAIN_ROPE` rim of blood held up against gravity.
- Rivulets run down its face and bead along its lower edge, and one drop falls from that edge every 8 ticks while it
  is held.
- Raising (3 ticks), the blood climbs the forearm and sheets upward.
- Struck (6 ticks), the face dents and ripples away from the hit point. A `PLAIN_SPLASH` and 6 to 10 drops fly off the
  face away from the attacker. The server's `RIPOSTE_STRIKE` flash draws on `PLAIN` at the same point (5.4); the
  splash sits under it and adds no flash of its own.
- Lowering (5 ticks), the sheet slumps, runs down the arm and drips off.
- No sinew, no knots and no ribs.
- At 16 blocks it reads as a shield of wet blood on the arm. At most 20 drops a bearer.
- First person: the sheet sits low by the off hand as today, at 70 percent opacity, below and beside the crosshair and
  never across the middle of the view; no drop card is drawn within 1 block of the camera.

**Replaces:** the plain case of `BloodGuardGeometry` (its body stays as the Animus case until the Animus brief rebuilds
it). New class `PlainGuardLook`.

**Stills:** raise at tick 2; hold at tick 30; struck at ticks 1 and 3; lower at tick 3.

### 5.6 The Tendon Line, the movement key's line (`tendon_line`, moveset movement; WAVE 2)

**Kind:** the movement key's latch. Held at a sturdy face out of reach, `MoveService` throws the line
(`TendonLineSculpting.Line`) and hauls the player along it (`TendonLineSculpting.Reel`). Drawn on every client from the
synced `TendonAnchor` by `TendonLineRenderer` (called from `WorldEffectDispatcher` line 121). There is no cue.

**Moments, from the code:**
- **Throw:** the key held with no face touched and a face aimed at roots the line at once when `MoveService` pays the
  `Line` (`latchPlain`, line 203); a throw costs once every 20 ticks (`TendonLineRules.THROW_CADENCE`, line 18). Its
  reach is three times the Projection reach (`REACH_SCALE`, line 10). A touched face clings instead (5.8).
- **Haul:** from the tick it roots, the `Reel` pulls every tick while the key is held (`MoveService.tick`, lines 264 to
  265): 0.34 blocks a tick added to 35 percent of the motion the body had (`PULL_SPEED` line 14,
  `EXISTING_MOTION_BLEND` line 15; `TendonLineSculpting.Reel.pulse` around line 330). There is no slack hold: the
  anchor is set only while the haul runs.
- **End:** the line lets go when the player arrives within 1.35 blocks (`CLOSE_DISTANCE`, line 13), passes 4/3 of the
  reach (`DETACH_FACTOR`, line 12), lets go of the key, runs short of blood for the haul, or the block can no longer
  hold it. Within 2.5 blocks of the root a face the body touches takes it into a cling and the line lets go the same
  tick (`MoveService.clingOnArrival`, `MoveRules.ARRIVAL_CLING_DISTANCE`), so this end plays beside the cling's root;
  after any other end a player who knows the cling has 10 ticks to reach a wall (`LAND_GRACE_TICKS`). Today the cord
  vanishes the frame the anchor clears.

**Today:** a `WISP` sheath, a `RIBBON` cord of half-width 0.10 at the hand and 0.07 at the root, a pale seam, one dark
sinew wound seven turns round it, and a clot at the root, on the Animus material. It is thin at play distance (the
appendix's "thin, with no knot at the hand"), and the wound sinew is tendon anatomy, which is now Animus's.

**Must become:**
- A rope of liquid blood stretched from the palm to the face: `PLAIN_ROPE`, drawn 0.16 blocks wide at the hand and 0.1
  at the root.
- At the palm, a bulb of blood where the rope leaves the hand. At the root, a wet print on the face: one
  `GROUND_BLOOD` quad of radius 0.35, drawn as a fresh pool, with a small `PLAIN_SPLASH` at the moment of rooting.
- Rooting, the rope reaches from the palm to the face over 2 ticks (drawn only; the server has already rooted it), with a
  little give as it lands.
- Hauling (every tick it is rooted), it pulls straight and thins to 70 percent, beads race along it toward the hand,
  and a drop shakes off its middle every 10 ticks.
- When the line lets go, the rope snaps at the root, whips back toward the hand and breaks into drops within 6 ticks.
  The look keeps the last anchor for those ticks. The print stays and fades over 40 ticks.
- At most 12 drops a line.
- At 16 blocks it reads as a wet red rope with a splash where it holds.

**Replaces:** `TendonLineRenderer.drawCord` for the plain case. New class `TendonLineLook` (plain).

**Stills:** tick 1 after rooting; mid-haul at tick 10; a haul ending in a cling on the wall (tick 1 of the cling); tick
2 after letting go.

### 5.7 The Tendon Line, the creature leash (`tendon_line`, open-grip Projection on a creature; WAVE 2, added)

**Kind:** tool work in the open grip. `TendonLineSculpting.Throw` roots the line in a creature that may be kept and
`MenagerieLeash.tieLine` leads it (line 174; the Tendon Line is its only caller). Held Absorption (`Haul`) reels it in at
the same 0.34 blocks a tick.

**Moments, from the code:** the leash's tether is sent as a `MARIONETTE_TETHER` packet with a 12-tick life to the
creature's trackers when it is tied (line 222) and every 10 ticks while it is led (line 300; `MenagerieLeash.tether`,
line 333), keyed to the creature, aimed at the keeper's eyes, radius the creature's height, count the keeper's id. It is
retired on release (line 236).

**Today:** `MarionetteTetherGeometry.puppet` turns a leashed creature away from the Command's Ductilis puppet strings,
so the leash falls to the legacy `MARIONETTE_TETHER` case of `ManipulationVisualRenderer` (line 1172): a `VisceralMesh`
thread 0.016 wide in `0xC3324D` with one pale drop running along it, on the legacy mesh material. It is a hairline that
vanishes at play distance.

**Must become:** the same rope as 5.6, from the keeper's palm to the creature's neck, sagging as the creature follows and
pulling straight while hauled. It has a bulb at the palm, and where it roots in the neck a wet splash pressed into the
hide (a small `PLAIN_SPLASH` card on the neck's near side) with two drops hanging from it; nothing loops round the neck.
It is drawn plain or Animus by the keeper's case.

**Replaces:** the menagerie's use of `MARIONETTE_TETHER`. The count already carries the keeper's id, so the case rides
the form: `MenagerieLeash.tether` sends a plain reserved form (`PLAIN_LOOK_n`) for a plain keeper and an Animus reserved
form for an Animus keeper (drawn by `TendonLeashLook` on the Animus material until the Animus brief rebuilds it), and
retires whichever it sent. The Ductilis brief keeps `MARIONETTE_TETHER` for the Command and Vesper. This is a cue change
in `common/`, allowed under "cues and the plain bit". New class `TendonLeashLook`.

**Stills:** the cow led at 6 blocks; hauled at tick 10.

### 5.8 Venous Cling (`venous_cling`, moveset movement; WAVE 2)

**Kind:** the movement key held against a wall or ceiling roots the player there (`MoveService`, `VenousClingSculpting`).
The state is the synced `hemomancy:cling` attachment. `ClingVeinRenderer` draws it every frame (called from
`WorldEffectDispatcher` line 123); there is no cue but the root burst.

**Moments, from the code:**
- **Root:** `ClingService.root` (lines 55 to 66) sets the state and sends an `ANIMUS_CONJURE` burst from the body's
  middle to the face, life 10 ticks (line 63). The root costs once every 20 ticks (`ClingRules.ROOT_CADENCE`, line 35).
- **Hold:** the cling holds after the key comes up ("a cling holds until jump", `MoveService.release`), with upkeep
  every 20 ticks (`UPKEEP_INTERVAL`, line 37). The body crawls along the face with the walking keys, 0.06 blocks a tick
  on a wall and 0.045 under a ceiling (0.17 and 0.08 with Hematic Cleats; `ClingRules.speed`), and the anchor follows
  it (`ClingService.serverTick`). The contacts are worked out from the limbs every frame.
- **End:** `ClingService.release` clears it when the player jumps off (pushed 0.32 out and 0.42 up), crawls down onto
  the ground from a wall, the face gives way, the upkeep cannot be paid, or the player flies, sleeps or rides. Today the
  roots vanish that frame.

**Today:** at each contact (hands and feet on a wall, hands under a ceiling) a short sinew runs from limb to face on the
Ductilis material, and a 0.8-block patch of the infusion vein net spreads into the stone. The root burst is the shared
`ANIMUS_CONJURE`: three streams drawn to a focus card (`AnimusMortemGeometry` lines 244 to 256). In the still
`build/living-land-client-review/screenshots/livingland-10-cling-wall-cleats-30.png` the patches read as bright red vein
stains. Vein nets and sinews are Animus anatomy.

**Must become:**
- **At each contact:** a wet hand or foot print on the face, one `GROUND_BLOOD` quad of radius 0.3, drawn as a fresh
  pool and lit by the world. A short thick neck of blood (`PLAIN_ROPE`, 0.12 wide) runs from the wrist or ankle into the
  print, as if the limb were stuck in it.
- **Root:** each print slaps on with a small `PLAIN_SPLASH` and 2 or 3 drops, which replaces the `ANIMUS_CONJURE` burst
  for the plain case.
- **Hold:** on a wall, a thin run of blood creeps down from each print, about 0.4 blocks over 40 ticks, and stops.
  Under a ceiling a drop falls from each print every 15 ticks.
- **Crawl:** a print stays where it was laid. When a limb has moved more than 0.3 blocks from its print, the neck
  stretches and lets go and a new print slaps on under the limb (without the root's splash), so a crawl leaves a trail of
  hand and foot prints, each fading over 40 ticks. At most 12 prints a climber.
- **End:** the necks stretch and snap into drops within 4 ticks, and the prints stay and fade over 40 ticks. The look
  keeps the last contacts for that time.
- At most 16 drops a climber.
- At 16 blocks it reads as a body stuck to the wall by its own wet blood, with no veins.

**Replaces:** `ClingVeinRenderer.render` and `patches` for the plain case, and the plain case of the cling's
`ANIMUS_CONJURE` (the burst sends the plain bit, or `ClingService.root` sends a plain reserved form). New class
`VenousClingLook` (plain).

**Stills:** root at ticks 1 and 3; on a wall at tick 40; a crawl up the wall at tick 30 (the print trail); under a
ceiling at tick 20; tick 2 after letting go; the wall 20 ticks after letting go.

### 5.9 Blood Rush (`blood_rush`, moveset movement press and R cast; WAVE 2, re-material only)

**Kind:** the movement key's press (`MoveService` line 476) and the R cast (`BloodRushManip` line 36), both a keyed `RUSH`
cue for 20 ticks (`BloodRushRules.VISUAL_TICKS`, line 12; `MoveParts` from `ManipulationInit` line 1185). Body-anchored
through `CasterFrame`.

**Moments, from the code:** the surge runs from tick 0 to 3, pumping heartbeat rings from the chest to the feet
(`SURGE_END`, line 14); the launch runs from 3 to 8, streaming the wake (`LAUNCH_END`, line 16); the fray runs from 8 to
20. The heel flame plays to tick 11.

**Today:** `BloodRushGeometry` on the Animus material, with the heel flame on `FLAME`.

**Must become:** **unchanged**, on the plain material when the cue's plain bit is set (RV-23 keeps the basics as built
except their material). The cue's count is 1 today; the plain bit makes it 3 (bit 1). The heel flame stays as the one
permitted secondary-Temper accent (Flammeus is Blood Rush's secondary), and the ground ripple stays though it is a ring.
No new shapes, no light rule. Since the plain material is a byte copy, a plain rush looks exactly as today.

**Replaces:** nothing drawn. New class `BloodRushLook` (plain), which calls `BloodRushGeometry` on `PLAIN` and `FLAME`.

**Stills:** ticks 2, 6 and 14, third person at 8 blocks, side-on, to confirm nothing changed.

## 6. Corrections to the appendix and the spec

1. **Dropped: Living Land.** The spec lists it in the plain kit, but it can never draw plain. It is an Animus heavy
   family (`ManipulationInit` line 145), and `CradleMovesetRules.heavy` only offers a Temper's own families, with plain
   blood's whip as the fallback, so Living Land plays only with Animus set. It has no entity cast (`DRUDGE_UNSUPPORTED`).
   Its looks (`LivingLandRenderer`, the `ANIMUS_CONJURE` at `LivingLandSculpting` line 147, the `ANIMUS_IMPACT` at
   lines 267 and `LivingLandStrikeEntity` line 214) are the Animus brief's. G1 need not put the plain bit on its cues.
   The appendix row stays under Animus.
2. **Added: the plain guard hold** (5.5). It is plain blood's own guard and the most-seen guard in the game, missed by
   both the spec's list and the appendix.
3. **Added: the creature leash** (5.7). The Tendon Line ties it, and it draws Ductilis's marionette string. The Ductilis
   brief must know `MenagerieLeash` stops sending `MARIONETTE_TETHER`.
4. **Added: the cling's root burst** (5.8). It is the shared `ANIMUS_CONJURE` standing in for the cling's own moment,
   which spec section 1 puts in scope.
5. **Carriers G1 is missing:** the spec names the strand, rush, impact and Living Land cues as the plain bit's
   carriers. In fact:
   - The Tendon Line, the cling and the plain guard have no cue: they are drawn from `TendonAnchor`, `ClingState` and
     `GuardService.guarding`.
   - The Riposte arm rides its own `RIPOSTE` cue.
   G1 must carry the bit on:
   - `PacketSyncTendonAnchor`, set when the line roots;
   - `PacketSyncCling`, set at `ClingService.root`;
   - what onlookers read for the guard (the held slot sent through `VerbPresence`);
   - the `RIPOSTE` count;
   - the `RIPOSTE_STRIKE` count, from the parry and from the plain guard's blocked hit;
   - the strand accents (`TAP`, `CRACK`) as well as the held `STRAND` cue;
   - the cling's root burst;
   - the creature leash's form (5.7).
   All of these go in the one protocol bump.
6. **A taut-line bug:** `TendonLineRenderer` draws the cord taut only while the owner channels Absorption (line 69).
   The movement key's `Reel` is not an Absorption channel (`MoveService` lines 264 to 265), and the anchor is set only
   while the haul runs, so today's cord sags through every haul and is never drawn taut. The new look draws the line
   taut whenever it is rooted, which every client can see from the synced anchor without a new signal.
7. **A borrowed material:** Venous Cling's sinews and Living Land's cord sinew draw on the Ductilis shader
   (`OutpouringBrushes.sinew`). The plain looks drop it. The Animus brief should drop it for Living Land too.
8. **Entity casts and echoes:**
   - Vesper's Blood Rush and Riposte strike (`VesperManipulationCoverage` lines 54 and 67) name Animus, so they clear
     the plain bit and draw Animus.
   - A Drudge's Blood Rush draws nothing today (`DrudgeActions.bloodRush` only gives speed), and this pass adds
     nothing.
   - Blood Lash, the Tendon Line and Venous Cling are excluded from Vesper's coverage (lines 43, 44 and 48).
   - No plain-kit memory has an entity cast (none calls `setEntityCast`), so no Will draws one.
   - The Loom has no Temper, so the Loom echoes of the plain-kit memories draw plain: `blood_lash`, `tendon_line`,
     `venous_cling`, `hematic_riposte` and `blood_rush` in `AnimusEchoCasts` lines 27 to 43. They are rebuilt with the
     Animus echo row in wave 2 to send the plain cues with the bit set.
9. **Blood Lash's grade row** (appendix: "a thin red stroke at play distance, on the most-seen Animus attack") is right
   about the look but wrong about the school. With no Temper set it is plain blood's attack. The Animus brief owns only
   its Animus case.

## 7. Out of scope for this school

- The ground-blood waking looks, plain pools included, which are the bar. This brief uses the ground-blood surface; it
  never changes `ground_blood.fsh` or `BloodPoolRenderer`.
- The cast impacts (`CAST_IMPACT`, `CastImpactGeometry`, including the impact the Riposte's melee parry sends through
  `ManipulationParticles.impact`) and the cast outpouring (D-20, RV-23).
- The RV-23 basics as built: Blood Rush keeps its shape (5.9 changes only its material). Sanguine Ward, Sanguine
  Mending, the conjures and the avatar's manifest are not plain-kit looks.
- Casting animations, first-person hand poses and sounds. The lash's whoosh, crack and tap sounds stay.
- Saint and boss fights. Vesper's casts follow item 8 above, with no work on his fight.
- The infusion veins as a look.
- The Sanguine Pressure marks a whip tap or a landed parry lays (BM-61, `HematicRiposteRules.plainLaysPressure`): they
  are Animus's school state, the Animus brief's.
- The claw slash, hit-glow and blood-cell particles the parry and the guard send: they stay as they are.
- Item and weapon models: the Living Staff and its head.
- HutosLib.
- Every number, window, cooldown, price, reach and input in section 5. The looks follow the mechanic's ticks and never
  gate them.
- Entity casts share the look. Any entity that sends a plain-kit cue gets the plain look by the same bit, and the old
  drawing is deleted once no caller is left.

## 8. Done, for every look above

- It reads as plain blood and no other school, and plainly unlike its Animus case, at 8 and 16 blocks, by day and by
  night, in first and third person, and from an onlooker's client.
- It is its own class on `PLAIN` (and `GROUND_BLOOD` for prints) with a source-contract test of its hook, and JVM tests
  for any pure timing it adds (a `PlainLookRules` class, free of Minecraft types, for the drop lifetimes, wobble and
  snap timing).
- It brings no vanilla particle and no new render type built per frame. It stays under about 1,500 quads at its peak.
- The old drawing it replaces is stored in `removed_assets/2026-12-07-manipulation-looks/` with a manifest line, once
  no case still calls it.
- Its final stills are listed below.

## Stills of record

Filled in by the builder.

| Look | Stills |
| --- | --- |
| 5.1 Blood Lash heavy | |
| 5.2 Blood Lash light | |
| 5.3 The crack | |
| 5.4 Riposte parry | |
| 5.5 Plain guard | |
| 5.6 Tendon Line | |
| 5.7 Creature leash | |
| 5.8 Venous Cling | |
| 5.9 Blood Rush | |

## Lessons from the pilot

Filled in after the pilot, before wave 2.
