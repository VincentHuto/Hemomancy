# Lux look brief

Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`, written 2026-12-07 from the approved design
(`docs/superpowers/specs/2026-12-07-manipulation-looks-design.md`), its appendix, the survey
(`.superpowers/sdd/2026-12-07-manipulation-visuals/school-lux.md`, `check-lux.md`) and a fresh read of the code. This
brief is the instruction every Lux builder follows and the yardstick the Lux reviewer judges by. Where it and the
appendix disagree, this brief holds (section 6 says why). Paths are under
`src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/main/resources`, `docs/` or `build/`.

## 1. Identity

**Lux is light the body secretes, shaped by lens and prism.** (owner, 2026-12-07)

The blood leaves the body as a bead and turns to light. That light gathers into lenses, runs as beaded threads, splits
into bands at a prism and lies on things as caustics. It is warm: Lux is choleric (`docs/LORE_REFERENCE.md` 4.2, hot and
dry, yellow bile), so its light carries a bile gold, never a cold blue-white.

**It must not read as:**
- a plain glow: a soft card, a bloom or a fuzzy orb standing for the effect;
- a white bar: a flat beam of even white with nothing inside it;
- a laser: a thin hard line, above all one with a red core;
- red glass, red streaks or red drips (the moveset looks today);
- angel wings of fine filaments;
- Flammeus fire (no flame tongues, no orange), Ductilis current (no forked bolts), or Congeatio ice (no cold blue, no
  frosted white crystals);
- silver, brass, bronze, copper or bell metal. A mirror here is a pale gold sheen.

**The bar** is the ground-blood waking of 2026-12-07 (`docs/GROUND_BLOOD.md`, "The Lux ladder"): the prism sweep
(`client/render/world/PrismSweepGeometry.java`), the lens pool (`LensPoolGeometry.java`) and the faceted eye
(`FacetedEyeGeometry.java`). Read all three before building. They read as Lux because they have a structure (facet
lines, a three-edged solid, caustic rings, split bands) and a warm split palette. Every look below must reach that bar
and must still not look like those three: the waking owns the ground prism that turns a full circle, the faceted lens
disc lying in a pool, and the gold wire gem on a stalk.

## 2. Staging for stills

The looks review client (`looksReviewClient -PlooksOnly=lux`, Task G2) stages every Lux shot this way.

- **Time and light.** Day at 6000 (noon, clear). Night at 18000 (midnight, clear). No torches in frame; light comes only
  from the look and the sky.
- **Floor.** Lux is a light school, so its hard case is a pale floor in daylight, where white on white vanished before.
  - Day: a 32 x 32 floor of calcite.
  - Night: the same floor in polished deepslate.
  - The Lux trace and the glint's bank need a wall: a 7 x 4 wall of the same block as the floor, standing 6 blocks ahead
    of the caster, turned 45 degrees off the look.
- **Bodies.** Zombies with NoAI, Silent and PersistenceRequired, facing the caster.
  - Line looks (the Reveal, the glint, the searchlight, the Verdict, the Unclosing Eye): three bodies down the look at
    6, 9 and 12 blocks, each 0.5 block off the line, alternating sides.
  - The glint's bank: one body round the wall's end, reachable only by the banked leg.
  - Cone and area looks (Prismatic Reproof, the Beacon, Radiant Wake, the spear blast): four bodies at 6 to 8 blocks,
    spread 3 blocks either side of the look.
  - Looks that spend Illuminated (the payoff, the spear lunge's pass) start with the bodies lit by a Reveal.
  - Lumen Suture: the caster is the target (health set to 10 before the cast), so the stitches are on the caster. The
    ally case is captured once with the onlooker harness in Task F1.
- **Cameras.** Each moment is captured in both views:
  - first person, from the caster's eyes;
  - third person, from 8 and from 16 blocks off the caster, 45 degrees to the right of the look, 2 blocks above the
    floor, aimed at the middle of the look's reach;
  - for the beams (the Reveal, the glint, the searchlight, the Verdict, the Unclosing Eye) one more third-person shot at
    16 blocks, 90 degrees off the line (side-on), since side-on is where the old beams thinned to nothing.
- **Names.** `build/looks-review-client/screenshots/lux/<id>-<moment>-<view>-<light>-<dist>.png`, as Task G2 fixes. The
  moments for each look are the ones named in its section below.

## 3. Materials

### Today

- **Material:** `LuxUmbraBatch.Material.LUX`, render type `LuxUmbraRenderTypes.LUX`, built once by
  `SchoolRenderTypes.create` with `POSITION_TEX_COLOR`, translucent blend (not additive). `LuxUmbraRenderTypes` also
  holds Tenebris's `UMBRA` type, so it is a shared file: the Lux author does not edit it.
- **Shader:** `src/main/resources/assets/hemomancy/shaders/core/world/manipulation_lux.{json,vsh,fsh}`
  (`ShaderInit.MANIPULATION_LUX`), noise from `include/noise/value_hash.glsl` and `flow_noise.glsl`. The shader adds no
  hue: colour is the vertex colour.
- **Vertices:** through `MaterialQuads` (`seedTile` for seeds), using the `LuxUmbraGeometry` primitives `card`,
  `ribbonPath`, `stream` and `ground`. A look under `client/render/world/looks/lux/` reaches them through whatever bridge
  Task G1 makes public; no private copies.
- **Shape ids the Lux shader reads today:**

  | id | name | what it draws on Lux |
  | --- | --- | --- |
  | 0 | `RIBBON` | a filament about a fifth of the quad's width inside a faint wide skirt |
  | 1 | `WISP` | a curling current |
  | 2 | `POOL` | the soft warped blob (use it for glow cards) |
  | 3 | `EYE` | two arcs, a lens outline |
  | 4 | `FOCUS` | a tight warped core |
  | 5 | `BEAM` | the filament, tighter core |
  | 6 | `RIPPLE` | a thin ring |
  | 7 | `SLASH` | the soft blob (it is not a cut on Lux) |
  | 8 | `WHITE_BEAM` | the filament, tighter still |
  | 9 | `LUX_SHELL` | a sphere shell with no edge mask: a hard square on a flat card, never use it on a card |
  | 10 to 15 | (Mortem, Animus and Umbra ids) | the soft blob |

- **Other Lux shaders**, out of scope here: `core/item/lux_glint` (the Living Spear's item sheen) and
  `core/screen/cast_lumen` (the outpouring's screen pass).
- **The material is shared.** Congeatio's pale strands, the cast impact, the Mycophant gaze and Seraphae draw on it. So
  every existing id above keeps drawing exactly as it does: the shader is add-only.

### New shapes (add-only)

Add these branches to `manipulation_lux.fsh` ahead of the final `else`, and nothing else in that file. Ids 0 to 15 are
not touched. Name them as constants in one Lux class under `client/render/world/looks/lux/` (for example
`LuxShapes`), not in `LuxUmbraGeometry`. Use only GLSL the existing school shaders already use, and prove the shader with
a client launch.

| id | name | what it draws |
| --- | --- | --- |
| 16 | `LUX_BEAD` | a string of secreted beads along the quad: bright gold-cored droplets about every fifth of its length, joined by a thin film, the beads swelling and creeping along with time |
| 17 | `LUX_LENS` | a cut lens on a flat card: a bright rim ring, six to eight facet lines from heart to rim, a clear face and a hot spot at the heart |
| 18 | `LUX_FACET` | a hard-edged facet plate: a crisp bright border (an edge mask, never the blob), a clear face and one soft sheen band that slides diagonally across it with time |
| 19 | `LUX_CAUSTIC` | a caustic web: a net of bright, thin, wavering cells, as light through moving water, over a faint fill that falls to nothing at the quad's edge |
| 20 | `LUX_SPECTRUM` | a split band: across the quad's width a white centre, gold either side and pale rose at the edges, with crisp seams and at least six tenths of the quad's width filled, so it reads at a half-width of 0.2 in daylight. It writes these three hues itself, multiplied by the vertex colour, so draw it with a white tint |
| 21 | `LUX_COLUMN` | a dense beam body: a flat-topped core half the quad's width at about 0.85 alpha with a crisp edge, slow currents moving through it, and a narrow soft skirt. It is for beams that must read as a body by day; never draw it alone (it would be a white bar) |

Lessons that hold for every builder:
- `RIBBON`, `BEAM` and `WHITE_BEAM` draw a filament a fifth of their quad. A line that must read at 16 blocks is drawn on
  `LUX_COLUMN`, `LUX_BEAD` or `LUX_SPECTRUM`, or its quad is five times the width you want to see.
- `LUX_SHELL` is a hard square on a card. Use `POOL` for a soft card.
- The blend is translucent, so a pale look on a pale floor needs contrast from colour (gold, ochre) and from structure
  (rims, facet lines, beads), not from more white.
- No additive render type is added for this pass.
- The shader's closing edge fade (`manipulation_lux.fsh` lines 65 and 66: every shape but 9 fades over the outer 0.045
  of the quad) applies to the new ids too. A crisp border (`LUX_FACET`, `LUX_LENS`'s rim) sits just inside it, about
  0.06 in from the quad's edge, or the fade eats it.

## 4. Colour

- **Base tint:** white `0xFFFAEF`.
- **Accent pair:**
  - **bile gold `0xFFD27A`**: the hot accent, for cores, beads, lens hot spots and rims (the waking's gold);
  - **lens ochre `0xB8862E`**: the depth accent, for facet lines, the outer edge of a rim and the shadow side of a bead,
    so a look keeps an edge on calcite at noon. It is the shadow side of gold light, never orange and never a metal:
    it must not read as brass or bronze, and next to Flammeus it must read as light, not flame.
- **The split:** pale rose `0xFFD2C4` appears only as the outer band of a prism split (`LUX_SPECTRUM`, split rays), as the
  waking draws it. It is never a core, a rim or a body.
- **Plain blood** shows only where the mechanic is blood, drawn on the plain-blood material from Task G1, never on
  Animus:
  - the secretion: a bead of liquid blood at the Staff head or palm on the release tick, which turns to gold within
    0.3 block and 2 ticks;
  - the glint's fizzle (a tap it could not pay for): a dull dark bead that does not turn;
  - the Specular Pane's veins, from the forearm to the pane's base, turning gold where they enter the glass;
  - Lumen Suture's wound seam on the body it mends, which the stitches draw shut.
  Nowhere else. No clot threads, no crimson edges, no crimson heart. `LuxUmbraGeometry.CRIMSON` (`0xF0566A`) and the
  moveset's `CLOT 0x7A1020` leave every Lux look.
- **The secondary Temper** shows only once: Hematic Flare's (Flammeus) as a thin flicker of heat on the searchlight's
  focus knot at full heat, drawn on the Lux material in a warm tint (a Lux look names no other school's material,
  `ManipulationLookGuardrailTest`). No other Lux look draws its secondary: the Unclosing Eye's Ductilis gold nerve bead
  and the Suture's Ductilis secondary are not drawn.

## 5. The looks

Each section gives the id and kind; the mechanic's moments in ticks read from the code (class and line); what it looks
like today; what it must become; the classes it replaces; and its round. Class names under
`client/render/world/looks/lux/` are this brief's; where Task G1 already named a class, G1's name holds.

### Reserved forms

Task G1 appends `LUX_LOOK_1` to `LUX_LOOK_8` to `ManipulationVisuals.Form`. Several Lux moments share the old point
`FLARE` today, which the anti-goals forbid ("a shared burst serving as several manipulations' looks"). They are split
by changing only which form the server sends, with the same positions, radius, ticks and count, except where a row
says otherwise (`LUX_LOOK_5` merges two sends, section 5.12; `LUX_LOOK_8` is a new cue, section 5.5):

| form | moment | sent from today |
| --- | --- | --- |
| `LUX_LOOK_1` | Illuminated spent (the payoff and the Lux reaction burst) | `damage/SchoolCombatEvents.java:255`, `damage/SchoolReactions.java:100` (`FLARE`) |
| `LUX_LOOK_2` | Radiant Wake's pulse mark on a lit body | `common/manipulation/lux/RadiantWakeManip.java:80` (`FLARE`) |
| `LUX_LOOK_3` | Radiant Wake's mend | `RadiantWakeManip.java:120` (`LUX_MENDING`) |
| `LUX_LOOK_4` | the Living Spear's light blast | `common/item/harbinger/tool/living/LivingSpearCombatEvents.java:73` (`FLARE`) |
| `LUX_LOOK_5` | the Living Spear lunge's pass through a lit body | `LivingSpearLunge.java:128` and `:131` (`FLARE` and `WHITE_VERDICT`, sent as one) |
| `LUX_LOOK_6` | the searchlight (keyed, same payload) | `FlareBeamSculpting.java:157` (`STRAND_ACCENT` `BEAM`) |
| `LUX_LOOK_7` | the searchlight's flash | `FlareBeamSculpting.java:181` (`STRAND_ACCENT` `PIERCE`) |
| `LUX_LOOK_8` | Prismatic Reproof's prism (one cue a cast, new) | none: today the cast sends server particles (`PrismaticReproofManip.java:63` to `73`) |

If Task G1 instead routes `STRAND_ACCENT` accents to a school's registrar by the cue's school code, the searchlight and
the flash keep their cues and `LUX_LOOK_6` and `LUX_LOOK_7` stay spare. Once every sender has moved, the point `FLARE`
has no sender: its drawing (`LuxUmbraGeometry` case `FLARE`, the non-line branch) is deleted and stored. `FLARE` sent as a
line stays the Reveal.

### 5.1 Hematic Flare, R: the Reveal (`hematic_flare`, R cast)

**Moments.**
- Release: tick 0, the paid cast (`HematicFlareManip.java:56`). It refuses before paying when no body is in the line
  (`:47`).
- Line: one `FLARE` burst from the eye to the first block or full reach (`:68`), radius 0.6, alive 18 ticks
  (`FlareRevealRules.java:14`). Reach 24 blocks before Sanguine Reach and Bright Eyed (`:10`).
- Contact: every body the caster may harm that the line passes is Illuminated for 180 ticks before Bright Eyed's
  lengthening (`:12`) and loses invisibility, a boss excepted (`HematicFlareManip.java:61`). Nothing is wounded.
- Today's look races the core out in 2 ticks (`FlareRevealGeometry.java:32`) and frays to tick 18.

**Today.** A thin white line with a pink-red under-thread and beads, from the Staff head to the wall. In a still it
cannot be told from the glint.

**Becomes.** A beaded thread of secreted gold light (`LUX_BEAD` over a narrow `LUX_COLUMN` core) leaves the Staff head
as a blood bead and races out in 2 ticks. Where it passes each body, a lens (`LUX_LENS`, about 0.6 block, facing the
caster) forms on the body's chest and lays a ring of caustic light (`LUX_CAUSTIC`) on it, so the reveal is read on the
bodies, not on the line. From tick 6 the thread parts into its beads, which drift up and burst into small split glints
by tick 18. At 16 blocks the lenses on the bodies and the gold bead line are what read; it is warmer, wider and slower
than the glint's white needle and never kinks.

**Replaces.** `FlareRevealGeometry` (the `FLARE` line case in `LuxUmbraGeometry`). New class `FlareRevealLook`. The lenses
are found on the client along the line; nothing new is sent. The client cannot read the server's harm rule, so it marks
living bodies other than the caster within the cue's radius of the line that are not allied to the caster (the client
test `LivingSpearLunge.lit` already uses); a stray lens on a body the server did not light is accepted as a look-only
guess and never feeds anything back.

**Round.** Wave 1.

### 5.2 Hematic Flare, light: the glint (`hematic_flare`, moveset light)

**Moments.**
- Click in the weapon grip: tick 0 (`FlareGlintLight.java:79`). Cooldown 12 ticks (`FlareGlintRules.java:23`).
- Trace: first leg to 12 blocks, banked leg 8 more, width 0.35 (`FlareGlintRules.java:13`). One bank at most.
- Cue: one `FLARE_GLINT` burst a leg (`FlareGlintLight.java:166` to `176`), alive 8 ticks. Strike 0 to 1, hold 1 to 3,
  fray 3 to 8 (`FlareGlintRules.java:39`).
- Contact: an unlit body is struck for 1.5 and Illuminated 60 ticks, or 120 when banked (`:19`); a lit one is struck
  for 2 and warms the focus. A miss and a fizzle (a tap it cannot pay for) send the same form with their outcome in the
  count.

**Today.** A hairline needle, kinked at the bank, with a red clot thread that dominates by day; a star of spokes on the
body. Reads as a red laser.

**Becomes.** A white needle with a body: a `LUX_COLUMN` core of about 0.06 visible half-width inside a `LUX_SPECTRUM`
sheath out to about 0.15 visible half-width, so the whole needle is about 0.3 block across and is no hairline at 16
blocks; no clot thread. At the bank a mirror flash lies flat on the wall face (a `LUX_FACET` plate about 0.5 block, gold
rim; the cues carry no normal, so the face's normal is the difference of the second leg's heading and the first's,
which the mirror rule makes exact) and a short split fan leaves the kink along the new heading, so the bank reads as light turned by a surface. At a
struck body a star of crossing gold spokes and a small `LUX_LENS`; a lit body that took heat gets two more spokes and an
ochre-rimmed knot. A miss lays a small caustic splash on the block. The fizzle is the plain-blood bead at the Staff head
that never turns. The kink and the white body tell it from the Reveal.

**Replaces.** `FlareGlintGeometry`. New class `FlareGlintLook`. `FlareGlintRules` and `LuxLooksRules` timing stay.

**Round.** Pilot.

### 5.3 Hematic Flare, heavy: the searchlight, its primed state and its flash (`hematic_flare`, held Sculpting)

**Moments.**
- Begin: tick 0 (`FlareBeamSculpting.java:113`). The look opens over 6 ticks (`StrandRenderer.java:433`, `open`).
- Hold: every tick the beam marks bodies it crosses (Illuminated 100, outlined 80, a body re-marked after 10 ticks:
  `FlareBeamRules.java:15`) and heats the focus. Reach is 2.5 x the verb's reach, width 1.0 (`:11`).
- Pulse: every 10 ticks (`VerbSculpting.java:20`) the keyed cue is refreshed (`FlareBeamSculpting.java:148`, `:155`),
  alive 18 ticks (`:70`). Heat rides in the cue's `to.x`, primed in `to.y`.
- Heat: cold to full over 50 ticks on one body (`LuxFocusRules.java:11`); kept 20 ticks after the last feed, then falls
  (`:21`). Primed: 10 ticks on the focus at full heat (`FlareBeamRules.java:34`, `:68`).
- Flash (attack button): needs heat 0.3 (`:17`), 20-tick cooldown (`:27`) and the focus in the beam; 2 to 8 damage
  before Crimson Mastery, blinds 60 ticks; one burst at the focus's middle toward the look, radius 1 + heat, alive 14
  ticks (`FlareBeamSculpting.java:181`).
- End: release retires the cue (`:199`). A primed release looses the White Verdict (`:204`, section 5.4) only when the
  hold was no quick release and lasted 20 ticks, the Verdict is known and off its cooldown, and its price is paid
  (`FlareBeamRules.java:61`, `FlareBeamSculpting.java:208` to `213`); otherwise the beam just closes. The look shows
  primed and never promises the Verdict.

**Today.** A soft cone with a hard white core that the material thins to a filament; side-on it reads as a line, and
when heated a red Flammeus flame ribbon runs on the `FLAME` material from 0.55 of the length to the beam's end
(`StrandRenderer.java:441`; the appendix's "near half" came from a still, the code draws the far part). Primed adds a
crimson heart and a clot thread. The flash is the shared strand pierce.

**Becomes.**
- *Beam:* light leaves the palm through a ring lens (`LUX_LENS`, 0.35 block, facing along the beam) as a wide cone built
  of three crossed `LUX_SPECTRUM` sheets with a `LUX_COLUMN` core, so it is a cone from the side as well as from behind.
  Where it lands, a caustic pool (`LUX_CAUSTIC`, about 1.3 block) sits on the block or the body.
- *Heat:* heat is focusing. As heat rises the cone's far end converges to a burning point on the focus body: the core
  narrows and turns from white to bile gold, and at full heat a gold knot burns on the body with the one thin Flammeus
  heat flicker at the knot (Lux material, warm tint; the `FLAME` ribbon goes).
- *Primed:* the ring lens at the palm throbs on the heartbeat and the knot becomes a cut lens with six short gold spokes,
  so "let go now" reads without a meter. No crimson.
- *Flash:* its own Lux burst, not the strand pierce. The knot bursts as a starred lens flash: one bright `LUX_LENS`
  growing to 1.2 block over 2 ticks, eight split spokes and a ring, fraying by tick 14.
At 16 blocks the cone reads by its pale sheets and the pool, by day on calcite by its gold core and ochre lens rims.

**Replaces.** `StrandRenderer.beam` (the Lux searchlight), `FlarePrimedBeamGeometry`, and the Lux branch of
`StrandRenderer.pierce`. New classes `FlareSearchlightLook` (beam, heat and primed) and `FlareFlashLook`. Other schools'
pierce is untouched.

**Round.** Pilot.

### 5.4 White Verdict (`white_verdict`, R charged, and the Flare's level-4 form)

**Moments.**
- Charge: R held up to 60 ticks (`WhiteVerdictManip.java:25`); the charge cue is `VERDICT_CHARGE`
  (`ManipulationVisuals.java:242`), refreshed by the charge packet.
- Release: tick 0 (`:42`, `:53`). One `WHITE_VERDICT` burst from the eye along the look (`:73`), alive 40 ticks (`:32`)
  with the afterglow lifecycle (`ManipulationVisualRenderer.java:82`).
- Size: reach 8 + 16 x charge, half-width 0.25 + 1.25 x charge (`:30`). Contact: every hostile body seen in the line,
  3 + 9 x charge damage, cashing Illuminated.
- From the searchlight: loosed at full charge from the eye on a primed release (`FlareBeamSculpting.java:215`).
- Also sent by the Living Spear's lunge (section 5.12, moved to `LUX_LOOK_5`) and by Vesper as a point strike (section 6).

**Today.** A broad white bar with a pink bloom at the caster and a small gathering card with five streams. No prism, no
mark on what it struck.

**Becomes.**
- *Charge:* light is secreted at the Staff head: gold beads well out of it and swell and merge into a cut lens
  (`LUX_LENS`) on the head that grows from one bead to 0.6 block over the charge, with a short beaded run (`LUX_BEAD`)
  from the head into the lens. Nothing is drawn in from the air: today's five inward streams are a vacuum shape and go.
- *Release:* the lens fires a judgement through itself. A `LUX_COLUMN` body as wide as the damage line, its edges split
  into gold and rose (`LUX_SPECTRUM` sheets on both sides), struck full length in 2 ticks. Standing lens rings
  (`LUX_LENS` facing along the line) every 3 blocks, so the line reads end-on and side-on.
- *Contact:* each struck body takes a facet burn: an ochre-rimmed gold mark on its chest that holds 20 ticks. The cue
  names no bodies, so the client marks those whose eyes lie within the cue's radius of its line, as the server's test
  reads (`WhiteVerdictManip.java:64`, `:65`), with the Reveal's client ally rule (5.1).
- *After-image:* a strip of spent light (`LUX_CAUSTIC`, dimming from gold to ochre) lies on the ground under the line
  through the afterglow. It is gold, not crimson (the colour call of 2026-12-07 replaces the 11-11 audit's crimson
  after-image).
At full charge the column is 3 blocks wide (half-width 1.5) and reads at any distance; at no charge (half-width 0.25)
the lens rings and the facet burns carry it. It must not look like the Unclosing Eye's narrow pulsed beam or the
searchlight's cone.

**Replaces.** `LuxUmbraGeometry` cases `WHITE_VERDICT` and `VERDICT_CHARGE` (and the private `beam` helper once
nothing calls it), and the `VERDICT_CHARGE` formation motes (`ManipulationAmbientParticles`, the `_CHARGE` burst on
arrival). New class `WhiteVerdictLook`. `ManipulationUndulation` (line 39) bends `VERDICT` and `VERDICT_CHARGE` vertices
today, which would warp lens rims and facet edges: the builder drops those two forms from its beam set when the looks
land (a shared file, edited by the builder, not the author).

**Round.** Wave 1.

### 5.5 Prismatic Reproof (`prismatic_reproof`, R cast)

**Moments.**
- Release: tick 0 (`PrismaticReproofManip.java:38`); cooldown 50 ticks (`ManipulationInit.java:651`).
- Cone: 14 blocks (`:26`), half-cone where the look's dot is at least 0.72, about 44 degrees (`:27`).
- Contact: every visible body in the cone is struck for 4 (doubled on Illuminated by the school payoff); each gets one
  `VERDICT` burst from the eye to its eye, radius 0.25, alive 12 ticks (`:56`).
- Today the server also scatters ten HutosLib `glow` particles through the cone (`:63` to `73`).

**Today.** Thin white beams from the eye to each body with crimson edge ribbons, and a scatter of glow motes. Named for a
prism and draws none.

**Becomes.** A bead of secreted light at the Staff head (the palm without a Staff) opens into a small three-edged prism
of light on the head, its long axis across the look (about 0.5 block, gold edges, `LUX_FACET` faces), and holds still:
white light enters its back face from the Staff and leaves as a fan of three bands (`LUX_SPECTRUM`, white, gold, rose)
spreading through the cone to its reach. The prism sits on the Staff, not floating at the brow, so it is no construct
beside the caster and does not cover the first-person view. Each struck body takes one band that bends
onto it and ends in a facet burn with a small caustic ring; with no body struck the fan still runs to 14 blocks and
frays. Split glints run along the band edges as they fray (tick 4 to 12) in place of the glow motes. It must not look
like the waking's prism, which stands out of a pool and turns a full circle; this one is small, on the Staff head, and
does not turn.

**Replaces.** `LuxUmbraGeometry` case `VERDICT` and the server's glow scatter. The cast sends one `LUX_LOOK_8` cue (from
the eye to the eye plus the look scaled to 14, radius 0.72 for the cone's dot, 12 ticks) and keeps its `VERDICT` bursts
per body. New class `PrismaticReproofLook` (handles both forms). The `ManipulationUndulation` note in 5.4 applies to
`VERDICT`.

**Round.** Pilot.

### 5.6 Hematic Beacon, R (`hematic_beacon`, R cast)

**Moments.**
- Release: tick 0 (`HematicBeaconManip.java:37`): the beacon stands where the look meets a block, or at full reach in
  open air, up to 20 blocks before Sanguine Reach and Bright Eyed (`:26`, `:43`), radius 8 before Bright Eyed (`:27`,
  `:50`), for 160 ticks (`:28`, `:51`). Cooldown 160. The area is a box of that half-size, not a sphere
  (`ManipulationReactiveEvents.java:490`); the look draws the radius as a disc. Its radius is read from the cue, never
  the constant 8.
- Pulse: at tick 0 and every 20 ticks (`ManipulationReactiveEvents.java:445`): ally players inside heal 0.8 and take
  Resistance for 30 ticks; bodies the owner may harm inside are Illuminated 30 ticks (`:486` to `499`). A pulse is
  skipped while the owner is not in the level (`:488`). Each pulse sends a `BEACON` burst whose life is the beacon's
  remaining ticks (`:489`). `BEACON` is keyed by its point (`ManipulationVisualRenderer.java:62`, `sameSource`), so the
  client keeps one cue, refreshes its end each pulse and keeps its birth: the look's age runs from the first pulse the
  client saw, and a pulse falls on every 20th tick of it (today's look reads `age % 20` the same way).
- End: tick 160, or the owner logs out (a zero-tick `BEACON` retires it, `:544`).

**Today.** A bobbing gold glow card, a tall wisp card, two thin rising streams (one crimson) and a ripple ring on the
floor; a rite-style boundary ring at the radius (`ManipulationBoundaryStyle`, the `BEACON` row); a hovering mote every
12 ticks (`ManipulationAmbientParticles.ambient`); and a Lux accent each pulse. Exactly the glow the identity forbids.

**Becomes.** A standing body of light: a column of secreted light rises from the ground point to 2.8 blocks over the
first 8 ticks (`LUX_COLUMN` core in a `LUX_BEAD` sheath), crowned at 1.35 blocks by a lighthouse lens: three stacked
`LUX_LENS` rings, ochre-rimmed, turning one full turn every 40 ticks. Each pulse the lens throws one sweeping gold band
(`LUX_SPECTRUM`) out across the radius and a caustic ring runs out to the radius over 10 ticks. A faint caustic disc
(`LUX_CAUSTIC`) covers the radius the whole time, with a brighter rim at the cue's radius so the area reads. Over the
last 10 ticks of the cue's life (tick 150 to 160 for a cast; read from the cue's end, so a Loom echo's 60-tick beacon
folds too) the lenses fold and the column draws down into the ground. A passing beacon (count 2: the entity and Drudge
casts, section 5.15) draws one sweep and no column. The look tells it by the count, never by the life: a cast's last
pulses also carry 40 ticks or less. It must not look like the waking's lens pool, which is a disc lying in blood with a
shaft.

**Replaces.** `LuxUmbraGeometry` case `BEACON`, the `BEACON` rows of `ManipulationBoundaryStyle` and
`ManipulationAmbientParticles.ambient`, and on the server the `luxRelease` tendril and `ManipulationParticles.accent` on
this cast (`HematicBeaconManip.java:54`, `:55`) and the accent each pulse (`ManipulationReactiveEvents.java:500`). New
class `HematicBeaconLook`.

**Round.** Pilot.

### 5.7 Hematic Beacon, held: the Lux trace (`hematic_beacon`, held Projection Sculpting)

**Moments.**
- Begin on a face: tick 0 (`LuxTraceSculpting.java:92`). Pulse every 10 ticks (`:44`): 3 cells a pulse by hand
  (`:47`), up to 48 cells (`:49`), each a `LuxTraceBlock` laid through `PlayerBlockEdits` (`light`, `:155` to `:161`).
  No cue is sent: the client sees only the blocks.
- Each trace gives light 13 - 3 x fade (`common/block/harbinger/ground/LuxTraceBlock.java:44`) and fades a step every
  1200 ticks, out after step 3 (`:21`, `:24`).
- Drawn by `client/render/world/GroundRunRenderer.java` (kind `LUX`, colour `0xFFE6A8`, `:47`): a core strip and a halo
  strip per face on `GROUND_RUN_GLOW`, alpha 0.9 - 0.16 x fade times a weak travelling wave (`:201` to `204`).
- Each pulse also puts four `HemoParticleData.glow` at the origin (`LuxTraceSculpting.java:142`).

**Today.** Thin pale-gold lines on the block grid with a wave too weak to see.

**Becomes.** Light written on stone as a secreted line. The strips stay in the block's 16-pixel grid and on the run, but
each cell's centre carries a small `LUX_FACET` glint that flares in sequence, a bright run of beads travelling across
the pattern every 40 ticks, so a trace reads as alive at 16 blocks and in daylight. The client knows no origin or order
for a pattern, so the run's phase comes from the cell's position, as today's wave does, only strong. Each end of a run
(a face with one join) carries a small crawling gold bead; the client cannot tell a held run from a finished one, so
the bead stays until the trace fades. Fading steps dim the beads first and the strip last.

**Replaces.** The `LUX` kind's drawing in `GroundRunRenderer` (gouges and veins are untouched) and the pulse's glow
particles (`LuxTraceSculpting.java:142`). New class `LuxTraceLook`, which `GroundRunRenderer` calls for `LUX` faces and
which draws on the Lux material; `GroundRunRenderer` stays the only drawer of lit runs (`AGENTS.md`), and the call into
it is a shared-file edit the builder makes.
The woken Lux pool's slight step lays this same block (`LuxTraceSculpting.light`), so its trace changes with this one;
that is accepted, because the trace is the Beacon's own look and the waking borrows it.

**Round.** Wave 1.

### 5.8 Lumen Suture (`lumen_suture`, R cast)

**Moments.**
- Release: tick 0 (`LumenSutureManip.java:37`); cooldown 120. Target: the nearest hurt ally player within 12 blocks
  (`:26`, `:40`), else the caster (hurt or not).
- Contact at once: Absorption 200 ticks (`:28`), Blindness, Wither, Necrosis and Obscured removed, heal 2 (`:51`).
- Thread: a tendril from caster to target (`:55`; `HemomancyTendrilEffects.sutureConfig`, grow 6, hold 12, fade 10,
  `HemomancyTendrilEffects.java:36`).
- Body: `LUX_MENDING` attached to the target, radius 0.5, alive 28 ticks (`LumenSutureManip.java:56`), and a Lux accent
  at the target's middle (`:57`).
- `Form.SUTURE` is drawn by `LuxUmbraGeometry` but sent by nothing.

**Today.** Five thin wavy streams rising round the body (alternating white and crimson) and a tendril. The weakest heal
look in the mod; no stitch.

**Becomes.** A suture. A beaded gold thread (`LUX_BEAD`) leaves the caster's palm and runs to the target over the
tendril's 6 grow ticks. On the target's chest a thin plain-blood seam (about 0.6 block, slanted) shows at tick 6, and
five stitches of light are drawn across it one every 3 ticks: each a short bright needle stroke (`LUX_COLUMN`, gold
core) crossing the seam with a bead at each end, pulling the seam shut. By tick 21 the seam is closed and gone, and the
stitched line glows gold and frays upward as beads to tick 28. At 16 blocks the zigzag of stitches on the torso and the
thread read. Self-cast puts the stitches on the caster's own chest (third person) and along the forearm (first person).

**Replaces.** `LuxUmbraGeometry` case `LUX_MENDING`, the dead case `SUTURE` (its drawing deleted; `Form.SUTURE` itself
stays in the enum, since forms are encoded by ordinal), and on the server the suture tendril
(`HemomancyTendrilEffects.lumenSuture`, `:55`) and the accent (`:57`) on this cast. New class `LumenSutureLook`. Radiant
Wake's mend leaves `LUX_MENDING` (section 5.10).

The attached cue knows only its target today (`to` is the target's own position), so the thread needs the caster: the
cast sends the same `LUX_MENDING` cue through the `attached` overload that carries a point, with `to` the caster's eye
(same radius, ticks and count). The look draws the thread only when `to` lies more than 0.5 block from the target's own
eye, so a self-cast and a cue with no caster (a Loom echo, a burst rooted on its point) draw the seam and stitches alone.

**Round.** Pilot.

### 5.9 Specular Pane (`specular_pane`, moveset guard)

**Moments.**
- Raise: sneak and hold use in the weapon grip. Raise 0 to 3 ticks, veins grow over 1.5, the membrane spreads 1 to 3
  (`SpecularPaneRules.java:58`, `LuxLooksRules.java:23`). Fresh for 6 ticks after a raise (`SpecularPaneRules.java:24`).
- Hold: upkeep every 10 ticks (`:37`); the keyed `SPECULAR_PANE` cue is refreshed with it, alive 16 ticks (`:51`;
  `SpecularPaneGuard.java:301`). The pane turns at most 20 degrees a tick toward the look (`SpecularPaneRules.java:16`).
- Struck (a melee blow glared): 6 ticks (`SpecularPaneRules.java:58`; `SpecularPaneGuard.java:276`).
- Return (a shot turned back): two `PANE_RETURN` bursts, in 2.5 blocks and out 4 blocks, alive 8 ticks, each leg 2 ticks
  (`SpecularPaneRules.java:55`, `:56`; `SpecularPaneGuard.java:306` to `314`). The count adds 4 for a fresh pane and 8
  when the return is aimed back at a lit shooter (`:53`).
- Lower: 5 ticks (`SpecularPaneRules.java:58`); a zero cue retires it (`SpecularPaneGuard.java:144`).

**Today.** A kite of nearly clear membrane with a thick red clot rim; it reads as a red glass shard and almost vanishes
by day.

**Becomes.** A mirror of light. The kite's face is a grid of six rows of four `LUX_FACET` plates on the pane's own axes
(never camera-facing), each with a crisp gold edge and a pale gold sheen band that slides across as the caster turns.
The rim is a gold bead edge (`LUX_BEAD`) with an ochre outer line. The veins from the forearm keep their place and stay
plain blood until they enter the pane, where they turn gold. Struck: the facets flare from the contact outward in a
ripple over 6 ticks. Fresh: a white sweep runs base to tip. Return: the incoming leg is dull gold, the outgoing leg a
split band (`LUX_SPECTRUM`), since a reflection disperses; an aimed return's outgoing band is brighter and ends in a
small `LUX_LENS` at its tip (today it draws a crimson line, which goes). Side-on at 16 blocks the rim reads as a bright gold line.

**Replaces.** `SpecularPaneGeometry` (both forms). New class `SpecularPaneLook`. `SpecularPaneClientState` and the pose
are untouched.

**Round.** Wave 1.

### 5.10 Radiant Wake, R channel (`radiant_wake`, R cast, continuous)

**Moments.**
- Start: tick 0 (`RadiantWakeManip.java:56`); the wings unfurl over 5 ticks (`RadiantWakeRules.java:8`).
- Pulse: every 20 ticks of the channel (`ManipulationChannelManager.java:21`): the `RADIANT_WAKE` cue is refreshed,
  alive 25 ticks (`RadiantWakeRules.java:10`; `RadiantWakeManip.java:63`). Within 7 blocks (`:41`) every hurt ally
  player and the caster, when hurt, heal 1 (a `LUX_MENDING` cue on each, 24 ticks, `:117` to `:120`), lit enemies take
  1, and every enemy is Illuminated 40 ticks with a point `FLARE` on it, radius 0.6, 14 ticks (`:80`).
- Gliding: the cue is refreshed in its gliding pose every 10 ticks (`:128`).
- End: the channel ends; the cue runs out.

**Today.** Two fans of five filament feathers (0.055 half-width, drawn at about 0.01 block) with crimson undertones and
gold tip beads over a root glow. Barely there by day; angelic, not prismatic.

**Becomes.** Wings of secreted light grown from the shoulder blades: each a fan of five broad faceted vanes
(`LUX_FACET`, 0.25 to 0.35 block wide, outer vanes longest), rooted on the back so they are part of the body, with gold
bead edges and a split fringe (`LUX_SPECTRUM`) along each trailing edge. The vane roots meet the back with no gap and
light runs out from the shoulder blades into them, so they read as the body's own light, never as a construct floating
behind the caster (`docs/MANIPULATION_VISUALS.md`, "Casting outpouring"). They beat slowly as now. On each pulse a lens
ring (`LUX_LENS` laid flat) runs from the chest out to 7 blocks over 8 ticks, showing the reach; each lit enemy takes a
small lens mark (`LUX_LOOK_2`) and each mended body a single stitch of light (`LUX_LOOK_3`, the suture's stitch at one
fifth the size). At 16 blocks the two bright vane fans, about 1.5 blocks each, read. No crimson.

**Replaces.** `RadiantWakeGeometry`. New classes `RadiantWakeLook` (wings, pulse ring) and `RadiantWakeMarkLook`
(`LUX_LOOK_2`, `LUX_LOOK_3`).

**Round.** Wave 1.

### 5.11 Radiant Wake, move: the glide (`radiant_wake`, moveset move)

**Moments.**
- The movement key held in the air; pulse every 10 ticks, 5 mL (`WakeGlideRules.java:30`, `:31`).
- Cue: keyed `WAKE_GLIDE`, refreshed each pulse, alive 16 ticks (`:45`; `WakeGlideMove.java:184`), its count the pose
  (cruise, stoop, pull-up).
- Light: each pulse lights bodies within 4 blocks out and 6 down for 60 ticks (`:31`, `:32`), each with a crown cue
  alive 10 ticks (`:45`; `WakeGlideMove.java:175`). The crown blooms over 3 ticks (`LuxLooksRules.java:46`).
- Streams from the soles drop 0 to 6 ticks and fade 6 to 12 (`WakeGlideRules.java:47`).
- End: a zero cue (`WakeGlideMove.java:145`, `:154`).

**Today.** The Wake's faint wings flattened, with crimson clot threads trailing and dripping from the soles. Reads as
Animus.

**Becomes.** The new Wake wings (section 5.10), flattened and steady. From the soles, beads of secreted gold light
(`LUX_BEAD`, short) fall and burst into small caustic splashes (`LUX_CAUSTIC`) on the ground below, so the glide shows
what it lights. A stoop stretches the falling beads into split streaks (`LUX_SPECTRUM`) leaning back along the travel;
a pull-up trails them low behind. A crown is a small `LUX_LENS` disc over the lit body's head with a short beaded
thread from the disc down to the head, blooming in 3 ticks and gone by 10. The crown cue is keyed to the lit body and
carries nothing of the glider, so no thread runs up to the caster. No clot thread.

**Replaces.** `WakeGlideGeometry`. New class `WakeGlideLook`. `WakeGlidePlayerPose` is untouched.

**Round.** Wave 1.

### 5.12 Living Spear, the Lux weapon form (`conjure_spear`, weapon form)

Only the spear's light bursts are in scope. Its item model, its `lux_glint` sheen and its flick conjure
(`WeaponConjureGeometry`, an RV-23 conjure) are not.

**Moments.**
- Blast: a hit with the spear's Lux charge full spends it (`LivingSpearCombatEvents.java:49` to `69`): an area of
  5 blocks (`LivingSpearLuxRules.java:8`), one burst at the body's middle, alive 24 ticks (`LivingSpearCombatEvents.java:73`).
- Lunge pass: the lunge strikes an Illuminated body, spends its light and passes through
  (`LivingSpearLunge.java:110` to `133`): a point flare radius 1.8, alive 16 ticks (`LivingSpearLuxRules.java:19`, `:20`)
  and a `WHITE_VERDICT` line 3 blocks long through the chest, half-width 0.45, 16 ticks.

**Today.** Both are the old point `FLARE` (a Fresnel sphere and hairline rays), plus a short Verdict bar for the pass.

**Becomes.**
- *Blast (`LUX_LOOK_4`):* the stored light discharges from the struck body: a `LUX_LENS` on it flashes to 1.5 blocks,
  and six split blades (`LUX_SPECTRUM`) run out along the ground to 5 blocks over 6 ticks, showing the area, over a
  fading caustic disc.
- *Pass (`LUX_LOOK_5`, one cue for what was two):* a beaded thread runs through the body along the lunge, and the body's
  spent light peels off it as a shell of small facets (`LUX_FACET`) that scatter behind along the heading and fray by
  tick 16.

**Replaces.** The point `FLARE` and the `WHITE_VERDICT` use on these two moments. New class `LivingSpearLightLook`
(both forms). The blast's cue keeps its point, radius 5 and 24 ticks. The pass's one cue is the old Verdict line's
points (from the chest less 1.2 blocks of heading to the chest plus 1.8), with the flare's radius 1.8 and 16 ticks, so
the look has the heading and the body's chest (1.2 blocks along from its start).

**Round.** Wave 1.

### 5.13 Unclosing Eye, the beam (`unclosing_eye`, R charged, Saint gift)

The eye is Seraphae's (`UnclosingEyeGeometry` docs; D-1 spec 3.2). Its aperture (`EYE_CHARGE`, `EYE_APERTURE`) and the
growth on struck bodies (`EYE_GROWTH`) are kept as built. Only the beam's body is rebuilt.

**Moments.**
- Charge: up to 50 ticks, half needed (`common/manipulation/saint/UnclosingEyeRules.java:12`, `:13`).
- Beam: 40 ticks (`:14`), pulses every 5 ticks (`:15`), reach 12 + 12 x charge (`:16`), half-angle 4 degrees (`:17`),
  sweeping toward the look at 5 degrees a tick (`:19`). The keyed `EYE_BEAM` cue is refreshed every tick, alive 6 ticks
  (`UnclosingEyeManip.java:158`), its count the pulses so far.
- End: tick 40, then the Lapse and the slit (`EYE_APERTURE`, 50 and 200 ticks, `UnclosingEyeRules.java:34`).

**Today.** A wide white sheath with side rays and a gold nerve bead per pulse. Strong from first person and at night,
faint side-on.

**Becomes.** The same beam with a body that holds side-on: two crossed sheets and a `LUX_COLUMN` core in place of the
single camera-facing sheath, and each pulse sends a `LUX_LENS` ring travelling out along the beam instead of the lone
bead. The sheath still widens with range and the first-person rules stay (the beam starts below the crosshair, the
sheath fades within 2 blocks of the camera). It must stay narrow and pulsed, unlike the Verdict's column.

The beam draws on the Lux material only: today's gold nerve bead runs on the Ductilis material
(`CanonGiftDraw.gold`), the eye's secondary, and goes with the bead.

**Replaces.** The `EYE_BEAM` branch of `UnclosingEyeGeometry`. New class `UnclosingEyeBeamLook`. The Lux registrar also
registers `EYE_CHARGE`, `EYE_APERTURE` and `EYE_GROWTH` (Task G1's guardrail lists all four eye forms under Lux); those
three keep calling `UnclosingEyeGeometry` unchanged.

**Round.** Wave 1.

### 5.14 Illuminated spent: the Lux school payoff (passive)

**Moments.**
- Payoff: a hit that spends Illuminated (`damage/SchoolCombatEvents.java:245` to `258`): one burst at the body's feet,
  radius 1, alive 16 ticks.
- Lux reaction: a Lux hit that bursts the states on a body (`damage/SchoolReactions.java:68` to `76`): one burst at its
  middle, radius 3 (`SchoolReactionRules.java:29`), alive 16 ticks; neighbours take a splash.

**Today.** Both send the point `FLARE` of 2026-09-15: a Fresnel shell, eighteen hairline rays and focus cards. A
sparkler, still fired on every payoff.

**Becomes (`LUX_LOOK_1`, both moments).** The light the body wore is spent: its outline cracks into facets
(`LUX_FACET`, about 0.2 block) that flash once at tick 1 and fall away from the body as a ring of shards, with one short
gold shaft (`LUX_COLUMN`) straight up from the body over ticks 0 to 6. The radius sets the size: the reaction's shards
scatter to 3 blocks over a caustic ring. It must not look like the cast impact's starburst, which lands with every hit
and stays as built.

**Replaces.** The point `FLARE` on these two moments. New class `IlluminatedSpentLook`.

**Round.** Wave 1.

### 5.15 Entity casts and Loom echoes of the Lux memories (entity-only and other)

The spec's call: entity casts send the same cue as the player's cast, so they draw the new look and the old drawing can
be deleted. Only the forms and positions sent change; no damage, range or timing.

| caster | memory | today | becomes |
| --- | --- | --- | --- |
| Vesper, Wills (`EntityCasts.java:248`) | Hematic Flare | a point `FLARE` at the target, 18 ticks, with `luxRelease` | the Reveal: `FLARE` as a line from the caster's eye to the target's eye, radius 0.6, 18 ticks, drawn by section 5.1; the `luxRelease` call (`:257`) goes. The entity cast wounds its target (3) where the player's Reveal does not; only the look is shared |
| Vesper, Wills (`EntityCasts.java:278`) | Prismatic Reproof | one `VERDICT` at r 0.25 | `LUX_LOOK_8` from the caster's eye toward the target, then the `VERDICT` band, section 5.5 |
| Vesper, Wills (`EntityCasts.java:264`) | Hematic Beacon | nothing drawn | one `BEACON` burst at the caster's feet, 40 ticks, count 2 (a passing beacon), its radius the cast's reach (32 scaled), drawn as one sweep by section 5.6 |
| Drudges (`DrudgeActions.java:222`, `:290`, `:300`, `:312`) | Flare, Reproof, Beacon, Suture | nothing drawn | the Flare: the Reveal line from the Drudge's eye to the struck monster's. The Reproof strikes every monster in its box, not a cone: one `LUX_LOOK_8` toward the nearest struck, then a `VERDICT` to each. The Beacon: a passing `BEACON` (count 2, 40 ticks) at the work centre, radius the action's radius. The Suture: `LUX_MENDING` on the mended player with `to` the Drudge's eye (section 5.8) |
| Somatic Loom (`client/render/tile/harbinger/crafting/echo/LuxUmbraEchoCasts.java:20` to `28`) | all nine | the spear's echo is Ferric's `FERRIC_CONJURE`; the Flare's is the old point flare with `luxRelease`; the Beacon's and the Suture's add `luxRelease`, a suture tendril and Lux accents; the rest use the forms above | the spear's echo sends `WEAPON_CONJURE` with the spear's weapon code (`WeaponConjureRules.encode`) if `WeaponConjureGeometry` draws a cue with no keyed caster, else `LUX_LOOK_4` at the echo's hands; the Flare's echo sends the Reveal line from the echo's eyes to its target; the Wake's echo sends `LUX_LOOK_2` in place of its point flare; the Suture's echo sends `LUX_MENDING` with `to` the echo's chest; the `luxRelease`, tendril and accent calls go where a new look covers them; the others follow their forms |

`LuxUmbraEchoCasts` also holds Tenebris's echoes. The Lux author writes only its Lux half (lines 20 to 28 and the
methods under `// Lux`); the builder applies the Lux and Tenebris edits to it in turn.

