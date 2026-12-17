# The Cortical Storm (design, 2026-12-08)

## Intent

The Cortical Drift has islands, nerve cables and a brain, and nothing in its sky. The owner asked for
thunderstorm clouds across the whole biome around the brain, drawn by a shader, "similar to cardinal rite clouds if
not even better/bigger", with lightning bouncing between the nerves and the clouds. He then asked for a way that is
more performant and more dramatic than the rite method, and approved the one below with its layout.

## Goals

- A storm that encloses each Vagrant Mind's archipelago: a cloud deck above, a deck below in the void, a storm wall
  beyond the outer ring, all turning slowly around the brain like a hurricane with the brain in the eye.
- Lightning that goes nerve to cloud, crawls through the cloud, and comes back down to a nerve, lighting the cloud
  from inside where it enters and leaves.
- One draw per frame for the clouds. No billboards, no per-frame sorting, no per-frame geometry.
- A landmark from far off: from outside, the storm reads as one great thunderhead standing in the End.

## Non-goals

- No gameplay: no damage, no weather state, no change to the Naeglerophaeon fight. The storm is steady.
- No new sound files in this pass (see "Sound").
- No change to the islands, cables, Mind or the existing node-to-node arcs of `CorticalArcManager`.
- No volumetric raymarch against the depth buffer, and no scaled-up rite puff cards as the main cloud.

## Anti-goals (a build that does these has failed)

- Flat fog wall, grey rain cloud, or soft featureless blobs. The 2026-12-08 looks pilot was rejected as "blobby,
  disjointed, less polished": billows need torn edges, fine wisps and real light and shade.
- Noise contour lines or thick strands in the cloud ("spaghetti").
- Black on black between strikes. The quiet storm must still read as cloud.
- Red. This is nerve tissue, not blood: violets, near-black and pale lilac only.

## Approaches

1. **Cloud shells computed in the shader (chosen).** One sky-stage draw. For each pixel the fragment shader finds where
   the view ray meets the storm's fixed world-space volume and takes a few noise samples there. World anchored, true
   parallax, no sorting; strikes are uniforms, so the cloud lights from inside.
2. **Volumetric raymarch against depth.** Best close up, most expensive, needs depth-texture access the mod uses
   nowhere else, most likely to break on other drivers. Rejected.
3. **Scaled-up rite puff cards.** Hundreds of huge sorted translucent cards over a 560-block biome: heavy overdraw,
   CPU sorting, flat when flown past. Rejected as the main cloud.

The owner picked 1 with the layout sketched in chat (upper deck, lower deck, wall, brain in the eye).

## What exists today (verified)

- `hemomancy:cortical_drift` is an End biome (`BiomeInit`, TerraBlender). Fog colour 0x241B3D, sky 0x07060D.
- `CorticalArchipelagoFeature.mindCandidates` finds Vagrant Mind placement candidates from the structure set's
  random-spread math and keeps those whose centre biome is the Drift. Islands orbit each at 155 to 280 blocks,
  Y about 84 to 152; the Mind starts at Y 96 to 140 and is about 100 blocks in radius.
- `CorticalArcManager` (server, End only) scans 72 blocks around each player every 10 ticks for up to 24
  `synaptic_node` blocks and arcs nearest pairs with `LightningTesterSpawner` (violet 0xE8C77BFF over pale 0xFFF2E6FF).
- Nothing on the client draws sky, fog or weather for the Drift.
- The rite sky wound (`RiteSkyWound`, `cardinal_rite_sky_wound.fsh`, `HemoRenderTypes.cardinalRiteSkyWound`) is the
  nearest pattern for a sky shader with its own uniforms record. `RiteAirLayer` is the pattern for fog events.
  `CardinalRiteFogLightning.strike` is the client bolt idiom (outer and inner bolt on HutosLib `BoltRenderer`).

## The storm's shape (all numbers live in one pure rules class, `CorticalStormRules`)

The anchor is a Mind's centre column (x, z). Heights are absolute Y, not relative to the Mind, because the Mind's own
height varies and the decks must clear every island.

```
              Y 312  ________________________________________
                     ~~~~~~~~ upper deck, 72 thick ~~~~~~~~~~      throat: within 70 blocks of the axis
              Y 240  ~~~~~~~~~~~~~~\  throat  /~~~~~~~~~~~~~~      the deck funnels up and glows
        wall  |                                              |  wall
   r 360..432 |     island ---nerve--- island                |
              |            (  MIND  )                        |
              Y 28   ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                     ~~~~~~~~ lower deck, 72 thick ~~~~~~~~~~
              Y -44  ________________________________________
```

