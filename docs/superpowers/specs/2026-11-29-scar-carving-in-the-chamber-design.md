# Scar carving in the Chamber of Will

Date: 2026-11-29. Status: design approved by the owner on 2026-11-29, including every item marked (call). Nothing is built.

## Intent

Carving a Cerebral Scar is the one act in the scar cycle that should feel like magic done to yourself, and today it is a grid of buttons in a station menu. This design moves it into the world. The player drives a Mind Spike into their Arbor of Will, the Chamber's sky cracks, they open the crack with a Vivianite Scalpel, and their view leaves their body to hang over their own brain in a crimson void, where they cut the scar shape by shape. Cutting the scar is learning it.

The Cerebral Scarring Station goes away. The scalpel is the station. The Mason's Effigy is the one block left in the cycle, and loadouts work as they do now.

## Goals

- Carving has no menu. Every step is something the player does with a held item in the Chamber.
- A scar is made of layers. Each layer is a recognisable shape with its own offering, and a higher tier asks for more of them.
- A steady hand is cheaper, and a slip never loses progress or an offering.
- The Vivianite Scalpel and the Mind Spike, both idle today, get their purpose.
- The Vein-Mason stays the teacher of the first scar.

## Non-goals

- Fungal scars. Their slot, items and Crucible are untouched.
- Loadouts. Effigy preparation, the commit and clear burns, capacity, the D4 Main proof and every scar effect stay as they are.
- A guided visit where the Vein-Mason walks the player into the Chamber.
- Showing already-known scars as healed seams on the brain. Worth doing later; not in this build.
- More than a basic pose for onlookers. The Chamber is the owner's own room.

## Anti-goals

- A menu in disguise: a full-screen view with a cursor would fail the point even if it looked the same.
- A carve that can eat a rare offering. Tier-3 catalysts include Saint relics.
- A second user of someone else's art. The crack, the void and the brain use the mod's own materials and particles, bold enough for a focal moment, with no thick strands or noise-contour lines.

## How it works today

The cycle has four steps over three blocks.

1. Carve at the Scarring Station: a blank, one catalyst and a knapper go in, the player paints an 8x8 grid to match a pattern paper, and a scar item comes out.
2. Learn: burn the scar item at a lit Iron Brazier (100 mL).
3. Prepare: choose known scars at the Mason's Effigy, set a motif paper, project 500 mL per scar, and receive a loadout pattern.
4. Commit: burn the loadout at a Brazier (50 mL).

This design replaces steps 1 and 2 with one act. Steps 3 and 4 do not change.

## Approaches

The owner chose each of these in conversation on 2026-11-29.

**What the carve produces.** (a) The carve is the learning and no scar item exists; (b) the carve still yields an item that is burned to learn it; (c) the whole cycle, loadouts included, moves into the Chamber. Chosen: (a). An item pulled out of your own brain and then burned makes no sense, and (c) rewrites the D4 proof for little gain.

**What a layer is.** (a) Layer count follows tier; (b) each scar has a free count of one to six; (c) today's grids are split into groups of cells. Chosen: (a). Cost tracks tier, four Braziers always suffice, and the shapes are drawn to be read as shapes, which (c) cannot give.

**What a slip costs.** (a) A stray cut bleeds and closes; (b) the blade only bites the stencil; (c) too many strays ruin the layer. Chosen: (a).

**How a D4 player reaches the carve.** (a) A Somnolent Seat in the Vein-Mason's yard; (b) he walks the player in as a guided visit; (c) no supervision. Chosen: (a).

**How the brain scene is built.** (a) The camera leaves and the body stays in the Chamber; (b) the player is teleported to a real place; (c) a full-screen view. Chosen: (a). One dimension, no teleport inside a visit, no new inventory risk, and the crack, the Braziers and the return are one continuous shot. The cost is a new mouse-to-blade mapping that needs tuning by feel.

## The design

Items marked **(call)** are the writer's proposals, not the owner's words. Every number is a first value for play and belongs in one rules class.

### 1. The first lesson

- At D4 with active blood, the Vein-Mason's first lesson gives, through `OwedRewards` as now: the pattern paper for the strongest Temper's tier-1 scar, a Mind Spike, every offering for that scar, and a Vivianite Scalpel if the player carries none **(call)**. The scar blank and the knapper leave the kit.
- A Somnolent Seat stands in the Mason's Respite yard where the station stood. He tells the player to sit. The lesson closes when the player knows the scar (`vein_mason_first_scar_learned`, unchanged).
- `vein_mason_first_scar_carved` is deleted, since carving and learning are now one moment **(call)**.
- He replaces a lost Mind Spike while the sky is uncracked and a lost paper as he does now **(call)**.
- Later kits keep what they give today minus the blank, and read their catalyst from the scar's recipe. This also fixes today's fault where tier-3 lessons hand out the tier-1 catalyst.
- Later scars are carved from any Seat, or any other non-observational visit.

### 2. Cracking the sky

