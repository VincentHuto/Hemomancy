# Ground blood: free pools and sympathetic waking

Status: **design approved by the owner, 2026-12-06. Built: stages 1 and 2 on 2026-12-06, stage 3 on 2026-12-07
(topic doc `docs/GROUND_BLOOD.md`).** Lines marked **(owner)** are the
owner's decisions of 2026-12-06; the rest are the writer's proposals. This answers CQ-25 and UN-4, and with them CQ-45,
UN-6, NQ-03-6 and VX-18 in `docs/OPEN_QUESTIONS.md`.

## Why

The owner wants blood on the ground to matter, but never by making the player paint the floor by hand before a ground
synergy can happen. Today a stain is a 4 mL mark locked to a block face, laid at random by any death, and nothing in a
fight reads it. The one combat reader, the stain run, sits on a strand kit no memory holds.

The idea that replaces it: blood spilled by a Harbinger's violence lies dead, as the lore says it must, but it carries
the Tempers of the creature it came from. When the Harbinger who spilled it leans the same way, the blood wakes in
sympathy and acts by itself. A Harbinger who has committed to a school finds the ground fighting for them.

## What the owner decided (2026-12-06)

- **Blood reaches the ground only through a Harbinger** (a player whose blood is active): a creature they hurt or kill,
  or the Harbinger themselves. A world with no initiated player sees none of this. (owner)
- **Today's chances stay** for the cases they cover: 35% on a death, and a drip from a creature with Blood Loss II or
  worse. (owner)
- **Harbingers spill too**, on injury and sometimes on casting. It can help them (blood gathered around them for a large
  effect) or simply be the cost of a blood-loss effect. (owner)
- **Blood outside a body stays dead.** It carries the Tempers of the creature it came from, from that creature's blood
  profile. (owner)
- **Sympathy:** the more the Harbinger's Temperament leans toward the blood's Temper, the more the blood reacts, in four
  steps for each of the eight Tempers: no reaction, slight, middle, major. A reaction happens by chance over time, with
  no input from the player. (owner)
- **The Flammeus ladder**, as the model for the rest: slight, the pool is replaced by crimson flame; middle, the pool
  spurts flame in semi-random directions, injuring nearby enemies; major, the pool explodes or throws flaming orbs that
  seek nearby enemies and stick like living, inextinguishable napalm. (owner)
- **The other seven ladders** are the table in "The reactions" below, approved as written. (owner)
- **Every creature bleeds.** The eight kinds on the bloodless list leave blood too, decided per creature in its blood
  profile. Their Tempers become: skeleton Mortem and Animus; wither skeleton Mortem and Tenebris; blaze Flammeus only;
  enderman Tenebris; shulker Tenebris and Ferric; Wither Mortem and Tenebris. (owner)
- **Pools are free.** Blood is not locked to a block face. It lands where the hit throws it, a pool can lie across and
  between blocks, and it grows and shrinks with how much is spilled and how long it has sat. (owner)
- **Walls and ceilings hold blood that can wake**, as floors do. (owner)
- **Pools are world data drawn by one renderer** (approach A below). (owner)

## Goals, non-goals, anti-goals

**Goals.** A fight fought by a Harbinger leaves blood where it was fought. That blood is readable (whose kind, how wet,
how much). A Harbinger with a strong lean sees it act for them without a key press. Each school's waking is its own
mechanic at the visual bar of `docs/MANIPULATION_VISUALS.md`.

**Non-goals.** No liquid simulation: blood does not flow downhill. No Temper taken from the move that spilled it
(dropped in favour of the creature's own). No reaction to the opposite Temper beyond a look. Blood properties (undead,
fungal, nether native and the rest) colour the look only. No change to gouges, living veins, Lux traces or chum pools.

**Anti-goals.** Blood as a battery: a pool never pays a cost, stores power, or gives a woken reaction's worth back. A
player made to pour blood by hand to get a synergy. A player who never touched Hemomancy seeing blood from their own
kills. Lag from many pools. Eight recolours of one reaction. Woken fire burning down a base.