- Cavity: radius 360 around the anchor, Y 28 to 240. (First drawn at radius 340, Y 28 to 204; the real-biome pass
  measured a generated Mind's crown at Y 214 and an outer island 300 blocks out, so the ceiling and wall moved out.
  The shader also keeps billows from hanging more than 28 blocks into the cavity.)
- Shell: 72 blocks thick on every side.
- Turn: the cloud pattern turns once around the axis about every 9,600 ticks, with spiral arms in the decks (a log
  spiral in the density, warped by noise), not a shear that winds up over time.
- Throat: over the brain the upper deck thins, funnels upward and carries a steady pale-violet glow. This is the
  storm's own light source for quiet moments. It is not a hole to the plain End sky.
- Range: full strength while the camera is within 900 blocks of the anchor, fading to nothing at 1,200.

## Cloud rendering

- Class `client/render/world/cortical/CorticalStormRenderer`, called from `WorldEffectDispatcher` in the `AFTER_SKY`
  block (no other `RenderLevelStageEvent` subscriber). One camera-centred box, translucent blend, drawn over the
  cleared depth. As built, it writes depth (`gl_FragDepth`) only where the cloud turns opaque, as the rite sky wound
  does: the world in front of the cloud draws over it, and the islands and Mind inside the storm stay hidden from
  outside and from above the decks. (The first build wrote no depth and the inside of the storm drew over the cloud.)
- Shader `shaders/core/world/cortical_storm.{json,vsh,fsh}`, registered in `ShaderInit`; one static render type in
  `HemoRenderTypes` whose uniform shard reads a uniforms record held by the client state (never a type per frame;
  `RenderTypeCachingGuardrailTest`).
- Per pixel: build the world view ray, find where it enters the shell (from inside the cavity: where it leaves the
  cavity; from outside: where it enters the outer cylinder; from inside the cloud: at the eye), close in on the big
  swells' surface, then march 2 × `Detail` fixed steps through the shell, front to back, stopping when nearly opaque
  (five steps sliced the cloud into contour bands). Density is layered noise in
  storm-turned coordinates with erosion at the billow edges. Light per step: throat glow, a rim light from the cavity
  side, and every live flash with distance falloff, so a strike reads as a lit volume, not a tinted card.
- Shared noise comes from `shaders/include/noise/` (`haze_noise.glsl` has `hash13`, `valueNoise3`, `fbm3`); new
  noise two shaders would share goes there too (`ShaderNoiseIncludeGuardrailTest`).
- Uniforms: time, storm turn angle (worked out on the CPU in double and wrapped, so a long-lived world does not
  jitter), camera position relative to the anchor, overall presence, `Detail`, the view rotation, and eight flashes
  as vec4 (xyz relative to the anchor, w intensity already decayed).
- Trap: at `AFTER_SKY` the model-view stack is identity, so vertices are multiplied by the event's model-view matrix
  on the CPU (as `renderBloodMoonSky` does). The shader therefore cannot read world direction from `Position`; pass
  the view rotation as a uniform or the direction as a vertex attribute.
- Time is `AnimationTime` (freezes under `/tick freeze`).
- Palette: body 0x0B0812 rising to the biome fog colour 0x241B3D on lit billows, rim 0x6B4FA8, flash core 0xFFF2E6
  falling off through 0xC77BFF.
- Client config (`HemoClientConfig`): `renderCorticalStorm` (default true) and `corticalStormDetail` (3 to 8,
  default 5; the shader takes twice this many samples).

## Inside the cloud

`client/event/CorticalStormAir`, modelled on `RiteAirLayer`: when the camera is inside the shell, terrain fog closes to
about 24 blocks and takes the cloud colour, pulsing with nearby flashes. Inside the cavity a near strike lifts the fog
colour a little and briefly (an overlay, so subtle).

## Lightning

Server: `CorticalArcManager` keeps its node-to-node arcs. On a player's scan, when at least one node is in range, it
has a 1 in 5 chance (about one every 50 ticks) to send that player one `CorticalStormStrikePacket` naming node A,
optionally a second node B within 128 blocks, and a seed. It is sent to that player only: this is ambience, and a
per-player rate keeps a crowd from multiplying it.

Client: `client/render/world/cortical/CorticalStormLightning` stages one bounce from the payload, in ticks:

| Tick | What happens |
|------|--------------|
| 0 | Leader from node A up (or down) to P1 on the nearer deck face, jittered up to 18 blocks sideways |
| 2 | Flash at P1 |
| 3 to 9 | The flash crawls through the cloud from P1 to P2 (at most 90 blocks away), with one or two side flickers |
| 9 | Return stroke from P2 to node B, flash at P2 |
| 11 | A nerve arc from B back to A along the cable line, in the existing nerve palette |

