# Scars

Cerebral scars: how a Harbinger learns one by carving it inside their own Chamber of Will, and how known scars become
the active loadout. Fungal scars (the Mycelial Crucible and the fungal slot) are a separate system and are not covered
here; see `HEMOMANCY_REFERENCE.md` §13.2 to §13.4.

Built 2026-11-29 from the design `superpowers/specs/2026-11-29-scar-carving-in-the-chamber-design.md` and the plan
`superpowers/plans/2026-11-29-scar-carving-in-the-chamber.md`. The build record (one ledger per author and per
integration wave, the baseline, the deleted tests) is `.superpowers/sdd/2026-11-29-scar-carving/`. Mechanics live in
`HEMOMANCY_REFERENCE.md` §13.1 (scars) and §5.7a (the Chamber's Braziers and cracked sky); lore in
`LORE_REFERENCE.md` §4.1.

## What it is

A scar is learned by cutting it into your own brain. There is no scar station, no scar blank and no scar item a player
can hold. The cycle has four steps:

1. **Crack the sky (once).** In your own Chamber, use a Mind Spike on your Arbor of Will. You play the two-handed
   planting pose; on impact the room rumbles, the Spike stays lodged in the trunk, and a crack tears across the sky.
   The Spike is spent. The crack and the lodged Spike are permanent parts of your room. Sneak-use on the lodged Spike
   hides the crack from your sky, and the same again brings it back; a hidden crack cannot be cut.
2. **Light the offerings.** Every Chamber room has four standing Iron Braziers. Each layer of the scar asks for one
   offering. Put it in an empty Brazier in your room by ordinary use and light it with Blood Projection (50 mL).
   Sneaking takes it back. Any lit Brazier inside your room counts, including ones you placed yourself.
3. **Open the cut.** Hold the Vivianite Scalpel in the main hand and a pattern paper naming one Cerebral Scar you do
   not know in the off hand. Hold use while looking at the crack. After 30 ticks of aim the cut opens and your view
   glides out through it.
4. **Carve the layers.** Your view hangs over a model of your brain in a crimson void, with an 8x8 grid on the
   cortex. Release use after opening the cut, then hold it again to lower the Vivianite Scalpel. Move the mouse to
   draw the blade across the cells. The cuts connect into a wound along each stroke and stay visible when you lift the
   blade. When every cell of the current layer is cut, its offering burns, its Brazier goes out, you pay 25 mL and the
   scalpel wears 2. One miniature Brazier per layer sits in an evenly spaced arc above the cortex. The current
   Brazier burns while later offerings wait in their own bowls. When the current one goes out, its offering breaks
   apart and the fragments sink into the groove, spilling light in the layer's colour across the surrounding tissue. When the last layer closes, you learn
   the scar and the camera holds briefly for the final offering before pulling away.

Loadouts work as before: prepare known scars at the Mason's Effigy (500 mL per scar onto Runic Motif Paper), then burn
the prepared Scar Pattern in a lit Iron Brazier with held Blood Absorption (50 mL) to set the active scars. Blank Runic
Motif Paper burned the same way clears them.

### Layers

Every scar recipe (`data/hemomancy/recipe/scar/*.json`) holds one 8x8 grid whose cells are 0 or a layer number, and a
list of one offering per layer. A tier-N scar has N+1 layers. Each layer is drawn as a shape that suits the scar's name
(the Heart's outline and blood drop, the Eye's almond, iris, slit pupil and lashes, and so on).

| Tier | Layers | Layer 1 | Middle | Last |
| --- | --- | --- | --- | --- |
| 1 | 2 | the scar's Temper enzyme | none | the scar's catalyst |
| 2 | 3 | the scar's Temper enzyme | Sanguine Formation | the scar's catalyst |
| 3 | 4 | the scar's Temper enzyme | Sanguine Formation, then an item authored per scar | the scar's catalyst |

The catalyst is the item the scar asked for before the carve existed (`src/test/resources/scar/former-catalysts.txt`).
The eight tier-3 authored items are vanilla and obtainable by Degree 6 with no Saint content: Phoenix feather, Corona
magma cream, Chimera rabbit's foot, Transcendence glowstone, Oblivion soul sand, Descendence snow block, Crucible raw
iron, Eye ink sac. `ScarLayerDataTest` holds these rules.

### Prices

| Tier | Layers | Blood (lighting 50 + closing 25 per layer) | Scalpel wear |
| --- | --- | --- | --- |
| 1 | 2 | 150 mL | 4 |
| 2 | 3 | 225 mL | 6 |
| 3 | 4 | 300 mL | 8 |

A cut outside the current layer's shape is a stray: it costs 5 mL and 1 scalpel durability, shows as a hot slit, and
closes over after 20 ticks. At the Sanguine Reserve floor a stray costs durability only. A stray never undoes a cell
or a layer. The Vivianite Scalpel has 128 durability. Every number is in `ScarCarvingRules`.

### Refusals

The cut refuses, each with its own `message.hemomancy.scar_carving.refusal.<name>` line, in this order: the sky is
uncracked; the crack is hidden; the visit is observational (a dream or guided glimpse); this is not the player's own room; a fight, ordeal
or finale is running; the player is below Degree 4; their blood is inactive; the off hand holds no pattern paper naming
exactly one Cerebral Scar; the scar is already known; it is tier 3 and the player lacks Deep Inscription; the current
layer's offering is not lit in a room Brazier (the message names the item); the player cannot pay the layer's 25 mL.
The Mind Spike refuses on the same room, visit, encounter, Degree and blood checks, and once the sky is cracked.

### Leaving

Press the inventory key (E by default) or sneak to withdraw. The carve also ends when the player dies, leaves their room, their visit ends, an encounter
starts, the scalpel leaves the main hand or breaks, or the paper leaves the off hand. Finished layers are kept on the
player for good (their offerings are spent); the unfinished layer's cells close. Coming back later starts at the next
layer. While the view is out the body kneels in the Chamber with the scalpel raised, movement input is held. A Seat visit has
no clock (2026-11-29), so the carve costs no visit time.

### The first lesson

At Degree 4 with active blood, the Vein-Mason's first lesson gives, through `OwedRewards`: the pattern paper for the
strongest Temper's tier-1 scar, a Mind Spike, every offering that scar's recipe asks for, and a Vivianite Scalpel if the
player carries none and is owed none. A Somnolent Seat stands in the Mason's Respite yard where the station stood
(facing west, its filler above). He tells the player to sneak and sit on it, which starts an ordinary
non-observational visit into their own Chamber. The lesson closes when the scar is known
(`vein_mason_first_scar_learned`). He replaces a lost Mind Spike while the sky is uncracked and the player carries
and is owed none (`vein_mason_replace_spike`), and a lost paper as before. His continuation, D5 and D6 kits give the
pattern, the scar's catalyst read from its recipe, and motif papers. Later scars are carved from any Seat or any other
non-observational visit.

## Where it lives

- Recipe and pattern data: `common/recipe/ScarLayers` (pure: grid, masks, union), `ScarRecipe` (`layers()`,
  `offering(n)`, `offerings()`, `getPattern()` is the union), `ScarRecipeSerializer` (rejects a wrong layer count, a
  skipped layer number or a malformed grid, naming the recipe id). Template papers: `recipe/scar_template/` (Blood-Honed
  gained one on 2026-11-29).
- The Chamber: `ChamberExpansionRules.brazierOffsets`, `ChamberOfWillManager` (`brazierRooms`, `crackedSkies`,
  `skyCracked`, `crackSky`, `inOwnRoom`, `encounterRunning`), `PacketSyncChamberOfWill` (trailing `skyCracked`),
  `ArborOfWillEntity` (`SPIKED`).
- The carve: `common/encounter/carve/` (`ScarCarvingRules`, `ChamberCrackRules`, `MindSpikePlanting`, `ScarCarving`,
  `ScarCarveSession`); kept layers on `IScars.carvedLayers` (NBT `CarvedLayers` in the scars attachment); learning in
  `ScarLearning.learn`. The owner-only `ScarCarveStatePacket` carries the consumed stack on paid layers. Blood sources `scar_carve` and `scar_carve_stray`
  (reserve-protected).
- The view: `client/render/cinematic/CameraTakeover` and `CameraTakeovers` (the one placer of a taken camera: boss
  scenes first, the carve second), `client/render/world/scarcarve/` (`ScarCarveView`, `ScarCarveRenderer`,
  `ScarCarveBrain`, `ScarCarveStroke`), `client/render/world/chamberofwill/ChamberSkyCrack` and `ScarVoidChamberEffects`
  (theme `hemomancy:scar_void`), `client/player/ScarCarveKneelPose`, `client/data/ScarCarveClientData`. Scar incisions
  use the Cardinal Rite boundary's `IchorianSigilGougeRenderer` and shader, scaled and tinted for the cortex.
- Generators: `tools/model_export/cortex_brain.py` (the brain), `tools/model_export/scar_pattern_sheet.py` (the contact
  sheet of all 25 shapes, `build/scar-patterns/contact_sheet.png`), `tools/worldgen/masons_respite.py` (the Seat).
- Teaching: the Liber pages `the_hematic_order/pages/scar_carving` (Degree 4, and the first lesson) and `scar_practice`
  ("The First Scar"); JEI's `ScarCarvingRecipeCategory` (layers in order with their offerings, the scalpel as catalyst).
- Tests: `ScarLayersTest`, `ScarCarvingRulesTest`, `ChamberCrackRulesTest`, `ChamberExpansionRulesTest`,
  `ScarCarveClientDataTest`, `ScarCarveStrokeTest`, `ScarLayerDataTest`, `ScarredLoomRecipeDataTest`; the `scar_carving_validation` GameTest
  suite (`runScarCarvingGameTestServer`: every refusal, a carve per tier, strays, kept layers across leaving and relog,
  the one-time crack, the Braziers in old and new rooms); the playthrough's
  `firstScarCarvedFromTheRespiteSeat` and the other Vein-Mason chapter tests.
- Review client: `runScarCarveReviewClient` (`ScarCarveClientReview`, 30 stills including the offering arcs, item fragments, final
  groove glow, and the completed scar on the return flight).

## Rulings that bind

All decided by the owner on 2026-11-29 (the design's Approaches and every item it marked "call", approved with the
plan).

- **The carve is the learning.** No scar item exists for players and no learn burn exists. Cerebral scar items stay
  registered only as icons (the Effigy, the Scars tab, the atlas, the Liber), cannot be obtained, and are out of the
  creative tab.
- **Layer count follows tier:** a tier-N scar has N+1 layers. Layer 1 is the Temper enzyme, the last is the scar's
  former catalyst, tier 2's middle is a Sanguine Formation, and tier 3's middle two are a Sanguine Formation and one item
  authored per scar. Each authored item is obtainable by Degree 6 without Saint content and no rarer than that scar's
  catalyst.
- **The recipe format** is one 8x8 grid of 0 or a layer number and a list of one ingredient per layer. The blank
  ingredient is gone. The union of the layers serves every reader that shows the whole pattern.
- **All 25 patterns are redrawn as shapes** that suit the scar's name. Blood-Honed gains a pattern-paper recipe like
  the other 24.
- **A stray bleeds and closes.** It costs blood and wear, never progress or an offering.
- **Prices:** each closed layer costs 25 mL and 2 durability; a stray 5 mL and 1 durability, durability only at the
  Sanguine Reserve floor. With 50 mL to light each Brazier a tier-1 scar costs 150 mL, the price of carve-and-learn
  before.
- **Layers are cut in order,** first to last. Finished layers are kept on the player for good.
- **The paper** must name exactly one Cerebral Scar the player does not know. It is not consumed.
- **The blade reads the look.** No aim payload: the server reads the player's look each tick and fills the cells
  between two ticks; the head turns inside a clamped window while the camera is out.
- **The camera leaves, the body stays.** One dimension, no teleport inside a visit, no new inventory risk.
- **The view flies into the crack, not past it** (2026-11-29). The brain hangs 48 blocks out along the crack's
  direction from the eye, so it is seen deep inside the open crack, dead centre, as a dark shape. Over a 46-tick
  flight the view holds the brain, swings round the Arbor when it stands in the way, and the crack is drawn round the
  brain and brought near until its lips leave the screen (58% of the way). Only past that mouth is the sky the void's
  own; before it the Chamber's sky stands and the void shows only through the crack. The brain comes up to its own
  colour as the view arrives over its crown. The flight home is the same in reverse (`ScarCarveView`,
  `ChamberSkyCrack.Flight`).
- **The sky cracks once per player.** The Spike is consumed; the crack and the lodged Spike are permanent, kept as
  `skyCracked` in the Chamber's saved state. The crack is drawn over every ordinary sky theme and not over fight,
  ordeal or finale skies. It sits 30 degrees above the horizon, straight beyond the Arbor as seen from the gate
  (yaw 180); the cut opens when the look is anywhere along the gash (about 26 degrees either side of its centre,
  which the Arbor hides) and within 12 degrees above or below it.
- **The owner can hide the crack** (2026-11-29). Sneak-use on the Spike lodged in their Arbor closes the crack over
  from view; the same again opens it. The sky stays cracked (`hiddenCracks` beside `crackedSkies` in the Chamber's
  saved state; the client is sent the crack as shown). A hidden crack cannot be cut: the carve refuses with
  `crack_hidden` and says how to open it. Hiding plays the seal over 62 ticks (`ChamberSkyCrack`): one needle laces a
  whip stitch of deep purple and black thread from one end of the open gash to the other, the thread is hauled and the
  lips close along it, and the hot seam cools as the thread dissolves. Showing it again rips through that stitching:
  the thread surfaces and strains, each stitch bursts as the rip passes (faster and wider than the first tear), and
  the ends and scraps whip away and dissolve, with a fifth of the Spike's camera shake. The Spike's first tear has no
  thread and keeps its full shake.
- **Four Braziers per room,** placed once per owner (a flag like the keyhole one), never re-placed, so they cannot be
  farmed. They are ordinary Braziers and run every Brazier rite.
- **A Somnolent Seat in the Vein-Mason's yard** is how a Degree 4 player reaches the carve. No guided visit.
- **The first kit** is the pattern paper, a Mind Spike, every offering and a Vivianite Scalpel if the player carries
  none. No blank, no knapper (the knapper stays in the mod for its other uses). He replaces a lost Mind Spike while the
  sky is uncracked, and a lost paper as before. Later kits read their catalyst from the scar's recipe.
- **`vein_mason_first_scar_carved` is deleted.** Carving and learning are one moment.
- **The station is removed,** and with it the step of building one through the D4 Working craft. Nothing replaces it:
  in the owner's words the scalpel becomes the station, and the earned step is now the Mind Spike and the cracked sky.
- **The five scarred Loom recipes** (`memory_{blood_rush, blood_eclipse, hemorrhage, sanguine_ignition,
  umbral_step}_scarred`) take that scar's catalyst in place of the scar item.
- **The eight tier-1 scar inquiries with the Vein-Mason are deleted**: a player can no longer hold a scar item to show
  him. Showing him a pattern paper still gets his per-Temper answer.
- **PT-30 is retired** with the Scar Blank (`NPC_DIALOGUE_AND_TRADE.md`).
- **This file is the scars topic doc.**

## Calls made without the user

Builder's choices inside the rules above, made during the 2026-11-29 build. Each is open to change.

- The four Brazier offsets: `side = max(2, round(R / 2))`, `flank = max(1, round(side / 2))`, at (side, 0), (-side, 0),
  (flank, -side) and (-flank, -side) from the Arbor, standing one block above the floor and facing it, placed only into
  air.
- "Fight, ordeal or finale" (`ChamberOfWillManager.encounterRunning`) covers the ordeal, the finale, the Vesper ordeal
  and the Mycophant fight.
- A Brazier counts as in the room when it stands one to four blocks above one of the room's floor cells.
- The blade starts lifted after the cut opens and lowers only on the next press, so the opening hold never cuts.
- A stray is charged once while it shows; crossing it again before it closes is free.
- If the next layer's offering is not lit, cutting is still allowed; only the layer's close waits, and the carve names
  the missing offering once.
- Kept layers above a recipe's layer count are read as the count; a paper whose kept layers already reach the count
  learns the scar at once when the cut opens.
- Layer tints: layer 1 the Temper colour, Formation crimson, authored-item vivianite blue, catalyst bone.
- The view: the brain hangs 48 blocks out along the crack's direction from the Arbor; the camera glides to 3 blocks
  above and 1.3 back from the crown over the opening's 30 ticks; the window is 40 degrees wide and 40 high around the
  look at opening. The crack is shown over the void only while the camera is still on its way out.
- `vein_mason_first_scar_learned` now hangs from `vein_mason_first_lesson` in the advancement tree.
- The Vein-Mason's D6 kit gives the tier-3 scar's real catalyst, which for Transcendence is a Saint relic; this is an
  open question (SC-1).

## Open questions

Open items live in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md): SC-1 (the D6 kit's catalyst) in section 1.2; SC-3 (a
shutdown hang to watch) in section 3; SC-4 to SC-14 under
"D0 to D6 journey and bloodlines" and SC-15 under "Sound" in section 4.

## Proof owed and known gaps

- Not played. Every number is a first value (blade feel, window, prices, view placement).
- The 25 shapes and the eight tier-3 items await the owner's look at the contact sheet.
- Sound: eight `scar_carving.*` events (Spike impact, rumble, sky crack, cut opening, blade drag, stray, layer close,
  scar complete) play from `MindSpikePlanting`, `ScarCarving` and the client's `ScarCarveSounds`; their nine files are
  edited from Game Audio Pro (rows in `SOUND_CREDITS.md`, the call in `SOUND.md`). Nobody has listened yet (SC-15).
- The `scar_carving_validation` suite hung once in shutdown in 13 runs (vanilla chunk unloading, no Hemomancy frame
  on any thread) and did not repeat.

## History

- Before 2026-11-29: scars were carved at the Cerebral Scarring Station (a blank, a catalyst and a knapper, an 8x8 grid
  painted to match a pattern paper) and learned by burning the scar item at an Iron Brazier for 100 mL. The station,
  its two payloads, the Scar Blank, the learn burn and `vein_mason_first_scar_carved` are removed; their files are in
  `removed_assets/2026-11-29-scar-station/`.
- 2026-11-29: the carve in the Chamber built in five stages (design, plan and build record above).