## Constraints

- Living blood (`docs/CORE_LOOP.md`): blood is fuel only while something alive holds it. Woken blood reacts; it is never
  spent by a cast and refills neither blood nor Temper.
- Blood left in the world is counted only through `WorldAnswer` into `BloodSpilledLedger`, as waste, never work.
- A block a reaction places or changes goes through `PlayerBlockEdits` for the spiller.
- Targets pass the strict `ManipulationCombatHelper.canHarm(player, target)` and the damage source names the player.
- No shape templates (the ruling of 2026-11-12): no reaction is another's kit or its recolour.
- Custom particles and geometry only; sounds by `docs/SOUND.md`; no bell, brass or copper.
- The mod is unreleased: no save migration. Old stains in dev worlds vanish.
- Function-first packages; numbers in pure rules classes; session maps cleared through `TransientServerStateEvents`.

## Approaches

- **A. Pools as world data, drawn by one renderer (chosen by the owner).** Each pool is a record saved with its chunk and
  sent to the clients watching it. Free placement on any surface, no block states, no entities, and the same pattern as
  fed soil, vein owners and lit runs. Cost: its own syncing, and handling a pool whose surface is dug away.
- **B. Pools as entities.** Saving and syncing come free, but every pool is a tracked entity: `/kill @e` and other mods'
  sweeps delete blood, entities are culled at distance, and many wall pools would lag first.
- **C. Keep the stain block with detail inside it.** Least plumbing, but a block is one cell, which is the face-locking
  the owner ruled out.

## The design

### 1. What spills, and how much

A spill is credited to one Harbinger, **the spiller**. Nothing spills without one.

| Source | Chance | Amount | Spiller |
| --- | --- | --- | --- |
| A creature killed, kill credit to a Harbinger | 0.35 (owner) | half its max health in mL, at most 40 | that Harbinger |
| A creature hit by a Harbinger | 0.17 | 2 mL plus half the damage, at most 12 | that Harbinger |
| A creature with Blood Loss II or worse, last hurt by a Harbinger within 30 s | 0.25 every 40 ticks (owner) | 4 mL | that Harbinger |
| A Harbinger hurt by anything | 0.17 | as a hit | themselves |
| A Harbinger with Blood Loss II or worse | 0.25 every 40 ticks | 4 mL | themselves |
| A Harbinger's cast | 0.10 | a tenth of the blood the cast paid, at most 10 mL | themselves |

- **A hit** is one damage event of at least 1 point credited to the Harbinger: melee, weapon arts, projectiles,
  manipulations, and their summons and Drudges. Damage over time (Searing, Blood Loss, fire, wither) is not a hit. One
  body rolls at most once every 10 ticks, so a many-pulse move cannot flood the floor.
- **A cast** is one payment of blood for an R cast or a moveset move's opening. Held pulses roll at most once a second
  for each player.
- **A player as the victim** makes one spill, never two. The blood is the victim's own. Its spiller is the victim when
  they are a Harbinger (your blood is yours), otherwise the attacker. A player who is not a Harbinger has no blood
  profile, so their blood carries no Temper and never wakes.
- A Harbinger's own spill takes no extra blood: an injury spill is what the hit took, a cast spill is part of what the
  cast paid.
- Damage dealt by woken blood spills nothing, so blood cannot feed itself.
- Whether a creature spills is its blood profile's new `spills` field (default true). The spill code no longer asks
  `HemoEntityPredicates.NOBLOOD`. A creature with no profile spills blood with no Temper.
- **`NOBLOOD` keeps its other meanings** (Absorption, Pressure, Blood Loss and the rest of its about twenty readers).
  Only spilling changes.
- The six profile changes above are data edits; they reach what reads profiles (the centrifuge, the Temper a draw
  fills). The iron golem stays Ferric and the snow golem Congeatio.