With no B, the bounce ends after the crawl. Bolts are HutosLib `BoltRenderer` outer and inner pairs in the nerve
palette, thick enough to read over 60 to 120 blocks. A flash lives about 14 ticks with a double flicker.

As built: each stroke is a HutosLib `BoltParticleData` that kinks every 3 blocks, drawn in three layers on one seeded
path (a wide translucent violet sheath, the violet channel, a pale core), its width growing with its length, with
two to four thinner forks leaving points on that same path; the channel is struck again twice over about six ticks
with new forks, so it flickers. The crawl is light moving through the cloud with two short stubs of bolt under the
deck face. Flash light grows with depth into the cloud, so front billows stand dark against a lit interior, and the
colour rolls off softly instead of clipping to white.

Client only, no payload: sheet lightning (a flash somewhere on the visible shell every 12 to 40 ticks, no bolt) and,
about every 160 ticks, one cloud-to-cloud bolt along a deck face with its flash. At most eight flashes are live; a new
one replaces the weakest.

## Where the storm is (sync)

- `common/worldgen/terrain/cortical/CorticalMinds`: the candidate lookup lifted out of `CorticalArchipelagoFeature`
  so the feature and the sync share one copy.
- Every 40 ticks the server finds each End player's nearest Drift Mind within 1,280 blocks and sends
  `PacketSyncCorticalStorm` (the anchor, or none) only when it changed (`LastSent`, cleared through
  `TransientServerStateEvents`). No login resend of its own: `LastSent` already resends after a dimension change.
- Client state `client/data/CorticalStormClientState` holds the anchor, the eased presence and the flashes, and is
  cleared with the other session state in `ClientSessionEvents`.
- Both payloads are client-bound, registered through `ClientPayloadHandlers::dispatch` with bodies in a
  `client/network/Clientbound*Handlers` class; `PROTOCOL_VERSION` is bumped and `payload-registry.txt` rewritten.

## Sound

A strike plays a muffled thunder on the client, delayed by distance, using an existing sound event that fits
`docs/SOUND.md`. If nothing in the mod fits, the builder leaves strikes silent and adds an `OPEN_QUESTIONS` row; an
authored thunder is a later sound pass.

As built: the mod has no thunder event, so strikes play vanilla `entity.lightning_bolt.thunder` at pitch 0.5 to
0.65, late by distance (17 blocks a tick) and silent past 260 blocks; `OPEN_QUESTIONS` row CS-9 asks for a hearing.

## Proof

- `corticalStormReviewClient` (row in `gradle/review-clients.gradle`, `CorticalStormClientReview` in `src/gameTest`):
  a staged scene with a forced anchor and scripted strikes for iteration, then stills in a real generated
  archipelago. Stills: across the cavity to the wall; up into the throat; down onto the lower deck; three moments of
  one bounce (entry flash, crawl, return stroke); a quiet moment; inside the deck; and the thunderhead from 600
  blocks outside.
- The builder reads every still, iterates two to four rounds, and reports what still reads weak. The bar is polish
  beside the rite fog and sky wound: fine structure, light and shade, motion that reads as weather.
- A fresh client launch proves the shader compiles on the real GPU (offline validators miss driver errors).
- JVM tests for the pure rules (shell geometry, the deck point for a node, the bounce timeline, flash decay and
  replacement, nearest-Mind choice) and the payload registry. Existing guardrails stay green.

## Docs

`docs/HEMOMANCY_REFERENCE.md` §28.5, `wiki/Cortical-Drift.md`, the guardrail index in
`docs/architecture/ARCHITECTURE_STANDARDS.md` if a rule is added, and play-and-tune rows in `docs/OPEN_QUESTIONS.md`.

## Builder's calls (mine, not the owner's)

Every number above; the throat instead of an open eye; strikes sent per player; thunder from an existing event or
none; the two config entries; absolute deck heights. Accepted in review (2026-12-08): the ceiling at 240 and radius
360, depth writing where the cloud is opaque, and 2 × `Detail` samples.

## Revision 2 (2026-12-08, the owner's correction): cloud banks, not a shell

After seeing the shell the owner said: "I was thinking less of a shell and more like an actual ... disjointed fog/clouds
around the space especially the islands and the brain itself, not just 1 big shell." He then chose to drop the shell
outright: open End sky around the banks. Everything above about the shell (decks, wall, throat, cavity numbers, the
`AFTER_SKY` box) is superseded by this section; the sync, strike payload, bolts, flash lighting, palette and anti-goals
stand.

- **What it is:** separate, torn cloud banks of very different sizes (about 12 to 90 blocks) hanging inside the
  archipelago, with open End sky between them. A ragged collar of banks around the brain; banks wreathing the
  undersides and rims of islands; thin wisps along nerve cables; free banks drifting slowly around the brain.