- In their own Chamber, the player uses the Mind Spike on the Arbor of Will. They play the shared two-handed planting pose (the Terrestrial Speculum's). On impact the room rumbles, the Spike stays lodged in the trunk, and a crack tears across the sky.
- This happens once per player. The Spike is consumed. The crack and the lodged Spike are permanent parts of that player's Chamber **(call)**: the room's state carries a `skyCracked` fact synced with the rest of the Chamber state, and the Arbor shows the Spike.
- The crack is drawn over every ordinary sky theme, not inside one. The first learned scar already turns the default sky to the Mnemonic Lowtide; the crack must still be there afterwards. Fight, ordeal and finale skies do not show it.
- The crack sits low in the sky beyond the Arbor as seen from the gate **(call)**.
- Refused during an observational visit (dream, guided glimpse), in someone else's room, or during a fight, ordeal or finale.

### 3. Braziers and offerings

- Every Chamber room gets four standing Iron Braziers, placed once per room, including rooms that already exist **(call: a per-owner flag like the keyhole one; never re-placed, so they cannot be farmed)**. They are ordinary Braziers and run every Brazier rite.
- A layer's offering is put in a Brazier by ordinary insertion and lit with Blood Projection (50 mL, as now). Sneaking takes it back. Any lit Brazier inside the player's room counts, including ones they placed.
- Finishing a layer consumes that layer's offering and puts its Brazier out, as a completed Brazier rite does. The cut takes the place of held Absorption for these offerings. The commit and clear burns keep the full lifecycle.

### 4. Opening the cut

- With the scalpel in the main hand and a pattern paper in the off hand, the player holds use while looking at the crack. Over about a second and a half the blade draws a cut along it, the cut opens, and the camera glides through.
- The paper must name exactly one Cerebral Scar the player does not know **(call)**. It is not consumed.
- The cut refuses, each with its own message, when: the sky is uncracked; the visit is observational; it is not the player's room; a fight, ordeal or finale is running; the player is below D4 or has inactive blood; the scar is tier 3 without Deep Inscription; the scar is already known; the current layer's offering is not lit in a room Brazier; or the player cannot pay for the layer.
- While the view is out: the body kneels in the Chamber with the scalpel raised, movement is held, the Seat's clock does not run, and the visit's existing protection covers the body.

### 5. The carve

**The view.** The sky becomes a deep crimson void. The camera hangs over a model of the player's brain. An 8x8 grid lies across the top of the cortex. The paper's stencil shows faintly: the current layer in its offering's colour, later layers dim, finished layers lit. The current offering floats beside the brain so the player can read it without a panel.

**The blade.** The mouse moves the scalpel tip across the grid instead of turning the view. Holding use lowers the blade: every cell the tip passes through is cut. Releasing lifts it. The server reads the player's look each tick, as Engram Weaving does, and fills the cells between two ticks so a fast stroke leaves no gaps **(call: no aim payload; the head turns inside a clamped window while the camera is detached)**.

**Layers.** Layers are cut in order, first to last **(call)**. A layer closes when every one of its cells is cut. It then burns its offering, the player pays for it, and the next layer lights. If the next layer's offering is not lit, the carve waits and names it; the player withdraws, lights it and returns.

**Strays.** A cut outside the current layer's shape costs 5 mL and 1 scalpel durability, flashes, and closes after about a second. At the Sanguine Reserve floor a stray costs durability only. Strays never undo a cell or a layer.

**Price (call).** Each closed layer costs 25 mL and 2 durability. With the 50 mL to light each Brazier, a tier-1 scar costs 150 mL, the same as carve-and-learn today; tier 2 costs 225 and tier 3 costs 300. This replaces the flat 100 mL discussed in conversation, which would have tripled the tier-3 total once lighting was counted.

**Leaving.** Sneaking withdraws. Logout, the visit ending, a broken scalpel or a starting fight also end the carve. Finished layers are kept on the player for good, since their offerings are spent **(call)**. An unfinished layer's cells close.

**Finishing.** When the last layer closes the scar is known, the same state the learn burn sets today. The camera returns through the cut and the crack seals back to its resting look.

### 6. Pattern data

- `recipe/scar/*.json` keeps its type and gains layers: one 8x8 grid whose cells hold 0 or a layer number, and a list of one ingredient per layer **(call on the format)**. The blank ingredient goes. The union of the layers serves every reader that shows the whole pattern (the Scars tab, pattern-paper art, the mini recipe view).
- Rules, held by a data test: a tier-N scar has N+1 layers. The first layer's ingredient is the scar's Temper enzyme. The last is the catalyst the scar uses today. For tier 2 the middle layer is a Sanguine Formation. For tier 3 the middle two are a Sanguine Formation and one item authored per scar **(call: Formations carry no Temper, so the enzyme is the Temper's blood material)**.
- The builder also drafts the eight tier-3 authored items and puts them on the same review sheet. Each must be obtainable by D6 without Saint content and be no rarer than that scar's own catalyst **(call)**.
- All 25 patterns are redrawn by hand as shapes that suit the scar's name. The builder drafts them and renders one contact sheet for the owner to review.
- Blood-Honed gains a pattern-paper recipe like the other 24 **(call)**; today it has none and could only be painted from memory.
- Cerebral scar items stay registered as icons for the Effigy, the Scars tab, the atlas and the Liber. Players cannot obtain them, and they leave the creative tab **(call)**.

### 7. What is removed

The Scarring Station (block, block entity, menu, screen, renderer, JEI category, its Working craft and roster entry, its machine-access gate and the supervised-lesson check), the two station payloads, the scar blank (item, the Vein-Mason's trade and its PT-30 ruling, loot entries, dialogue inquiries), the Brazier learn burn, and `vein_mason_first_scar_carved`. The knapper stays; it has other uses. Deleted assets move to the untracked `removed_assets/` folder. The mod is unreleased, so no save migration is written.

Removing the station also removes a step a player earns today: later scars need personal access to a station, which means building one through the D4 Working craft. Nothing replaces it. The owner's words were that the scalpel becomes the station; the earned step is now the Vein-Mason's Mind Spike and the cracked sky, and after that a scar needs only its paper, its offerings and, at tier 3, Deep Inscription.

### 8. The five scarred Loom recipes

Five alternative Loom recipes consume a scar item: `memory_{blood_rush, blood_eclipse, hemorrhage, sanguine_ignition, umbral_step}_scarred` take the Heart, Moon, Thorn, Phoenix and Shade scars. With no scar items they cannot be made. The owner's ruling (2026-11-29): each recipe takes that scar's catalyst in place of the scar item. This is a data edit; the Loom's recipe format does not change. The alternatives considered were requiring the weaver to know the scar, and deleting the recipes.

## Constraints from the codebase

- The camera hook is boss-scene only today. It needs a small seam so the carve can supply position and angles; a boss scene and a carve never run together.
- Mouse capture follows the lash's route through `MixinMouseHandler`.
- The carve session is server session state cleared through `TransientServerStateEvents`. Finished layers and the cracked sky are durable: the first in the scars attachment, the second in the Chamber's own saved state.
- Blood is paid only through `BloodAccounting` with named Sources. The kit goes through `OwedRewards`.
- Any payload added or removed bumps `PacketHandler.PROTOCOL_VERSION` and rewrites the payload registry file.
- The void is a Chamber sky theme that overrides the stored one while a carve is open, as the fight themes do. The brain, crack and cuts draw from `WorldEffectDispatcher`, with cached render types, `MaterialQuads`, `AnimationTime`, and the mod's own particles.
- The kneeling pose is an entry in `PlayerAnimationRegistry.THIRD_PERSON`.
- The brain comes from a generator in `tools/model_export/` at 16 pixels per block.
- The Respite yard changes in `tools/worldgen/masons_respite.py`, including its own checks.
- Text is lang keys. The Vein-Mason's new lines follow his sheet in `docs/NPC_VOICES.md`.
- Sounds follow `docs/SOUND.md`: Spike impact, rumble, sky crack, cut opening, blade drag, stray, layer close, scar complete. No bell, brass or copper timbre.
- Packages stay by function; no top-level scar-carving folder.

## Teaching, docs and tests

- Liber: the Scarring Station page becomes a carving page, registered with its Degree floor. The scar-practice page and the teacher ledger are rewritten for the new steps.
- The scalpel's tooltip loses the Visceral Mirror line and names the carve. The Mind Spike gets a tooltip.
- JEI: a Scar Carving category shows each scar's layers and offerings.
- Docs: `HEMOMANCY_REFERENCE.md` §13.1 and §5.7a, `LORE_REFERENCE.md`, a new `docs/SCARS.md` topic doc holding these rulings **(call)**, `docs/README.md`, `NPC_DIALOGUE_AND_TRADE.md` (PT-30 retired), the scar-teaching rule in `AGENTS.md`, and play-and-tune rows in `docs/OPEN_QUESTIONS.md` for blade feel, prices and grid readability.
- Tests: pure rules with JUnit (layer rules, look-to-cell, stroke fill, prices). A data test for the layer rules above. GameTests with a real player for each refusal, a full carve per tier, strays at the Reserve floor, kept layers across leaving and relog, the Seat clock holding, the one-time crack, and the Brazier placement in old and new rooms. The existing tests that carve at the station or learn at a Brazier are rewritten to the new flow; loadout tests stay.
- A review client row takes stills of the crack, the opening, the brain with a stencil, a layer mid-cut, a stray and a finished scar.

## Left to the builder

Exact Brazier positions in the room; the crack's and the void's look within the rules above; the brain's size and the tip's sensitivity and clamp; how the camera seam is shaped; class and package names; how the old tests are split; the order of work inside each stage.

## Suggested stages

1. Layered pattern data, the 25 redrawn patterns, and every reader of a pattern.
2. The Chamber: Braziers, the Mind Spike, the Arbor, the cracked-sky state and its drawing.
3. The carve: session, camera, void, brain, blade, prices, kept layers, learning.
4. Removal and the Vein-Mason: station, blank, learn burn, the Respite Seat, kits, dialogue, the five Loom recipes.
5. Teaching, docs, sound, review stills, and the full test run.