- **The Temperament shift on a kill follows the profiles** (owner, 2026-12-06):
  `BloodTemperamentEvents.determineTemperFromKill` takes its Tempers from the creature's profile, an even share each.
  The creature's class still sets the amount (a boss, an infernal or ender body), and a creature whose profile lists
  no Temper keeps its class's Temper.
- The formerly bloodless kinds still cannot carry Blood Loss (`BloodLossEffect` asks `NOBLOOD`), so they spill on hits
  and deaths and never drip.

**Where it lands.** A hit throws one to three drops from the wound (the point of the body nearest the attacker, at the
height it was struck), away from the attacker in a cone, farther for a harder hit, to at most 6 blocks. Each drop is
traced as an arc and lands on the first surface it meets: floor, wall or ceiling. A kill also leaves its amount straight
under the body. A drop that meets nothing is lost. The client shows the thrown drops.

### 2. What a pool is

A record: a point on a surface and that surface's facing; the amount in mL; when it was last wetted; its Tempers; the
creature kind it came from (for the look); its spiller; a seed for its outline.

- **Size.** Radius is 0.125 times the square root of the amount: 4 mL is a quarter block, 64 mL one block, the 400 mL
  ceiling two and a half.
- **Extent.** A pool lies in one plane. It covers what that plane offers within its radius: any surface in the plane
  with open space in front. It crosses block edges freely and is clipped where the surface ends. It does not wrap
  corners or run downhill.
- **Merging.** A drop that lands inside or within half a block of a pool of the same spiller on the same plane joins
  it: the amount adds, the Tempers unite and the wet clock restarts. Pools of different spillers never merge; they
  overlap.
