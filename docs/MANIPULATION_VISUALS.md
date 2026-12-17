# Manipulation visuals: the Hematic Riposte standard

Current standard: 2026-10-09. Hematic Riposte's blood-arm (`client/render/world/HematicRiposteGeometry.java`) is the reference for focal manipulation, rite, boss and impact visuals. Read that file before building or upgrading one. Bring older effects up to this bar when they are touched; do not copy them as templates. Current source remains authoritative; update this page when the standard intentionally changes. For every effect's grade and the upgrade order the owner approved on 2026-11-13 (VX-1), see [the 2026-11-11 visual audit](audits/2026-11-11-visual-balance/manipulation-visuals.md). Eighteen of its rows predate the 2026-11-12 held-form rework and are owed a re-grade; the plan is [chunk 09](owner_answers/09-visuals-particles-and-texels.md). [The older catalogue](archive/audits/MANIPULATION_VISUAL_CATALOGUE.md) is the 2026-10-09 snapshot. The three VX-1 upgrades that would have brought back held forms cut on 2026-11-12 are dropped (2026-11-14); the re-grade of the stale rows is the [2026-11-15 addendum](audits/2026-11-11-visual-balance/2026-11-15-a-row-review-and-regrade.md). Open questions about visuals live in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md): NQ-09-2 (reusing the cut spray art on two R casts) and VX-18 (per-school looks for planted and branded strands).

## Structure

- Give each focal effect its own `final`, package-private, static-only geometry class in `client/render/world/`. It needs `handles(Form)` and a `draw(packet, poses, vertexConsumer, camera, right, up, time, age, alpha, frame)` entry point.
- Hook it into `ManipulationVisualRenderer` **before** the shared `AnimusMortemGeometry` branch. Draw on the school's material (for example `FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS)`) so the school shader and texture supply the colour.
- Build from the `LuxUmbraGeometry` primitives: `ribbonPath` for spines, strands and trails; `card` for camera-facing glows and wisps; `stream` for streaks; `slashOffsets()` for parallel claw marks. Use the `RIBBON`, `WISP`, `FOCUS` and `SLASH` sprites. On Animus, `FOCUS` (4) and `SLASH` (7) draw the glossy droplet Riposte is built on; a core or a cut that should glow asks for `ANIMUS_FOCUS` (12) or `ANIMUS_SLASH` (13). Umbra has `UMBRA_WISP` (14), a round puff of shadow, and `UMBRA_FOCUS` (15), a dark core in a violet rim (VX-4). Shape ids are per shader: Mortem reads 8 and 10 for its own looks.
- Keep timing, encoding and direction maths in a pure rules class with no Minecraft types (`HematicRiposteRules`), so JVM tests can cover it.

## Animation

- Author a full timeline with named phase constants instead of relying on the shared entrance fade. Riposte uses emerge 0–2, sweep 2–6, strike 6–8 and dissolve 8–16 ticks. The shared formation fade swallows the first ticks of a fast effect, so draw at full opacity until the cue retires.
- Ease each phase differently: `HemoEasing.smoothstep` for growth, `HemoEasing.easeInOutCubic` for travel, a `sin` overshoot for the impact.
- End by fraying, not popping: during dissolve, widths grow, alpha falls and strands drift upward.
- The shared tiers (`AnimusMortemGeometry`, `LuxUmbraGeometry`, `ThermalGeometry`, `FerricDuctilisGeometry`) seed each cue through `CueSeed.of(packet, salt)`, salted with the tick the client first saw it, so one caster's repeated casts differ (VX-5, NQ-09-1). Two viewers may see different variants; nothing in the packet carries it.
- Vary each cast: pack a seeded side/tilt into the packet `count` (keep it ≥ 1 so the cue is not treated as empty). Retire the keyed cue before sending a new one (`attached(entity, form, 0, 0, 0)` then the real cue) so rapid recasts replay the whole animation instead of refreshing a dying one.

## Anatomy and layering

Draw from back to front:

1. **Shell:** a broad translucent ribbon (alpha about 0.28) along a cubic-Bezier spine, plus flickering `WISP` cards trailing *against* the motion vector, so the sheath reads as flame-like.
2. **Sinew:** three helical strands twisting round the spine. They taper in three segments (0.07 → 0.05 → 0.035 × scale) and pulse with a heartbeat, `pow(max(0, sin(time * 0.6)), 4)`.
3. **Knots:** `FOCUS` cards at the root, elbow and wrist. The root bursts larger as it erupts.
4. **Business end:** a palm card and four fanned claws. Each claw is drawn in three passes: a thick `SLASH` base, a dark clot-coloured tip, and a thin pale core line. The claws curl inward through the strike.
5. **Motion:** a trail ribbon sampled from the last few poses, and parallel claw streaks on the hit frame.

Give each element its own seeded flicker (`sin(time * 0.9 + i * 1.7 + seed)`) so repeated parts never pulse in lockstep.

## Colour

- Base tint is white (`0xFFFFFF`); the school material provides the hue.
- Add exactly two accents: a hot pale core for highlights (`0xFFD2C4`) and a dark clot for depth (`0x7A1020`).
- The shading comes from contrast between translucent layers (shell, wisps) and opaque ones (sinew, claws). Do not substitute a wider palette.
- Verdigris (`HemoPalette.VERDIGRIS`, 86, 160, 132) is for Unstained effects only, never a blood-side one (VX-8).

## Anchoring