- **Not:** evenly scattered same-size puffs, a ring, a ceiling, or anything that reads as one enclosure.
- **Where they are:** a pure, deterministic plan (`CorticalCloudBanks`) from the archipelago's own island and hub nodes
  and the Mind's centre, so every client agrees. The server sends the nodes (position and radius) and the Mind's
  centre with the anchor. Attached banks sway in place; free banks orbit the axis slowly.
- **Drawing:** after terrain, from `WorldEffectDispatcher`, so a bank can sit in front of one island and behind
  another. Each bank is a bounded volume marched in the shader, drawn back to front, depth tested, no depth write.
  Density is thinned to nothing where a known island or the brain sits, so no hard cut line shows where cloud meets
  terrain. One static render type; per-bank values ride the vertices.
- **Budget:** at most 40 banks drawn, nearest and largest first, the rest faded out by distance; target under 1.5 ms
  at default detail at 1280x720 on the owner's GPU.
- **Lightning:** a node strikes into the nearest bank; the light flickers inside that bank, hops to one or two
  neighbouring banks, and a return stroke comes down to the second node. Each bank lights from inside on its own.
  Client-only sheet flashes pick random banks.
- **Inside a bank:** the fog closes in and pulses, as before, by bank membership.
- **Removed:** the shell, its rules (`inShell`, the cavity and deck numbers, `deckPoint`, `crawlEnd`, `turnAngle` as a
  shell turn) and its tests, the `AFTER_SKY` draw, the outside-thunderhead stills.

### As built (revision 2, 2026-12-09)

- **Plan.** `CorticalCloudBanks.plan(mindX, mindY, mindZ, nodes, cables)`, pure and deterministic, gives 80 to 130 banks
  (kinds `COLLAR`, `RIM`, `WISP`, `FREE`), each with a centre, three radii (largest 12 to 90, none thinner than 3), a
  yaw, a seed and, for a free bank, an orbit (radius, phase, an integer period of 7,200 to 16,800 ticks, so it wraps
  exactly). Collar: 4 to 6 clumps at uneven angles, 2 to 5 banks each, one or two of 70 to 90 blocks. Rims: about half
  the islands, 1 to 3 banks beside or under each. Wisps: about a third of the cables, 2 to 3 thin banks along each.
  Free banks fill to at least 60. No bank is centred inside an island or the brain (tested).
- **Sync.** `PacketSyncCorticalStorm` carries the Mind's centre with its height and the archipelago's nodes (centre,
  radius, depth, hub) and cables; `PROTOCOL_VERSION` 84. The nodes come from `CorticalArchipelagoFeature.plan`, the one
  planning path the feature itself uses (cached; biome source and density function only). The Mind's height is its
  structure start's origin when that chunk is loaded, else Y 118; the client replans in place when it arrives.
- **Drawing.** After the translucent blocks (last in `WorldEffectDispatcher`'s stage), up to 40 banks back to front in
  one batch; per-bank values in 40 matrix uniforms named by the vertex's UV0; the march stops at a copy of the scene's
  depth (`TextureTarget.copyDepthFrom`, as `OutpouringScreenPasses` does), which is what keeps cloud behind an island
  from drawing over it. `corticalStormDetail` + 2 samples a bank. The brain is not cut out by an ellipsoid (that drew a
  halo); depth alone eases cloud out against it.
- **Removed.** The shell, `inShell`, the cavity, deck, wall and throat numbers, `deckPoint`, `crawlEnd`, `turnAngle` and
  their tests, and the `AFTER_SKY` draw.

### Pass b8 (2026-12-09, the owner's four fixes)

- Dark storm bodies: light falls only on the skin that faces it (brain, above, flashes), so each bank has a lit edge
  and a near-black heart; extinction raised from 0.28 to 0.42.
- More and clumped: 80 to 130 banks; collar clumps of 5 to 9 overlapping banks, 26 to 62 blocks wide; rim banks
  massed on one side of an island; free banks tend to follow each other in phase.
- A thin haze fills the archipelago between the banks: one faint 380 by 150 block volume round the brain, drawn
  first in the same batch (kind 9 in the shader, taking one of the 40 draw slots), lit by the brain and by flashes.
- Strikes rise: `CorticalCloudBanks.strikeTarget` takes the nearest bank above the node, a level or lower one only
  when none above is within reach.
- The hatch on lit cloud came from the gradient-noise march offset; it is now a light per-pixel hash. Far banks
  thin as well as pale into the haze, so none stands as a flat dark cut-out. The wisp kind check in the shader was
  off by one (it thinned free banks, not wisps) and is fixed.