- **Ageing**, worked out from the level clock when read, never ticked: wet for 2 minutes, tacky for 2, a dry crust for
  4, then gone (about today's nine minutes). Its drawn radius shrinks to three quarters when tacky and half when dry.
- **Removal.** Rain on an exposed pool ages it four times faster. Water in its space removes it. A pool whose surface
  is gone is removed; if it was wet, its amount falls as one drop.
- **Ceiling.** Each Harbinger has 48 remembered pools. Past that the oldest loses its spiller and can never wake.
- **Storage and sync.** A chunk attachment holds the chunk's pools, synced by NeoForge's built-in attachment sync: a
  client gets a chunk's pools when it starts watching, then changes as they happen. One renderer, called from `WorldEffectDispatcher`, draws them.

### 3. Sympathy

- **Whose lean:** the spiller's, read when the roll is made, and only while they are alive, in the same level and within
  16 blocks of the pool.
- **Lean** toward a Temper is that Temper's share of the spiller's effective Temperament, times maturity (total
  alignment over 100, at most 1). A fresh initiate has no lean; a balanced veteran has an eighth in each.
- **Steps:** slight from 0.25, middle from 0.45, major from 0.70.
- **Which Temper reacts** in a pool of several: the one the spiller leans toward most. One pool, one reaction at a time.
- **A Harbinger's own blood** carries every Temper they leaned into at slight or above when it spilled.
- **Blood with no Temper** never wakes.
- **The opposite Temper:** when the pool holds only the opposite of the spiller's strongest Temper, it recoils from them
  as they come near. A look, nothing more.
- **Only wet blood wakes fully.** A tacky pool reacts one step lower; a dry one never.

### 4. The waking engine

- Twice a second, for each Harbinger, the server visits their own pools in range and rolls: slight 0.08, middle 0.12,
  major 0.06 a roll.
- **A pool rolls only for the spiller's step.** The owner's ladder reads "instead": a heavily aligned Harbinger's pool
  spurts flame in place of turning to flame. A pool does not climb through the lower steps.
- **An enemy** is a body the spiller may harm that is also in the fight: a hostile monster, or anything that targets the
  spiller, or anything the spiller has hurt or been hurt by in the last 10 seconds. Livestock, villagers and bystanders
  are never struck, and a turned pool lays its state only on enemies.
- A middle or major pool with no enemy in reach waits; it does not fall back to a lower step. A turned pool rolls no
  more.
- **Slight** turns the pool in place for 10 seconds or until it is used up. A turned pool spends 2 mL each time it lays
  its state on a body.
- **Middle** needs an enemy within 4 blocks, spends 8 mL a strike, and deals about 3 damage. A big pool strikes again
  and again.
- **Major** needs an enemy within 4 blocks and spends the whole pool. Its size follows the amount: one target under
  16 mL, two from 16, four from 64. About 6 to 12 damage.
- Reach is 4 blocks and four targets at most. Boss immunities to each school's state hold.
- Waking is not a cast: no Temper is charged or filled, no mastery, no Temperament shift, no cast credit.
- Woken blood lays and spends school states directly and names the spiller in its damage. It fires no opposite-school
  reaction (`SchoolReactionRules`), no arc and no other on-hit effect.
- A woken pool gives nothing back to Absorption. Pools never merge across surfaces and never wake each other.
- The engine names no Temper. Each school registers its three reactions, as the moveset's schools do.

### 5. The reactions

| Temper | Slight: turns in place | Middle: acts on the near | Major | Existing pieces to draw on |
| --- | --- | --- | --- | --- |
| Flammeus (owner) | becomes crimson flame | spurts flame in semi-random directions, burning the near | explodes, or throws seeking orbs that stick as inextinguishable napalm | `CrimsonFlameBlock`, Searing |
| Animus | a pulse underfoot lays Pressure on what crosses | tendons seize two enemies and drag them together | a crawling heart reaches the nearest enemy under Pressure and ruptures it | `SchoolStates`, `BloodBindingHeaveRules` |
| Ductilis | goes live: whoever steps in is Disrupted | charges every conductor it touches and arcs to the near | an impulse jumps foe to foe, up to three, breaking each one's attack | `ConductionManager`, `DuctilisChargeRules` |
| Lux | becomes a glowing trace that lights the place | a prism sweep Illuminates the near and exposes the hidden | a faceted eye rises and turns hostile shots back as a beam | `LuxTraceBlock`, `SpecularPaneRules`, `WhiteVerdictManip` |
| Mortem | rots to a patch that lays Necrosis | mold takes a near enemy and reopens its next wound | a fruiting body rides an enemy; its death seeds the neighbours, once | `SchoolCombatEvents`, `FruitingContagionRules` |
| Congeatio | glazes to a slick that carries enemies past their footing | frost climbs the legs of the near and lays Rime | a frost front advances and sets fully Rimed bodies solid | `GlacialCourseRules`, `TemporaryIceManager`, `RimeSet` |
| Ferric | a burr lodges in what crosses and lays Lodestone | filings snap two marked enemies together | plates ride a marked enemy, fold inward and crush | `SchoolStates`, `LodestoneCollapseRules` |
| Tenebris | pools as shade that hides the spiller standing in it | a low dark field breaks the near enemies' sight of the spiller | a shadow tears loose and clings to one enemy's eyes | `DarkFields`, `SchoolAwareness` |

- The shape most schools share: slight lays the school's state, middle acts on it, major spends it. Lux and Tenebris
  protect the spiller instead.
- On a wall or ceiling each reaction does what it does on a floor, from that surface. Where a slight reaction's block
  cannot stand (crimson flame with no footing), the pool turns in place and lays the school's state instead.
- Woken crimson flame burns for about 5 seconds and does not spread to blocks.
- A turned Tenebris pool counts as shade for Tenebris's own moves; a turned Ductilis pool counts as a conductor.

Note (2026-12-07, the build): where the built ladders read this table differently (woken flame drawn, never a block;
Tenebris taking the target rather than the sight; Lux's real trace and answering eye; Ductilis starting no network;
Congeatio laying no ice; Mortem's reopening as a mark; bodies too heavy to move; a clear line and a cap of 8 live
effects for every strike), the builder's calls and their reasons are recorded in `docs/GROUND_BLOOD.md`, "Calls made
without the user", for the owner to judge (GB-7 and GB-10 to GB-17 in `docs/OPEN_QUESTIONS.md`).

### 6. What reads pools in place of stains

| Reader today | With pools |
| --- | --- |
| A wet stain beside a crop feeds it (`BloodFedGround`) | a wet floor pool within one block of the crop |
| Three wet stains within 12 blocks draw vampire bats (`WorldAnswer`) | 12 mL of wet blood within 12 blocks; a bat drinks 4 mL a sip |
| Items slide faster over a wet floor stain (`ItemDrawSculpting`) | over a wet floor pool |
| Absorption lifts a face and a wet one returns 2 of its 4 mL | Absorption takes 4 mL every 4 ticks from the pool aimed at; wet blood returns half, older or woken blood nothing. It fills no Temper, whatever the pool carries |
| Plain Projection's last link lays a 4 mL stain | it pours 4 mL into a pool where it is aimed, on any surface, as the player's own blood |
| Each stain adds 4 mL to the spilled count | each mL laid adds to it; blood absorbed, drunk, washed or woken comes off |
| A dry stain fading over grass may leave stained sod | a dry floor pool fading over grass, as now |

### 7. What is retired

- The `blood_stain` block and its assets, to `removed_assets/`.
- The jet, spray and plant kits, the stain run and what the "05 dead kits" row of `OPEN_QUESTIONS.md` lists with them.
  `BrandRules` stays: Blood Binding lays a brand.
- VX-18's planted and branded strand looks are dropped.
- **Along the Red** stays one of the 28 firsts and is granted the first time spilled blood wakes for the player.
- The Mnemonist's `strands.stain` branch is rewritten to teach sympathy.

### 8. Look, sound and teaching

- A pool reads wet, tacky or dry at a glance, on the mod's blood material, with its outline from its seed. The source
  creature's blood properties tint or texture it (cosmetic; same footprint).
- Each reaction is a focal effect with its own geometry class and its own sound event. The recoil is a small, quiet
  look.
- One Liber page for ground blood and sympathy, opened at the first spill the player causes, with the eight ladders
  revealed as each first wakes. `LORE_REFERENCE.md` gains the sympathy passage: clot does not answer the will, but the
  instruction that sleeps in it answers its own kind.

## Stages

1. **Pools.** The record, storage, sync and renderer; spill sources and landing; ageing and removal; the readers moved;
   the stain block and the kits retired; the profile changes. Blood lies dead and nothing wakes.
2. **Sympathy and the Flammeus pilot.** Lean and steps, the engine, the recoil, Flammeus's three reactions, Along the
   Red, the Mnemonist's lesson and the Liber page.
3. **The other seven**, in two batches: Animus, Mortem, Ferric and Congeatio; then Ductilis, Lux and Tenebris.

Each stage ends with the JVM suite and the GameTests green and review-client stills of what it added. On the owner's
standing instruction there is no approval gate between stages.

## Left to the builder

- Class and package names, within the function-first layout (`common/world/ground/` for pools and the engine, each
  school's reactions under `common/manipulation/<temper>/`, payloads under `common/network/`).
- How a pool's footprint is computed, cached and drawn, and how sync is batched.
- How promptly a dug-away surface is noticed (a block event or a slow sweep).
- Every number above is a starting value in a rules class; the owner tunes them in play.
- The exact mechanics inside each reaction, within its row, the 4-block and four-target limits and the harm rules.
- The guardrail and GameTest set, including a guardrail that the engine names no Temper.
- Doc updates the repository's contract requires (`AGENTS.md`, `CORE_LOOP.md`, the reference, the teaching ledger, a
  topic doc, and the answered rows moved out of `OPEN_QUESTIONS.md`).