- In the renderer, capture `bodyYaw`, `headYaw`, `scale` and `crouching` on the cue each frame. Root the effect on the body and aim it with the head, so it reads as part of the wearer and crosses the first-person view.
- Express points as world-axis offsets from the wearer's feet so camera-facing cards stay true, and multiply every size by the entity scale.
- In first person, skip the near part of the effect (Riposte drops the first 40% of the spine and the root knot) and lower it slightly so it never walls off the view. Hide the effect when the source entity is invisible.
- Hand- and body-anchored casts take a `CasterFrame` (add the form to `ManipulationVisualRenderer.bodyAnchored`). Its `hand` is the posed third-person main hand, which `CastingAnimationLayer` records every frame, cast or not; in first person it is the drawn cell hand's palm (`FirstPersonPalm`, shared with the cell particles) or vanilla's first-person item position, and unrendered casters fall back to an estimate in front of the eyes. A Living Staff channelling Blood Absorption or Projection sends the same `CELL_HAND` use cue as the bare hands and moves the hand to the staff's drawn head (`CellHandStreams.staffHead`, from `HeldWeaponPose.top`), so streams, absorbed cells and particles all meet there; other players' staff mode is read from that cue because their selected utility is not synced. The 1.21 first-person hand pose already carries the inverse camera rotation, so posed points are world-axis offsets from the camera: never rotate them by the camera again. A cast that forms on a held item should draw on that item's real faces in its real held pose (`HeldWeaponPose`), not on an authored approximation of it. In first person, drop soft `WISP` glow cards near the hand: magnified that close, they turn blocky.

## Impact

- Use a separate short burst form at the contact point (`RIPOSTE_STRIKE`). Encode variants in `count`: radiating rays with a cross-slash for melee, a deflection streak for projectiles.
- Layer HutosLib/Hemomancy accents on top: `PacketHandler.sendClawSlash`, `HemoParticleData.hitGlow` and `bloodCell`. Particles are accents and must stay readable with Minimal particles; the geometry carries the effect.

- Every landed school hit already gets a shared cast impact (`CAST_IMPACT`, `CastImpactGeometry`): a flash, the delivery shape and the school flourish. A bespoke impact layers over it. Build the bespoke one when a manipulation needs its own signature, not to make a hit visible at all.

## Casting outpouring

Casting effects on the caster come from the caster's own blood: it leaves the manipulation's vascular section, veins light under the skin, and the blood turns into the school's material. Never draw detached constructs (wings, figures, rings of shapes) beside or behind a caster. Spells that put their own blood on the body (Riposte, Coronation, avatar, staff forms) are in `OutpouringRules.woundOnly`, so the outpouring steps down to veins and the exit wound.

## Boss telegraphs

Boss telegraphs, hazards and impacts meet the same bar (user, 2026-11-06): a footprint is layered, physical geometry in the boss's own materials, not a flat tint with hairline edges. The "subtle, no spaghetti" limit is for overlays on a body and on the screen, not for attacks. Each Saint draws its moves in its own telegraph pass over the kit's synced footprint, so the drawn edge stays the hit edge (`docs/BOSSES.md`, "A boss's own telegraph pass"). Judge it from the boss camera and from a player's eye, beside Riposte.

## Server and visual split

Visual timing never gates gameplay. The server owns windows, damage and cooldowns, and the presentation timeline is decorative. Pair new geometry with a source-contract test that its renderer hook and draw order are in place, plus JVM tests for the pure rules.

No vanilla `ParticleTypes` in `common/manipulation/`: use a `ManipulationVisuals.Form` or `HemoParticleData`. `ManipulationVanillaParticleSourceTest` fails the build if one comes back. Outside that package the vanilla particle sweep finished on 2026-11-14 (VX-6): `VanillaParticleRatchetTest` allows only the 17 listed files, each for block debris, item crumbs, water or a vanilla fixture's own cue.

## Briefing a look

The standard above says what a good look contains. This is how to get one built, from the ground-blood waking pass of 2026-12-07 (eight schools, built by agents; the owner called it the bar, Lux and Tenebris most of all).

- **Fix the mechanic first, in numbers.** Brief the look of an exact moment ("a shadow leaps to one enemy and clings over its eyes for 120 ticks"), never "an effect for X". Three distinct moments read better than one effect in three sizes.
- **Give the school one line of identity and what it must not be.** Tenebris is ink and shade, not a void or black smoke. Lux is light, lens and prism, not a glow. Mortem is rot, mold and fruiting fungus. Congeatio is frozen blood: crimson under a clear glaze, frosted and cracked white, never plain snow or ice. Ductilis is nerve and live current. Ferric is filings, lodestone and plate. Animus is muscle, vessel and tendon.
- **Require it to read unlike what is already built, and name those looks.** Build a set in sequence so each builder has finished looks to learn the structure from and to differ from.
- **One geometry class a look, on the mod's own materials and particles.** No private shader art.
- **The builder looks at its own stills.** It launches the review client, reads every still and goes round again, two to four times, before it reports. It also lists what still reads weak; those lines go to the owner's play rows.
- **Stage for the school.** Dark effects are shot in daylight on a pale floor. Bodies face the camera when the look is on the face.
- **Pass shader lessons forward.** On the Lux material `LUX_SHELL` (shape 9) has no edge mask and draws a hard square: use `POOL` for glow cards. On the Ductilis material thin `LINE` ribbons wash out in daylight: use widths of about 0.2 to 0.3 with a `GLOW` sheath.