**Round.** Wave 1, after the looks they point at.

### 5.16 The cue expiry mist (`LUX_MIST`, passive)

**Today.** `client/render/world/ManipulationMotes.java:79` to `83` puffs `LuxUmbraEffects.mist` as every
`LuxUmbraGeometry` cue expires (the Reveal excepted): a generic soft puff. `LuxUmbraGeometry.handles` covers Tenebris's
forms too, so the skip is by the Lux registrar's own forms, never by that shared test.

**Becomes.** Each new look ends with its own fray, so the expiry hook skips every form the Lux registrar owns.
`LUX_MIST` itself is not restyled: the outpouring (`OutpouringAccents`, `OutpouringBrushes`), the morphling strains and
`ManipulationAmbientParticles` puff it too, and they are out of scope.

**Round.** Wave 1, with each look it stops following.

### Stills (filled by the builder)

For each look above, the builder records here the final stills (one line each: file and what it shows) and what still
reads weak. Those lines go to the Lux play row in `docs/OPEN_QUESTIONS.md`.

## 6. Corrections to the appendix

**Dropped (out of scope by the spec's calls, not rebuilt):**
- *Lux cast impact* (`CastImpactGeometry`): the cast impact stays as built (RV-23, D-20).
- *Lux cast outpouring:* the outpouring stays as built (RV-23).
- *LuxWaking turn and touch (`WOKEN_LENS`)* and *LuxWaking faceted eye and answer*: the ground-blood waking looks are the
  bar and out of scope; their weak spots are play row GB-15.
- *LuxWaking prism sweep:* at the bar (as the appendix says).

**Changed:**
- *Lux Loom echo casts* and *Lux entity casts* are one section (5.15), and it adds the Drudges: their four Lux actions
  (`DrudgeActions.java:222`, `:290`, `:300`, `:312`) draw nothing today.
- *Lux cue expiry mist:* the appendix asks for a restyle. `LUX_MIST` is shared with the outpouring, the morphling strains
  and the ambient particles, so it is not restyled; the Lux looks stop calling it instead (5.16).
- *White Verdict:* the 11-11 audit's crimson after-image becomes a gold one (the colour call of 2026-12-07).
- *conjure_spear:* only the light bursts and the echo are in scope; the flick conjure is an RV-23 conjure and the model
  and sheen are weapon looks.
- *Unclosing Eye:* only the beam's body is rebuilt; the aperture and growth are Seraphae's and read.

**Added (missed by the appendix):**
- *Radiant Wake's pulse mark and mend* (`RadiantWakeManip.java:80`, `:120`): they borrowed the point `FLARE` and the
  Suture's `LUX_MENDING`. They get their own forms (5.10).
- *Lux reaction burst* (`SchoolReactions.java:76`): a second moment of the school payoff row, with radius 3 (5.14).
- *The searchlight's flash* as its own Lux look, out of the shared strand pierce (5.3).
- *The Beacon's other pieces* (5.6): the appendix's "cards and a ripple" leaves out its rite-style boundary ring
  (`ManipulationBoundaryStyle`), its hover motes (`ManipulationAmbientParticles`) and the Lux accent each pulse
  (`ManipulationReactiveEvents.java:500`); all three go with the new look.
- *The Unclosing Eye's other forms* (5.13): `EYE_CHARGE`, `EYE_APERTURE` and `EYE_GROWTH` register under Lux but keep
  their drawing.
- *Vesper's two Lux variants* (`VesperManipulationCoverage.java:130`, `:146`, sent by `VesperManipulationCaster.java:47`
  and `:51`): `WHITE_VERDICT` as a point strike (radius 1.5, 20 ticks, start and end the same point) and `RADIANT_WAKE`
  as a line burst with no keyed body (radius 1.0, 16 ticks). Today the Verdict's point strike draws nothing (the case
  returns on a zero-length line). The new looks must draw something sensible for these cue shapes without any change to
  Vesper's code: the Verdict's point strike as a judgement column struck down onto the point (the section 5.4 column,
  vertical, 3 blocks tall), and the Wake's line as a lens ring and a beaded thread from start to end. Vesper's fight is
  otherwise out of scope.

## 7. Out of scope, for this school

- The ground-blood waking (`LensPoolGeometry`, `PrismSweepGeometry`, `FacetedEyeGeometry`, `LuxWaking*`): the bar, not
  touched. Its trace is the one exception, by section 5.7.
- The cast impact (`CastImpactGeometry` Lux starburst) and the cast outpouring (`OutpouringSim`, `cast_lumen`).
- The RV-23 basics: Blood Rush, Sanguine Ward, Sanguine Mending, the conjures (the spear's flick included), the avatar's
  manifest.
- Saint and boss fights: Seraphae's fight and anything drawn by her kit outside the player's gift; Vesper's fight beyond
  the cue shapes in section 6.
- Items and weapon looks: the Living Spear's model and `lux_glint`.
- Casting animations, poses (`SpecularPanePlayerPose`, `WakeGlidePlayerPose`) and sounds.
- Mechanics: no number, timing, input, cooldown, price, damage, reach or target changes. The common-side edits are cues
  and their removal only:
  - which form a sender uses (the table in section 5);
  - cues added where an entity cast or a Drudge drew nothing (5.15), and Prismatic Reproof's one `LUX_LOOK_8` (5.5);
  - the Suture's `LUX_MENDING` sent through the `attached` overload that carries the caster's eye (5.8), and a passing
    beacon's count 2 (5.6, 5.15);
  - server-side looks a new look replaces, removed: Prismatic Reproof's glow scatter, the Beacon's `luxRelease` and
    accents (cast and each pulse), the Suture's tendril and accent, the Lux trace's pulse glow, the entity Flare's
    `luxRelease`.
  None of them touches what a cast does; every mechanic test stays green unchanged.
- The worn Illuminated mark (`SchoolStateMarks.illuminated`, drawn by `SchoolStateVisuals`) is not in the appendix and
  stays as built. The Reveal's lenses, the payoff and the facet burns must read against it, not replace it.
- Shared files the Lux looks need touched, edited by the builder under the build lock, never by the author:
  `LuxUmbraGeometry` and `LuxUmbraRenderTypes` (shared with Tenebris), `LuxUmbraEchoCasts` (its Lux half, 5.15),
  `ManipulationUndulation` (5.4), `ManipulationBoundaryStyle` and `ManipulationAmbientParticles` (5.4, 5.6),
  `GroundRunRenderer` (5.7), `ManipulationMotes` (5.16) and `StrandRenderer` (5.3), unless Task G1's registration
  already routes them.
- HutosLib is frozen. The HutosLib `glow` particles leave Prismatic Reproof by being replaced in Hemomancy, not by an edit
  there.
- Entity casts share the new looks (Vesper, the Wills, the Drudges, the Loom echoes): build each look so a cue with no
  keyed player (a burst, an echo) still draws, rooted on the cue's points.
