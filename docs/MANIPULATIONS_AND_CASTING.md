# Manipulations and Casting

Status (2026-11-14): 115 registered manipulations across eight schools (108 after balance pass 2; the core loop added the Tendon Line, Blood Lash, Lode Draw, Hematic Hewing, Conjure Pickaxe, Living Land and Venous Cling). 33 memories carry 39 Sculptings (counted in `ManipulationInit` on 2026-11-14, rechecked 2026-11-16): three are lashes, the only strands since 2026-11-12, and eight hold a mechanic of their own (see [CORE_LOOP.md](CORE_LOOP.md)). Two balance passes landed. Casting animations v2 and the Cast Outpouring were committed in `18dc1ec92` (2026-10-19); cast impacts, the body-anchored basics and the infusion vein overlay in `3fae723d0` (2026-10-21). The owner answered the question sheet on 2026-11-13, and an overnight build on 2026-11-14 built the rulings that waited on nothing (for this doc: packages P02, P03, P05, P08 and P16 to P18 of [`owner_answers/BUILD_LOG_2026-11-14.md`](owner_answers/BUILD_LOG_2026-11-14.md)). The verbs, the lashes, the held manipulations and the new numbers have not been played by the owner. On 2026-11-25 the blood moveset, stage 1, moved combat off the verbs and onto the Living Staff's weapon grip (see "The moveset" below; uncommitted). On 2026-11-26 stage 3's framework and its batch A gave Animus, Flammeus, Congeatio and Ferric a move of their own in every slot and added four manipulations (119 registered; see "Batch A" below; uncommitted). Batch B the same day did the same for Ductilis, Lux, Mortem and Tenebris and added four more (123 registered; see "Batch B" below; uncommitted), so every Temper has a move of its own in all four slots. The closing pass the same day (the Reliquary's gestures, the Loom unlock tests, the stricter GameTests, the playthrough suite, the client and two-client stills, the final runs) finished stage 3; the current account is "Every Temper's moveset" under "The moveset". On 2026-11-27 the owner moved the moveset out of the Mnemonic Reliquary into a new station, the Staff Cradle, which takes the Staff's fitting, and corrected it the same day: the Cradle sets the moveset (the Staff's Temper, that Temper's heavy family, each family's variant) and it changes only there, while the Reliquary fills the radial, where one selected memory is cast with R; no pins, no ring (see "The moveset is set at the Staff Cradle; the radial is for R" below; uncommitted). On 2026-11-28 the owner made each weapon form its Temper's second stance, flicked out and back with G, gave every form's heavy a finisher, removed the verb key Y (grips and cell hands change on the radial's inner ring), retired the Living Pickaxe and moved Hematic Hewing to Degree 1, and kept the Sickle endgame; 122 manipulations are registered (see "Weapon forms are the Temper's second stance" below; uncommitted). Open questions are in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md).

The dry rule eases with a balanced body (2026-12-01): from the third Degree a player in Eukrasia runs dry at as little as 1.10x blood and 0.95x strength for a cast, 1.25x and 0.85x for a Sculpting; a player in crisis fills and burns their three dominant schools faster and has paroxysms in which those schools cast free at up to 1.3x strength. Full rules: `HEMOMANCY_REFERENCE.md` "The humoral constitution".

## What it is

Blood manipulations are the abilities a Harbinger fuels with blood. Each registered entry has a temper (school), a secondary temper, a rank, a cast type (Quick, Charged, Continuous, Passive), a cost and a vascular section it draws from (`HEMOMANCY_REFERENCE.md` §8.1). The eight tempers are Animus, Flammeus, Ductilis, Lux, Mortem, Congeatio, Ferric and Tenebris (§9). Ranks run Humilis (D0), Mediocritas (D1), Summa (D3), Magister (D5), Perfectus (D6).

**Roster today** (counted from `ManipulationInit` on 2026-11-16, by the registry's primary temper and rank; the four Saint gifts sit at Perfectus since D-1; Animus, Ferric and Congeatio recounted on 2026-11-26 after batch A of stage 3 added Hematic Tide, Hematic Slab, Ferric Recoil and Glacial Course; Ductilis, Mortem and Lux recounted the same day after batch B added Saltatory Conduction, Dead Pledge, Gravewalk and the Specular Pane and moved Radiant Wake from Magister to Summa):

| Temper | Total | H | M | S | Ma | P |
|---|---|---|---|---|---|---|
| Animus | 30 | 10 | 8 | 7 | 3 | 2 |
| Ferric | 20 | 5 | 8 | 4 | 2 | 1 |
| Ductilis | 16 | 4 | 5 | 3 | 2 | 2 |
| Mortem | 15 | 4 | 3 | 3 | 2 | 3 |
| Flammeus | 13 | 5 | 5 | 1 | 1 | 1 |
| Tenebris | 10 | 2 | 5 | 1 | 1 | 1 |
| Congeatio | 10 | 2 | 3 | 2 | 1 | 2 |
| Lux | 9 | 1 | 4 | 2 | 0 | 2 |

The pass 2 roster (`docs/archive/audits/MANIPULATION_BALANCE_PLAN.md` §11.2) had 108: Animus 23, Ductilis 15, Ferric 15, Mortem 15, Flammeus 13, Tenebris 10, Congeatio 9, Lux 8. Today's count differs by the seven core-loop additions (Animus Humilis: Tendon Line, Blood Lash, Venous Cling; Animus Mediocritas: Living Land; Ferric Mediocritas: Lode Draw, Conjure Pickaxe; Ferric Summa: Hematic Hewing; Conjure Pickaxe was retired and Hewing moved to Mediocritas on 2026-11-28) and by two entries the plan filed under Mortem that the registry holds elsewhere: `conjure_axe` (Ferric Mediocritas) and `crimson_tithe` (Animus, Perfectus since D-1). The 2026-11-12 cut removed held forms, not manipulations.

Every school has at least one entry at every rank, except Lux at Summa: its only entry there was the Unclosing Eye, which no longer counts toward coverage (D-19, 2026-11-06) and moved to Perfectus with the other Saint gifts (D-1, 2026-11-15), so the gap is plain in the tab now. It is parked for the next balance pass (D-26, NQ-08-13). Since batch B of stage 3 (2026-11-26) the gap has moved: the Specular Pane and the re-ranked Radiant Wake fill Lux's Summa rung, and Lux has nothing at Magister (D-26 now names that rung). Pass 1 (2026-10-09) normalised arrow projectile damage, repriced Sanguine Ward and Endless Hour, buffed Funeral Bell and Prismatic Reproof, fixed Glacial Grasp, re-homed the Blood Needle family to Ferric and Rebuke/Impressment to Ductilis, and added six manipulations with bespoke geometry (Searing Lash, Cruor Javelin, Umbral Rend, Fruiting Contagion, Radiant Wake, Lodestone Collapse). Pass 2 (2026-10-10) added the 25% charge floor (50% since CB-6, 2026-11-13), server-observed charge clamp, Crimson Mastery coverage, one shared boss predicate, validation before payment, the Animus re-rank and per-school tuning (plan §10, §11; `HEMOMANCY_REFERENCE.md` top notes).

**School combat layer.** Every DIRECT school hit applies the school's state through `SchoolStates` (Pressure, Necrosis, Lodestone, Searing, Rime, Disrupted, Illuminated, Obscured) and `SchoolCombatEvents.prepare`/`commit` consume them for the payoffs (Aneurysm, Funeral Bell, Vitric Combustion, Lodestone Collapse, Umbral Rend and the rest; `wiki/School-Combat.md`, plan §4 and §10).

**Drudge and entity casts.** A manipulation attaches its Drudge behaviour with `setDrudgeAction(...)` (work in `DrudgeActions`) and what a Will or Vesper does when it casts with `setEntityCast(EntityCasts::x)`; `EntityManipulationEffects.cast` applies only the shared rules (`AGENTS.md`).

**The two verbs and Sculptings** (core-loop Track 1, 2026-11-10). Projection and Absorption are verbs, not equipped memories: the player's active verb is its own state, picked on the radial's inner ring (CL-2; the verb key Y was removed on 2026-11-28); a verb picked with an empty hand conjures its cell hand, the other verb turns it and the same verb again dispels it. The Living Staff channels the active verb. A selected manipulation may carry a Sculpting of either verb (`setProjectionSculpting` / `setAbsorptionSculpting`): it claims what the player aims at after rites, Saints and Wills and before the plain verb's endpoints, pays per pulse through `tryPerformVerbPulse` (the cast gates, `BloodAccounting.payUpkeep` as `sculpting`, no cooldown) and counts one ordinary use per 80 ticks of work. Track 1 attached none; 33 memories carry one today. R stays the combat cast (CL-1). Full rules: `HEMOMANCY_REFERENCE.md` §8.0; design: [`archive/tracks/core_loop/01-verb-framework.md`](archive/tracks/core_loop/01-verb-framework.md).

**The first Sculptings** (core-loop Track 2, 2026-11-10). Four manipulations sculpt a verb, each a factory in `common/manipulation/verb/Sculptings` attached once in `ManipulationInit`: Lignum Mortis and its two forms (Projection on wood: the rot crawls while blood flows and fells on release, over the shared `CrawlSession`), Pyretic Forge (Projection on items on the ground, smelted where they lie, or on a block that one of its twelve infusion recipes names, fired in place), the Tendon Line (a new manipulation replacing the item: Projection throws and roots it, Absorption hauls along it; the anchor is the transient `hemomancy:tendon_anchor` attachment) and Blood Binding with its three forms (Projection on a creature: held while blood flows, then constricted, the retired Constrictor Cord's slow folded in as the tail). The Iron Brazier's fourth rite, `BrazierTransmutationRite`, turns an offering no other rite wants into what its `hemomancy:brazier_transmutation` recipe names for the selected memory. The R casts of Lignum Mortis, Pyretic Forge and Blood Binding stay through the first play pass; the owner decides after it (CL-21). Full rules: `HEMOMANCY_REFERENCE.md` section 8.0.1; design: [`archive/tracks/core_loop/02-first-conversions.md`](archive/tracks/core_loop/02-first-conversions.md).

**The ground network's Sculptings** (core-loop Track 6, 2026-11-10). Four more memories sculpt a verb: Vascular Dowsing (Projection: cuts a gouge into each face it sweeps), Hematic Beacon (Projection: spreads fading Lux traces across a surface, real light), Blood Eclipse (Absorption: puts out candles, campfires, Lux traces and lit gouge runs) and Sanguine Magnetism (Absorption: draws every dropped item in reach to the player, on a full body too). Plain Projection that nothing claims now leaves a stain (the chain's last link), and a gouge or vein run pulses when blood is projected into it, given a function by an off-hand catalyst; Absorption takes any mark back up. Their R casts are unchanged. Full rules: `HEMOMANCY_REFERENCE.md` "The ground network" and section 8.0.1; design: [`archive/tracks/core_loop/06-ground-network.md`](archive/tracks/core_loop/06-ground-network.md).

**Blood Binding leads a creature home** (core-loop Track 5, 2026-11-10). Held for three seconds on a creature that is passive or worn to a third of its health, Blood Binding's Sculpting leashes it (`MenagerieLeash.heldByBinding`, called from the Sculpting's pulse): it follows its keeper, placid, for blood upkeep each second, until it is put in a Specimen Vat or Jar, let go, or breaks free unpaid. One rule (`MenagerieRules`) says who may be kept, for the leash, the jar and the vat alike. Plain Projection at a passive animal doses it with Sanguine Fertility, at the cost of taint (`AnimalTaint.tryProject`, a link right after the Sculpting). Full rules: `HEMOMANCY_REFERENCE.md` "The menagerie and research"; design: [`archive/tracks/core_loop/05-menagerie-and-research.md`](archive/tracks/core_loop/05-menagerie-and-research.md).

**Vital Effusion's Sculpting and chum** (core-loop Track 7, 2026-11-10). Vital Effusion now sculpts Projection: held on a plant that bone meal could grow, each pulse soaks its soil (fed ground) and works bone meal's effect through `BonemealEvent`, 15 mL a second. Plain Projection at a water surface pours chum (`ChumPools.tryProject`, after the final pick finds water and ahead of structures and machines). Full rules: `HEMOMANCY_REFERENCE.md` "Farming and water" and section 8.0.1; design: [`archive/tracks/core_loop/07-farming-and-water.md`](archive/tracks/core_loop/07-farming-and-water.md).

**Strands: held Projection as a weapon** (core-loop Track 12, 2026-11-10; rebuilt 2026-11-12; since 2026-11-25 entered from the Staff's weapon grip, not held Projection, see "The moveset"). A strand is a held Projection Sculpting with a combat form. Since 2026-11-12 three memories hold one, and all three are lashes: Blood Lash (Animus Humilis, nothing to cast on R), Searing Lash and Gloam Laceration. Once begun a strand keeps the channel until release or an unpaid pulse. A left click with a lash selected and nothing channelled is a tap straight down the crosshair (`LashTapPacket`). Held, the lash gathers as an orb that charges the first crack; a flick of the mouse throws it along an arc that cracks at first contact; it then swings on a whip aim of its own while the view turns at a capped rate, and fades back to the orb when the hand rests. Each lash's `LashProfile` leans it toward the tap or the charge, and its `LashStyle` gives it a rope and a signature: Blood Lash is the tether (a charged crack holds its target, a landed sweep returns blood), Searing Lash the heavy whip (burst, fire, cracks in a row build), Gloam Laceration the three-tailed razor (three cuts a blow, ambush, pierce, a tap chain). While a channel is held the attack button is the accent of whichever Sculpting holds it (`VerbSculpting.takesAccent` and `accent`, sent by `StrandSnapPacket`); on a lash it snaps. Every lash memory keeps its R cast. Absorption names the one drawing and rides the school state on the creature (`AbsorptionRiders`), taking the drawer's branded creatures first. Full rules: `HEMOMANCY_REFERENCE.md` "Strand combat" and section 8.0.2; design: [`archive/tracks/core_loop/12-strand-combat.md`](archive/tracks/core_loop/12-strand-combat.md) and [`superpowers/specs/2026-11-12-lash-rework-design.md`](superpowers/specs/2026-11-12-lash-rework-design.md).

**Eight held manipulations with a mechanic of their own** (2026-11-12). The first build gave these memories a jet, a spray or a plant. Each is now its own `VerbSculpting` class and keeps its R cast: Hematic Flare (a searchlight beam that wounds nothing and builds heat on one body; the attack button spends the heat as a flash), Blood Eclipse (a dome of dark carried on the caster, ended in a flash by the attack button), Glacial Grasp (a hand of ice that holds one creature and squeezes on the attack button; its narrow Sculpting still freezes water first), Cruor Javelin (drawn into the hand through three stages and thrown on release; a stuck one was recalled by held Absorption until 2026-11-25 and by a click since), Blood Needle Lance (up to six hovering needles, loosed together on release or one at a time on the attack button), Synaptic Jolt (keeps a conductor live, or jolts the creature in the aim), Crimson Flame Conjuration (paints standing flames that the attack button flares together; its kindling is still tried first) and Ferric Spikes (a run of blades steered along the ground that erupts on the attack button). Six memories lost their held form the same day and cast on R only: Hemorrhage, Blood Needle Fan, Prismatic Reproof, Conductive Mark, Insatiable Hunger and Grave Debt (since stage 3 batch B Hemorrhage is Mortem's light strike and Insatiable Hunger a heavy family; see "Batch B"). Blood Binding still lays the Animus brand on what it holds. Numbers: `HEMOMANCY_REFERENCE.md` 8.0.2.

**Left in the code from the first build** (round two P5, 2026-11-11). The first build put a strand on seventeen memories in five forms (lash, jet, spray, plant, brand). The jet, spray and plant kits (`JetRules`, `SprayRules`, `PlantRules`), a plant's run along a wet stain, and the Living Staff's strand skill line (Long Strand, Taut Line, Free Hand, Whipcrack, Deep Brand, Second Strand) were built for them. With three lashes left, no memory reached the jet, spray or plant kits, the brand rules serve only Blood Binding's brand, Second Strand adds only a twin lash, and Taut Line and Deep Brand act only through their lash and binding halves. On 2026-12-06 the jet, spray, plant and brand kits and the stain run were retired for ground blood ([GROUND_BLOOD.md](GROUND_BLOOD.md)); `BrandRules.holds`, `BRAND_TICKS`, `ABSORPTION_REACH` and `StrandService.brand` stay for Blood Binding, and the strand skills stay. Record: [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) P5.

**The Living Staff's mining** (core-loop Track 8, 2026-11-10). The Staff grows rings from the blood moved through it (reach, channel rate, the digging form's tier, a cheaper flick). Its ninth form, the pickaxe, came with the bond until 2026-11-28, when it was retired: Ferric's form is the Axe, and Hematic Hewing became a Degree 1 memory so the Staff digs stone from the bond. Two new Ferric memories have nothing to cast and sculpt Projection: Lode Draw crawls an ore lode and breaks it on release; Hematic Hewing cuts a tunnel, a sneaking 3x3 face or a stair's column each second. Both harvest at the Staff's ring tier with plain drops and never take a block entity (Hewing); Lode Draw pays 12 mL a pulse, and Hewing the Axe form's 2 mL a hardness point for each block cut with a 36 mL floor a cut (`StaffMiningRules`). Full rules: `HEMOMANCY_REFERENCE.md` "The Living Staff grows and mines" and section 8.0.1; design: [`archive/tracks/core_loop/08-living-staff-and-mining.md`](archive/tracks/core_loop/08-living-staff-and-mining.md).

**Living Land and Venous Cling** (core-loop Track 9, 2026-11-10; since 2026-11-25 Living Land is a heavy strike and Venous Cling the movement key's latch, see "The moveset"). Two terrain Sculptings with nothing to cast. Living Land (Animus, Ferric secondary) is a held Projection on a floor, wall or ceiling: the patch wakes and strikes the nearest enemy in front of it with a column of its own real blocks, which settle back home; with nothing near the patch rises into a step. Every lifted block is in the level's `LivingLandLedger` until it is back, so nothing is gained or lost. Venous Cling (Animus Humilis) roots the player to a wall or ceiling they touch for upkeep each second; walking crawls them along it, Hematic Cleats halve its upkeep (CB-21) and quicken the crawl, and the Holdfast morphling now reads the same `ClingRules`. Full rules: `HEMOMANCY_REFERENCE.md` "Living Land and Venous Cling" and 8.0.1; design: [`archive/tracks/core_loop/09-living-land-and-cling.md`](archive/tracks/core_loop/09-living-land-and-cling.md).

**The second wave of Sculptings** (core-loop round two P4, 2026-11-11). Seven memories took a Sculpting and kept their R casts: Sanguine Mending (Projection mends a dropped tool, heals an injured iron or snow golem not fighting the caster, beats a worn anvil back a stage after eight pulses; 40 mL/s), Crimson Flame Conjuration (Projection kindles unlit campfires and candles within 2 of the aim, two a pulse, and primes TNT as the player's; 12 mL/s), Furnace Veins (Projection burns blood as the fuel of every furnace within 2 that has something to cook, only while held; 12 mL/s), Glacial Grasp (a narrow Projection Sculpting ahead of its main one, the ice hand since 2026-11-12: open water freezes into Frozen Cruor that melts back to water, 10 mL/s; Absorption thaws cruor and ice, 4 mL/s), Glacial Rampart and Ferric Rampart (Projection draws an ice wall, or block-wide iron segments, along the sweep; 48 and 40 mL/s) and Carrion Communion (Absorption draws Mortem Temper and health, never blood, from rotten flesh, bones, skulls and bone blocks; 8 mL/s). A manipulation may now carry a narrow Sculpting tried ahead of its main one (`addProjectionSculpting`), which is how Glacial Grasp freezes water and still lays its hand of ice on a creature. Prices and work: `HEMOMANCY_REFERENCE.md` §8.0.1; build record: `archive/tracks/core_loop/BUILD_LOG_ROUND2.md` P4.

**Engram weaving.** The Somatic Loom teaches a memory by unfurling an eight-pointed engram on the ground; the weaver threads one fragment per recipe enzyme home with a Living Staff, colours never sharing a node, with scars, valves, prisms and false fragments by rank. Spans (1 enzyme = 3 spans, 192 per vial) are spent only at completion and no weave can kill. The player's guide is [`engram-weaving/README.md`](engram-weaving/README.md); the design is `docs/superpowers/specs/2026-10-15-somatic-loom-engram-weaving-design.md`, which superseded the combat half of the 2026-10-11 witnessed weave (setup, tiers, echo casts and the Cortical dome stayed).

**Casting presentation** (all 2026-10-19):

- *Casting animations v2*: 40 school-by-rank keyframe tracks in both views, 31 bespoke styles, an aim layer owned by purpose, and the Unstained Still Art lane (five clarity stages, endings). Six layers: base track, cast type, rank scope, aim layer, bespoke override, secondary accent (`wiki/Casting-Animations.md`).
- *Cast Outpouring*: the caster's own blood leaves the manipulation's vascular section, shader veins light under the skin, the blood turns into the school's material, scales with rank and leaves fading client-only marks. Nothing detached floats behind the caster. Replaced hand veins, rank constructs and Lux wings.
- *Cast impacts*: one `CAST_IMPACT` per landed DIRECT school hit, hooked last in `SchoolCombatEvents.commit`; shape by delivery (MELEE, PROJECTILE, AREA, TETHER), flourish by school, 10-tick life, one per target per 5 ticks unless heavy. Committed in `3fae723d0`; kept as built (RV-23).
- *Body-anchored basics*: Blood Rush, Sanguine Ward, Sanguine Mending, the Living Arsenal conjure (one class for all `conjure_*`), the cell hands (Blood Absorption/Projection) and the avatar manifest, drawn from a `CasterFrame`. Committed in `3fae723d0`; kept as built (RV-23).
- *Infusion veins* (2026-10-20): blood infusion gets a vein overlay growing from the impact point as a sore and a separate melt shell. Committed in `3fae723d0`; kept as built (RV-23).

The visual bar is [`MANIPULATION_VISUALS.md`](MANIPULATION_VISUALS.md): a focal effect is its own geometry class with a named timeline, layered shell/sinew/knots/business end/motion anatomy, white base tint plus exactly two accents, rooted on the body and aimed with the head, with a separate impact burst; particles are accents and geometry carries the effect.

## The moveset

### Every Temper's moveset (stage 3, as built)

The one current account of the moveset, checked against `ManipulationInit`, `ManipulationFamilyRegistry`,
`MovesetGestureInit` and `ManipulationRankGates` on 2026-11-26 after the closing pass. Built on the owner's standing
instruction of 2026-11-26 (History): all eight Tempers have their complete loadouts, integrated into the Mnemonic
Reliquary, and every move is learned at the Somatic Loom at its Degree. Every design call inside it is a builder's
call. Record: `.superpowers/sdd/2026-11-26-moveset-stage3/progress.md`; numbers in `HEMOMANCY_REFERENCE.md`'s four
dated stage 3 sections. Since 2026-11-27 the moveset (the Temper, its heavy family and each family's variant) is set
at the Staff Cradle and the Reliquary only fills the radial (next section); the moves themselves did not change.

### The moveset is set at the Staff Cradle; the radial is for R (2026-11-27, corrected)

Design `superpowers/specs/2026-11-27-staff-cradle-design.md`, approved by the owner on 2026-11-27, then corrected by
him the same day in `superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md`, which supersedes the ring, the four
pins and every radial or key path that changed the moveset. Records `.superpowers/sdd/2026-11-27-staff-cradle/progress.md`
and `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/`. Numbers: `HEMOMANCY_REFERENCE.md` "The Staff Cradle".

- **The owner's rulings (2026-11-27).** The Reliquary read as crowded doing three jobs. A new workstation, a Staff
  modification station, sets the moveset and takes the Living Staff's fitting, which leaves the Scarlet Vanity; it
  unlocks about when the Reliquary does. Corrected the same day: the Staff Cradle sets what the Staff does by default,
  the moveset chosen by Temper with the unlocked variations tweaked there (Blood Needle against Blood Needle Fan), and it
  takes no slots on the radial. The Mnemonic Reliquary sets the manipulations usable by selecting them on the radial
  and tapping R; the radial is tied to no key ("one selected manipulation the player has to select between and then
  cast with R"). Nothing set at the Reliquary or selected on the radial changes the moveset, which changes only at the
  Cradle ("Cradle only. The Staff keeps one moveset until you go back and change it"). No pins, no ring, no G cast.
- **The station** (`StaffCradleBlock`, `StaffCradleBlockEntity`, `StaffCradleMenu`, `StaffCradleScreen`) is a Degree 3
  Working craft (`cardinal_rite/working/staff_cradle`: greater floor, Sanguine Formation, feed 100, two Bones) behind
  the Mnemonist's Reliquary lesson (`RecipeDegreeGates.needsReliquaryLesson` names both), with no upgrade tiers. Using
  it seats the player's Living Staff (main hand first, a weapon form goes back to its Staff, else the first Staff in the
  pack); no Staff, no screen. While it is seated the player has no moveset: Conjure Staff and the weapon forms refuse
  (`LivingStaffCustody.seated`, `message.hemomancy.staff_cradle.staff_seated`). Every exit hands it back
  (`StaffCradleBlockEntity.handBack`: menu closed, block broken or removed, chunk unloaded, owner gone, dead or in
  another menu, logout), owed through the `PendingDelivery` claim `SeatedStaffReturns.CLAIM`: to a living player,
  insertion confirmed, never dropped; each seating has an id so a stale saved copy is never returned twice.
- **The moveset** (`CradleMoveset`, resolved by the pure `CradleMovesetRules`, set by `CradleMovesetPacket` with the
  Staff seated in the open menu, once a tick). The active Temper is one of the eight or none (plain blood, the
  default). For each Temper the player chooses one known heavy family (`Moveset.heavyFamily`: its kit or a form's fills
  `HEAVY`); with none chosen (or a stale one) the first heavy family of the Temper the player learned answers unasked,
  so learning another away from the Cradle never changes the heavy; Animus alone may keep plain blood's whip (stored as
  `blood_lash`). Each family's variant is chosen beside it (`ChooseFamilyVariantPacket`, as before). A slot resolves as
  built, with the active family now the Cradle's heavy: the family's own kit (through its variant), then the Temper's
  known school moves, then plain blood. The active Temper is always the Cradle's; with a weapon form out the heavy family steps aside (2026-11-28). The state sits on
  `IKnownManipulations` (`movesetTemper`, `movesetHeavies` in the `movesetState` compound), saved, copied on death and
  synced to the owner; an onlooker reads the held owner only through `VerbPresence`. Older saves' `auxiliaryPins` and
  `selectedTool` keys are ignored.
- **The screen** is the Staff, large, down the middle, its fitting slot beside the head. Left, top down: the nine
  Temper cells (the eight in enum order, then plain blood, three a row; the Scriptorium's Temper sigils, plain blood a
  drawn drop; grey where the player knows nothing of it), a click making it the Staff's Temper at once; the heavy
  families of the Temper being read (Animus first offers plain blood's whip; a family with variants but no heavy, the
  Avatar, listed dimmer for its variant only), a click making it the heavy (`ACTIVATE`); the highlighted family's
  variants, unlocked ones chosen by a click, locked ones dim with pips for their mastery level and their Degree; then a
  status line. Right: "What your Staff does", the moveset laid out as the controls (the light and heavy strikes side by
  side as the mouse's two buttons, the guard under the heavy with the sneak key's cap, the movement along the bottom),
  each cell with its slot's name and glyph, the answering memory's icon and name and its gestures
  (`StaffCradleLayout.slotCell`, `MovesetPreview.of(player, temper, heavy)`, `Moveset.gestures`, `GestureLines`), and a
  note that it stays this way until changed here and that the radial is set at the Reliquary. No slot counts.
- **The Reliquary and the radial.** The Reliquary equips memories into the radial's pool (`ReliquaryPool`: anything with
  an R cast, Noetic or Thelemic, a moveset memory included, and Hematic Hewing and the other
  tools that answer only when selected), through `EntryEquip.request` against `ManipSlotHelper.getMaxSlots` (3, plus
  half the Degree, plus the slot skill, at most 9). Its drawers list by default only the memories whose one use is their
  R cast; the plinth toggle "Families and moves" lists families, forms, base-kit and school moves too, dimmer. Its
  counter reads "On the radial n / max". In play the player selects one equipped entry on the radial (or with the cycle
  key, which steps every equipped entry and wraps), and R casts it with or without the Staff (`RadialSelection`,
  `SelectedCasts`, `UseManipKeyPacket`): quick, charged, continuous, passive and Thelemic casts (sneak and R arms a
  Thelemic overexertion). A weapon form is never on the radial (2026-11-28: G flicks it). The radial's centre clears the
  selection, and its idle text reads what R casts. The selected memory with a verb Sculpting is also the open grip's
  tool (`SculptingDispatcher.selectedTool`), how Vascular Dowsing, Hematic Beacon and Hematic Hewing are chosen; known
  tool memories still answer unasked by target. A verb pick on the inner ring puts the selection down. The moveset HUD
  shows the selected memory in one cell under the slots, its cooldown and R's bound key, and the heavy family's name (or
  "<Temper> moveset", or "Plain blood").
- **The fitting** is the `hemomancy:staff_fitting` data component on the Staff (`LivingStaffFittingHelper`), set at the
  Cradle's head slot. The Staff's model follows it at once and keeps it through weapon forms (the form carries the
  Staff inside it, and since the follow-up every form shows it: a collar under the head or guard and a pommel cap in the
  fitting's own material and motif, `tools/model_export/living_form_fittings.py`; the seven renderer-drawn forms draw
  `models/item/form_fitting/<form>_<fitting>` through `FormFittingRenderer`, the baghnakh and crossbow pick a fitted
  model by override on the `hemomancy:staff_fitting` item property), rite escrow (the planted Staff draws its own component, sent with the rite) and Conjure Staff
  recovering it from the pack; a dispelled Staff (or form) leaves its fitting with the player and the next conjured Staff
  wears it again (2026-11-30). A fitting is cosmetic. The Vanity's fitting slot is gone; a fitting still in its old
  equipment index (8, retired) is returned by the `PendingDelivery` claim `LivingStaffFittingHelper.VANITY_RETURN`.
  The crozier and the seven fitted Staffs use OBJ meshes exported from `outputs/living-staff-crozier/` by
  `tools/model_export/living_staff.py`. Planted croziers shed the hand graft and keep the living core intact.
- **Builders' calls** (all first values; the ones that change play are BM-127, BM-128, BM-131 to BM-133 and BM-138 to
  BM-142 in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) section 4, judged in sitting 26, PR-42 and PR-43; BM-126, BM-129,
  BM-130 and BM-134 went with the correction): under "Calls made without the user".
- **R-only families with variants** (BM-136, built 2026-11-27, kept through the correction). Summon Avatar is an R-only
  family: its four stages are real variants, but it has no kit, so it is never a heavy. The Cradle lists it anyway,
  dimmer, after its Temper's heavy families, for its variant only (`CradleMoveset.variantFamilies`); its tooltip says it
  casts from the radial. The Reliquary's tooltip for it points to the Cradle for the stage. `aKeyOnlyFamilyChoosesItsVariantAtTheCradle` checks every family with a variant
  is listed.
- **The fitting is the player's wherever the Staff is** (BM-137, built 2026-11-27). `ArtificerAssignments.hasFitting`
  (which the Artificer's reissue check and his return-ready prompts both read) counts a fitting seated on the Staff
  through `LivingStaffFittingHelper.carriesFitted`: the Staff in the pack or a held form, seated in the open Cradle,
  owed back from one, or planted in a rite. `aFittingOnTheStaffIsNotCountedLost` covers each.

A slot asks the active family's kit, then the active Temper's school move once known, then plain blood (`LIGHT`,
`GUARD` and `MOVE`; `HEAVY` is always the family). Degrees come from the rank (Humilis D0, Mediocritas D1, Summa D3,
Magister D5, Perfectus D6); a form also needs its family's baseline at the mastery level shown (L1 to L4).

| Temper | `LIGHT` | `GUARD` | `MOVE` | `HEAVY` families, one chosen at the Cradle (the forms their gestures play) |
| --- | --- | --- | --- | --- |
| Animus | plain blood: Blood Lash's tap (`blood_lash`, D0; lays one Pressure under an Animus family or none) | Hematic Slab at a floor (`hematic_slab`, new, D3); elsewhere the plain block (nothing to learn) and Hematic Riposte's parry (`hematic_riposte`, D1) | plain blood: Blood Rush (D0) on the press, Venous Cling (D0) and the Tendon Line (D0) on the hold | Blood Lash's charged whip (D0); Blood Shot (D0: Guided D0 L1 on the release, Hematic Mortar D1 L3 on a full charge, Sanguine Halo D1 L4 on the accent); Blood Binding (D0: Lingering D0 L1, Chain D0 L2 and Blood Lattice D1 L4 chosen as variants; the heave on the accent); Living Land (D1); Hematic Tide (new, D5, Ganglionic Loom); Blood Cloud (D3: Pursuing D3 L2 on the quick release, Expansive D3 L1 on a full charge, Sanguine Tempest D5 L4 on the accent) |
| Flammeus | the sear (`searing_lash`, D1) | Cautery (`cauterizing_rebuke`, D1) | the Updraft (`scalding_updraft`, D0; Soaring D0 L1 looking up, Expulsive D1 L3 crouched, Suspended D1 L2 the hang) | Searing Lash's charged whip (D1); Crimson Flame Conjuration (painted fire, D0); Vitric Combustion (the vitric seed, D3) |
| Congeatio | the rime string (`cruor_javelin`, D1; the recall of a stuck javelin first) | Glacial Rampart (`glacial_rampart`, D1; lays Rime) | Glacial Course (`glacial_course`, new, D3) | Glacial Grasp (D0: Cryogenic Pulse D0 L1 on the quick release, Rimebound Sentence D5 L4 on a full grip); Cruor Javelin's draw (D1; pierces a Set body) |
| Ferric | the needle flick (`blood_needle`, D0) | the Retort (`iron_retort`, D1) | Ferric Recoil (`ferric_recoil`, new, D1) | Blood Needle (D0: the burst, or the Fan D0 L1 chosen as variant; the held volley, barbed by the Lance D0 L2); Sanguine Magnetism (D3: the pillar; the seeking run with forks and the standing blades once Ferric Spikes D3 L2 is unlocked) |
| Ductilis | the arc tap (`synaptic_jolt`, D0) | the sheath (`sanguine_ward`, D1) | the signal run (`saltatory_conduction`, new, D3) | Synaptic Jolt's Current (D0: Activation Potential D1 L2 on the accent, Synaptic Storm D6 L4 on a full charge); Hematic Rebuke's Command (D1: the Rebuke on the quick release, Sanguine Marionette D0 L2 held, Hematic Impressment D3 L3 on the accent); Deadly Gaze's Stare (D0) |
| Lux | the glint (`hematic_flare`, D0) | Specular Pane (`specular_pane`, new, D3) | the Wake glide (`radiant_wake`, D3, re-ranked from Magister) | Hematic Flare's searchlight (D0: the flash on the accent, White Verdict D6 L4 on a full charge) |
| Mortem | the reaping cut (`hemorrhage`, D0) | Dead Pledge (`dead_pledge`, new, D3) | Gravewalk (`gravewalk`, new, D3) | Insatiable Hunger (D0: the bite on the quick release, the draw held, Exsanguinate D1 L2 on the latched accent, Fruiting Contagion D3 on the open accent, Carrion Communion D5 chosen in the fan as a kit offer) |
| Tenebris | Gloam's tap (`gloam_laceration`, D0; the ambush in shade, the finisher out of a slip) | the slip (`void_shroud`, D0) | the shade step (`umbral_step`, D1; Umbral Reversal D1 L2 on the back press) | Gloam Laceration's charged whip (D0); Blood Eclipse (D1: the cone on the quick release, the dome held, the flash on the accent); Umbral Rend (D3: the Rend on the quick release, the seam held, Eclipse Well D6 L3 on a full charge, the accent lapses one's own well) |

Every school meets the framework's targets (`LIGHT` by D1, `GUARD` and `MOVE` by D3; `MovesetLoomCoverageTest`).
What else a school holds is an R cast, equipped at the Reliquary and selected on the radial (an R cast that is a burst, buff, summon or toggle: Summon Avatar, whose
four stages are real variants, chosen at the Staff Cradle, which lists it for that choice alone; Ferric Rampart; Crystalline Bloom, Congeatio's Rime spender; Grave Debt and Funeral
Bell; the Saint gifts at D8 with their trials, Endless Hour among them), a tool that answers its target unasked in the
open grip (stage 2) or a passive. Weapon forms are known, not equipped, and G flicks the Cradle Temper's form (2026-11-28): their clicks stay the weapon's, the
movement key is the form Temper's school movement, and sneak and use is its school guard, except on the sickle, which
keeps its sneak-use mode cycle.

**Counts.** 122 manipulations (123 until Conjure Pickaxe was retired on 2026-11-28; the roster under "What it is"); 22 school moves registered with `school(...)`
(three for each Temper but Animus, whose light and movement are plain blood's and whose one school move is the slab);
40 kits, each with its own gesture table; 15 mastery families with 32 forms (`ManipulationFamilyRegistry`); real
variants to choose (at the Staff Cradle since 2026-11-27; the Reliquary's fan before) in four families only (Blood Binding's three forms, which have kits of their own; Carrion
Communion, offered by the Hunger's kit; the needle Fan and the Avatar's four stages, declared with `chosen(...)`). Stage 3 added eight memories
(Hematic Tide, Hematic Slab, Glacial Course, Ferric Recoil, Saltatory Conduction, the Specular Pane, Dead Pledge,
Gravewalk), re-ranked one (Radiant Wake, Magister to Summa), merged three into forms (White Verdict into Hematic Flare
at L4, Exsanguinate into Insatiable Hunger at L2, Eclipse Well into Umbral Rend at L3) and retired none. The weapon-forms pass (2026-11-28) retired Conjure Pickaxe: 122 registered.

**Families, forms and gestures.** A family brings every unlocked form. Its forms are spread
over the heavy's gestures (tap, tap again, quick release under 6 ticks, hold, release, full charge, accent, and for a
movement the press, the press looking up, crouched or back, the press again and the key's hold); each kit declares its
gestures in `MovesetGestureInit`, and the Staff Cradle, the radial and the HUD read only that table (the Reliquary did
until 2026-11-27). A form on a gesture answers once it is known and unlocked; a form whose play code reads the stored
choice is a real variant, chosen at the Staff Cradle. A form with an R cast can be equipped on its own at the
Reliquary for that cast. A family plays as the Staff's heavy when the Cradle chooses it. A standalone held memory is a
family of one.

**How a new memory joins a moveset.** Register it in `ManipulationInit` with its rank and Temper; give it a
`MovesetKit` with `setKit` and a `.gestures(MovesetGestureInit.of(id))` table if it plays a slot, `school(...)` if it
is its Temper's `LIGHT`, `GUARD` or `MOVE`, a form in `ManipulationFamilyRegistry` (and `chosen(...)` only if its play
code reads the variant) if it belongs to a family; a guard joins its band there with `DamageStages.guard`. Then a
`memory_weaving` recipe on the Loom stage its rank needs, a memory item and icon, a tree node, a line on its school's
Liber page, lang (its gesture lines included) and a cast sound event. `MovesetLoomCoverageTest`,
`MovesetGestureGuardrailTest` and `MovesetUnlockGameTests` fail until each part is there.

**Rulings that bind the moveset.** The owner approved the moveset (2026-11-25), its movement key on Left Control
(BM-38), stage 2's target-decides rule and the tendon's floor rule (BM-40), and gave the standing instruction for
stage 3 (2026-11-26). The ruling of 2026-11-12 stands over every school: no held move is a recolour of another, each
has its own mechanic (UN-5). On 2026-11-27 the owner ruled the Staff Cradle (above): a Staff station for the
moveset and the fitting, an unlock about the Reliquary's; he heard and accepted the design's other calls (the name, a
fitting stored on the Staff and cosmetic, a Working craft with no tiers, the old Vanity slot's fitting handed back) as
a whole. The same day he corrected it: the Cradle sets the moveset (Temper, heavy, variants) and it changes only
there; the Reliquary fills the radial; one selection on the radial, cast with R; no pins, no ring, no key bound to an
entry. The same day he ruled the fallback kept and made visible (a school move that cannot answer dims with its reason;
a fallback press looks like plain blood; "Rulings that bind", "The moveset and the Staff Cradle"). On 2026-11-28 he
ruled the weapon forms into the moveset (a form is the Temper's stance on G; Y removed, grips and cell hands on the
inner ring; the Axe for Ferric, the pickaxe retired and Hewing at Degree 1; the Sickle kept endgame; the finisher table
approved; "Weapon forms are the Temper's second stance" above). Everything else in
stage 3, BM-2's stand-in included, and the Cradle
builders' calls are builder's calls (under "Calls made without the user" and in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md)
section 4).

### Readiness: every fallback is visible (2026-11-27)

The owner's decision of 2026-11-27 (under "Rulings that bind"). Ledger `.superpowers/sdd/2026-11-27-fallback-visibility/ledger.md`.

- **The query.** `Moveset.readiness(player, slot)` returns a `MoveReadiness` (ready, or not ready with a reason id whose
  words are `hud.hemomancy.moveset.reason.<id>`, and for a rest its ticks left and length for the sweep). Each move
  answers in its own class, by the rule its press or claim uses, on both sides (a client reads its mirrors, the server
  its records): a movement move through `MoveStrike.readiness`, a guard (or a heavy that declares it) through its
  Sculpting's `HeldReadiness`, told whether it claims the aim; a guard that claims nothing is never ready (the plain block
  stands in). Lights fall out of `Moveset.answering` already when they do not want the click, and take it otherwise, so
  no light reports a reason. The moveset package names no manipulation. `VerbSculpting.standsNow` is gone.
- **The reasons.** Tenebris: the step and the slip "needs shade", the slip "re-forming" after it is spent (swept), the
  step's rest on the server (the step's HUD reads the press's own landing search on both sides; BM-145). Flammeus Updraft: "in the air", its rest, "low blood". Congeatio: the course "in the air" or
  "in water", its rest, "low blood"; the Glacial Rampart "aim at a block". Animus Hematic Slab: its rest, "no floor near".
  Ferric: Recoil "nothing to push", its rest, "low blood"; the Iron Retort "no foe near". Ductilis: the signal run "no
  charged body", "can't run now" (riding, asleep, on wings, in a nerve network), its rest; the sheath Sanguine Ward's
  rest. Lux Radiant Wake: "hold in the air" whenever the glide would not take the hold (the press is always plain).
  Mortem: Gravewalk "no ground", "in water", its rest, "low blood"; Dead Pledge "pledge resting" in its re-raise wait.
  The Specular Pane and Cautery always claim and report nothing (the pane's dry lockout is server-only).
- **The HUD.** A row under the slots (inside the binding, `MovesetHudLayout.REASON`, the frame still 74 high) holds each
  not-ready slot's reason in a dark well; neighbours with the same reason share one label. The cell keeps the school
  move's icon at 0.4 alpha, sweeps a rest, and shows the plain move that will answer (Blood Rush, Hematic Riposte's block)
  small in its top-right corner. Read once a client tick per slot.
- **The look of a fallback.** A fallback press is plain blood's rush with its own cue and sound (no school press raises
  a cue before it declines; checked in each). A client counts a not-ready guard move's hold as the plain block
  (`GuardService.guarding`: pose, pace, shield) and claims nothing for it (`SculptingDispatcher.sculptings`: no reticle,
  price or stream of the school guard). The server says one dark-grey action-bar line, "Umbral Step: needs shade", when a
  press or the first tick of a stand-in falls back for a reason, at most once every 4 seconds a slot
  (`Moveset.sayFallback`); never for a move that takes no press (`MoveStrike.takesPress`, the Wake).
- **Tests.** `MoveReadinessTest`, `MovesetHudLayoutTest`; `MovesetReadinessGameTests` (`strand_validation`).

### Weapon forms are the Temper's second stance; grips on the radial (2026-11-28)

The owner's design `superpowers/specs/2026-11-28-weapon-forms-in-the-moveset-design.md`, approved and built the same
day. A Living weapon form is the Temper's weapon, flicked out of the held Staff mid-fight and back.

- **The forms.** Animus the Blade, Flammeus the Torch, Congeatio the Flail, Ferric the Axe, Ductilis the Crossbow, Lux
  the Spear, Tenebris the Claws (each learned by graft at Degree 1), Mortem the Sickle (Vesper's memory, Degree 7 to 8);
  plain blood has none (`FormFlickRules.formFor`). A Mortem moveset before Vesper has "no form yet", and nothing names
  the Sickle early (the HUD's form cell stays empty; the Cradle says "No weapon form yet").
- **G, the flick** (`KeyMappings.movesetFlick`, `FormFlickPacket` paced through `ServerboundRateLimiter`, `FormFlick`).
  Out costs `FLICK_ML` 20 mL (Weapons Master 4 mL less a level to 4 mL; the fifth ring 2 mL less to 2 mL) through
  `BloodAccounting.pay` (source `living_staff_flick`) and 1 Temper of the school through `TemperCharge` (dry: dearer,
  never refused); back is free. One 10-tick lockout between any two flicks. G answers in the order planted, seated, no
  Staff, locked, (form out: back), no Temper, no form, not learned, and the HUD's form cell shows the reason
  (`FormFlick.readiness`, keys `hud.hemomancy.moveset.reason.flick_*`). The flick sets the weapon grip.
- **A fitting's form** (2026-12-10). A fitting may declare one `FittingBonus`; the first kind, `FormOverride`, is asked
  through `LivingStaffFittingHelper.formOverride` after the planted, seated, no-Staff, lockout and flick-back checks and
  before the no-Temper refusal. The Whalesong Scrimshaw (The Long Dive's reward) overrides with `conjure_harpoon`: G
  flicks the **Living Harpoon** for any Cradle Temper, for plain blood, and before the Temper's own form is learned. It
  costs what any flick costs in blood and burns no Temper; the harpoon is a plain weapon (the owner, 2026-12-11): its
  hits, struck or thrown, carry no Temper and no school whatever the Cradle holds (`TemperWeaponHelper.getWeaponTemper`
  is empty for it). Nobody learns the harpoon: `LivingStaffWeaponFormRules.isFittingForm` keeps it off every memory
  surface (no tree node, Loom recipe, memory item or Manipulations page line), and a registry walk that lists learnable
  memories must ask it. Its guard and movement are the Cradle Temper's (plain blood's with none); its light chain is its
  own four weapon-art strokes; use draws and throws a chained head that drags (see `HEMOMANCY_REFERENCE.md` §21.2.1).
  A harpoon hit on a Mnemonic Whale is the whale sin: the Staff and charm dissolve with no refund and the player is
  marked with Mnemonic Drowning (below, Cast economy).
- **The stance.** Light and heavy are the weapon's own (each hit lays its Temper's state); guard and movement are the
  school's (`FormGuard`; the Sickle keeps its sneak-use mode switch); the Cradle's heavy family does not apply while the
  form is out (`Moveset.activeFamily` empty), and the flick back restores it at once. Every return path (blood failure,
  death, logout, dimension change, toss, containers, Persistent Arsenal, the Cradle's seat) still gives the Staff back.
  Since 2026-11-30 every form but the Crossbow swings its light chain through weapon arts (the Axe, then stage 2 below);
  each hit of a move is a full player attack at full strength, so the finishers read from a swing still fire on it.
- **Finishers.** Each heavy spends its Temper's state on the body it reaches; numbers in the form's rules class, damage
  through the school prepare and commit, no blood spent, cues from the existing toolkit:
  - Blade: an unleashed Blade's full-charge hit on 3 Pressure ruptures it (`SchoolStateRules.ruptureDamage`, 2 a level;
    the school's own branch, gated by `LivingBladeItem.wieldsUnleashed` since BM-151); a tame hit lays Pressure and never
    ruptures. Every unleashed weapon-art cut is at full strength, so each cut that reaches a 3-Pressure body ruptures it.
  - Torch: a body already Searing when a breath first reaches it flares once, 2 a second of Searing left (to 5
    seconds), and the Searing is spent; a body the breath itself lit never flares in that breath
    (`LivingTorchBreathRules`).
  - Flail: a Set body (3 Rime or more) under the thrown head shatters for 5, +4 at full charge, +1.5 a level past three;
    its Rime is spent and the head lays none on it (`LivingFlailRules`).
  - Axe: an unleashed swing rips every lodged needle out, 3 a needle; Lodestone stays (`LivingAxeRipRules`).
  - Crossbow: the chain takes a Disrupted body before a plain one, spends its Disrupted and goes one hop further a
    level (the struck body's prior charge counts), to eight hops; bought hops land only on Disrupted bodies, at no
    less than half the bolt, and lay no fresh level (`LivingCrossbowChain`, `LivingCrossbowChainRules`). Every hop
    strikes at once, but its cue is shown `HOP_CUE_TICKS` (3) after the one before, so the chain is seen to run body to
    body: a conducted hop draws a twin-stranded bolt with a fork and an earthing bolt
    (`DuctilisLightningEffects.conductedArc`), Ductilis's cast impact at its heaviest, a nerve burst and a ring of current
    on the body, and the signal run's sourced crack (the `saltatory_conduction` cast event, pitched up a step a hop).
  - Spear: the lunge passes through up to four Illuminated bodies, striking each for the lunge's damage + 6 and spending
    its light; a plain body stops it (`LivingSpearLunge`, through a `MixinLivingEntity` wrap of `checkAutoSpinAttack`).
    Because a player's client moves the lunge between server ticks, the server also strikes the lit bodies on the path
    from where the lunge stood last tick to where it stands now, nearest first (a bug found by the client stills).
  - Sickle: a body already Necrotic when the Blood Hook catches it is drained: its banked Necrosis (to 6) is spent and
    heals the caster by as much through the ordinary heal (`LivingSickleDrainEvents`).
  - Claws: a rake on an Obscured body from behind (within 60 degrees of its back) is a critical (x1.5) and spends the
    Obscured (`LivingClawsCombatEvents`, `LivingClawsRules`); a weapon-art rake from either hand counts. The blindside
    shows two crossing Tenebris rakes (`UMBRA_SLASH`) across the back, Tenebris's cast impact at its heaviest, a puff of
    shadow and the Umbral Rend tear, and sounds the `umbral_rend` cast event, low, over the bite.
  The four of the Blade, Torch, Flail and Axe go through one hook in `SchoolCombatEvents` (`LivingFormFinishers`); the
  HUD names the finisher under the heavy slot while a form is out.
- **Off the radial and the Reliquary.** `ReliquaryPool` refuses a form; an old save's equipped form is put down at login
  (still known); R and the cycle key never touch one. The 250 mL hot swap, its Source and R toggling a form are gone.
- **Grips on the inner ring** (Y removed, `VerbSelection.choose` / `pickStaff`, tooltips in `InnerRingHint`). With the
  Staff: a verb opens the grip (a form out goes back first); the Staff's slice takes the weapon grip, then dismisses the
  Staff (`ConjurationManip.dispelHeld`), and with a form out brings the Staff back in the weapon grip; with no Staff it
  conjures it (a cell hand in hand is let go first). Without the Staff: a verb with an empty hand conjures its hand, the
  other verb turns it, the same verb lets it go.
- **The pickaxe retired; Hewing at Degree 1.** The Living Pickaxe and Conjure Pickaxe went to `removed_assets/`. Hematic
  Hewing is Mediocritas (Degree 1), keeping its ring tiers and its price by hardness; Lode Draw hangs from it on the
  tree.

**The Living Axe on weapon arts (2026-11-30).** The Axe still comes out of the Staff and goes back with G, still digs, and its use still unleashes and rests it; its swings, reach and swing effects are weapon arts (`LivingAxeArtRules`, `docs/HEMOMANCY_REFERENCE.md` "Weapon arts and the two-hand lock"). Tame it is one-handed: a forehand chop (the old Ferric axe stroke), a backhand chop and an overhead hew. Unleashed its haft stretches over 10 ticks and it takes both hands: two wide sweeps (170 degrees, 4 blocks; they rip lodged needles as before) and a hew into the ground whose 3-block ring replaced the old area hit on every unleashed swing. It defines no weapon guard or movement, so its sneak-use is still the Temper moveset's guard and its movement key the Temper's. Rulings that bind: a weapon's guard takes sneak-use only when the weapon defines a special guard of its own, otherwise the Temper moveset's guard answers as before; the Temper's guard and movement are key-driven moveset actions, never part of a weapon.

**The other Living forms on weapon arts (stage 2, 2026-11-30).** The Blade, Spear, Torch, Flail, Sickle and Claws swing through weapon arts like the Axe (`docs/superpowers/plans/2026-11-30-weapon-arts-stage2-living-forms.md`). Each has a light chain only, its moves and numbers in its own `Living<Form>ArtRules` (starting values) and its motions, ported from its old stroke, in `client/player/Living<Form>Motions`; each form's use, sneak-use, G back to the Staff and movement key are unchanged. The Blade cuts forehand then backhand, one-handed in either state (unleashed further, slower, heavier and leaving a blood streak); its tame extra 5 is a flat strike bonus, its unleashed extra 20 wound, heal and blood price land once per move, and its toggle is refused mid-cut. The Spear takes both hands (`TakesBothHands`, carried like the Steeple's sword-spear): three thrusts and a haft sweep; its hits charge and burst the Lux meter, and the Illuminated lunge on use is unchanged. The Torch jabs and swings its brand, one-handed. The Flail smashes overhand and sweeps flat, slow and heavy, each knocking back; while its head is thrown its moveset is empty and a press does nothing. The Sickle's moveset follows its mode (Short Reap three quick arcs with the execution bonus as a strike bonus, Blood Hook two slower hooking draws), and a mode change cuts a swing still playing. The Claws no longer put a second claw item in the off hand: they are `TakesBothHands` with `mirroredInOffHand`, so the real off-hand item stays in its slot, hidden and unusable, while a copy of the claw is drawn in the off hand in both views; the chain alternates main and off hand (R, L, R, L; the off-hand rakes are marked with `WeaponArtMotions.registerOffHand`), and holding attack keeps raking (`WeaponArtItem.repeatsWhileHeld`, which replaced the client auto-attack and the swing-arm flip). Only the Axe digs, so a left click on a block with any other form swings instead of breaking it; the two-handed Spear and Claws leave no shield or other off-hand use while they are out. With no move playing, a weapon-art item's first person still shows vanilla's swing for a use that swings the arm (the Sickle's spin and hook). `LivingWeaponPlayerPose` keeps only the Axe's source stroke and the Lancea's; the Lancea keeps its 12-tick swing length. Rulings that bind: no Living form fills the off hand (the owner's request of 2026-11-30); a per-hit extra that is not the weapon's attack lands once per move.

### The weapon grip and the open grip (stage 1)

> Superseded in part on 2026-11-27 ("The moveset is set at the Staff Cradle; the radial is for R", above): the pins,
> the G cast and the radial or cycle key choosing the active family are gone. R casts the one memory selected on the
> radial, and the active family is the heavy the Cradle chose. The rest of this section stands.

Built 2026-11-25 (blood moveset, stage 1; spec `superpowers/specs/2026-11-25-blood-moveset-design.md`, plan
`superpowers/plans/2026-11-25-blood-moveset-stage1.md`, record `.superpowers/sdd/2026-11-25-blood-moveset/progress.md`).
Numbers: `HEMOMANCY_REFERENCE.md` "The blood moveset, stage 1".

- **Two grips.** The Living Staff is held in the weapon grip (the default) or the open grip, saved as player state
  beside the active verb. The radial's inner ring sets it (a verb opens the grip, the Staff's slice takes the weapon grip and then dismisses the Staff; the verb key Y was removed on 2026-11-28). Weapon forms keep their own clicks.
- **The weapon grip** has four slots: light strike (left click), heavy strike (hold use, the attack button its accent),
  guard (sneak and hold use) and movement (Left Control, shared with sprint). Each slot asks the family selected on the ring, then plain blood (since 2026-11-26 the family's Temper's school move in between; below).
  Plain blood's base kit takes no loadout slot and wakes as its memories are learned: Blood Lash's tap and charged whip,
  the blood guard (Hematic Riposte's parry when known), and Blood Rush's rush, Venous Cling's cling and the Tendon
  Line's haul on the movement key. A family is a memory with a `MovesetKit` (`setKit` in `ManipulationInit`): the
  three lashes, the eight held mechanics, Blood Binding and its forms, Living Land and Blood Shot fill the heavy strike;
  the two Ramparts the guard; Sanguine Magnetism both (Ferric Spikes' run and Ferric Rampart's wall, each once
  unlocked); Cruor Javelin's light strike is a click on its own stuck javelin. (That was stage 1's map; the final map is
  "Every Temper's moveset" above.) Only `MovesetDispatcher` runs a slot, and the weapon grip pours nothing into
  the world.
- **Blood Shot** is the first true family: one entry, its quick release the shot (Guided once unlocked), a full charge
  the Hematic Mortar, the accent the Sanguine Halo, each paying its own cast. The other families kept one move a slot
  until stage 3; batch A (below) gave the Animus, Flammeus, Congeatio and Ferric families their gestures, and batch B
  the Ductilis, Lux, Mortem and Tenebris families theirs.
- **The guard** halves frontal hits for 4 mL a point and 2 mL a second at half pace, through its own reserve-protected
  source with no Temper; raised with Riposte ready it opens the parry window, which is charged only when it lands.
- **The movement key** rushes on a press (25 mL through Blood Rush, once a second) and, still held, latches a cling at
  a wall or a tendon haul at a far face.
- **Pins** (gone since 2026-11-27). R, G, sneak + R and sneak + G cast the memories pinned to them at the Mnemonic Reliquary, with or without the
  Staff. A memory that only casts from a key is equipped only with a free pin. In the weapon grip the cycle key and the
  radial carry the ring of families; the radial's centre picks plain blood.
- **The open grip** holds Projection on the use button and Absorption on the attack button, each through its usual
  chain. Since stage 2 the target decides which tool Sculpting answers (below). A kit move never answers a verb.
- **The HUD panel** beside the blood HUD shows the family, the grip, each slot's move and the pins with their cooldowns
  (since 2026-11-27 one selected cell, the memory R casts, in place of the pins).

### The target decides (stage 2)

> Superseded in part on 2026-11-27: the tool ring and its own selection are gone. The one memory selected on the
> radial (`IKnownManipulations.getSelectedMemoryRef`) is the open grip's tool when it has a verb Sculpting
> (`SculptingDispatcher.selectedTool`); `UnaskedSculptings.ringOnly` is `selectedOnly`; `AuxiliaryPins` roles are
> `ReliquaryPool`. The target-decides rule stands.

Built 2026-11-25 (spec `superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md`, plan
`superpowers/plans/2026-11-25-blood-moveset-stage2.md`, record `.superpowers/sdd/2026-11-25-blood-moveset-stage2/progress.md`).
Numbers: `HEMOMANCY_REFERENCE.md` "The blood moveset, stage 2".

- **Order.** With a verb held outside the weapon grip (the open grip or a cell hand) each tick asks rites, Saints and
  Wills; then the memory selected on the tool ring, by its full `claims`; then every known (and, for a family form,
  unlocked) memory that answers unasked, in the order `ManipulationInit.registerUnaskedOrders` gives
  `UnaskedSculptings`, each through its narrowed `VerbSculpting.answersUnasked`; then the plain verb. A memory answers
  once known; it need not be equipped. A held channel already open keeps the channel.
- **The two guards.** A block that receives blood (`ReceivesBlood`, the one rule: tanks, sinks, every blood endpoint,
  the Iron Brazier, the Condenser, a cauldron, the ground network's marks, a Blood Structure's or Working craft's frame
  waiting to be fed) is never taken unasked. Sneaking with nothing selected pours plainly (`poursPlainly`), so a player
  who knows Lignum Mortis still infuses a log, one who knows Glacial Grasp still pours chum and one who knows the Tendon
  Line still doses a cow. With a memory selected, sneak stays that memory's own modifier (Hewing's 3 by 3). Sneak is
  read every tick, so the answer can change mid-hold, and a sneaking press now starts the Staff's use in the open grip.
- **Who answers what.** Projection: Sanguine Mending (a damaged dropped tool, an injured construct, a worn anvil),
  Pyretic Forge (drops that smelt, its recipe blocks), Lode Draw (ore), Canopy Mortis, Lignum Mortis and Worked Lignum
  (logs, stems and wart blocks; planks), Furnace Veins (a furnace, smoker or blast furnace), Crimson Flame's kindling
  (only when the aimed block is an unlit campfire, candle or TNT), Glacial Grasp's freeze (open water, or its own ice
  beside it), Synaptic Jolt's conductors (a conductor that receives no blood, or water), Vital Effusion (plants bone meal
  grows, not `#hemomancy:effusion_needs_selecting` ground cover) and the Tendon Line's lead (a creature the player does
  not lead). Absorption: the Tendon Line's haul (a creature the player leads), Carrion Communion (remains, bone blocks,
  skulls), Sanguine Magnetism (dropped items), Glacial Grasp's thaw (its own ice, ice, frosted ice) and Blood Eclipse's
  snuff (only when the aimed block is a lit campfire or candle). The order settles overlaps: Mending before the Forge,
  Carrion before Magnetism, the freeze before the conductor. Once claimed unasked each works exactly as it does selected.
- **The tool ring** (gone since 2026-11-27; the one radial selection took its place) (`ToolRing`) is the open grip's and the cell hands' own selection, `IKnownManipulations
  .getSelectedToolRef`, apart from the weapon grip's family. The radial there shows every known memory with a verb
  Sculpting; the cycle key steps only through the known ring-only memories (Vascular Dowsing, Hematic Beacon, Hematic
  Hewing: they act on any face and are in no order, `UnaskedSculptings.ringOnly`) and back to nothing; the radial's
  centre clears it. The server reads which ring is in hand from its own grip state.
- **Loadout** (as built then; since 2026-11-27 `ReliquaryPool`, and no pins). A memory with only a tool half has `AuxiliaryPins.Role.NONE`: never equipped, no slot. A tool memory with
  an R cast is `PIN_ONLY`, carried only with a pin; a family with a tool half (Glacial Grasp, Crimson Flame, Blood
  Eclipse, Synaptic Jolt) needs a slot only to be a family. Upkeep puts down every equipped `NONE` entry and every
  unpinned tool memory with an R cast; a pinned R cast keeps its slot and pin.
- **What the player sees.** `VerbPreviewOverlay` puts two small marks beside the crosshair while nothing is held:
  Projection's on the right, Absorption's on the left, a memory's icon when one would answer, the plain verb's mark when
  the aimed block receives blood or the plain verb has a creature to dose or draw, nothing otherwise. `VerbChannelOverlay`
  names the memory that answered; the HUD panel reads "The target decides" when nothing is selected. `VerbPresence`
  sends watchers the memory that is answering, since they cannot know what the caster knows.

### School moves and families (stage 3 framework)

> Superseded in part on 2026-11-27: families are no loadout entries carried on a ring; the Cradle chooses each
> Temper's heavy family, and the Reliquary equips any memory with an R cast onto the radial. Pins, the collapse of
> forms by upkeep and `AuxiliaryPins.Role.SCHOOL` are gone. Slot resolution stands.

Built 2026-11-26 (spec `superpowers/specs/2026-11-26-blood-moveset-stage3-families-design.md`, plan
`superpowers/plans/2026-11-26-blood-moveset-stage3-framework.md`, record
`.superpowers/sdd/2026-11-26-moveset-stage3/framework/progress.md`), on the owner's standing instruction of that day
(History). This is the model only: the eight schools' new moves come with their own builds.

- **School slots.** Each Temper may name a school move for `LIGHT`, `GUARD` and `MOVE` (`Moveset.registerSchool`, only
  from `ManipulationInit`'s `school(...)` helper). A slot asks, in order: the active family's own kit move; the school
  move of the active Temper (`Moveset.activeTemper`: the Temper set at the Staff Cradle, a weapon form out
  or not, since 2026-11-28), once its memory is known; plain blood. A layer whose memory is not known is passed over, so an unknown school
  move falls to plain blood, never to nothing (`SlotResolution`). `HEAVY` has no school move: the heavy is the active
  family. Registered by the framework: Flammeus `LIGHT` Searing Lash, Tenebris `LIGHT` Gloam Laceration, Congeatio
  `GUARD` Glacial Rampart, Ferric `GUARD` Ferric Rampart (replaced by Iron Retort in batch A, which registered the
  rest of its four schools' moves; below). Batch B registered the rest: Ductilis, Lux and Mortem in full and Tenebris's
  `GUARD` and `MOVE`.
- **The school role.** A school move whose kit has no heavy is `AuxiliaryPins.Role.SCHOOL`: known is enough, it takes no
  slot, is never on the ring, and is equipped only to pin its R cast (upkeep puts an unpinned one down). One with a
  heavy (the two lashes) stays a ring family.
- **`MOVE` can be overlaid.** A kit may carry a `MoveStrike` (`press`, `hold`, `tick`, `release`, `predict`).
  `MoveService` asks `Moveset.move` first on the press (not while clinging, when the press stays the leap) and at the
  latch; `false` falls through to the plain rush or latch, so a part the school move does not take stays plain. A hold
  it took is ticked until released and released when the answer changes, on death and on the hub's clear.
- **Weapon forms.** While a Living weapon form is out its clicks stay the weapon's; the movement key asks the form
  Temper's school movement, and sneak and use raises the form Temper's school guard (or the plain block) through
  `FormGuard`, except on a form whose use reads sneaking (`KeepsItsSneakUse`: the sickle).
- **The plain block stands in** (BM-2). When the guard slot's move claims nothing at the aim, the same hold runs
  `GuardService.standIn`; a tick the move claims lowers it. The guard key always guards.
- **An answer that changes under a hold ends it.** `MovesetHolds.answers` records what answered a held slot; a family
  change or a drawn form ends the hold, and the new answer applies on the next press.
- **A family is one entry.** Equipping any form of a mastery family carries its baseline (`FamilyEntries`); a form is
  carried on its own only with a pin. Upkeep collapses forms carried one by one into their family, keeping pinned ones.
  The family answers with its chosen variant (`IKnownManipulations.getFamilyVariant`, saved, copied on death, synced to
  the owner): `Moveset.variant` is the chosen form while it is one of that family's and unlocked, else the baseline,
  and `Moveset` reads the variant's kit when the form has one.
- **The Reliquary** (as built on 2026-11-26; superseded on 2026-11-27, when the rows, the fan, the frames and the
  moveset tooltips left the Reliquary for the Staff Cradle, above; the gesture rules below are what the Cradle reads).
  Each Temper's drawer opened with a moveset row: three sockets for the school's `LIGHT`, `GUARD` and
  `MOVE` owners (plain blood's own owners for Animus), lit when known, dim with the Degree to learn them
  (`ManipulationRankGates.minDegreeFor`), "plain blood" when none is registered. Below it the ring entries, then the
  pin-only memories, then the known tools. Holding a family opens the fan of its baseline and unlocked forms. Since the
  closing pass (2026-11-26) the fan chooses only a **real variant**, one the play code reads (`Moveset.isChoice`: Blood
  Binding's forms with their own kits, the Avatar's stages and the needle Fan registered with `chosen(...)` in
  `ManipulationInit`, the Hunger's offered communion): a release chooses it (`ChooseFamilyVariantPacket`, Reliquary
  open, known, unlocked and a choice, else `variant.no_choice`) and equips nothing, and shift and release carries a form
  on a pin. A form that rides one of its family's gestures (the Grasp's pulse, the Updraft's jets, the Mortar) is never
  chosen: in the fan its tooltip names the gestures it answers and a release carries it on a free pin
  (`FamilyEntries.fanRelease`). Every kit declares its **gestures** (`MovesetKit.Builder.gestures`, one table per kit
  owner in `MovesetGestureInit`, plain blood's guard and movement in its `PLAIN_GUARD` / `PLAIN_MOVE`): per slot, the
  input (tap, tap again, quick release, hold, release, full charge, accent, the movement presses and the key's hold),
  the memory that answers it and one short line. A family's tooltip lists, for each slot it plays itself, those rows
  through `GestureLines` (lit when known and unlocked, dim with the Degree and, for a form, the mastery level), one line
  for a slot left to its school or plain blood, then its real variants, or the forms no gesture plays ("On a pin only").
  A school socket's tooltip lists its move's gestures the same way. Tooltips wrap at a third of the screen.
- **Icon frames** (closing pass C14, 2026-11-26; BM-125, deleted 2026-11-27: the frames are judged with the Cradle's screen, BM-131). Since 2026-11-27 the frames live
  on the Staff Cradle's ring, known list and moveset, the radial's weapon ring and the moveset panel; the Reliquary
  keeps only the key-only rim and its key tab (its drawers are plain icons with the pin letter), and the school letter
  beside a moveset-row socket went with the rows. As first built, every moveset icon in the Reliquary's drawers and relic
  sockets, the radial's weapon ring and the moveset panel wore a frame drawn in code over its icon, by its role
  (`AuxiliaryPins.role`): a **family** or other ring entry (`RING`) wears a bone bracket at its four corners with one
  pale notch for each slot its kit fills itself (read from the kit it answers with now): `LIGHT` on top, `HEAVY` on the
  right, `GUARD` at the bottom, `MOVE` on the left; the bracket's bottom right point is its Temper pip. A **key-only**
  memory (`PIN_ONLY`) wears a round bone-shade rim with a key tab at the bottom, where its pin badge sits once carried, and
  the Temper pip at the rim's top. A **school move** (or plain blood's base kit) carries its slot letter (`L`, `G`, `M`,
  the `moveset.hemomancy.slot.<slot>.short` keys): beside each socket of a drawer's moveset row, on a small iron plate
  elsewhere. A **tool** keeps its bone frame. A family with forms to choose wears a bone cross on an iron plate in
  place of its top right bracket (it replaced the old red "+" badge); the Reliquary's pin badges are drawn a size
  smaller so the frame shows. The panel's slot row frames only a family (its
  cells already carry their letters); its pin row frames every kind but a tool. Neutral colours only, the living HUD's
  bone and iron. Rules and sizes are the pure `MemoryFrameLayout` (JUnit `MemoryFrameLayoutTest`), drawn by
  `MemoryIconFrames`, both beside `ScreenDrawUtils`.
- **Family crests.** A family (a weapon-ring entry) may have a crest drawn inside its frame in place of its memory's
  icon: a 16 by 16 PNG at `assets/hemomancy/textures/gui/moveset_crest/<id>.png`, where `<id>` is the family's baseline
  id (for example `blood_needle.png`). None exists yet; adding the file is enough (it is found again on a resource
  reload) and the Staff Cradle, the radial and the panel all draw it (the Reliquary no longer does, since 2026-11-27).
- **The HUD and radial** read who answers each slot now (`Moveset.answering`); the weapon ring's slice tooltip names the
  entry's Temper, its four slots and, for each slot the entry plays itself, its gestures (`GestureLines`). The HUD's
  movement cell draws the rush pip in bone while a school move that takes the press answers (read from its gestures).
  The gesture tables are pinned to the play code: the Grasp and the Updraft read the same constants as their moves
  (`MovesetGestureInitTest`), and `MovesetGestureGameTests` drives Blood Shot's release, full charge and accent, the
  Grasp's quick release and the Hunger's bite and wrench and checks the memory the table names answered;
  `MovesetGestureGuardrailTest` holds every kit to its table and every variant reader to a declared choice.
- **The Loom.** Every registered memory has a `memory_weaving` recipe or a listed route (the eight weapon forms, Conjure
  Staff, the two verbs, Thread Ripper), pinned by `MovesetLoomCoverageTest`. A slot wakes only through `Moveset.knows`.
  The closing pass pins the rest: every moveset owner weaves its own memory at a Loom stage that opens by its Degree,
  each school move sits at its design's Degree and every Temper meets the D1 / D3 targets (`MovesetLoomCoverageTest`);
  `MovesetUnlockGameTests` walks every plain, school, kit and gesture owner with a real player (refused a Degree short,
  a form refused below its mastery, the slot plain or the baseline's until the grant and the memory's after) and weaves
  and burns one memory per Loom stage.

### Batch A: Animus, Flammeus, Congeatio, Ferric (stage 3)

> Superseded in part on 2026-11-27 (the owner's correction): where this section says a memory "is a pin" or "stays a pin", read an R cast equipped at the Reliquary and selected on the radial; a "ring family" is a heavy family chosen at the Staff Cradle; a choice "in the fan" is made at the Cradle. The moves and numbers stand.

Built 2026-11-26 to the four school designs (`superpowers/specs/2026-11-26-blood-moveset-stage3-<school>.md`) on the
shared hooks of the same day (`.superpowers/sdd/2026-11-26-moveset-stage3/framework/HOOKS.md`), with no approval gate.
Record `.superpowers/sdd/2026-11-26-moveset-stage3/batch-a/progress.md`; numbers in `HEMOMANCY_REFERENCE.md` "The blood
moveset, stage 3: batch A"; builder's calls BM-62 to BM-85, the open question BM-61, the sittings PR-34 to PR-37 (in
[OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) and sittings 17 to 20 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)).
Uncommitted; protocol 65.

| Temper | `LIGHT` | `HEAVY` (families on the ring) | `GUARD` | `MOVE` |
| --- | --- | --- | --- | --- |
| Animus | Blood Lash's tap (base, D0) | Blood Lash; Blood Shot (shot, Mortar, Halo); Blood Binding (chosen scope; the heave on the accent); Blood Cloud (lob, condense and feed, swell, cloudburst; the Tempest on the accent); Living Land; Hematic Tide (new) | Hematic Slab (new) at a floor; the plain block and Riposte elsewhere | Blood Rush, Venous Cling, the Tendon Line (base) |
| Flammeus | the sear (Searing Lash) | Searing Lash; Crimson Flame Conjuration (painted fire); Vitric Combustion (the vitric seed; the accent anneals it) | Cautery (Cauterizing Rebuke) | the Updraft (Scalding Updraft; Soaring on a look up, Expulsive crouched, Suspended held) |
| Congeatio | the rime string (Cruor Javelin; the recall of a stuck javelin first) | Glacial Grasp (quick release Cryogenic Pulse, the hand, full grip the Rimebound Sentence); Cruor Javelin (the draw, piercing a Set body) | Glacial Rampart (now laying Rime) | Glacial Course (new) |
| Ferric | the needle flick (Blood Needle) | Blood Needle (burst, or Fan as the chosen variant; the gathered volley, barbed by the Lance; homing on needled bodies); Sanguine Magnetism (the pillar; the run with forks once Ferric Spikes is unlocked; the accent stands blades and throws) | the Retort (Iron Retort) | Ferric Recoil (new) |

- **School moves.** Each school's `LIGHT`, `GUARD` and `MOVE` owner is registered with `school(...)`; Animus keeps plain
  blood's base kit and adds one school guard, the Hematic Slab (the framework spec's one exception). Every owner meets
  the Degree targets (`LIGHT` by D1, `GUARD` and `MOVE` by D3): Flammeus D1, D1, D0; Congeatio D1, D1, D3; Ferric D0,
  D1, D1; Animus's slab D3.
- **New memories (four).** `hematic_tide` (Animus, Magister, D5, a family of one on the Ganglionic Loom),
  `hematic_slab` (Animus, Summa, D3, school `GUARD`), `glacial_course` (Congeatio / Animus, Summa, D3, school `MOVE`;
  R the rime bridge), `ferric_recoil` (Ferric / Animus, Mediocritas, D1, school `MOVE`; R the same push). Each has its
  Loom recipe, memory item and icon (`tools/model_export/animus_moveset_sprites.py`, `congeatio_moveset_sprites.py`,
  `ferric_moveset_sprites.py`), tree node, Liber line, Mnemonist inquiry, cast sound, echo cast and Vesper exclusion.
  Flammeus adds none.
- **Re-shapes, no re-ranks.** Vitric Combustion, Blood Cloud and Hematic Tide are ring families; Cauterizing Rebuke,
  Scalding Updraft, Iron Retort, Glacial Course, Ferric Recoil and Hematic Slab are `SCHOOL`. Crystalline Bloom
  (`osseous_bloom`) is now the Rime spender and refuses with no Rime in reach. Blood Needle's heavy moved from the Lance
  to the baseline, and the run from Ferric Spikes to Sanguine Magnetism, so the Lance and Spikes have no kit of their
  own; Ferric Rampart lost its kit and is a pin. Summon Avatar is one pin that manifests the chosen stage or dismisses
  whatever is manifest. A landed parry lays one Pressure level under an Animus family or none. Merged code, no memory:
  `CruorJavelinRecallLight` became `CruorJavelinLight`. Retired: the Magnetism family's swept iron wall
  (`FerricRampartSculpting`, in `removed_assets/2026-11-26-moveset-stage3-ferric/`). No memory was retired, re-ranked
  or merged, and the family registry is unchanged.
- **Ferric's needles** are the school's state: a player needle lodges in what it hits (at most 3, 5 in a full Edacious
  set) on Lodestone's entry, read only through `ferric/LodgedNeedles`; the volley homes on them, the run forks through
  them, the Retort cuts more per needle and repels at the cap, the Recoil shoves off them, the pillar pins them and
  Lodestone Collapse reaches further for them. Blood Needle Fan stays R-only as a memory (CQ-23 A); in the needle family
  it is the chosen variant's quick release.
- **Guards** in the reduce band (`DamageStages.guard`, joined in `ManipulationInit`): Cautery (`CauteryGuard::block`)
  and the Retort (`IronRetortGuard::defend`). The Hematic Slab is an entity, not a band entry; Glacial Rampart is a
  claim, as before.
- **Movement** through `MoveStrike` kits: the Updraft (press and hang), Glacial Course (press and paving hold) and
  Ferric Recoil (press only). Each guesses on the owner's client (`predictPress` / `predictTick`) and is corrected by
  `MovePressDeclinedPacket`; each leaves plain blood's cling and tendon to answer where it takes nothing.
- **Looks.** Animus: `HematicTideGeometry`, `HematicSlabGeometry` and `BloodCloudCondenseGeometry` drawn from their
  synced entities through `collect` hooks, `BloodBindingHeaveGeometry` from its `BINDING_HEAVE` cue, rooted on the Staff
  head through `AnimusStaffAnchor`, timelines in `AnimusMovesetLookRules`, pose `animus_moveset`. Flammeus: the sear is
  a rod snapped out to its whole length with a pale seam burning down it, flame flaring behind the seam and tongues
  standing off the line, then fraying to clot (`StrandRenderer.sear`); Cautery crusts the off forearm in dark clot whose
  cracks glow with the heat banked, a molten clot in the cupped palm, and the vent is one molten slug that splashes flat
  with flame tongues standing out of it (`CauteryGuardGeometry`); the Updraft scorches its take-off, burns one flame jet
  down from the soles, hangs on a stiff column that shudders each pulse, falls under a comet tail and slams a crater of
  clots with tongues at its broken edge (`UpdraftLaunchGeometry`); the vitric seed is a faceted glass bead on a molten
  tether from the Staff's head, spines growing with its charge, its blast throwing them out (`VitricSeedGeometry`);
  poses `cautery_guard` and `updraft`. Congeatio: `RimeFlurryGeometry` (the flurry from its synced entity, the
  `RIME_SPLASH` burst), `GlacialCourseGeometry` (the track and spray; `GlacialCourseClientState`),
  `CrystallineBloomGeometry`; pose `glacial_course`. Ferric: `NeedleFlickGeometry`, `LodgedNeedleMarks` (the school's
  one needle body, drawn in place of the bare Lodestone mark), `IronRetortGuardGeometry` (a collar of iron thorns, a
  spine a needle toward each needled body), `FerricRecoilGeometry` (an iron print and a writhing blood ribbon),
  `IronForkGeometry`, the pillar's placement ghost and "Pillar" on the HUD; pose `ferric_moveset`. No vanilla particles;
  source guardrails `AnimusMovesetVisualSourceTest`, `FlammeusMovesetVisualSourceTest`, `CongeatioLooksGuardrailTest`,
  `FerricMovesetVisualSourceTest`.
- **Sound.** Five new sourced cast files (`hematic_tide`, `hematic_slab`, `cauterizing_rebuke`, `glacial_course`,
  `ferric_recoil`), listed as sourced in `ManipulationCastSoundsTest`; see [SOUND.md](SOUND.md).

### Batch B: Ductilis, Lux, Mortem, Tenebris (stage 3)

> Superseded in part on 2026-11-27 (the owner's correction): where this section says a memory "is a pin" or "stays a pin", read an R cast equipped at the Reliquary and selected on the radial; a "ring family" is a heavy family chosen at the Staff Cradle; a choice "in the fan" is made at the Cradle. The moves and numbers stand.

Built 2026-11-26 to the four school designs (`superpowers/specs/2026-11-26-blood-moveset-stage3-<school>.md`) on the
same shared hooks, with no approval gate. Record `.superpowers/sdd/2026-11-26-moveset-stage3/batch-b/progress.md`;
numbers in `HEMOMANCY_REFERENCE.md` "The blood moveset, stage 3: batch B"; builder's calls BM-96 to BM-115, the open
questions BM-89 and BM-90, the sittings PR-38 to PR-41 (in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) and sittings 21 to 24
of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)). Uncommitted; protocol 66. With batch A, every Temper now has a
move of its own in each of the four slots.

| Temper | `LIGHT` | `HEAVY` (families on the ring) | `GUARD` | `MOVE` |
| --- | --- | --- | --- | --- |
| Ductilis | the arc tap (Synaptic Jolt) | Synaptic Jolt (the Current; the accent Activation Potential, a long release Synaptic Storm); Hematic Rebuke (the Command: quick release the Rebuke, held the Marionette puppet, the accent Hematic Impressment); Deadly Gaze (the Stare) | the sheath (Sanguine Ward) | the signal run (Saltatory Conduction, new) |
| Lux | the glint (Hematic Flare) | Hematic Flare (the searchlight and its flash; the release of a full hold looses White Verdict) | Specular Pane (new) | the Wake glide (Radiant Wake, the hold) |
| Mortem | the reaping cut (Hemorrhage) | Insatiable Hunger (quick release the bite, held the draw; the latched accent Exsanguinate's wrench, the open accent Fruiting Contagion, Carrion Communion chosen in the fan forks the draw) | Dead Pledge (new) | Gravewalk (new) |
| Tenebris | Gloam Laceration's tap (in shade the ambush; out of a slip the finisher) | Gloam Laceration; Blood Eclipse (the cone on a quick release, the dome held, the flash); Umbral Rend (quick release the Rend, held the seam, a long charge Eclipse Well, the accent lapses one's own well) | the slip (Void Shroud) | the shade step (Umbral Step; Umbral Reversal on the back press) |

- **School moves and their Degrees** (`LIGHT`, `GUARD`, `MOVE`): Ductilis D0, D1, D3; Lux D0, D3, D3; Mortem D0, D3, D3;
  Tenebris D0, D0, D1. Each meets the framework's targets (`LIGHT` by D1, `GUARD` and `MOVE` by D3), each is woven at
  the Somatic Loom on the base Loom and learned at the Brazier, and each wakes only through `Moveset.knows`.
- **New memories (four).** `saltatory_conduction` (Ductilis / Animus, Summa, D3, school `MOVE`; R one leg of the run),
  `specular_pane` (Lux / Ferric, Summa, D3, school `GUARD`; nothing to cast on R), `dead_pledge` (Mortem / Animus,
  Summa, D3, school `GUARD`; R a 60-tick pledge), `gravewalk` (Mortem / Animus, Summa, D3, school `MOVE`; R the walk
  along the look). Each has its Loom recipe, memory item and icon (`tools/model_export/ductilis_moveset_sprites.py`,
  `lux_moveset_sprites.py`, `mortem_moveset_sprites.py`), tree node, Liber line, Mnemonist inquiry, sourced cast sound,
  echo cast and Vesper exclusion. Tenebris adds none.
- **Re-ranks and merges.** Radiant Wake goes from Magister to Summa so Lux's movement is learnable at D3 (recipe
  feather, Lux 3, 300 blood); Lux now has two Summa entries and no Magister one. Three memories become forms of a
  family, keeping rank, recipe and item and losing their tree node: White Verdict (Hematic Flare at level 4),
  Exsanguinate (Insatiable Hunger at level 2), Eclipse Well (Umbral Rend at level 3). The family registry holds 15
  families and 32 forms. Hematic Flare's R cast is now the Reveal, a line that wounds nothing and strips Invisibility.
  Nothing was retired.
- **Re-shapes.** Synaptic Jolt's held creature half became the Current; Sanguine Ward, Deadly Gaze, Hematic Rebuke,
  Hemorrhage, Insatiable Hunger, Void Shroud, Umbral Step and Umbral Rend gained kits (the Hunger's kit casts
  Exsanguinate, Fruiting Contagion and Carrion Communion through their own entries, so their prices, cooldowns and
  refunds stay theirs); Blood Eclipse's quick release is its cone. A Mortem family brings Hemorrhage's cut, so Hemorrhage is a `SCHOOL`
  memory now, not a pin. Carrion Communion is the first **kit offer**: a memory a family's kit offers as a chosen
  variant without being a form (`MovesetKit.offers`, read in the Reliquary through `Moveset.offers`; the Hunger reads
  the stored choice itself).
- **The school's state, read by its moves.** Ductilis: charge, any level of a stacking Disrupted (the owner's ruling of
  2026-11-27, under "Rulings that bind"; read on both sides from the synced school state through
  `SchoolStates.charged`), which the tap lays, the run rides and the Current links. Lux: the focus (`LuxFocus`), one heated body a caster, fed by the beam, the glint and
  the pane's returns and spent by the flash or the Verdict. Mortem: the afflictions (`MortemAfflictions`), which the cut
  lays, the draw reads and the pledge is redeemed against. Tenebris: shade, one rule (`TenebrisShade` over
  `ShadeRules`) that every Tenebris reader asks, the slip and the step included, with a client mirror of the made dark
  (`ShadeMirror`).
- **Guards.** The pane meets melee in the reduce band (`SpecularPaneGuard::struck`) and reads its returns
  (`SpecularPaneGuard::returned`); the slip negates in the negate band (`VeilSlip::defend`); the pledge defers last of
  all (`DeadPledgeTally::defer`) and is redeemed by a reader (`DeadPledgeTally::redeem`); the Command's puppet marks
  through a reader (`NerveCommandSculpting::puppetHit`). All join from `ManipulationInit`. The sheath absorbs where
  Sanguine Ward always did (`ManipulationReactiveEvents.onIncomingDamage`, before armour).
- **Movement** through `MoveStrike` kits: the signal run (press, chained), the Wake glide (hold only), Gravewalk (press,
  and the hold while under) and the shade step (press, the back press Reversal). Each leaves plain blood's rush, cling
  and tendon to answer where it takes nothing; the run and the walk are guessed on the owner's client, the glide steps
  the same rules there, and the step guesses only the plain rush.
- **New framework pieces.** `Moveset.offers` / `MovesetKit.offers` (the kit offer above); `VerbSculpting.standsNow(Player)`,
  read only by the HUD, so the guard cell shows the plain guard while the slip stands down in light; `ClientBridge.syntheticShade`
  (the client's mirror of made dark); `DamageStages.GuardBand.NEGATE` and `DEFER` have their first users; two payloads,
  `DeadPledgeSyncPacket` and `GravewalkPacket` (protocol 66); `CapturedPlayer.vulnerable()` for GameTests that hit a
  captured player.
- **Looks.** Ductilis, on the nerve material: `SaltatoryStepGeometry` (the laid sheath, the rider's cage, a leap line to
  the node; `SaltatoryTrailRules`), `SynapticCurrentGeometry` (a kinked trunk with forked links and beads;
  `SynapticWebRules`), `MarionetteTetherGeometry` (a cross-bar and four strings to a Command puppet, snapping on an
  order; `MarionetteTetherRules`; the older thread stays for the menagerie leash and Vesper), the Command's read
  impulse in `NerveCommandGeometry`; pose `ductilis_moveset`. Lux, on the Lux material: `FlareGlintGeometry` (the needle,
  banked legs meeting at a knot), `FlarePrimedBeamGeometry`, `FlareRevealGeometry`, `SpecularPaneGeometry` (a kite
  membrane in its own plane, sinews from the forearm, an open rim, the glare, the fresh sheen; `PANE_RETURN` legs;
  `SpecularPaneClientState`), `WakeGlideGeometry` (the Wake's own wings gliding, streams from the soles, crowns on lit
  bodies); timelines in `LuxLooksRules`; poses `specular_pane` and `wake_glide`; the pane wells from the wound in the
  outpouring. Mortem, rot on the Mortem flow material and blood on the Animus one: `ReapingCutGeometry`,
  `HungerDrawGeometry` (a root an affliction, a braid, a bead a pulse; the bite, the wrench, the forks),
  `DeadPledgeGeometry` (knots on the guarding forearm, owed knots on the chest), `GravewalkGeometry` (the pool, the
  mound, the furrow, the rise's fingers); `MortemMovesetVisualRules`; pose `mortem_moveset`; `GravewalkClientEvents`
  hides the walker and its hands, `GravewalkVignetteLayer` darkens the walker's view, and the guard cell carries the
  pledge's two fills (`DeadPledgeReadout`). Tenebris, on the Umbra material: `VeilSlipGeometry` (an ink sheath on six
  spines; a slipped blow peels five strips and opens a cut, drawn through the slip's own Veil), `ShadeStepGeometry`
  (the sink, the low run, the split round a crossed body, the rise), the seam as `UmbralRendGeometry`'s attached
  variant; pose `tenebris_moveset`. No vanilla particles; source guardrails `DuctilisMovesetVisualSourceTest`,
  `LuxLooksGuardrailTest`, `LuxMovesetGuardrailTest`, `MortemMovesetVisualSourceTest`, `TenebrisMovesetVisualSourceTest`.
- **Sound.** Four new sourced cast files (`saltatory_conduction`, `specular_pane`, `dead_pledge`, `gravewalk`), listed as
  sourced in `ManipulationCastSoundsTest`; the slip and the step play Void Shroud's and Umbral Step's existing events;
  see [SOUND.md](SOUND.md).

## Where it lives

| Piece | Path |
|---|---|
| Registry, tree | `common/init/ManipulationInit`, `ManipulationTreeInit` |
| Implementations | `common/manipulation/<temper>/` (`animus`, `congeatio`, `ductilis`, `ferric`, `flammeus`, `lux`, `mortem`, `tenebris`), plus `saint/`, `stillarts/`, `family/` |
| Cast pipeline | `common/manipulation/ManipulationCastingRules`, `ManipulationChargeClock`, `ManipulationRankGates`, `ManipulationReactiveEvents` |
| Targeting | `common/manipulation/ManipulationCombatHelper` (`canHarm`, `Reach`, `canHarmFor`, `isHostileTarget`); a marker armour stand is never a target (closing pass C6, 2026-11-26: vanilla never hurts one, and the Wake's Illuminated once revealed the review camera's) |
| Drudge, entity casts | `common/manipulation/DrudgeActions`, `EntityCasts`, `EntityManipulationEffects` |
| Verbs and Sculptings | `common/manipulation/verb/` (`Verb`, `VerbTarget`, `VerbTargeting`, `VerbReach`, `VerbSculpting`, `SculptingDispatcher`, `SculptingSessions`, `SculptingRules`, `VerbChannel`, `VerbSelection`); payload `BloodVerbKeyPacket`; HUD `client/screen/overlay/VerbChannelOverlay`; review `verbReviewClient`; GameTests `sculpting_validation`; guardrail `SculptingGuardrailTest` |
| First Sculptings | `common/manipulation/verb/Sculptings` and `CrawlSession`; `mortem/LignumMortisSculpting`, `flammeus/PyreticForgeSculpting` and `PyreticForgeRules`, `animus/TendonLineSculpting`, `TendonLineManip` and `TendonLineRules`, `animus/BloodBindingSculpting`; anchor `capability/player/harbinger/tendon/TendonAnchor` and payload `PacketSyncTendonAnchor`; brazier `rite/brazier/BrazierTransmutationRite` with `recipe/BrazierTransmutationRecipe`; data `recipe/pyretic_forge/`, `recipe/brazier_transmutation/`; renderer `client/render/world/TendonLineRenderer`; JEI `BrazierTransmutationRecipeCategory`; review `sculptingsReviewClient`; GameTests `FirstConversionsGameTests` (in `sculpting_validation`) |
| Second-wave Sculptings | `ferric/SanguineMendingSculpting`, `flammeus/FlameKindleSculpting`, `flammeus/FurnaceVeinsSculpting` (mixin `mixin/core/FurnaceFuelAccessor`), `congeatio/GlacialFreezeSculpting`, `GlacialThawSculpting`, `GlacialRampartSculpting`, `ferric/FerricRampartSculpting` (retired 2026-11-26, in `removed_assets/`; `FerricConstructShapes.Kind.SEGMENT`, `FerricPlacement.segment`), `mortem/CarrionDrawSculpting` and pure `CarrionRules`; shared `verb/SweepTrail`, `world/ground/SwitchableLights`; tags `mendable_constructs`, `carrion_remains`, `carrion_blocks`; review `secondSculptingsReviewClient`; GameTests `SecondSculptingsGameTests` (in `sculpting_validation`) |
| Moveset (2026-11-25; `AuxiliaryPins` and `PinAuxiliaryPacket` removed 2026-11-27, last moveset row) | `common/manipulation/moveset/` (the model, `Moveset`, `MovesetDispatcher`, `MovesetHolds`, `MovesetTuning`, `GuardService`, `GuardRules`, `MoveService`, `MoveRules`, `AuxiliaryPins`, `EntryEquip`); kits in `ManipulationInit` (`setKit`, helpers `lashKit`, `base`, `move`); `strand/LashTapStrike`; `animus/BloodShotVolleySculpting` and `BloodShotVolleyRules`; `congeatio/CruorJavelinRecallLight` (since batch A `CruorJavelinLight`); payloads `MovesetMovePacket`, `PinAuxiliaryPacket`, `StaffVerbPacket` (and the changed `UseManipKeyPacket`, `EquipManipulationPacket`, `LashTapPacket`, `StrandSnapPacket`, `PacketSyncVerbPresence`); client `client/event/MovesetMoveInput`, `OpenGripInput`, `ManipulationChargeInput`, mixin `mixin/core/MixinOpenGripUse`, `client/screen/overlay/MovesetOverlay`, `MovesetHudLayout`, `client/render/world/BloodGuardGeometry`, `client/player/BloodGuardPlayerPose`, `StaffGripPose`; tests `MovesetGuardrailTest` and the moveset unit tests, GameTests `MovesetGameTests`, `MovesetGuardGameTests`, `MovesetMoveGameTests`, `MovesetPinGameTests`, `MovesetOpenGripGameTests`, `MovesetFamilyGameTests` over `MovesetFixtures`; tuning and stills `movesetTuningClient` (`MovesetTuningClient`, `MovesetTuningFile`) |
| Moveset, stage 2 (2026-11-25; `ToolRing` and `getSelectedToolRef` removed 2026-11-27) | `common/manipulation/verb/UnaskedSculptings`, `ReceivesBlood`, `VerbSculpting.answersUnasked` (overridden on every Sculpting in the two orders), `SculptingDispatcher.poursPlainly`, `preview`, `selectedTool`; the order in `ManipulationInit.registerUnaskedOrders`; `common/manipulation/moveset/ToolRing`, `AuxiliaryPins.Role.NONE`; the tool selection on `IKnownManipulations` (`getSelectedToolRef`); client `client/screen/overlay/VerbPreviewOverlay`, `VerbPreviewLayout`; tag `block/effusion_needs_selecting`; tests `UnaskedSculptingsTest`, `VerbPreviewLayoutTest`, `AuxiliaryPinsTest`; GameTests `MovesetToolGameTests`, `MovesetUnaskedProjectionGameTests`, `MovesetUnaskedOtherGameTests`, `MovesetToolRingGameTests`; the tool yard of `movesetTuningClient` |
| Moveset, stage 3 framework (2026-11-26; `AuxiliaryPins.Role` is `ReliquaryPool.Role` and the collapse is gone since 2026-11-27) | `common/manipulation/moveset/` (`MoveStrike`, `SlotResolution`, `FormGuard`, `KeepsItsSneakUse`, `FamilyEntries`, `MovesetPreview`; `Moveset.registerSchool`, `schoolOwner`, `activeTemper`, `move`, `answering`, `variant`; `AuxiliaryPins.Role.SCHOOL`; `GuardService.standIn`; `MovesetHolds.answers`); the `school(...)` helper in `ManipulationInit`; the family variant on `IKnownManipulations` (synced in `KnownManipulationServerPacket`, protocol 63); payload `ChooseFamilyVariantPacket`; `KnownManipulationUpkeep` (the collapse); client `MnemonicReliquaryScreen` (moveset row, fan, tooltips), `MovesetOverlay`, `RadialChooseManipScreen`, `GenericRadialMenu` (the centre text); tests `SlotResolutionTest`, `MovesetLoomCoverageTest`, `AuxiliaryPinsTest`, `MovesetKitTest`, `MovesetGuardrailTest`; GameTests `MovesetSchoolGameTests`, `MovesetFamilyEntryGameTests` (`strand_validation`); stills `movesetTuningClient -PmovesetOnly=hud-school,radial-weapon,reliquary` |
| Moveset, stage 3 batch A (2026-11-26) | Animus `common/manipulation/animus/` (`HematicTideSculpting`, `HematicTideGathers`, `HematicTideRules`, `HematicSlabSculpting`, `HematicSlabs`, `HematicSlabRules`, `BloodCloudCondenseSculpting`, `BloodCloudCondensers`, `BloodCloudCondenseRules`, `BloodBindingHeaves`, `BloodBindingHeaveRules`, `AnimusMassRules`, `AnimusMovesetLookRules`), entities `common/entity/manipulation/HematicTideEntity`, `HematicSlabEntity`; Flammeus `flammeus/` (`CauteryGuardSculpting`, `CauteryGuard`, `CauteryRules`, `UpdraftMove`, `UpdraftMoveRules`, `VitricSeedSculpting`, `VitricSeeds`, `VitricSeedRules`, the three `*VisualRules`), `verb/strand/SearRules` and `StrandService.sear`; Congeatio `congeatio/` (`CruorJavelinLight`, `RimeStringRules`, `RimeSplash`, `RimeSet`, `GlacialGraspGestures`, `GlacialCourseMove`, `GlacialCourseRules`, `GlacialCourseManip`, `CrystallineBloomRules`), `CruorJavelinEntity` `Kind.FLURRY`; Ferric `ferric/` (`LodgedNeedles`, `LodgedNeedleRules`, `FerricCooldowns`, `NeedleFlickStrike`, `NeedleFlickRules`, `NeedleVolleyGestureRules`, `IronRetortGuard`, `IronRetortGuardSculpting`, `IronRetortGuardRules`, `FerricRecoilMove`, `FerricRecoilManip`, `FerricRecoilRules`), `SchoolCombatState.Entry.needles`; client geometry in `client/render/world/` (named under "Batch A" above), poses `client/player/AnimusMovesetPlayerPose`, `CauteryGuardPlayerPose`, `UpdraftPlayerPose`, `GlacialCoursePose`, `FerricMovesetPlayerPose`; JUnit beside each rules class; GameTests `AnimusMovesetGameTests`, `FlammeusMovesetGameTests`, `CongeatioMovesetGameTests`, `MovesetFerricGameTests` (`strand_validation`); scenes `AnimusMovesetScene`, `FlammeusMovesetScene`, `CongeatioMovesetScene`, `FerricMovesetScene` (`runMovesetTuningClient -PmovesetOnly=<school>`) |
| Moveset, stage 3 batch B (2026-11-26) | Ductilis `common/manipulation/ductilis/` (`SynapticArcLight`, `SynapticArcRules`, `SanguineSheathSculpting`, `SanguineSheathRules`, `SaltatoryRun`, `SaltatoryRules`, `SaltatoryConductionManip`, `SynapticCurrentSculpting`, `SynapticCurrentRules`, `NerveCommandSculpting`, `NerveCommandGestures`, `DeadlyGazeSculpting`, `DeadlyGazeStareRules`, `ConductiveMarkMirror`, the look rules `SaltatoryTrailRules`, `SynapticWebRules`, `MarionetteTetherRules`), `SchoolCombatState.conductiveUntil`; Lux `lux/` (`FlareGlintLight`, `FlareGlintRules`, `FlareRevealRules`, `LuxFocus`, `LuxFocusRules`, `SpecularPaneManip`, `SpecularPaneSculpting`, `SpecularPaneGuard`, `SpecularPaneEvents`, `SpecularPaneRules`, `WakeGlideMove`, `WakeGlideRules`, `LuxLooksRules`), tag `#hemomancy:pane_unreflectable`; Mortem `mortem/` (`ReapingCutStrike`, `ReapingCutRules`, `HungerDrawSculpting`, `HungerDrawRules`, `MortemAfflictions`, `MortemAim`, `DeadPledgeSculpting`, `DeadPledgeTally`, `DeadPledgeRules`, `DeadPledgeManip`, `DeadPledgeEvents`, `DeadPledgeSave`, `GravewalkStrike`, `GravewalkPassages`, `GravewalkRules`, `GravewalkManip`, `MortemMovesetVisualRules`), payloads `DeadPledgeSyncPacket`, `GravewalkPacket` (client `client/network/ClientboundMortemHandlers`, `client/data/GravewalkClientState`), damage type `hemomancy:dead_pledge`; Tenebris `tenebris/` (`ShadeRules`, `TenebrisShade`, `VeilSlip`, `VeilSlipSculpting`, `VeilSlipRules`, `ShadeStepMove`, `ShadeStepRules`, `UmbralRendFamilySculpting`, `UmbralRendFamilyRules`), `client/player/ShadeMirror`; client geometry in `client/render/world/` (named under "Batch B" above), poses `client/player/DuctilisMovesetPlayerPose`, `SpecularPanePlayerPose`, `WakeGlidePlayerPose`, `MortemMovesetPlayerPose`, `TenebrisMovesetPlayerPose`, Mortem's `client/event/GravewalkClientEvents`, `client/screen/overlay/GravewalkVignetteLayer` and `DeadPledgeReadout`; JUnit beside each rules class; GameTests `DuctilisMovesetGameTests`, `LuxMovesetGameTests`, `MortemMovesetGameTests`, `TenebrisMovesetGameTests` (`strand_validation`); scenes `DuctilisMovesetScene`, `LuxMovesetScene`, `MortemMovesetScene`, `TenebrisMovesetScene` (`runMovesetTuningClient -PmovesetOnly=<school>`) |
| Moveset, stage 3 closing pass (2026-11-26) | gestures `common/init/MovesetGestureInit` (one table per kit owner; plain blood's `PLAIN_GUARD` / `PLAIN_MOVE`), `moveset/MovesetGesture`, `GestureLines`, `MovesetKit.Builder.gestures`, `Moveset.gestures` / `plainGestures` / `isChoice` / `registerChoice` / `registerPlainGestures`, `FamilyEntries.fanRelease`, the `chosen(...)` helper in `ManipulationInit`, `congeatio/GlacialGraspGestures`; the tap's Pressure `LashStyle.primes` and `HematicRiposteRules.plainLaysPressure`; the `hemomancy:dead_pledge_owed` attachment; `FormGuard.channelling`; `VerbSculpting.opensAtOnce`, `SculptingSessions.Session.retargeted`; `MoveService.place`, `plainLatchSeen`; `Moveset.onlooker`; tests `MovesetGestureGuardrailTest`, `MovesetGestureInitTest`, `MovesetLoomCoverageTest`; GameTests `MovesetGestureGameTests`, `MovesetUnlockGameTests` (`strand_validation`) over `MovesetFixtures` (`expectedHit`, `cooldownOf`, `pulseCost`, `castCost`); scene `ClosingMovesetScene` and each school's `<school>-form` shots (`runMovesetTuningClient -PmovesetOnly=closing`); the onlooker pair `OnlookerClientReview` over `MovesetTuningClient.Watcher` (`tools/review/review-onlooker.ps1`) |
| The Staff Cradle (2026-11-27) | block `common/block/harbinger/functional/StaffCradleBlock`, `common/tile/harbinger/functional/StaffCradleBlockEntity`, menu `common/menu/tile/functional/StaffCradleMenu`; (the ring, `StaffRing` and `StaffRingRules`, was removed the same day: the next row); `common/item/harbinger/tool/living/LivingStaffCustody` (`seated`, `away`), `LivingStaffFittingHelper` (the `hemomancy:staff_fitting` component, `VANITY_RETURN`); `common/capability/player/harbinger/livingstaff/SeatedStaffReturns`; `common/event/StaffCradleEvents` (logout); the Cradle-gated `ChooseFamilyVariantPacket`; craft `recipe/cardinal_rite/working/staff_cradle.json`; client `client/screen/tile/functional/StaffCradleScreen`, pure `StaffCradleLayout`, `client/render/tile/harbinger/functional/StaffCradleRenderer`; model `tools/model_export/staff_cradle.py`; the cut-back `MnemonicReliquaryScreen` (old screen in `removed_assets/2026-11-27-staff-cradle/reliquary/`); tests `StaffRingRulesTest`, `StaffCradleLayoutTest`, `MnemonicReliquaryConjurationIconSourceTest`; GameTests `StaffCradleGameTests`, `ReliquaryDrawerGameTests` (`strand_validation`); scene `StaffCradleMovesetScene` (`runMovesetTuningClient -PmovesetOnly=cradle`) |
| The moveset at the Cradle, the radial for R (2026-11-27, corrected) | `common/manipulation/moveset/CradleMoveset`, pure `CradleMovesetRules`, `ReliquaryPool`, `EntryEquip`; `common/manipulation/RadialSelection`, `SelectedCasts`; payloads `CradleMovesetPacket` (protocol 68), `UseManipKeyPacket` `(action, charge)`, `EquipManipulationPacket` `(name, equip)`; state `movesetTemper` / `movesetHeavies` on `IKnownManipulations`; client `StaffCradleScreen` and `StaffCradleLayout` (Tempers, heavies, variants), `RadialChooseManipScreen` (one list, the centre reads what R casts), `MnemonicReliquaryScreen` ("On the radial"), `MovesetHudLayout` / `MovesetOverlay` (the selected cell); removed to `removed_assets/2026-11-27-moveset-at-the-cradle/`: `StaffRing`, `StaffRingRules`, `StaffRingPacket`, `AuxiliaryPin`, `AuxiliaryPins`, `PinAuxiliaryPacket`, `ToolRing`; tests `CradleMovesetStateTest`, `CradleMovesetRulesTest`, `ReliquaryPoolTest`, `StaffCradleLayoutTest`; GameTests `MovesetCradleGameTests`, `MovesetRadialGameTests`, `StaffCradleGameTests` (`strand_validation`); records `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/` |
| Lashes (the only strands) | `common/manipulation/verb/strand/` (`StrandSculpting`, `StrandSpec`, `StrandForm`, `Strands`, `StrandService`, `StrandSession`, `StrandHits`, `StrandCue`, `StrandBrand`, `LashProfile`, `LashStyle`, `LashTuning`; pure `LashRules`, `BrandRules`, `StrandSkills`; `JetRules`, `SprayRules` and `PlantRules` retired on 2026-12-06); payloads in `common/network/capa/harbinger/manips/`: `StrandSnapPacket`, `LashTapPacket`, `LashAimPacket`, `LashAimSyncPacket`; client `client/data/StrandClientState`, `client/player/LashCamera` and `LashCameraRules` (mixin `mixin/core/MixinMouseHandler`), `client/render/world/StrandRenderer` and `StrandSchoolGeometry`, `client/player/StrandPlayerPose`, the first-person arm in `client/render/item/harbinger/CellHandItemRenderer`; ledger `.superpowers/sdd/2026-11-12-lash-rework/progress.md` |
| Held manipulations (2026-11-12) | under `common/manipulation/`: `tenebris/EclipseDomeSculpting` (the dome is carried in `common/world/ground/DarkFields`), `congeatio/GlacialGraspSculpting`, `congeatio/CruorJavelinThrowSculpting` and `CruorJavelinRecallLight` (the click recall since 2026-11-25; `CruorJavelinLight`, with the rime string, since 2026-11-26) with `common/entity/projectile/CruorJavelinEntity`, `ferric/FerricRunSculpting`, `lux/FlareBeamSculpting` and `FlareBeamRules`, `ductilis/SynapticLiveSculpting`, `ferric/NeedleVolleySculpting`, `flammeus/FlamePaintSculpting`; the attack button is `VerbSculpting.takesAccent` and `accent` |
| Absorption riders | `common/damage/AbsorptionRiders` (the table), `common/item/harbinger/tool/living/AbsorptionRiderEffects` (applied after each draw) |
| Living Land and cling | `common/manipulation/animus/LivingLandSculpting`, `LivingLandTerrain`, pure `LivingLandTerrainRules`, `VenousClingSculpting`; `common/manipulation/VerbsOnlyManip`; strike `common/entity/manipulation/LivingLandStrikeEntity`; ledger `common/world/livingland/LivingLandLedger` swept by `common/event/LivingLandEvents`; cling `common/capability/player/harbinger/cling/` (`ClingState`, `ClingRules`, `ClingSurface`, `ClingService`), payload `PacketSyncCling`; cleats `common/item/harbinger/armor/HematicCleatsItem`; client `client/render/entity/misc/LivingLandStrikeRenderer`, `client/render/world/LivingLandRenderer`, `ClingVeinRenderer`, `client/player/ClingPlayerPose`, `ClingClientMotion`; review `livingLandReviewClient`; GameTests `living_land_validation`, `cling_validation` |
| School states | `common/damage/SchoolCombatEvents`, `SchoolStates`, `SchoolStateRules` |
| Cast impacts | `common/manipulation/impact/CastImpactRules`, `CastImpacts`; `client/render/world/CastImpactGeometry` |
| Visual cues | `common/manipulation/ManipulationVisuals` (forms) to `client/render/world/ManipulationVisualRenderer` (tier order, `bodyAnchored`) |
| Reference and basics geometry | `client/render/world/HematicRiposteGeometry`, `BloodRushGeometry`, `SanguineWardGeometry`, `SanguineMendingGeometry`, `WeaponConjureGeometry`, `CellHandGeometry`, `CellHandStreams`, `AvatarManifestGeometry`; rules classes beside each manipulation |
| Hand and weapon anchors | `client/render/item/harbinger/FirstPersonPalm`, `HeldWeaponPose` |
| Casting tracks | `client/player/tracks/` (`TrackAuthoring`, `CastingTracks`, `AimLayers`, eight `<School>Tracks`, `StyleTracks`, `PerfectusTracks`, `GameplayTracks`, `ChannelTracks`, `StillArtTracks`, `StillArtEndings`); model in `client/player/CastingTrack`, `CastingTrackRules`, `CastingPlayback`, `CastingPlayerPose` |
| Outpouring | `client/render/outpouring/` (`OutpouringRules`, `OutpouringRenderer`, `CastVeinsLayer`, `OutpouringMarks`, `OutpouringScreenPasses`, ...), bridge `client/render/world/OutpouringBrushes`, server `common/manipulation/outpouring/` |
| Engram weaving | rules `common/tile/harbinger/crafting/engram/` (`EngramBoard`, `EngramAim`, ...); client `client/render/tile/harbinger/crafting/engram/` and `shaders/core/world/engram_sigil.*` |
| Infusion veins | `common/event/BloodFeedStyle`, `BloodInfusionManager`; `client/render/world/BloodStructureFeedWarpRenderer`; `shaders/core/world/blood_infusion_veins.*`, `blood_structure_warp.*` |
| Palette and particle sweep | `common/particle/HemoPalette`, `HemoParticleData`; `common/entity/summon/FerricConstructEffects`; `common/rite/unstained/UnstainedRiteParticles`; allow-list `src/test/resources/architecture/vanilla-particle-allow-list.txt` (`VanillaParticleRatchetTest`, `VerdigrisPaletteGuardrailTest`) |
| Review | `/hemocastpreview`; two-client casting harness (`tools/review/casting-animation-review.init.gradle`, `-PcastingRun`, `-PcastingIntegrationOnly`, `-PcastingBasicsOnly`, `-PcastingImpactsOnly`; `CastingClientAcceptance`); the Ferric launcher `tools/review/ferric-ductilis-review.init.gradle`; the onlooker pair `tools/review/review-onlooker.ps1` (`onlookerReviewClient`); rows in `gradle/review-clients.gradle`: `outpouringReviewClient`, `infusionReviewClient`, `loomReviewClient`, `strandReviewClient`, `lashTuningClient`, and for the particle sweep `harbingerStationReviewClient`, `fungalStationReviewClient`, `unstainedParticleReviewClient`, `summonParticleReviewClient`, `ecologyParticleReviewClient` |
| Tests | GameTests `ManipulationBalancePassGameTests`, `ManipulationBalancePass2*GameTests`, `CastingAnimationGameTests` (`casting_animation_validation`), `SomaticLoomWeavingGameTests`, `EntityCastCharacterisationGameTests`, `BloodInfusionGameTests`; JVM `CastingTrackRulesTest`, `CastingTracksTest`, `client/render/outpouring/*Test`, `ManipulationVanillaParticleSourceTest`, `BalancePassVisualSourceTest`; strands and lashes `StrandGameTests`, `LashRulesTest`, `LashStyleTest`; combat rules `CombatTargetingMatrixGameTests` and `CombatStageCharacterisationGameTests` (goldens in `src/gameTest/resources/combat/`), `CombatTargetingGuardrailTest`, `BossDefinitionGuardrailTest` |
| Docs | `HEMOMANCY_REFERENCE.md` §8, §9, "Casting presentations (2026-09-16)"; `wiki/Blood-Systems.md`, `wiki/Casting-Animations.md`, `wiki/Casting-Animation-Validation.md`, `wiki/School-Combat.md`; archived audits in `archive/audits/MANIPULATION_BALANCE_PLAN.md` and `MANIPULATION_VISUAL_CATALOGUE.md`; the owner's answers and the plans in `owner_answers/04-cast-economy-and-temper.md`, `owner_answers/05-verbs-sculpting-and-strands.md` and `owner_answers/09-visuals-particles-and-texels.md`; the overnight record `owner_answers/BUILD_LOG_2026-11-14.md` |

## Rulings that bind

- **The Living Harpoon is a plain weapon (2026-12-11, owner).** It shares the Spear's style of moveset and none of
  Lux's states: its strokes and thrown head carry no Temper and no school whatever the Cradle holds, and its flick
  burns no Temper. It still takes the Cradle Temper's guard and movement.
- **The Updraft's wash (2026-11-29, owner).** A Scalding or Soaring jet singes what stands near as it lights
  (`UpdraftMove.wash`, `UpdraftMoveRules.WASH_RADIUS` 2, `WASH_DAMAGE` 1 x Crimson Mastery x the press's work, the scald's
  60 ticks of Searing), once a body a press: it shares the column's hit set, so a body under the soles is struck once.
  Expulsive keeps its throw instead. The numbers are the builder's.

- **Painted fire sets no block (2026-11-29, owner).** Crimson Flame Conjuration's held form is Flammeus's starting heavy,
  and a line of real crimson fire that spread like vanilla fire was too dangerous for that. Its painted flames are drawn
  only (`FlamePaintSculpting`, the `FLAME_CONJURE` look for `FLAME_TICKS`): no fire block is placed, nothing in the world
  catches, and a claim no longer refuses the painting since it edits nothing. A creature the caster may harm standing in
  a painted cell catches crimson fire every `CONTACT_INTERVAL` ticks; the flare is unchanged. The R cast still sets a
  crimson flame block on purpose, and the kindling Sculpting still lights unlit campfires and candles. While the paint
  is channelled a ball of crimson flame burns at the Living Staff's head (the palm without it): the keyed cue
  `FLAME_PAINT_HELD`, refreshed each paid pulse for `HELD_CUE_TICKS` and retired in `end`, drawn by
  `FlamePaintHeldGeometry` (an ember core, six flame tongues and circling embers; in first person pulled toward the eye
  so the Staff model does not hide it). `movesetTuningClient -PmovesetOnly=flammeus-paint` shows it in both views.

- **Ductilis's one charge (2026-11-27, owner).** Disrupted and the Conductive Mark were two ideas; the owner made them
  one, and the charge jumps between targets so it stacks across a group. Disrupted stacks 1 to 3 (5 in a full Edacious
  set), lasts 120 ticks, is refreshed by each new level, and each level slows the body's attacks and casts by 15%; each
  new level gives the short interrupt Disrupted gave before. Every Ductilis direct hit on a Disrupted body arcs to up to
  3 other bodies within 5 for its small damage and lays one level on each; arc hits never arc again, and a per-body pace
  (15 ticks) keeps a held channel from arcing every pulse. A body at a full stack is a full conductor (its arc reaches
  one more), and reaching a full stack paralyses it briefly, at most once a body every few seconds (the writer's
  suggestion, which the owner accepted; 30 ticks, 100-tick gap, first values). The Conductive Mark's tag is removed: the
  memory stays an R cast that lays 2 levels at once and fires a stronger arc, and everything that laid the mark (the arc
  tap's second tap, the sheath's striker, Hemolymphal Pulse, the Command puppet's victims) lays levels instead. Charge is
  any level of Disrupted. Lux and Ferric hits no longer fire the arc; it is Ductilis's own. Built 2026-11-27
  (`DuctilisChargeRules`; `HEMOMANCY_REFERENCE.md` top section "Ductilis's one charge"). The builder's calls: Lodestone
  still conducts a Ductilis hit (Ductilis's opposite-school reaction stays the arc), and a plain Ferric hit on a Disrupted
  body reacts with nothing (its row is still left to the arc, which a Ferric hit with a Ductilis secondary still fires); bosses carry the levels and conduct but are never interrupted, slowed or paralysed (a Paralysis
  aimed at one lays a level); a hit on a full stack refreshes it without a new interrupt; a mob's slow is lost melee
  swings, a player's is attack speed and cast cooldowns, and held pulses and entity casts are not slowed; the arc spends
  nothing, so the signal run no longer spends a mark. Play-and-tune rows DU-1 to DU-6 in `OPEN_QUESTIONS.md`.

Lines dated 2026-11-13 are the owner's answers on the question sheet. The plans behind them are `owner_answers/04-cast-economy-and-temper.md`, `owner_answers/05-verbs-sculpting-and-strands.md` and `owner_answers/09-visuals-particles-and-texels.md`. A line that ends "Not built yet." is ruled and not in the code. An answer that conflicts with the 2026-11-12 rework is not recorded here; it is a question in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md).

- **UN-8 (2026-11-14):** Gloam Laceration's ambush is a blow from behind or in the dark. The Obscured clause is dropped (`StrandService.ambushed`); its own crack still lays Obscured, which no longer makes the next cut an ambush. Built 2026-11-15.

### Standing direction

- The Hematic Riposte arm is the gold-standard visual; reuse its layered recipe when upgrading any focal manipulation, rite, boss or impact effect (`MANIPULATION_VISUALS.md`).
- Custom Hemomancy/HutosLib particles and geometry first; vanilla particles only as a deliberate fallback. No vanilla `ParticleTypes` in `common/manipulation/` (`ManipulationVanillaParticleSourceTest`), none in the Outpouring, impacts or Still Arts.
- No rings, funnels or "vacuum cleaner" mechanical shapes on blood effects; prefer organic behaviour (gravity, capillaries, drips). The first cell-hand use geometry was rejected for this.
- Blood streams read as fluid with travelling bulges, a sheath, a dark underside and a highlight; constant-width thin ribbons are "stiff wires".
- Every hand visual lines up with the real first-person palm while moving (`FirstPersonPalm`); conjures coat the real weapon's faces in its real held pose (`HeldWeaponPose`).
- Infusion veins grow slowly from the impact point as a sore, not a star of spokes; they spill onto neighbours, go dark before the break, and the melt shell is a separate overlay. "Lava lamp" contour veins and a stiff radial tree with glowing cracks were both rejected.
- Casting v2 goal: readable, school-distinct casting in both views, less restrained than the 2026-09 revision but never disjointed (no torso off the waist, no arms off the shoulders).
- Outpouring Revision 1: reuse the mod's toolkit (the first build's own material and mark shaders were "blocky"); veins must look like the floor-shader veins at screen resolution; no copper, brass, bronze or silver on the Harbinger lane; nothing detached behind the caster.
- Engram weaving must be fun, challenging and "alien, magical, visceral" in the style of the Cardinal floor membrane; no weave can kill.

### Cast economy

- LP-6 (2026-11-13): stacked cast discounts never take a price below 0.4x its base. A `discount_floor` ledger line lifts them back; surcharges still apply on top, and a blocking line stays blocking.
- LP-7 (2026-11-13): Exsanguinate and Grave Debt return 60% of the blood the player paid for the cast. Grave Debt pays only when its caster makes the kill, so a Drudge's or entity's mark, which cost its owner nothing, returns nothing.
- LP-9 (2026-11-13): unpaid Crimson Tithe debt is carried forward, not forgiven. Built 2026-11-14 (B04); superseded on 2026-11-15 when D-1 rebuilt the Tithe as a chain drink with no loan and no debt.
- NQ-04-9 (2026-11-14): the carried Tithe debt is taken from the pool every second until paid. Built (B04), then removed with the old Tithe (D-1, B17).
- D-1 (2026-11-14): the Saint gifts are rebuilt as drafted. Crimson Tithe is a held drink (Continuous, 150 to open, 40 mL/s, up to 160 ticks, 400-tick cooldown from the release) and the Unclosing Eye a charged beam (450 mL at full charge, 25 to 50 ticks, a 40-tick beam, 500-tick cooldown from the beam's end, Heart section). Both Perfectus with the D8 floor, player only. Numbers in `HEMOMANCY_REFERENCE.md` §8. Built 2026-11-15 (B17).
- LP-11 (2026-11-13): a Sculpting may undercut the channel of its own memory; the channels are repriced with CB-4. Built 2026-11-14 (B04): Lignum Mortis, Canopy Mortis and Worked Lignum 30, 40 and 50 mL/s, Furnace Veins 40.
- LP-12 (2026-11-13): each rank buys about 25% more damage per mL than the rank below, mostly by cutting high-rank costs. Built 2026-11-15 (B05).
- NQ-04-6 (2026-11-14): B. The targets are 0.020, 0.025, 0.031, 0.039 and 0.049 HP per mL. A bolt is measured on one body and an area cast on three. Prices come from the rule, rounded to 5 mL, only by cuts; casts already at or above target stay, the updrafts stay out, and the prices are tuned in play with no second approval round. Built 2026-11-15 (B05): twelve casts cut, the sheet is `docs/owner_answers/04-T5c-price-sheet.csv`.
- 04-T5-sheet (2026-11-14): the price sheet is a new file written from the code; the dated audit csv files are not edited. Built 2026-11-15 (B05).
- CB-4 (2026-11-13): Avatar stages cost 10 to 45 mL/s, Iron Choir 40 to 60, Absolute Stillness 60 to 80, Carrion Communion 40 to 60, Radiant Wake and Living Circuit 30. Built 2026-11-14 (B04) at the NQ-04-5 points.
- NQ-04-5 (2026-11-14): the points inside the ranges: Avatar stages 10, 18, 26, 35, 45 mL/s; Iron Choir 50; Absolute Stillness 70; Carrion Communion 50; Lignum, Canopy and Worked Lignum 30, 40, 50; Furnace Veins 40; Thread Ripper 300 mL; the Talaromyces vein 12 mL per extra ore. Each channel then costs two to three times its own held form. Built (B04).
- CB-5 (2026-11-13): Thread Ripper costs 250 to 350 mL. Built 2026-11-14 at 300 mL (B04).
- CB-7 (2026-11-13): Sovereign Instinct costs 200 mL when it fires. Built 2026-11-14 (B04).
- CB-22 (2026-11-13): Ironhearted costs 150 mL per absorb HP (600 mL for +4). Built 2026-11-14 (B04).
- CB-23 (2026-11-13): Void Shroud costs the same as 60 mL/s (300 mL per 100 ticks). Built 2026-11-14 (B04).
- CQ-15 (2026-11-13): Furnace Veins is priced per furnace fed. Built 2026-11-15 (B09): NQ-02-9, 6 mL a pulse for each furnace with something to cook (`FurnaceVeinsSculpting.bloodPerPulse(ServerPlayer, VerbTarget)`); the client readout shows one furnace.
- LP-16 (2026-11-13): a boss takes a fixed number of successful bindings set by its max health (1,000 HP gives 10). Each attempt can also fail, by a chance that grows with max health and with how healthy the boss is; a failed attempt does not count. Built 2026-11-14 (B04).
- NQ-04-2 (2026-11-14): the count is max HP / 100 bindings (at least 1), one count per boss shared by every player, and it never comes back for that body's life. A Saint that returns to its tomb wakes as a new body with a fresh count. Built (B04).
- NQ-04-3 (2026-11-14): the slip chance is max HP / 2,000, held between 10% and 60%, times (0.5 + 0.5 x health fraction). A slip costs the blood and starts the R cooldown; the held form waits 60 ticks before trying that boss again. Built (B04).
- NQ-04-1, NQ-04-4, 04-T6-store (accepted 2026-11-14): one binding on a boss is one hold of the boss length (60 ticks; Lingering 120, Chain 40, Lattice 80), then it drops and the next hold is a new attempt. The constricted slow and the Animus brand land only with a binding that held, and the Blood Lash charged crack is left alone. The count is saved on the boss entity, and the two action-bar lines are lang keys. Built (B04).
- CB-6 (2026-11-13): a charged cast needs half its charge; below that it fizzles before payment.
- CB-8 (2026-11-13): Osseous Bloom deals at most 20 to a body over 100 max health; bosses stay capped at 12.
- CB-9 (2026-11-13): Hematic Beacon heals 0.8 a pulse, twice what it did.
- CB-10 (2026-11-13): Endless Hour has a 1,200-tick cooldown that starts again when the hour ends. Superseded on 2026-11-15 when D-1 rebuilt the Hour (B18): 900 ticks from the Hour's end.
- P03-hour-death (accepted 2026-11-14): a death during Endless Hour also restarts the 1,200-tick cooldown, as expiry and logout do. Built (B04), then removed with the old Hour (D-1, B18): a death ends the Hour as a logout does.
- NQ-04-15 (2026-11-14): dispelling a conjured Staff or cell hand returns 90% of the blood its conjure paid, the same rule as the Exsanguinate and Grave Debt refunds. The paid amount rides on the item (`conjure_paid`). Built (B04).
- Mnemonic Drowning (2026-12-10, the owner's numbers): while marked for the whale sin every manipulation costs a tenth more, one row in `ManipulationCostLedger` (`MnemonicDrowningRules.cost`, 1.10, key `message.hemomancy.manipulation_cost_ledger.mnemonic_drowning`), and every school-tagged hit the player owns deals a fifth less, in `SchoolCombatEvents.prepare` (`MnemonicDrowningRules.damage`, 0.80). The form flick's price is outside the ledger and is not raised. The server reads the saved mark (`WhaleSin.drowning`), a client the synced effect, so the cost preview shows the row. The sin's dissolve refunds nothing, unlike NQ-04-15's 90%.
- NQ-04-14 (2026-11-14): a Hematic Hewing cut costs 2 mL a hardness point for each block cut, never less than 36 mL. Built (B04).
- CQ-8 (2026-11-13): the Talaromyces vein pays per extra ore (12 mL, NQ-04-5) through `BloodAccounting.pay` and stops where the blood stops; Staff rings count only Sculpting blood, creature draws and digging. Built 2026-11-14 (P03 the rings, B04 the vein).
- LP-10, CB-1 (2026-11-14): the lash prices of 2026-11-12 stand, tuned in the lash client, and base regeneration is 2 mL/s. Look again in play once the R casts are repriced. Built (B04).
- CB-11 (2026-11-14): the Blood Moon drain stays 25 mL/s, below D1 only, with no sky check.
- NQ-04-13 (accepted 2026-11-14): the Blood Moon cast discount (0.75x) goes only to a caster at D1 or higher who stands in the Overworld. Built (B04).
- NQ-04-11, CQ-17 (accepted 2026-11-14): Sanguine Mending heals the caster's allies by the combat rule (a Ferric construct counts as its maker's), plus an unowned golem that is not targeting any player. Drudges, `ferric_rampart` and `iron_pillar` joined `mendable_constructs`. Built (B04).
- P03-dry-swap (accepted 2026-11-14): a Staff form swap with no Temper in the form's school keeps costing x1.25 blood, as built.
- CB-2 (2026-11-13): Sanguine Surge gives 0.05 mL a tick per level (1 to 3 mL/s), the Mnemonic Candle aura 5 mL/s, and the Rib gourd half its old growth (0.125 mL a tick).
- CB-29 (2026-11-13): combat Absorption does not pay for combat; accepted as built.
- RV-24 (2026-11-13): balance passes 1 and 2 stay as built. That keeps what the builder decided in them:
  - Pass 1 deviations (plan §10): Endless Hour kept overflow-only deferral and lost its stacked buffs instead of the two options proposed; Sanguine Marionette stayed a Blood Binding form; Blood Cloud was not moved and Fruiting Contagion filled Mortem's Summa; Living Circuit falls back to the caster (reversing an earlier GameTest-pinned decision); the six new memory icons are placeholder 8x8 glyphs.
  - Pass 2 rulings (plan §11.3): Gloam ambush is `isInvisible() || dark`; the charge clamp tolerance is `elapsed + max(2, ceil(0.15 × elapsed))`, so a player can shave about 13% off long charges; kill alignment splits across blood-profile tempers and unprofiled mobs give nothing; Thread Ripper never unravels tamed animals or mounts and returns a Drudge's memory; stale key-downs expire; Endless Hour settles through a dedicated `endless_hour_debt` damage type that Lethe Silver Ward, Still Waters and the Sheolic Bastion no longer catch; the Eclipse Well pulse is PERIODIC. The Tempest weaving recipe gained a Neurotic enzyme (+1) rather than a swap; the owner removed it on 2026-11-06 (D-19).
- RV-28 (2026-11-13): round one prices stay as first values and are tuned in play.
- F-13 (2026-11-13): scar upkeep is Sanguine Reserve-protected.
- F-14 (2026-11-13): a worn scar's passive effects survive milk; the scar restores a lost one within a second.
- F-15 (2026-11-13): the Living Axe, Blade, Crossbow and Tool prices are reserve-protected and need active blood; a dormant volume pays nothing, and a short one loses the weapon without paying.
- D-35 (2026-11-13): Thread Ripper keeps right-click cutting at the carousel and stays Liberation's prize; it never disrupts or unravels Vesper's encounter bodies, and says so with `message.hemomancy.thread_ripper.vesper_strings` (built 2026-11-14). Its price is CB-5 above.

### Temper

- CL-28 (2026-11-09): the eight kinds are Tempers, a player's permanent profile is their Temperament, and the spendable pool is Temper.
- CL-9, CL-10, CL-11 (2026-11-13): the pool is Temper; one Temper rule for R casts and Sculptings, never refused; death keeps half.
- LP-13 (2026-11-13): an active scar refills its school toward the floor at 0.1 x tier a second.
- LP-14 (2026-11-13): Sculptings and strands burn 0.5 to 2 Temper a second by price band; R casts burn 2 to 8. Built 2026-11-14 (B04).
- NQ-04-8 (2026-11-14): the bands by base mL/s: up to 10 burns 0.5 a second, up to 25 burns 1, up to 45 burns 1.5, dearer burns 2. R casts burn 2, 3.5, 5, 6.5 and 8 by rank. A lash tap burns nothing. Channels and the avatar join the bands by their cost a second. Built (B04).
- CQ-9 (2026-11-13): a full body still draws Temper from a creature; the blood is lost. Built 2026-11-14 (B04).
- NQ-04-10 (2026-11-14): Sated Siphon sends the blood a full body cannot hold to a worn gourd. Built (B04).
- CQ-16 (2026-11-13): a bone block gives 9 Mortem Temper to Carrion Communion, and the work scale never raises a yield.
- CB-19 (2026-11-13): a short pool spends the smallest carried catalyst that covers the shortfall; the off hand wins a tie.
- CB-25 (2026-11-13; the swap superseded 2026-11-28, the Temper rule kept): a swap into a Staff weapon form burns 1 Temper in the form's primary school, under the one Temper rule. Since 2026-11-28 the swap is the flick: 20 mL and 1 Temper out, back free (`FormFlickRules`).

### Verbs and Sculptings

- The blood moveset (owner, 2026-11-25): the design was approved and stage 1 built the same day. The moveset is a
  plain-blood base kit plus an overlay of families, one active at a time on the ring; Projection and Absorption stay
  tools; the Living Staff is the focus, with no moveset without it, while it is planted in a rite or before the Staff
  bond; one pool of loadout slots; pins do not change with the family; the input map of the spec's section 2 stands;
  the tool side (stage 2) and the families (stage 3) follow. It reverses CL-20 and changes CL-1, CL-2, CL-4, CL-22,
  CL-23, RV-29, RV-31 and UN-30, as marked on each line below and tabled in [CORE_LOOP.md](CORE_LOOP.md).
- BM-38 (owner, 2026-11-25): the movement key defaults to Left Control, shared with vanilla sprint. Both
  keep their binding; NeoForge hands one key's press and hold to every mapping on it. Was Left Alt (spec "My calls" 2).
- The blood moveset, stage 2 (owner, 2026-11-25): the design `superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md`
  was approved and built the same day. Unambiguous targets (wood, ore, crops, dropped items, furnaces, water, creatures)
  answer on their own: outside the weapon grip a known memory whose narrowed claim takes the aim answers the held verb
  with no selection. A small ring is kept only for the memories that act on any block face. It changes core loop rule 1,
  CL-2 and CL-4 as tabled in [CORE_LOOP.md](CORE_LOOP.md).
- BM-40 (owner, 2026-11-25): the movement key's tendon ignores floor the player could run on. An upward face no higher
  than `tendonFloorClearance` (0.6) above the feet is never taken; walls, ledges above the feet and ceilings are, and the
  cling is unaffected (`MoveRules.tendonTakes`). Built with stage 2.
- BM-2 (builder's call, built 2026-11-26 as recommended; not an owner ruling): the guard key always guards. When the
  guard slot's move (a family's or its Temper's school guard, such as a Rampart) claims nothing at the aim, a creature
  or the air, the plain block stands in on the same hold (`MovesetDispatcher.runHeld`, `GuardService.standIn`), with
  Riposte's parry as usual; a tick the move claims lowers it. Built with the stage 3 framework and taken from the
  framework spec; the owner may still change it.
- CL-2 (2026-11-10; its verb key superseded 2026-11-28): the verb is player state set by the verb key (Y), and Projection and Absorption are also verb picks on the radial's inner ring (`BloodVerbChoicePacket`). The verbs are never equipped. Since 2026-11-25, with the Staff in the main hand Y flips the grip and a verb pick sets the open grip. Since stage 2 a verb pick clears the tool ring's selection and keeps the weapon family. Since 2026-11-28 there is no verb key: the inner ring alone sets the verb, the Staff's grip and the cell hands ("The moveset and the Staff Cradle").
- CL-1 (2026-11-13): R stays for combat casts. A memory with a Sculpting keeps its R cast. Changed 2026-11-25: R, G and the sneak pair cast pinned memories, never the selection. Changed again 2026-11-27 (the owner's correction): no pins; R casts the one memory selected on the radial.
- CL-21 (2026-11-13): converted memories keep their R cast through the first play pass. The owner decides after that.
- CN-1 (2026-11-13): the cycle key keeps skipping the two verbs.
- CL-3 (2026-11-13): "Shaping" is renamed "Sculpting", mod-wide. Built 2026-11-14 (B01). The noun is "a Sculpting", the verb "sculpts", the advancement "Sculpted" (NQ-05-1, NQ-05-2). Code names, ids, lang keys, the recipe field `"sculpting"`, the blood source id `sculpting` and the lesson ids follow (NQ-05-3 to NQ-05-6, NQ-16-6, accepted 2026-11-14).
- CL-4 (2026-11-13): a claiming Sculpting runs ahead of machines and reservoirs. A block that takes blood is never claimed by a lash or the dome. Since 2026-11-25 this holds in the open grip; the weapon grip pours nothing.
- 2026-11-12 (owner, in session): a held manipulation is not bound to one of the five strand forms, and none may be a recolour of another. Each gets a mechanic of its own. Six held forms that only repeated their R cast were cut the same day.
- CL-20 (2026-11-13): held Projection stays a weapon: three lashes, and held manipulations that each have their own mechanic. Reversed 2026-11-25: the lashes and held mechanics are the weapon grip's strikes and guards, and no kit move answers a verb.
- 2026-11-12 (owner, in session): the proposals for the ice hand (Glacial Grasp), the steered run (Ferric Spikes) and the carried dome (Blood Eclipse) were approved before they were built, and the searchlight (Hematic Flare), the live conductors (Synaptic Jolt), the hovering volley (Blood Needle Lance) and the painted fire (Crimson Flame Conjuration) were approved "built as described". Their numbers are the builder's (see Calls made without the user). Cruor Javelin's rebuild from the same step is an open question and is not recorded here.
- RV-29 (2026-11-13; superseded 2026-11-28): the verb key also conjures and dispels the hand. Since 2026-11-25 only without the Staff in the main hand; with it, Y flips the grip. Since 2026-11-28 the key is gone and the inner ring does both.
- RV-30 (2026-11-13): one reach for both verbs; the Staff uses its focus range for both.
- RV-31 (2026-11-13): a Staff tap of 20 ticks or less that moved no blood calls the Primal Morphling. Since 2026-11-25 in the open grip only, with Projection active (a use-button tap).
- RV-56 (2026-11-13): a blood tool beats a block's own use when the selected Sculpting claims the aim.
- RV-50 (2026-11-13): narrow Sculptings are tried in attach order before the main one, and an open held channel beats every claim.
- RV-34 (2026-11-13): the Sculpting homes stay: the gouge on Vascular Dowsing, the trace on Hematic Beacon, the item draw on Sanguine Magnetism, growth on Vital Effusion, chum by plain Projection.
- RV-33 (2026-11-13): Sinew Cord replaces the Constrictor Cord.
- RV-40 (2026-11-13): Hematic Beacon's trace keeps its heading at a wall.
- RV-51 (2026-11-13): Sanguine Mending repairs 10 durability and heals 3 a pulse, 8 pulses an anvil stage.
- RV-52 (2026-11-13): Crimson Flame kindles 2 lights a pulse within 2 blocks and primes TNT only when it is the struck block.
- RV-75 (2026-11-13): Crimson Flame's kindling is a narrow Sculpting ahead of the main one, which is painted fire since 2026-11-12.
- UN-54 (2026-11-14): the forge cues that shrank with the Pyretic Forge change were shot once (2026-11-15). A Will's attached forge read too small at 0.7 and is back to its old full size (`EntityCasts`, 1.0); the Brazier bowl forge keeps 0.8.
- RV-53 (2026-11-13): Glacial Grasp freezes open water (narrow Sculpting) and thaws vanilla and frosted ice (Absorption).
- CQ-19 (2026-11-13): Glacial Grasp's R cast leaves water when its Frozen Cruor melts. Built 2026-11-14 for the player's cast.
- NQ-05-13 (2026-11-14): every Frozen Cruor block laid over a water source melts back to water, whoever laid it: Rimebound Sentence, Glacial Rampart's R cast, and a Will's, Vesper's or Drudge's ice. One rule in `TemporaryIceManager.placeOwned`. Built 2026-11-15.
- RV-54 (2026-11-13): Glacial Rampart's rules stay: its own ice holds the channel without building, the held stretch keeps standing, a dry pulse stands shorter but never under a quarter of its time.
- RV-55 (2026-11-13): Ferric Rampart caps 12 standing segments within 64 blocks.
- CN-13 (2026-11-13): protection is asked again on every pulse of a held Sculpting. A pulse refused mid-channel is unpaid. Built 2026-11-14; Lode Draw's mid-channel test and the five `admits` javadocs followed 2026-11-15.
- CN-14 (2026-11-13): Hematic Hewing checks only the struck block in `admits`; later cells are checked as they break.
- RV-68 (2026-11-13): the field of dark's numbers stay: 20 ticks a light level, at most 2,400, radius 3 to 8, one field per player.
- RV-69 (2026-11-13): fields of dark are session state.
- CQ-41 (2026-11-13): a hung field of dark hides only its caster.
- NQ-04-12 (2026-11-14): Blood Eclipse's carried dome stays as built: it hides everyone inside from afar and pays its upkeep every second. Judge it in play.
- CL-16 (2026-11-13): the Living Staff digs at stone tier at the bond, iron at ring 2, diamond at ring 4.
- RV-35 (2026-11-13): mining stays as built (the pickaxe form, Lode Draw, Hematic Hewing; the pickaxe was retired on 2026-11-28 and Hewing moved to Degree 1). That keeps (the pickaxe's line superseded 2026-11-28): the pickaxe is taught with the bond, not grafted; the shaped cut follows the player's stance (sneak for the face, a steep aim for the stair); mining paid by a digging form counts toward the Staff's age; the axe also pays per block; the crossbow left the enchantable tags too. Lode Draw at 12 mL a pulse is a first value (RV-28); Hewing is priced by hardness since NQ-04-14.
- CL-17 (2026-11-13): Living Land is Animus first, Ferric second.
- CN-4 (2026-11-13): Living Land is a power of its own, a held channel, not a plant strand.
- RV-36 (2026-11-13): Venous Cling stays as built, an Animus Humilis memory that pays upkeep through `ClingRules`. The cling is transient, lets go on a lifecycle change, and charges no Temper after the root.
- CB-21 (2026-11-13): Hematic Cleats halve the cling upkeep: a wall 2 mL a second, a ceiling 3. Built 2026-11-14 (the last brief line 2026-11-15).
- CN-10 (2026-11-13): Hematic Cleats become a fitting the Hematic Armature puts on any Hemomancy boots the player wears, from the offering bowls, toggled from an inner radial button. Built 2026-11-15 to NQ-05-7 A, NQ-05-11 A and the NQ-05-8, 9, 10 and 12 defaults (2026-11-14): a cleats item in a bowl, 250 mL, no Degree, no practice; the `hemomancy:cleats` component on boots in `hemomancy:takes_cleats`; a radial toggle saved on the boots; spurs drawn over the boots' own model.
- FX-9 (2026-11-13): other players see the Tendon Line cord. Built 2026-11-11 (round two P11).

### The moveset and the Staff Cradle

- **Played and accepted as built (owner, 2026-12-07).** The owner played every Temper's moveset, the plain kit, the Staff Cradle and the weapon forms, and every weapon art (the People's Steeple, the Living forms and the Unstained weapons), and accepted them as built, numbers included. Every builder's call that stood as a play row (PR-31 to PR-45 and the BM rows, WA-7 and WA-8) is now a ruling at its built value; the rows are kept word for word in [archive/done/OPEN_QUESTIONS-moveset-and-weapon-art-play-rows-2026-12-07.md](archive/done/OPEN_QUESTIONS-moveset-and-weapon-art-play-rows-2026-12-07.md). Four questions closed to what is built: a dry Living Land raise from the Staff stands as tall as a full one and costs more (BM-1); Lingering Blood Binding, Soaring Updraft and Expansive Blood Cloud stay number tiers of their families (BM-124); the unleashed Living Blade's 20 wound lands inside the main hit, so a body loses the larger of the two, and it can rupture a body the hit raised to 3 Pressure (WA-10); no Living form but the Axe digs (WA-11). The three defaults stand: the plain tap lays Pressure under Animus (BM-117), Dead Pledge's logout save is an attachment (BM-118), the Vein-Mason's overexertion line (BM-122). Not covered: sounds (UN-44, WA-9), how the Steeple is won and what its flame costs (WA-1, WA-2), and weapon guards and movements (WA-5).
- **The owner's correction (2026-11-27).** His words: the Staff Cradle sets what the Staff does by default; the player
  chooses the current moveset, based on Temper, and tweaks the variations of the Staff's moves they have unlocked
  (Blood Needle against Blood Needle Fan), and it takes no slots on the radial. The Mnemonic Reliquary sets the
  manipulations usable by selecting them on the radial and tapping R: "the radial menu shouldn't be tied to any keys,
  it should be one selected manipulation the player has to select between and then cast with R". Nothing set at the
  Reliquary or selected on the radial changes the moveset, which changes only at the Cradle ("Cradle only. The Staff
  keeps one moveset until you go back and change it"; no quick swap of movesets in the field). Built the same day
  ("The moveset is set at the Staff Cradle; the radial is for R" above; spec
  `superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md`).
- **What it supersedes.** His own lines of the morning (the Reliquary does "single Noetic memories on their keys"; "the
  ring of families has its own count"). The builders' calls built on them: the four pins and their sneak pair, the G
  cast and a memory equipped only with a free pin (stage 1, BM-39's pin calls, BM-48, BM-56); the tool ring as a second
  selection (stage 2, BM-41's ring call); the radial or the cycle key choosing the active family (stage 1); the weapon
  ring and tool ring split of the radial; the Staff's ring, its count and the Reliquary's refusals (BM-126, BM-129,
  BM-130); a Synaptic pattern's free pins (BM-119); the pin teaching (BM-134).
- **Every fallback is visible (the owner's decision, 2026-11-27).** He tested Tenebris in daylight: the HUD showed Void
  Shroud and Umbral Step, but guard and movement gave the plain block and Blood Rush, which looked like a bug. His call:
  keep the fallback (family, then school, then plain blood; a school move that cannot answer declines and plain blood
  answers), and make every fallback visible. A school move that cannot answer right now dims its HUD cell with a short
  reason ("needs shade", "no charged body", "in the air"), and a fallback press plays plain blood's look, never the
  school move's cue. No school move's own rule changed (Tenebris's shade rule stands; he has not ruled on changing it).
  Built the same day ("Readiness: every fallback is visible" above).

- **Weapon forms in the moveset (the owner's decisions, 2026-11-28).** A form is the Temper's weapon, a second stance of
  the Temper set at the Cradle; G flicks the active Temper's form out and back, and it stays out until flicked back,
  the grip changes or the Cradle is opened. Y is removed; grips and cell hands change on the inner ring. Ferric's form
  is the Axe; the Living Pickaxe is retired and Hematic Hewing moves to Mediocritas. Mortem's form stays endgame: the
  Sickle remains Vesper's reward at Degree 7 to 8, "to feel special" and keep "a bit of fun mystery", and until then the
  HUD says a Mortem moveset has no form without naming it. The finisher table was approved as written; the Crossbow's
  "one hop further per level" reads Disrupted's level. Built the same day ("Weapon forms are the Temper's second
  stance" above). The price (20 mL and 1 Temper, the 10-tick lockout) is the design's proposal, built as written.
- **BM-151, the Blade's rupture (owner, 2026-11-28).** The full-charge rupture on 3 Pressure fires only while the Blade
  is unleashed, as the approved finisher table says; tame hits lay Pressure as before and never rupture
  (`LivingBladeItem.wieldsUnleashed` in `SchoolCombatEvents.prepare`). The row's other first values stand as built: the
  Torch flares a body only on the first pulse of a breath to reach it and only if it already burned, 2 a second of
  Searing left to 5 seconds; the Flail's thrown head only, 5 + 4 x charge + 1.5 a level past three, laying no Rime on
  the shattered body; the Axe's unleashed swing only, 3 a needle, Lodestone kept.
- **BM-154, the HUD's reasons (owner, 2026-11-28).** Every readiness reason that shows on the moveset panel is read in
  full at GUI scales 2 to 4. The reasons' row is two lines high (12 GUI pixels; the frame 79, up from 74):
  `MovesetHudLayout.planReasons` tries the full lines side by side at the label scale, then smaller a screen pixel at a
  time, then stacked on the two lines, then the shorter `<key>.short` lines, each label covering its own slots. The
  movement's own reason still wins the form's place. `MovesetHudLayoutTest` checks every pair and triple of real
  reasons the panel can show.
- **Louder Crossbow and Claws finishers (owner, 2026-11-28).** Both read as finishers at the Flail's bar: the chain's
  hops are shown one after another with Ductilis's cast impact on each conducting body; the blindside is a Tenebris
  rake with a dark burst. Both use existing cast events for their sound (`saltatory_conduction`, `umbral_rend`); no new
  file was sourced.

### Strands and lashes

- 2026-11-12 (owner, in session), the lash: a left click alone is a tap straight down the crosshair. Held Projection gathers an orb that charges the first crack. A mouse flick throws the lash along an arc, and the first crack lands at first contact along it. The whip then follows the hand while the view is capped, and fades back when left still. A left click on the orb releases the charge down the crosshair. Each lash carries its own lean between tap and charge.
- 2026-11-12 (owner, in session): the three lash identities were approved: Blood Lash the tether, Searing Lash the heavy whip, Gloam Laceration a cat of nine tails (three tips, three hits a blow).
- CL-22 (2026-11-13): a left click snaps a strand, as built. A lash's reversal crack is free. Since 2026-11-25 in the weapon grip only.
- CL-23 (2026-11-13): Blood Lash is the first strand, the teaching lash. Since 2026-11-25 it is the base kit's light and heavy strike and needs the Staff in the weapon grip.
- CL-24 (2026-11-13): Absorption damage names the drawer. A kill by draw pays no kill blood and no bounty.
- CL-26 (2026-11-13): one Absorption rider table keyed by school state (`AbsorptionRiders`).
- CL-27 (2026-11-13): the off-hand Second Strand stays.
- CQ-20 B (2026-11-14): the six strand skills stay. Long Strand, Whipcrack and Free Hand also reach the eight held manipulations: Long Strand their reach (a tenth a level), Whipcrack their attack-button hit (15% harder, its state 20% longer, a level), Free Hand their own pace (a tenth a level, never past walking; Synaptic Jolt sets none). Taut Line's jet half and Deep Brand's set-speed half are dropped from the skills and the text; Deep Brand stays Blood Binding's skill at 30, 45, 60 seconds. Built 2026-11-15 (`HeldSkills`). The dropped halves' numbers stay in `StrandSkills` for the kits CQ-25 keeps.
- CQ-22 A (2026-11-14): Second Strand is the lash twin only. An off-hand effect for a held manipulation stays possible after play (B).
- CQ-23 A (2026-11-14): Hemorrhage, Insatiable Hunger, Grave Debt, Blood Needle Fan, Prismatic Reproof and Conductive Mark stay R-only; the rider ruling is dropped. Held mechanics for them come later, one at a time, only if play shows a gap.
- RV-58 (2026-11-14): the thrown Cruor Javelin and the held manipulations' own paces stand (Hematic Flare 0.85, Blood Eclipse and Crimson Flame 0.8, Blood Needle Lance 0.75, Cruor Javelin and Ferric Spikes 0.7, Glacial Grasp 0.6, Synaptic Jolt none). Tune them in play.
- UN-5 (2026-11-14): the written rule follows the 2026-11-12 ruling: strand forms are optional kits, and a held manipulation is its own `VerbSculpting` class with its own mechanic, never a recolour of another. `SculptingGuardrailTest` keeps the lash kit naming no manipulation.
- UN-30 (2026-11-14): CL-22 in its wider form: the attack button is the accent of whatever holds the channel (`takesAccent`, `accent`), and the tap when nothing is held. Since 2026-11-25 in the weapon grip only; in the open grip the attack button holds Absorption.
- CQ-21 (2026-11-13): Whipcrack and Deep Brand stay at D5 and Second Strand at D6.
- CQ-24 (2026-11-13): Blood Binding brands every creature it holds.
- RV-32 (2026-11-13): the three lashes play no cast outpouring.
- RV-49 (2026-11-13): the client keeps the strand pace for 6 use ticks.
- CQ-25, UN-4 (2026-12-06, the owner's ground-blood design): blood on the ground comes from a Harbinger's violence, never from hand-pouring for a synergy. The jet, spray, plant and brand kits and the stain run were retired, not reused; Blood Binding's brand stays. The rulings are in [GROUND_BLOOD.md](GROUND_BLOOD.md).
- CB-27 (2026-11-13): a 10-tick wait on a spray's snap, and a first plant pulse priced as a full plant. Moot: no memory held a spray or a plant, and the kits were retired on 2026-12-06 (CQ-25). Not built.

### Combat rules and targeting

- G-2c and CQ-12 (2026-11-13): one boss definition. The tag `hemomancy:bosses` decides, `HemoEntityPredicates.isBoss` reads it, and every boss cap and immunity (specimen capture, the menagerie leash, the Binding tail, Thread Ripper and the rest) reads that helper. Built 2026-11-14 (P02). On 2026-11-15 (B15) the Circus Ringmaster joined the tag (D-33), and rite sacrifices and the Scarlet Mummer's attention immunity read it; kill blood gain x5 stays Dragon and Wither only (NQ-07-3). The two Saint adds stay in (NQ-07-2).
- G-2b (2026-11-13): the caster's own puppets, pets, allies and impressed mobs no longer match the `Monster.class` filters. A Drudge's work spares its owner's puppets and allies. Built 2026-11-14 (P08).
- F-16 (2026-11-13): area damage from armour, Still Arts, Sheolic and Saprovitta counts as the player's (kill credit, blood on kill, Temper) and spares pets, allies, own puppets and PvP-off players. Built 2026-11-14 (P08). Sheolic retribution's Crimson Flames go through `PlayerBlockEdits` (17 T11, built B02).
- G-7b (2026-11-13): a flight revoke asks the other flight sources first; flight stays while one still grants it. The Elytra effect's grant also ends when the effect runs out or is milked in the air (built B02, 2026-11-14).
- F-16 look target (2026-11-14): `MorphlingItem.findLookTarget` and `Reach.UNGATED` are deleted; nothing called them.
- F-16 Verdigris (2026-11-14): the Verdigris Aura's slow and weakness ask `canHarmFor(holder, target)`, so an ally's Hemomancy mobs are spared.
- F-16 attacker bonuses (2026-11-14): the four attributed area hits count as the player's own hits for attacker-side handlers. Penumbral Drift's ambush (x1.5) and channel end fire on them, and an Absolved caster's Autoimmune Edge gets the +2 against Hemomancy mobs. Kept as built.
- G-1 and F-18 (2026-11-13): damage handlers get explicit stages and every death-save sits in one stage, before the next balance pass. Built 2026-11-14 (B03): `common/damage/DamageStages` runs attackers, defenders, death-saves, then the readers (wound blood, vein strain, the Mnemonist puppet). Endless Hour's deferral comes before the Last Rites.
- F-17 (2026-11-13): the Curved Horn uses `LastRiteHelper`. Built 2026-11-14 (B03): it shares the 12,000-tick cooldown and saves from the death-save stage, not from `LivingDeathEvent`.
- NQ-17-1 (2026-11-14): a saved hit costs blood only for the damage that got through. Wound blood and vein strain read the amount that lands, never more than the body held. Built (B03).
- NQ-17-2 (2026-11-14): no cap on stacked damage reductions. Judge the worst stack in play (Iron Will with the avatar takes 5.25 of a 10-point hit). Built (B03).
- NQ-17-3 (2026-11-14): with the Curved Horn and another Last Rite both worn, the other one is armed. The Horn arms only while nothing else is, and any other source arms over it. Built (B03).

### Visuals and particles

- School-state body marks (2026-11-24, owner). Keep the idea of Rime's crust and lower its detail density. Replace Pressure's floating balls, root Searing in the body, give Illuminated a round cue of its own, make Obscured read as concealment, and make Necrosis, Lodestone and Disrupted easier to see.
- D-20 (2026-11-13): Casting v2 stays as built, with no animation library. That keeps the builder's calls (spec §16): Java-authored tracks, a waist pivot capped at ±14°, purpose as a full-weight aim layer, Still Arts as a lane on the existing packet, the `StillArtInit` vanilla-particle sweep, and the Tier A bespoke set. The local quick-cast flick was dropped during the build (memory ledger).
- RV-23 (2026-11-13): cast impacts, the body-anchored basics and infusion veins stay as built. That keeps:
  - Cast impacts (spec header: "Every call below is mine"): the delivery order, the 5-tick per-target throttle, the 10-tick timeline, the per-school flourishes, Congeatio's flash on the LUX material, and the post-capture position and size fixes.
  - Body-anchored basics (memory, 2026-10-19): the six geometries, the `bodyAnchored` hook and `CasterFrame`, the conjure cue moved to `LivingStaffWeaponFormHelper.syncMorph`, the Sanguine Ward crown now closing at a 6 pool (the old crown waited for 8 and never drew), and Sanguine Mending stitching the tool rather than the chest (catalogue rows marked "Rebuilt 2026-10-19"). The user corrected the cell-hand shapes, the palm alignment and the weapon match in three follow-ups.
  - Infusion veins (memory, 2026-10-20): the three `BloodFeedStyle` values, the glided `shownOrigin`, the 3x3x3 neighbour spill with a 2 to 7 px fade, and the melt shell hiding while fed; the look itself followed the user's rejections.
- VX-1 (2026-11-13): the 13-batch visual upgrade order stands, batches 1 to 3 first; a stale grade gets a re-grade, not a rebuild. Batch 1 (the Ferric constructs) was built on 2026-11-14. Batch 13 (the toolkit enablers, VX-4 and VX-5) was built on 2026-11-15 (B19). Batches 2 to 12 are not built yet.
- VX-1 batch members (2026-11-14): the three approved upgrades that would bring back held forms cut on 2026-11-12 are dropped: the Mortem strand brand (Hemorrhage, Insatiable Hunger, Grave Debt), the Blood Eclipse spray and the Crimson Flame plant. The R cast upgrades of batches 5, 9 and 10 stay. The dome and the painted fire are judged in the A-row review.
- NQ-09-6 (2026-11-14): the A-row review pack also captures the eight rebuilt held forms and the three lashes at play distance and from a second player's view. Built 2026-11-15 (B19); see the addendum under `docs/audits/2026-11-11-visual-balance/`.
- VX-17 order (2026-11-14): the A-row review runs before visual batch 2.
- VX-18 (2026-12-06, closed by the approved ground-blood design, its section 7; a writer's line approved with the design, not an "(owner)" line): the per-school looks for planted and branded strands are dropped. The plant and brand kits were retired with the stain block; the only brand left is Blood Binding's.
- VX-17 (2026-11-13): every A-grade visual is reviewed in game before more A work. Not built yet.
- VX-3 (2026-11-13): Vascular Dowsing stays a UI-like locator, low priority.
- VX-4 (2026-11-13): Animus FOCUS and SLASH and the Umbra shapes get new shader shape indices; 4 and 7 stay as Riposte uses them. Built 2026-11-15 (B19): `LuxUmbraGeometry.ANIMUS_FOCUS` 12 (a hot core in a soft halo), `ANIMUS_SLASH` 13 (a thin cut tapering to both ends), `UMBRA_WISP` 14 (a round puff of shadow) and `UMBRA_FOCUS` 15 (a dark core in a violet-lit rim). The shared tiers moved their glowing cores to them: the Animus cloud heart, mortar sheath, impact and rupture flash, Sovereign Lash flares and conjure focus, and the Umbra well, veil and mist wisps, the slash landing puff and the well charge. Drips, clots and buds keep the glossy droplet; the Blood Eclipse field is untouched (a rebuilt held form). `ANIMUS_SLASH` has no caller yet; it waits for the visual batches.
- VX-5 (2026-11-13): shared-tier casts are seeded per cast. Built 2026-11-15 (B19) as NQ-09-1 rules: `CueSeed.of(packet, salt)` salts the source's seed with the game tick this client first saw the cue, in `AnimusMortemGeometry`, `LuxUmbraGeometry`, `ThermalGeometry`, `FerricDuctilisGeometry` and the legacy path. No payload change; two viewers may see different variants of one cast.
- NQ-09-1 (2026-11-14): the per-cast seed is a client-side salt, the game tick a client first saw the cue. No payload change.
- NQ-09-3 (2026-11-14): one clock. Animated items read game time everywhere, inventory slots included.
- VX-6 (2026-11-13): only honest vanilla particles stay (block debris, item crumbs, water, a vanilla fixture's own cue), each with its reason in the allow-list. The sweep finished on 2026-11-14 at 17 files and 19 call sites.
- VX-7 (2026-11-13): the Unstained side draws with the mod's own particles (pale glows, Lethean drips, a fine verdigris film); only the copper scrapes on copper blocks stay vanilla. Swap only: the rite visuals wait for the Unstained ritual system.
- VX-8 (2026-11-13): verdigris (86, 160, 132) is `HemoPalette.VERDIGRIS`, for Unstained effects only (`VerdigrisPaletteGuardrailTest`).
- VX-9 (2026-11-13): the Enzymatic Scriptorium shows no `ENCHANT` letters; the Will-absorption glow alone flies in from its shelves.
- VX-10 to VX-13 (2026-11-13): four texel batches are approved: UV rescale of the kitbashed models, repaint at layout size, generator models at density 1, then renderer scale baked into geometry in its own last pass. VX-10 and VX-12 built 2026-11-15 (B20); VX-11 and VX-13 not built yet.
- VX-10 (2026-11-13, built 2026-11-15 B20): `tools/model_export/texel_density.py` measures every JSON model at 16 texels per block (flagged over 1.25 times its ideal or under 12); `texel_uv_rescale.py` rescaled the batch T1 models. A 16 px block texture face takes a face-sized UV (position-derived where it showed the whole texture), the Phlebotomist specimens' `blood_fill_tiled` faces take face size over 16, a decal (port, mouth, rocket, jar base, rite hint) stays whole on a face 4 units or more each way, and the Alembic growths' painted sheet and the Resonant Forge's wax cylinder atlas keep their own regions. 130 flagged models before, 20 after.
- VX-12 (2026-11-13, built 2026-11-15 B20): the Living Staff fittings (16 px sheets from `tools/staff_fittings/gen_staff_fittings.py`), Living Syringe and vial rack, the three cylinders, the Centrifuge flywheel and the Terrestrial Speculum are regenerated with face-sized UVs at one texel per unit. The Pulse Pylon item is the whole pylon at full scale (it fills vanilla's -16..32 bounds); the Saint Sarcophagus item is three-quarter scale, the most a 63-pixel tomb can be in one item model, so it reads 22. The Hydra Crown already read 17 (its animated frame is 128 by 32). The Marionette Crossbar is not done: it needs its renderer scale baked into its Java mesh, as batch T4 does.
- VX-14 (2026-11-13): the Hemolymphopoda and Lantern Tick headpieces are creatures worn as hats; their renderer scale stays.
- FX-6 (2026-11-13): the Barbed Splinter, Incandescent Enzyme and Hematic Condenser Kit sprites are 16 by 16, cropped or padded, not stretched.
- FX-7 (2026-11-13): the dead, commented-out particle blocks in the two Bloodlust armour items are gone.
- FX-8 (2026-11-13): the Morphling Incubator spawns its particles from its block entity's client tick, never from the renderer.
- FX-29 (2026-11-13): each particle sweep batch has a review client: `harbingerStationReviewClient`, `fungalStationReviewClient`, `unstainedParticleReviewClient`, `summonParticleReviewClient`, `ecologyParticleReviewClient`, `sweepParticleReviewClient` (batches B and E, added 2026-11-15) and the Ferric launcher in `tools/review/`. The summon scene also raises unowned iron constructs, an orb, a vial burst and a polyp; the ecology scene adds the jelly, snail and cuttle. Review runs hide The One Probe's tooltip. Built in full 2026-11-15 (B19).
- Audit shapes (2026-11-15, B19, chunk 09 T6): four bursts that kept the random spread now have their shape through `HemoParticleBursts`: the Phantasmal Echo's dark glows and the Bloodburst's cells fly outward from one point (speed 0.08, vertical part 0.6 and 0.5), the Morphic Nectar serpents fly outward (vertical part 0.7, the old speeds), and the Living Sickle's cells rise up the trunk (20 over 2.5 blocks, 0.35 out, speed 0.03). The Blood Thrall and Drudge death bursts lift at 0.04 and 0.03, down from 0.15 and 0.1.
- A-4 (2026-11-13): every wall-clock animation freezes under `/tick freeze` except screen chrome. Built 2026-11-15 (B19), split as "A-4 (split)" rules: the 13 item and armour renderers read `AnimationTime.itemMillis()`, the Morphling Cradle and the Unstained gauge moved their no-level fallback into `AnimationTime.ticksOrWallClock`, and 17 classes stay on the wall clock with a written reason (11 screens, 3 dimension-veil classes, 2 pose cache stamps, the rite bar's ease). The guardrail listed 32, not the 29 the sheet named. The Specimen Jar item had passed the frame time in nanoseconds as its partial tick; it now passes the partial tick.
- A-4 (split) (2026-11-14): the 13 item and armour renderers move to game time, 2 fallback-only classes leave the list, 17 stay with a reason.
- V-3b (2026-11-13): Ferric wraps its seeds into the shared 127 tiles through `MaterialQuads.seedTile`.
- V-3c (2026-11-13): the Outpouring surface marks write through `MaterialQuads.vertex`, so their alpha is truncated like every material vertex.
- PR-28 (2026-11-13): shader proof on NVIDIA alone is accepted for now.

### School states and the Blood Lust sets

The owner's answers of 2026-11-22 and 2026-11-23. All of it is built (2026-11-24): the raised caps, the three set readings
and the switch reward. What the builder decided on top of the answers is under "Calls made without the user"; the set
passives' names are SS-14 in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md). The discussion they came from is
[archived](archive/plans/Hemomancy-which-reading-states-on-targets-player-s-own-discussion-2026-11-22-172321.md).

- SS (2026-11-22): school states and their levels stay on each target, and they drive the larger payoffs, stacked or mixed. The player also earns a lesser reward, in efficiency or bonus stacks, for changing status between targets, so that killing an enemy quickly is not punished. Built 2026-11-24: the per-target readings, and the switch reward as a Temper fill (SS-9).
- SS (2026-11-22): Edacious reads whichever state is deepest on the target. Built 2026-11-24 as Gorge; how depth is counted and what it pays are under "Calls made without the user".
- SS (2026-11-22): Phantasmal gives some bonus for any mix of states, and keeps its major reactions mostly on opposite schools, with room for combinations of three or more later. Built 2026-11-24; the numbers are under "Calls made without the user".
- SS (2026-11-22): bosses take the raised caps. Reactions of their own, such as Pressure doing more or less to Hemorath by his state, may come later. The caps are built (2026-11-24); no boss has a reaction of its own.
- SS (2026-11-23): the three sets differ by what they read. Phantasmal has the spectacle of many different charges, Edacious the power and violence of many of the same, and Sheolic takes a beneficial or defensive bonus from every charge of any kind, in smaller increments.
- SS (2026-11-23): Sheolic reads the states built up on enemies and pays the wearer. A stacked state is one charge a level. Spending a charge removes it and gives a small bonus by its school: Ferric a Resistance charge, Ductilis a Haste charge. The Conductive Mark counts as the Ductilis charge. Built 2026-11-24.
- SS (2026-11-23): Sheolic gets no rule of its own for Hemorath for now. The triggers and the rest of the bonus table were the builder's to decide (SS-11, SS-12; built 2026-11-24, under "Calls made without the user").
- SS icons, numerals (2026-11-24): every icon carries its numeral. A state that is only on or off shows I. Kept as built.
- SS bursts (2026-11-24): opposite-school bursts are baseline for every caster, and Phantasmal makes them stronger. Built 2026-11-24. The builder's numbers: 1 plus depth to 6 without the set, 3 plus depth to 8 with it; only the set's burst lays the hit's state on the enemies it catches; the mix bonus and the arc at 3 stay the set's. A mob or Will that lands a school hit bursts too, on a player as well.
- SS icons (2026-11-24): a body shows the school states it carries as small 16 by 16 pixel status icons floating over it, lined up side by side, each with a Roman numeral on its bottom right. Built 2026-11-24 (`SchoolStateIcons`). The builder's calls: the icons are the states' mob-effect art, a third of a block wide; a fixed left-to-right order; Veiled and the Conductive Mark show nothing; the row hides behind walls and behind the mob's own head.
### Parked

- CN-3 (2026-11-13): Vascular Dowsing's veins toward ore wait for a later visuals pass.
- D-26 (2026-11-13): Lux's missing Summa entry waits for the Canon Memory rework, then goes to the next balance pass.

### Architecture rules (`AGENTS.md`)

- "A caster chooses targets through `ManipulationCombatHelper`: `canHarm(player, target)` is the strict rule, `canHarm(caster, target, Reach.X)` asks a named wider preset (the two Monster filters reach any monster but the caster's allies, G-2b; area damage from armour, Still Arts, Sheolic and Saprovitta asks the strict rule and names the player in its damage source, F-16), and `canHarmFor(source, target)` serves constructs, summons, projectiles and effect holders. A `Monster.class` gather passes `canHarm` in its own arguments (`CombatTargetingGuardrailTest`)." G-2b and F-16 were approved on 2026-11-13 and built on 2026-11-14 (P08), so no move to `Reach.STRICT` is pending: the two Monster filters no longer match the caster's allies, and the armour, Still Art, Sheolic and Saprovitta area hits ask the strict `canHarm` and name the player in their damage source.
- "Manipulation implementations live under `common/manipulation/<temper>/`; many also define Drudge AI helpers with `setDrudgeAction(...)`, and what an entity (a Will, Vesper) does when it casts one is attached the same way with `setEntityCast(EntityCasts::x)`; `EntityManipulationEffects.cast` only applies the shared rules (`EntityCastGuardrailTest`)."
- "Particle data is built through `common/particle/HemoParticleData`. A particle that carries only a colour uses `ColorParticleOptions`... `ParticleDataGuardrailTest` lists the other data classes and rejects per-factory `createData` helpers."
- "Render types are built once: a static constant, a school material from `SchoolRenderTypes`..., or a `SeededRenderTypes` holder keyed by seed... Never build a `RenderType` per call or per frame; `RenderTypeCachingGuardrailTest` rejects it."
- "School and rite material vertices (U = shape tile, V = seed tile, alpha × 255) are written through `client/render/world/MaterialQuads`; wrap a seed with `MaterialQuads.seedTile`, never `floorMod(seed, 127)` (`MaterialQuadGuardrailTest`). Ferric and the Outpouring surface marks write through it too; no class keeps its own tile constant." (V-3b and V-3c, built 2026-11-14.)
- "Client animation time comes from `client/render/AnimationTime`: `partialTick()` (reads 1 under `/tick freeze`), `partialTickWhileFrozen()`, `gameTime(level[, partialTick])` and `age(entity, partialTick)`... Every world, item and armour animation freezes under `/tick freeze`, inventory slots included (A-4)... Only screen chrome, the dimension veil, pose cache stamps and the rite bar's ease read the wall clock, each listed with its reason in `AnimationTimeGuardrailTest`." The guardrail lists 17 wall-clock classes (built 2026-11-15).
- "Third-person player poses apply through `client/player/PlayerAnimationRegistry.THIRD_PERSON`, in its listed priority order (staff planting, offset reset, casting, then the first claiming pose of microscope, vial injection, syringe draw, torch breath, living-weapon stroke, blood guard, strand stroke, Venous Cling, Staff grip, then the warp chair); `MixinHumanoidModel` calls only the registry. First-person hand renderers keep their pinned `RenderHandEvent` priorities (`PlayerAnimationGuardrailTest`)." The blood guard and Staff grip entries joined on 2026-11-25.
- "A held manipulation that is not a lash is its own `VerbSculpting` class with its own mechanic (a beam, a dome, a hand of ice, a thrown javelin, a needle volley, a live run, painted fire, a run of blades), never a second user of another's kit and never a recolour of one (the owner's ruling of 2026-11-12, UN-5)." The lash bullet beside it in `AGENTS.md` names `LashProfile`, `LashStyle`, `LashTuning`, the whip aim, the capped view, the tap, `HeldSkills` and the `StrandCue` bits (pasted 2026-11-15, CQ-13).
- Visual timing never gates gameplay: the server owns windows, damage and cooldowns (`MANIPULATION_VISUALS.md`, casting v2 spec §3).
- A player pays blood only through `BloodAccounting.pay` or `payUpkeep` (`AGENTS.md`); rank gates through `ManipulationRankGates`, family mastery through `ManipulationFamilyRegistry` (plan §8).
- Plan §9, answered 2026-11-06 (D-19): Animus stays the larger default school; Thread Ripper is a Circus-only reward (no weaving recipe; the Ringmaster's Liberation route is its only source); Saint canon memories do not count toward school tier coverage; the Sanguine Tempest's extra Neurotic enzyme is removed, so its recipe is the Blood Cloud baseline plus its stage. Moved families need no migration note: the mod is unreleased, so a change to player data needs no migration (`AGENTS.md`).
- Mind Broken adds a 15% cost contribution (`mind_broken`, EFFECT) to every manipulation (D-3, 2026-11-06).
- A Sculpting is attached at registration and run only by `SculptingDispatcher`, which names no manipulation; a verb chain asks it after founder initiation, Saints, Wills and Cardinal Rites and before the plain verb's endpoints (`SculptingGuardrailTest`, core-loop Track 1). Since 2026-11-25 two more runners pay a `VerbSculpting` pulse through `tryPerformVerbPulse`: `MovesetDispatcher` for the weapon grip's held slot (through `SculptingDispatcher.run`), and `MoveService` for the movement key's rush, root, throw and haul.
- A weapon-grip slot is attached at registration as a `MovesetKit` (`setKit` only in `ManipulationInit`), resolved by `Moveset` (the Cradle's heavy family's kit, then plain blood's base) and run only by `MovesetDispatcher`; the moveset package names no manipulation (no id, no manipulation class: what an R press does is declared on the registration with `setKeyPress(KeyPress.REFUSES | WEAPON_FORM | VERB_HAND)`, read by `ReliquaryPool`; closing pass review fixes, 2026-11-26; and since the minor findings were closed, no school package's class either, imported or named in full: the plain guard opens Riposte's parry through the `GuardParry` registered with `Moveset.registerParry`, and the movement key reaches the rush's look, Venous Cling's root and the Tendon Line through the `MoveParts` registered with `Moveset.registerMoveParts`, both in `ManipulationInit`; the one shared rule it reads is `ductilis.Paralysis`, the paralysis status every cast asks), and outside it only `SculptingDispatcher` reads a kit. A `Sculptings` factory either answers a verb or sits in kits, never both (`MovesetGuardrailTest`, `SculptingGuardrailTest`; 2026-11-25). Since the stage 3 framework (2026-11-26) a slot resolves through `SlotResolution` (the active family's kit, the active Temper's known school move, plain blood); a school move is registered with `Moveset.registerSchool` only in `ManipulationInit`, the moveset package names no Temper either (no `EnumBloodTemper.X` literal), and a family's chosen variant is read through `Moveset.variant` (`MovesetGuardrailTest`). Since 2026-11-27 the active Temper and heavy family are the Cradle's (`CradleMoveset`), never the radial's selection, and R casts the one selection (`SelectedCasts`).
- Sculptings are for players: no entity cast, Will, Vesper or Drudge action reaches the dispatcher or a Sculpting, so the entity-cast fingerprints are untouched by any conversion (`SculptingGuardrailTest.noEntityIsRoutedThroughASculpting`, core-loop Track 2).
- An infusion recipe that names a `sculpting` is that Sculpting's alone; plain Blood Infusion ignores it. The brazier's transmutation rite comes after the Memory, Scar and Living Weapon Graft rites and accepts only offerings none of them accepts, so the scar-teaching lifecycle is untouched (core-loop Track 2).
- Every R cast and Sculpting pulse pays Temper in its primary school through `TemperCharge` (core-loop Track 4): the pool, then one catalyst, else dry. Nothing is refused for want of Temper; a dry cast costs x1.25 and hits x0.9, a dry Sculpting pulse costs x1.5 and works at x0.75 (CL-10). Conjurations and Staff weapon forms are exempt (`chargesTemper()`; a swap into a form burns 1 Temper, CB-25), as are Drudge actions, entity casts, the Crawling Choir echo, Still Arts, Thelemic memories and weapon-form melee (`TemperGuardrailTest`).
- Plain Projection at a passive animal doses it (Sanguine Fertility, then taint); the link sits right after the Sculpting and ahead of the block endpoints, so an animal in front of a machine takes the stream, and between doses it holds the stream without paying (core-loop Track 5).
- A manipulation's Sculptings of a verb claim in order: narrow ones (`addProjectionSculpting` / `addAbsorptionSculpting`) in the order attached, then the main one (`setProjectionSculpting`). A held channel already open keeps the channel ahead of all of them, so a strand swept over water stays a strand. `SculptingDispatcher.selected` names the main Sculpting; the channel HUD prices the one that claims (round two P4; `SculptingGuardrailTest` reads both `set` and `add`). Since stage 2 (2026-11-25), with nothing selected on the tool ring, the dispatcher asks every known memory's Sculptings through `answersUnasked` in the order `UnaskedSculptings` holds, drops an unasked candidate whose block `ReceivesBlood`, and asks none while the player sneaks; `selected` then falls back to the claim that answers. `UnaskedSculptings.register(` appears only in `ManipulationInit`, `answersUnasked` is asked only by the dispatcher and `UnaskedSculptings`, and `ReceivesBlood` is the only class that decides what receives blood (`SculptingGuardrailTest`).
- A strand is a held channel (`VerbSculpting.holdsChannel`): it claims open air, a creature or a plain block once, at its first paid pulse, and keeps the channel wherever the aim goes until the use stops or a pulse goes unpaid; a block that takes blood (`StrandSculpting.takesBlood`, which since stage 2 asks `ReceivesBlood`) is never claimed, and rites, Saints and Wills still claim first every tick (core-loop Track 12).
- Plain Projection into water pours chum; it is a link right after the final pick finds water, ahead of structures, the Condenser, infusion and reservoirs, so blood is never poured into a pool on water (`SculptingGuardrailTest` pins its place; core-loop Track 7).
- The projection chain ends in a pool (since 2026-12-06; a 4 mL stain before): blood that no rite, Sculpting, block endpoint, structure, Condenser, infusion recipe or reservoir takes is poured, 4 mL every 4 ticks, into a pool where it is aimed, on any surface, as the player's own blood (`GroundNetwork.stain`; [GROUND_BLOOD.md](GROUND_BLOOD.md)). The ground's own claims (ash trail, vein node, gouge run) come right after the block endpoints, and the Absorption chain takes a mark back up right after the Sculpting (`SculptingGuardrailTest` pins both places; core-loop Track 6).
- The Staff's crawl mining and the Talaromyces scar share one ore crawl (`OreVeins`, a `CrawlSession`), whose breaks go through `PlayerBlockEdits.breakBlock` with the scar's own tool or the Staff's plain ring-tier tool; Lode Draw and Hewing claim only what that tier can harvest, so a too-hard block falls through to the plain verb (core-loop Track 8).
- No Living form takes an enchantment or has durability; the digging forms pay `living_dig` per block in full or dig as a bare hand (core-loop Track 8, CL-16).
- NQ-09-2 D (2026-11-14): Prismatic Reproof's R cast reuses the cut spray's prism-ray art; Synaptic Jolt gets a fresh design that covers its held form too, which draws only stock bolts today. Not built yet: it rides with the 09 T11 batches 8 and 11.
- CQ-56 (2026-11-14, accepted default): a watcher's client keeps reading the caster's unsynced skills for reach and claims. Skill levels are synced only if the two-client session (PR-25) shows a strand landing off.

## Calls made without the user

These are still unreviewed. A call the owner has since kept or changed is under "Rulings that bind".

- **School-state body marks** (2026-11-24). Pressure uses mirrored rows of glossy droplets with a brighter highlight and shallower vein sag at four and five. The Necrosis debt pattern repeats on the front, back and flanks. Three clusters of Lodestone filings check for a pillar belonging to the state owner within eight blocks. Searing grows the molten fissures with burn time and eases each tongue down near its second boundary. Rime bands keep their heights as levels grow and use two to five facets according to girth. Disrupted snaps four bright, wide arcs around the head, holds through the first four ticks and fades by expiry. Illuminated uses a 32-segment crown with eight rays and a faint shoulder rim. The vanilla reveal outline keeps its original color. Obscured uses brow and shoulder smoke. Veiled uses fainter puffs along the silhouette for the third-person caster and for bodies made visible by Illuminated. Rime reads its synced build tick. Other additions without an updated build tick use the client’s observation of the meter.
- **Outpouring** (spec "Timeline"): quick casts peak on arrival with a 1 to 2 tick swell; continuous channels ramp over 10 to 20 ticks; passive and staff-form toggles get a reduced outpouring; cancel draws the blood back. The user did review the first build live (Revision 1), so the per-school direction there is the user's.
- **Engram weaving** (spec 2026-10-15): the {8/3} star geometry, 25 nodes and 56 edges, size by loom stage and the ground drape were the builder's; the four sections of the design were approved in conversation.
- **Verb framework** (core-loop Track 1, 2026-11-10): one credited use per 80 ticks of Sculpting work; a refused pulse keeps the claim; a Sculpting's session plays the manipulation's full sustained cast presentation. The verb key, the one reach and the Staff tap are rulings now (RV-29, RV-30, RV-31).
- **First conversions** (core-loop Track 2, 2026-11-10): a brazier transmutation recipe's `sculpting` names the selected manipulation, read from the selection; Pyretic Forge does not claim braziers on Projection, the brazier's part is the Absorption rite; ores are not fired in place; the retired Constrictor Cord's constricted slow is kept as the binding's tail; Lignum Mortis keeps a crawl when the aim moves within it and fells a crawl that has reached everything at once; the Tendon Line's R press costs nothing and says so. Prices are first values (RV-28; reference 8.0.1).
- **Temper** (core-loop Track 4, 2026-11-10): channels, sustained passives and Sculpting pulses burn by price band since LP-14 (built 2026-11-14); a CHARGED cast scales its rank cost by its charge; a dry charge leaves the pool as it was; the scar "floor that never burns" was built as a slow refill toward 5 x tier (its rate is ruled, LP-13); spores are worth 5; coal and charcoal also render to the Fervent enzyme at 25% (their Temper worth is ruled, LP-15); Temper from a creature is 1 per mL split over its schools; the creeper gained Flammeus, the armadillo Ferric, the bogged Mortem; the blaze stays bloodless to Absorption.
- **Menagerie and research** (core-loop Track 5, 2026-11-10; built to CL-8, CL-12 and CL-13): the leash grows out of Blood Binding's existing Sculpting rather than a new memory, held 60 ticks; leash upkeep a quarter of the creature's maximum health in mL a second; a dose 20 mL once every 40 ticks. Numbers in the reference's menagerie section. Rulings for this area are in [CORE_LOOP.md](CORE_LOOP.md).
- **Strand combat** (core-loop Track 12, 2026-11-10): the snap costs 20 to 40 mL and is paced to one per 5 ticks; accents take no Temper beyond the per-pulse burn; a crack ignores the per-target lockout for its own hit; the draw's damage ignores knockback as the old generic damage did. CL-20 to CL-24 and CL-26 are rulings now. CL-22 was extended on 2026-11-12 with the tap and the charged whip (see the lash entries below). The paces are an open question. The skill line this entry once called unbuilt was built in round two P5. Numbers in 8.0.2.
- **Farming and water** (core-loop Track 7, 2026-11-10): Vital Effusion's Sculpting soaks the soil before it grows the plant, so a gourd takes it. Its home and the chum by plain Projection are ruled (RV-34). Prices in 8.0.1.
- **The ground network** (core-loop Track 6, 2026-11-10): Tenebris went on Blood Eclipse's Absorption with the snuffing; stain 4 mL, rewet 2, refund 2; pulse 15 mL once a second; first values (RV-28). The Sculpting homes are ruled (RV-34).
- **Living Land** (core-loop Track 9, 2026-11-10): the controller is the Sculpting's session (a held channel), not an entity; `VerbSculpting.admits` refuses a pulse before any price, which Living Land and Venous Cling use for wards, rite spaces, arenas and protected ground; a strike's column comes from the cell about its length from the enemy, so all of it shows; strikes return their blocks to their sockets rather than leaving them where they land; a raise takes its stone from behind the struck block; Hematic Cleats are crafted from hematic iron boots, bone, scrap and Sinew Cord (true only until CN-10 is built); numbers are first values (reference 8.0.1).
- **Known defects, round two** (P3, 2026-11-11): Lignum Mortis, Lode Draw, Pyretic Forge, Hematic Hewing and Vital Effusion refuse in `admits` (CQ-2). Crimson Flame Conjuration and Furnace Veins edit through `PlayerBlockEdits`, so a claim's place or break event refuses them; a Living Flail's frost is its thrower's edit and a head with no player owner changes no terrain; the Silver Dawn cleanses only what its caster may change. The check on every pulse, Hewing's struck-block check and the 6-tick pace grace are rulings now (CN-13, CN-14, RV-49). All in [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md).
- **Visual fixes and onlookers** (round two P11, 2026-11-11; the owner asked for everything built and tunes numbers later): the Tendon Line's cord is drawn for every player whose anchor is set (the anchor now reaches trackers), from the drawn palm (`CellHandStreams.palm`, shared with the strands), as a sheath, a blood ribbon and a pale seam with one sinew wound along it and a clot at the root; slack it sags 0.22 blocks, hauled it pulls straight and throbs faster, and the cell hand pours no stream while the line claims (`VerbSculpting.drawsOwnStream`). Pyretic Forge no longer plays the Flammeus outpouring (`presentsCast` false): a heat tendril from the hand each pulse and a forge bed at 0.45 size sunk under the heap (0.8 at a fired block) with ember licks off its rim keep the ore and ingots in view. Another player's client draws a caster's stream where it lands: `VerbPresence` sends both reaches, the active verb and the selected manipulation to trackers while a verb is channelled. A refused claim bars the reticle in bone and reads "Refused" (`VerbRefusalPacket`). All in [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md). Other players seeing the cord is ruled (FX-9). The refused-claim mark and Pyretic Forge without the outpouring are owed a look (CQ-57, CQ-58).
- **Strand skill line and second-wave strands** (round two P5, 2026-11-11): built for seventeen strand memories: six skills (Free Hand is the pace skill, Second Strand the off-hand twin), the twin's per-form effects, every spray pulse counting as an accent for Whipcrack, Cruor Javelin as Congeatio's jet, and a plant's flood along a wet stain. Only the three lashes are strands since 2026-11-12. Ruled from this entry: the skills' Degrees (CQ-21), Blood Binding's brand (CQ-24), and on 2026-11-14 the skill line (CQ-20 B), the twin (CQ-22 A) and the thrown javelin (RV-58). Record: `archive/tracks/core_loop/BUILD_LOG_ROUND2.md` P5.
- **Second-wave Sculptings** (round two P4, 2026-11-11): the mendable list is iron and snow golems not targeting the caster (CQ-17's answer was unclear as written); Furnace Veins' bank (radius 2, at most 8) with no faster cooking; Carrion's yields for flesh 2, bone 3 and skull 10 Mortem. Ruled from this entry: RV-51 to RV-55, RV-75, CQ-16, CQ-19. Record: `archive/tracks/core_loop/BUILD_LOG_ROUND2.md` P4.
- **Lash rework** (2026-11-12; UN-23, UN-25, UN-26, UN-27): every `LashTuning` number (four changed from the plan after a rope simulation); the casting client reads the flick and tells the server; the whip returns to the crosshair in about half a second (this reverses "only the fade brings it back", after the owner's video); the fade runs at a fixed rate; a left-click release cracks at the first body on the look line; no refusal message for a flick; no charging pose; the orb 1.4 times larger; the throw drawn 2.5 times tighter; release needs half charge.
- **Lash signatures** (2026-11-12; UN-24): every `LashProfile` and `LashStyle` number; each Gloam tail lands two fifths of the blow, 2 ticks apart; only the third tap of a chain lays the tap's state; ambush reads only from behind or in the dark, not a body already Obscured (UN-8, ruled 2026-11-14 and built 2026-11-15); Searing's throw is not slower; the hold is Slowness VII; the sweep's return is once a tick, not per body.
- **Rebuilt held manipulations** (2026-11-12; UN-28, UN-29): all prices and paces; the javelin breaks on a body and sticks only in blocks; the Ferric run is steered by the look's ground point and looks through creatures; the dome draws ribs of dark and hides everyone inside from afar; the beam passes through bodies and only the flash wounds; the volley is drawn as a crown ahead of the face; Second Strand, Taut Line and Deep Brand were left with their lash halves.
- **Cast economy** (overnight P03, 2026-11-14): a dry Staff form swap costs x1.25 blood, read from CL-10; the 0.4x floor is one ledger line and also holds under lash tap, snap and Sculpting pulse prices; a logout during Endless Hour restarts its cooldown; Exsanguinate's 25 mL kill bounty still comes on top of the refund; "a tank" for Staff rings is anything that keeps the blood to be drawn back.
- **Verbs** (overnight P05, 2026-11-14): CN-13's cost: the NeoForge break event fires on every pulse of a held block channel, about two a second, so a claim mod that messages on refusal messages each pulse.
- **Combat rules** (overnight P08, 2026-11-14): the four attributed area hits now reach attacker-side handlers, kept as built: with Penumbral Drift selected such a hit ends the drift channel, and while channelling it is multiplied by 1.5; an Absolved caster's Autoimmune Edge gains the +2 against Hemomancy mobs. A Drudge whose owner is offline or in another dimension falls back to team and vanilla `canAttack`, so it can hit the owner's puppets then.
- **Particle sweep** (overnight P16 to P18, 2026-11-14): every count, size and speed is the audit's starting value. The builder's own calls: the Incubator craft sends 2 pale spore puffs a tick, not a 20-particle poof; the Morphling Polyp's consumed puffs come from the server with a 0.2-block spread (the old client branch was dead code); the Circus Acclimating glow spawns 22 ticks of drift ahead so it still drifts to the player; audit rows that asked for a ring, a fall or an outward burst kept the old random spread (swap only); the Incandescent Enzyme sprite's tips were repainted in the outline colour.
- **Raised school-state caps** (2026-11-24; SS-1, SS-2; built): a full Edacious set raises the cap on the Pressure and Rime levels its wearer builds from 3 to 5, asked from `SchoolStates.cap`; a build never lowers a standing level; save, sync and a hit's application hold up to 5. Living Blade's rupture and the Ferric shatter fire from 3 levels up and spend every level: rupture 2 a level, shatter 4 at three and 1 more for each level above. A full Rimebound Sentence still sets 3. Rime's slow stops at level 3 (`ManipulationStatusEffect.modifiersStopAt`). Pressure's drops are spaced by their number and Rime's bands closed up to fit five. The owner ruled only that caps are raised and that bosses take them; the set, the numbers and the finisher rule are the builder's.
- **Edacious Gorge** (2026-11-24; SS-3, SS-4; built): the owner ruled only "whichever is deepest". The builder made depth one scale of 0 to 5 (levels for Pressure and Rime; Necrosis 1 plus 1 for each 1.5 of debt; Searing its seconds left to 4; the on-or-off states and the Conductive Mark 1; Veiled never), a tie going to the hit's own school and then a fixed order, and the payoff 6% more damage a point to 30%, on direct hits only, spending nothing. Bloodburst's needles are left out. The name Gorge is a working name (SS-14).
- **Phantasmal readings** (2026-11-24; SS-5 to SS-8; built): the owner ruled a modest bonus for any mix and major reactions on opposites. The builder set 5% a state to 20%; one burst for all three bursting pairs (for a wearer 3 plus depth to 8, half within 3 blocks, one level of the hit's own state on each enemy caught, a 60-tick gap a body; the baseline burst for everyone else is 1 plus depth to 6 with no state laid); the conductive arc as the Ferric and Ductilis reaction at 3 for a wearer; finisher, then burst, then arc; no reaction from a state laid without damage; a dry cast's burst is softened as its hit is. The burst uses each school's existing payoff visual. Masquerade's echoes do not react. The name Antithesis is a working name (SS-14).
- **The switch reward** (2026-11-24; SS-9; built): the owner asked for a lesser reward "in efficiency or bonus stacks". The builder made it a fill of 2 Temper of the new school for a different school on a different enemy within 100 ticks, once in 20 ticks and once an attack root, for any player with no set. A fill, not a discount: a discount is spent on a cheap Sculpting pulse, has no rule beside scars, and a full pool never shows it. A late projectile counts when it lands. Recorded in [CORE_LOOP.md](CORE_LOOP.md) as a sixth Temper source.
- **Bosses and the school-state readings** (2026-11-24; SS-10; built): the raised caps, Gorge, the mix bonus, the bursts and the Sheolic charges all reach bosses through the defences they already have, for the states they accept. Disrupted is still refused. No boss has a rule of its own; Hemorath takes his 60 feed for each new Pressure level, now up to 5.
- **Sheolic charges** (2026-11-24; SS-11 to SS-13; built): three triggers, all needing the full set: a charged enemy's landed hit spends one charge, a kill within 16 blocks pays all, and starting Bastion Stance harvests every enemy within 8 blocks. The wearer's own hits and a timer were left out, so finishers keep their setups. 4 seconds a charge to 20, always level I. The owner ruled Ferric Resistance and Ductilis Haste; the builder chose Animus Regeneration, Mortem Absorption, Flammeus Strength, Congeatio Clotted Footing (a new effect, knockback resistance +0.5, with a stand-in icon), Lux a cleanse and Tenebris Veiled, and the spend order (least time left, Mortem last). A stronger or endless bonus from elsewhere is left alone. In multiplayer a wearer spends levels another player built. Crimson Retribution is unchanged.
- **The blood moveset, stage 1** (2026-11-25; every row is also a BM row in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md)). The design's own eighteen calls are listed at the end of the spec and came with its approval (BM-39). The builders' calls, from the task ledgers in `.superpowers/sdd/2026-11-25-blood-moveset/ledger/`:
  - *Foundation.* The weapon grip's paid pulses still age the Staff (ring blood), since ring growth is not pouring into the world; the Staff pours no cell stream in the weapon grip; Synaptic Jolt was split, the creature jolt a heavy strike and the conductors an open-grip tool; an unknown Riposte says nothing on the guard key (the plain block still works), an unknown Blood Lash says so once for the light and heavy strikes (BM-32, BM-33).
  - *Guard.* Raising the guard with Riposte ready starts Riposte's own cooldown, which a landed parry shortens as the cast does, so mashing blocks without parrying; the window arms only when Riposte is known, off cooldown, aligned and affordable, and stays open to its end after the guard is lowered; a landed parry pays through Riposte's own pulse (cast gates, cost ledger, Temper, one credited use, and the Sculpted first if not yet held); a parry whose charge fails drops the guard (BM-12, BM-13). The first second's upkeep is paid at the raise; a guard that ran dry cannot be raised for 10 ticks (BM-14). The arc is measured from the head's yaw on the ground plane; explosions, falls, thorns, shield and invulnerability bypasses and a school's area or lingering hits are not blocked; the block is the first defender, before the body's reductions; an unaffordable block lets the hit land whole; no block while paralysed or under the Unstained power lock (BM-15). A family change mid-hold ends the plain guard (BM-17). The look: an open fan of five ribs over the off forearm with the Staff arm low, a struck flex read from `hurtTime`, Riposte's strike burst and its parry or swat sound quieter and lower on a block, no raise sound, the first-person fan shrunk after the stills (BM-16).
  - *Movement.* The key works in the weapon grip or with a weapon form, not in the open grip (BM-18). A press while clinging leaps along the look and pays as a rush (BM-19). The client predicts the rush and the leap only when its copy says the server will pay, and a refused predicted rush is not corrected; the latch and the haul are the server's (BM-20). A haul becomes a cling only near its end (2.5 blocks, or 10 ticks after the line lets go); the cling takes the face the look points into first, never a block's top (BM-21). One credited Blood Rush use per 80 banked ticks of rushing; the rush shows Blood Rush's own visual and cast sound; the throw says nothing; an unknown Venous Cling or Tendon Line silently drops out of the latch (BM-22).
  - *Pins and the ring* (superseded by the owner's correction of 2026-11-27; their rows are deleted). Roles from a memory's traits (base, ring, pin-only), "an R press that only refuses" read from four classes; Conjure Staff needs no pin and is cast at once from the radial's inner band (BM-23). Pins are set only at the Reliquary by a right click on a carried memory, skipping keys another entry must keep; a pin can be taken from a ring entry but not from a pin-only one (BM-24). A Thelemic tincture on a pin turns on and off; on a sneak pin a press while it is on arms overexertion (BM-25). The radial's centre clears the family only on a click; picking plain blood restores the Staff from a form; an R-only entry on the ring is refused with a line (BM-26). A pinned form not yet unlocked does nothing silently; both keys charging share one clock; a replaced tincture hands its pin on (BM-27).
  - *Open grip.* The attack button starts the Staff's use directly, so it never opens or uses a block; the verb is fixed for a hold; a held attack button restarts Absorption every 4 ticks; a sneaking left click does nothing but engram tracing; the Morphling tap needs Projection active (BM-28).
  - *Families.* Blood Shot fires only on a real release with the weapon grip still held; the Mortar falls back to the quick shot while it cools, Guided never falls back to plain; the Mortar's threshold is its own charge; the free charge pulses run at cadence 1; the hold claims any aim and pours no stream (BM-29). Its charge has no tell but the cast presentation, and the Mortar-ready cue is a vanilla stand-in (BM-30). The javelin's click recall pays nothing, needs only a living, unparalysed caster and keeps Absorption's reach; a refused recall falls through to the whip (BM-31).
  - *HUD and poses.* The panel's layout, binding, icons, letters, faint unlearned memories, grip mark, form view, hidden stale pins, cooldown sweep, shrinking names and the short verb names; the reticle names the held slot; the open grip's pose (BM-34 to BM-36).
  - *Teaching.* The words for the inputs, the R key's name, "An Extension of Oneself" as the focus the blood fights through, the Hermit's verbs lesson left as it was, and no Liber page of its own for the weapon grip (Strands carries it) (BM-37).
- **The blood moveset, stage 2** (2026-11-25; every row is also a BM row in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), judged in the PR-32 sitting). The design's nine calls came with its approval (BM-41). The builders' calls, from the task ledgers in `.superpowers/sdd/2026-11-25-blood-moveset-stage2/ledger/`:
  - *What receives blood.* Every blood endpoint, lit or not, a Working craft's subject frame and, at the struck face, the ground's marks; a lash shares the rule, so it no longer claims an unlit brazier; Synaptic's conductor through the struck face is refused when it receives blood (BM-42). The guard holds only for unasked answers; a selected memory keeps its full rule (BM-43).
  - *Unasked claims.* The ground-cover tag adds short grass, fern, seagrass, rooted dirt, netherrack and glow lichen to the spec's grass, moss and nylium (BM-44). Candle cakes count as candles, a waterlogged candle does not, and lit Lux traces and gouges are ground marks the snuff never takes unasked (BM-45). A creature the Tendon Line may not lead is still claimed, refused unpaid, so dosing an animal needs a sneak; Synaptic never answers a creature (BM-46). Every claim is decided alike on the client: who leads a creature is mirrored to its trackers (`PacketSyncMenagerieLeash`), a Ferric construct's maker is read from its synced owner, and Sanguine Mending claims any injured unowned golem and refuses one hunting a player unpaid, since whom a golem hunts is the server's to know (BM-46).
  - *The tool ring.* In hand with the Staff open or a cell hand in the main hand, decided by the server; the cycle in learned order then nothing; a selection ends a held channel; a verb pick clears the tool selection; cleared only when forgotten (BM-47).
  - *Loadout.* A tool memory with an R cast is pin-only; upkeep puts an unpinned one down without a free pin, a Synaptic pattern pins it; a learned tool-only memory is not auto-equipped; no migration of the old shared selection; the Reliquary's bone frame and refused drop (BM-48).
  - *Preview and HUD.* The mark's size and place, the plain mark also for a dose or a draw, nothing on an infusion input, hidden while anything is used, first person only, each cell hand its own verb, "The target decides" on the panel (BM-49).
  - *Teaching.* "The open grip's wheel", no new tooltip lines, the Hermit's trick line, the Vicar's lead line, the tutorial's cycle line, the Overview's price line (BM-50).
  - *Builder's note.* Pyretic Forge fires floors of its recipe blocks unasked, as the spec's table says (BM-51).
- **The blood moveset, stage 3 framework** (2026-11-26; built on the owner's standing instruction with no approval gate, so the framework spec's own calls are builder's calls too; every row that changes play is a BM row in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), judged in the PR-33 sitting). From the task ledgers in `.superpowers/sdd/2026-11-26-moveset-stage3/framework/ledger/`:
  - *The plain block stands in* when a guard claims nothing at the aim (BM-2, built as recommended; under "Rulings that bind").
  - *Weapon forms.* Only a use that reads sneaking keeps sneak and use, so eight forms guard and the sickle does not; a form without a known school guard raises the plain block; a form's guard walks at vanilla's item-use pace and shows nothing to onlookers (BM-53).
  - *Movement.* The school movement is not asked while clinging; with a form out only the school answers; the press is sent unpredicted (BM-54).
  - *Holds.* A changed answer ends the hold rather than switching mid-hold; the light tries family, school and plain in turn (BM-55).
  - *Families.* Shift and release in the fan pins a form on its own; a carried form keeps a pin; a form whose baseline is not available stays its own entry; a stale variant is kept; Blood Needle is a ring family whose heavy is plain until the Lance is chosen (BM-56, BM-57; superseded by batch A).
  - *Reliquary, HUD and radial.* The moveset row's chrome, size and Animus owners, no repeat of a row memory in the grid, slot-by-slot tooltips, the two-line memory header; the HUD shows only what answers now; the radial lists four slots and their sources; every radial's centre text wraps by word (BM-58, BM-59).
  - *Roles.* `SCHOOL` needs a kit move for its slot and no heavy; an unpinned one is put down, freeing the two Ramparts' slots (BM-60).
  - *No play change:* the Loom coverage test covers every registered memory, not only slot owners; `registerSchool` takes the Temper explicitly; the variant is a `familyVariants` compound written to every save, empty or not; the variant packet has no rate limiter (it needs the Reliquary open, like the pin and equip packets).
- **The blood moveset, stage 3, batch A** (2026-11-26; Animus, Flammeus, Congeatio, Ferric, on the owner's standing instruction with no approval gate; every row that changes play is a BM row in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), judged in its school's sitting, PR-34 to PR-37). From the ledgers in `.superpowers/sdd/2026-11-26-moveset-stage3/batch-a/ledger/`:
  - *Animus.* The tide's claim, dry gather, carry, throws and pickable riders (BM-62); the heave's tug, price and silent refusal (BM-63); the slab's own blood source, projectiles, claim and walking foot (BM-64); the cloud becoming the Tempest, the parry's Pressure, the Avatar's one pin, the cloud carrier's z 0 fix (BM-65); the looks drawn from synced entities and the silent cloud, heave and fall (BM-66).
  - *Flammeus.* The sear's share and flat price (BM-67); the jet steered by the press's input (BM-68); the hang and plunge (BM-69); Cautery's per-tick pulse priced on the upkeep tick (BM-70); the vent's path and dry vent (BM-71); the seed's first pulse at the claim (BM-72); a stop of the Staff's use counts as a release (BM-73); the vent's sourced sound (BM-74); the looks, the drunk projectile's fire put out, the replayed launch cue and licks kept off the eye (BM-75).
  - *Congeatio.* The string's Temper, Rime before the blow and the hurt grace (BM-76); the Grasp's free window, its search and the gestures paid through their R casts (BM-77); the course's clock, kick rules, lay-ahead and glide end (BM-78); the Bloom's blow and the Wither, the Rampart's chill (BM-79); the looks and the frost kept off the caster's own eye (BM-80).
  - *Ferric.* The needle count on Lodestone's entry, lodging, homing and the Lance pin (BM-81); the run's start, the pillar, the forks and the late-start guard; Ferric Rampart's level 1 opens nothing (BM-82); the Retort's melee rule and unpaid blows (BM-83); the Recoil's wall speed, shove and client guess (BM-84); the looks and the first-person flick (BM-85).
  - *Asked then, built since:* whether Animus's plain tap lays Pressure (BM-61; built as recommended in the closing pass, BM-117). *Work left then:* a re-tap inside a cadence of the last pulse (BM-86, closed by `opensAtOnce`, BM-121), the GameTests the designs list (BM-87, written in the closing pass; its review scene's pond and drop are left), the first-person Staff-head anchor (BM-88, measured right on 2026-12-05).
  - *No play change:* the protocol went to 65 though no payload changed (new `ManipulationVisuals.Form` constants and the `SEAR` accent are sent by ordinal); the main compile's forked javac got a 2 GB heap in `build.gradle`; `MovesetTuningScene.select` holds the scene filter so the dedicated GameTest server never loads a client scene; review clients that selected the re-homed Ferric forms now select the baselines; `ManipulationCastSoundsTest` lists the five sourced cast events.
- **The blood moveset, stage 3, batch B** (2026-11-26; Ductilis, Lux, Mortem, Tenebris, on the owner's standing instruction with no approval gate; every row that changes play is a BM row in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), judged in its school's sitting, PR-38 to PR-41). From the ledgers in `.superpowers/sdd/2026-11-26-moveset-stage3/batch-b/ledger/`:
  - *Ductilis.* The tap's own price and every click taken (BM-96); the sheath's pool, whole points and stand-down (BM-97); the Current holding the channel, its reach and the Storm's seed (BM-98); the Command's puppet, its marks and the accent that lets it go to cast (BM-99); the run's contact, presses, shared cooldown and client guess (BM-100); the looks, the kept Marionette thread and the sound (BM-101).
  - *Lux.* The glint's taken clicks, misses and the block-reach rule (BM-102); the focus, the Verdict's price cadence and the Reveal (BM-103); the pane's per-tick upkeep, search, redirect and dry lockout (BM-104); the glide's pull-up, drag, overrun check and the Wake's channel (BM-105); the looks, the borrowed wings and the sound (BM-106).
  - *Mortem.* The cut's dry and short readings and taken clicks (BM-107); the Hunger's window, broken tether, tear and the communion as a kit offer (BM-108); the pledge's upkeep, window, damage type, clock and cleared readout (BM-109); the walk's velocity, presses, lying and unseen rule (BM-110); the looks and the silent cut, bite, tether, wrench and rise (BM-111).
  - *Tenebris.* One shade rule for every reader, the client's sky, the slip's price, same-striker meet, opening and HUD (BM-112); the step's unpaid press, landings and guess (BM-113); the shared quick window, the cone at rest, the seam and the Well's charge (BM-114); the looks, the slip drawn through its own Veil and the borrowed sounds (BM-115).
  - *Asked then, built since:* Dead Pledge's logout save (BM-89, an attachment since the closing pass, BM-118) and a Synaptic pattern's school memories (BM-90, pinned since, BM-119; gone with the pins on 2026-11-27). *Work left then:* GameTests written narrower than designed (BM-91, written in the closing pass; the communion's click in the fan is left), the tidy moves (BM-92, done), a stray bolt in the Command's stills (BM-93), the tuning client's side camera and accent press (BM-94), other client readers of the sky's light (BM-95).
  - *No play change:* the protocol went to 66 (two payloads, sixteen `Form` constants by ordinal); Ductilis's family Sculptings read their forms from `ManipulationInit` directly rather than through a `Forms` record (BM-92); `RadiantWakeManip` names its session methods `clearChannelling` / `forgetChannelling` so they do not hide `BloodManipulation.clearSessionState`; `MovesetReadouts.clamp` and `LuxFocusRules.clamp` are listed in `EasingCopyGuardrailTest` (each differs from `clamp01` on a non-finite input); `VesperManipulationCoverage` carries four more English reasons (allow-list 37); the GameTests build their shade room inside the template rather than an `.nbt`; `StrandGameTests` lends the jet to Lumen Suture and the pattern test pins Prismatic Reproof, the two memories left with no kit.
- **The blood moveset, stage 3, closing pass** (2026-11-26, tasks C1 to C8; ledgers `.superpowers/sdd/2026-11-26-moveset-stage3/closing/ledger/`; every row that changes play is a BM row in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), BM-116 to BM-123, judged in the sitting it names).
  - *The Reliquary as it plays* (C1, BM-116). The gesture table is one pure class in `common/init` (`MovesetGestureInit`, one table per kit owner) that the kit carries, so JUnit reads the same data the kit holds. A real variant is per member, not per family: the needle Fan and the Hunger's communion are choices, the Lance and Exsanguinate ride gestures in the same families. The server refuses a gesture form as a variant (`variant.no_choice`); stale stored choices are left alone. Two memories on one input are two rows (an "or" row whose line says the condition), not merged. Gesture names and lines are the builder's wording, about 40 characters, and the pledge's say "pledged" and "owed", never "debt". Plain blood's guard row is owned by Hematic Riposte (the block needs nothing learned). The HUD reads the table only for the rush pip.
  - *Four defaults built* (C2; BM-117 to BM-122, not the owner's rulings). The tap's Pressure is a lash trait (`LashStyle.primes`) on Blood Lash's registration, the parry's 120 ticks, under an Animus family or none (with Blood Lash itself selected it lays). The dead-pledge attachment is not copied on death, and an old `PlayerPersisted` value is dropped, not migrated. A pattern's left-off notice goes to chat. `opensAtOnce` went only to guard and crest openings whose re-raise a cooldown or upkeep prices; heavies whose first pulse is an attack still wait. A form's guard is the Projection channel, as the Staff's weapon grip is.
  - *The Loom* (C3). A gesture owner is checked as the Reliquary reads it (its row lit, the slot still answering), not by driving each input, which the per-school GameTests do. A Saint gift a walk reaches has its trial recorded so only the Degree is tried (none is reached today). The Ganglionic and Cortical stages are set through the Loom block's `STAGE` state, not by the upgrade rites. White Verdict is the Cortical weave's memory, since every Perfectus moveset owner is a gesture form. The design-Degree table covers the school moves and the new, re-ranked and merged memories; every other owner is held to its rank.
  - *The designs' numbers* (C4). Damage is asserted as the design's multiplier through the caster's Temper affinity and cooldowns as mastery shortens them, both existing rules the designs leave out. The Edacious repel's 7.95 stands (the design's 7.5 under Gorge, SS-4). The pillar pins by distance across the ground from its axis. A re-aim inside a hold is no free opening for any Sculpting, not a Rampart special case. "Short of blood" for the cut and the walk stays Temper short. The cross-up lands within 0.6 of 1.5 behind; the Gloam tap's tails are asserted equal shares. A second player in a GameTest has its own tick run by the test.
  - *The playthrough suite* (C5). The probes open the grip themselves (`openGrip()`), so a probe holding the Staff in the weapon grip gets the heavy, as a player does; in the weapon grip the harness's verb pick is the radial's inner ring; a select pins R only when the entry is equipped. The Memory of Vesper's three brazier lines now name the open grip; the weapon grip still claims a held use at a brazier.
  - *The client* (C6). The weapon-form shots live in each school's scene (`-PmovesetOnly=<school>-form`). "All known" is every registered memory, the worst case for the drawers. Marker armour stands are refused by the targeting rule itself (`canHarm`, `canHarmFor`), since vanilla never hurts them. A tooltip taller than the screen widens step by step rather than paging. The first-person Updraft slam shot was dropped (it never launched after the hang shot).
  - *The second client* (C7, BM-123). The onlooker harness drives the tuning client's own shots through a `Watcher` hook; the observer is a spectator at the side camera's eye; the side camera's position send is for watched runs only; the 3 to 5 tick lag of fast predicted motion is vanilla's interpolation and is left alone; seven forms' guards are in the run (the sickle raises none). Another player's held use is left to their server on every client (`LivingStaffItem.onUseTick`, `FormGuard.tick`).
  - *No play change:* the final runs (C8) went alone and in order, `test` with `--rerun`, the grid at two random origins and at 487231, -312017 (x % 16 = 15, z negative); the impact map was regenerated with Gradle idle (3,854 rows).
  - *Superseded in part on 2026-11-27:* the variant payload now needs the Staff Cradle open with the Staff seated and is
    paced once a tick; the fan, the moveset rows and the Reliquary's family frames are gone (see the Staff Cradle entry
    below).
  - *The review's minor findings, closed* (C13, ledger `closing/ledger/c13-minors.md`). A school move that heads a family (Umbral Step, the Updraft) opens its fan from its moveset-row socket, so its forms are carried on a pin for their R casts (`FamilyEntries.fanMembers`). The moveset names no school class: the guard's parry is a registered `GuardParry`, the movement key's parts a registered `MoveParts`. An onlooker forgets a Gravewalk it never heard end once the walk could no longer run (`GravewalkRules.forgetAfter`), and when the walker leaves its world. The Recoil's and the Course's client guesses clear with the session. The reaping cut's runs, the slip's strikers and forgetting creatures and the boss binding waits prune as they are written. The key, cycle and radial payloads take a living player's press once a tick per pin (a stop always lands) and call `PinnedCasts` / `RingSelection`; the equip payload needs the Reliquary open. The javelin recall's and the lash sweep's returns are income through `BloodFlowLedger.applyDirectIncome`, recorded and synced, and a recall takes the blood out of the javelin as it returns. Three number-tier forms are BM-124.
- **The Staff Cradle** (2026-11-27; the owner ruled the shape and heard the design's own calls as a whole, so what follows is the builders'; every row that changes play is BM-126 to BM-134 in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), judged in sitting 26, PR-42; BM-126, BM-129, BM-130 and BM-134 were deleted with the correction). From the task ledgers in `.superpowers/sdd/2026-11-27-staff-cradle/ledger/`:
  - *The ring* (BM-126; superseded by the owner's correction the same day, row deleted). One carried list counts both pools; ring sockets are 2 below D4 too; taking a ring family off at the Reliquary only unpins it; upkeep keeps every pinned ring entry even past the sockets and refuses new carries until there is room.
  - *Seating* (BM-127). No Staff, no screen; one Staff per Cradle; a cursor-held fitting follows vanilla on close; a Staff conjured from nothing is bare.
  - *The craft* (BM-128): greater floor, Sanguine Formation, 100 mL, two Bones; a bone block on hematic iron over dark lacquer planks.
  - *The Reliquary* (BM-129, BM-130; superseded by the correction, rows deleted: no ring, no pins). Forms listed on their own beside their family; weapon forms and tools not listed; a family off the ring shaded and refused on the client too; every drop asks for the first free pin; no crest or family frame; base-kit moves point to the Cradle; one "drop to pin" line; the Vanity's one rack round both columns.
  - *The Cradle's screen and looks* (BM-131, BM-132). Four rows in the HUD's order with input glyphs; a 420 by 236 panel in columns of 100, 166 and 134; ellipses; the HUD's icons; a "Staff forms" group; the first carried entry highlighted; no take-off button; the Staff upright in a socket and collar at 0.8 under three bone ribs, lit flat in the screen.
  - *Teaching* (BM-133, BM-134; BM-134's pin wording superseded by the correction and deleted). Two Liber pages at D3 with pickup, craft and use openers; the Artificer's Vanity question rewritten; Cradle and fitting inquiries; the Mnemonist's taught message names both stations; the slot skill names the Reliquary slot; the atlas entry's coordinate guessed.
  - *No play change:* the Vanity's equipment handler keeps 10 slots with index 8 retired rather than renumbering saves; the empty Cradle's update tag carries a `Synced` flag so no client keeps a ghost Staff; review shots retargeted or deleted (`closing-reliquary-carried-socket`); the playthrough harness puts a ring entry on the ring through `StaffRing.request` before it pins.
  - *Closed after review:* the Artificer's fitting check reads the Staff's component wherever the Staff is (BM-137); the Cradle lists a key-only family with variants for its choice (BM-136).
- **The moveset at the Staff Cradle, the radial for R** (2026-11-27, the owner's correction; he ruled the shape, so what follows is the builders'; every row that changes play is BM-138 to BM-142 in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), judged in PR-42 and PR-43). From the ledgers in `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/`:
  - *Setting the moveset* (BM-138). A click on a Temper makes it the Staff's Temper at once; a click on a heavy sends Temper and heavy together; any Temper may be made active; plain blood keeps each Temper's saved heavy.
  - *Which heavy plays* (BM-139). A valid choice; else the first known heavy family of the Temper learned (learning order, so a later learn never changes it); else plain blood's whip; only Animus may keep the whip.
  - *The radial and R* (BM-140). One list (Noetic in wheel order, then each section's Thelemic memory); the cycle key steps all and wraps; the centre clears and, idle, reads what R casts; a selected weapon form goes on only with R (superseded 2026-11-28: no form is on the radial, G flicks it); sneak and R arms a Thelemic overexertion; Conjure Staff on the inner band casts at once; Quick Caster casts a quick memory on selection.
  - *The pool* (BM-141). What has an R cast, a weapon form (superseded 2026-11-28: forms are known, never equipped), and the tools that answer only when selected (Hematic Hewing); learning auto-equips when there is room; upkeep puts down only what could not be equipped now.
  - *The HUD's selected cell* (BM-142). Shown only with the moveset panel; R's key read from its binding everywhere.
  - *The Cradle's screen* (in BM-131). Nine Temper cells in a three-by-three grid with the Scriptorium's sigils; the Avatar listed dimmer for its variant only; locked variants with mastery pips and a Degree numeral; a three-line note that the moveset stays until changed there.
  - *Teaching words* (BM-143): "on R" for what was "pinned"; "chosen at the Staff Cradle" for what was "picked on the wheel"; "with X as your Staff's Temper" for "with any X family in the weapon grip"; the Reliquary names Hematic Hewing as the one sculpting-only memory it equips.
  - *No play change:* `ringOnly` renamed `selectedOnly` (and its fixture, tests and review shots); 27 dead lang keys deleted (kept in `removed_assets/`); old saves' pin and tool-ring keys ignored; review clicks paced 8 ticks apart.
- **Moveset housekeeping** (2026-12-05; seven small work rows of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) closed, the builder's calls):
  - *Known memories merge by name* (BM-52): the known map is keyed by instance and a saved memory is read back as a copy, so a saved copy and a registered copy of one memory could both be keys. `ManipulationFamilyRegistry.normalizeKnown` now merges them first: the first key stays, with the higher mastery of the two. The audit found both real learn paths (`KnownManipulationGrantHelper.addMemory`, `learnAndEquipIfPossible`) and `/hemo manipulations` already refuse a second copy by name; the copies came from tests and review clients that `put` a registered memory into a map loaded from a save.
  - *The R press that only refuses* (BM-6): already built in the closing pass's review fixes as `KeyPress` on the registration (`setKeyPress(KeyPress.REFUSES)`, read by `ReliquaryPool.Traits.of`); no four-class list is left, so no `castsOnKey()` hook was added.
  - *Dead assets* (BM-11): the unread key `message.hemomancy.tendon_line.anchor` is deleted (kept in `removed_assets/lang/`). `ThelemicMemoryRadialMenuItem` stays: the radial shows equipped Thelemic memories again since the correction of 2026-11-27.
  - *Client sky light* (BM-95): `EngramSigilRenderer` and `CardinalFloorConsecrationRenderer` read `ClientLevel.getSkyDarken(partialTick)`, which is worked out from the hour on every call, so neither keeps the hour the world was joined at; `MorphlingAnimContext` works its daylight out from the hour too, and the Morphling home conditions that read light are decided on the server and sent as flags. Nothing was changed.
  - *The Staff-head anchor* (BM-88): measured in `movesetTuningClient` with the remodelled Staff, the anchor (`HeldWeaponPose.top`) is drawn inside the crook's ring in first person: within about 20 pixels of its middle for the flick, and about 25 below it while the cloud's heavy is held (1280 by 720). The first-person mapping is exact at the default field of view. What the playtest note saw is `AnimusMovesetLookRules.FIRST_PERSON_SKIP`: in first person the cloud's thread, the slab's stream and the heave's cord skip their first four tenths so they never wall off the view, so they hang clear of the Staff. The anchor code was not changed; the measuring found BM-155, next.
  - *The stray bolt* (BM-93): it is the cast outpouring's lightning (`OutpouringAccents.lightning`, client side: a tree from the caster's vein exit to where the cast's blood lands), not a `DuctilisLightningEffects` call. A logged run of every Ductilis shot struck it only for Synaptic Storm's release, where it is the built cast look and matches the old Command stills bolt for bolt; in two logged runs the Command's shots struck none, on the server or the client. It belongs, and nothing was changed.
  - *A move's pose begun inside a hold* (BM-155, found by the BM-88 measuring and built the same day): while a heavy or a guard is held the Staff is drawn in vanilla's bow draw, but every school's first-person pose blended from the plain hold, so the Staff jumped about 130 pixels in one frame when a move's pose began or faded inside a hold. The five school poses now start from `StaffHoldPose.base` with the move's own weight: the bow draw at weight 0, the plain hold their offsets are measured from at weight 1, so the full pose is unchanged. Measured frame by frame in `movesetTuningClient` after the change: the Command's hold and the cloud's ease out of the draw with no step over 12 and 31 pixels a frame. Left as it was: a pose that ends at full weight with its hold (the hold's end re-equips the Staff anyway), and one frame in the Current's hold where its pose drops out and eases back in (37 pixels).
- **Planned defaults** (section 2 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md); done unless the owner objects, not rulings):
  - UN-60: the 2026-11-12 ruling on held manipulations takes the id CL-29. CL-28 stays the Temper names.
  - NQ-07-2: the Seraphae Fragment and the Velorum Devotee stay in the boss tag.
  - NQ-07-3: rite sacrifices and Scarlet Mummer attention will read the boss tag; kill blood gain stays Dragon and Wither only. Not built yet.
  - VX-17 (order): the A-row review runs before visual batch 2.

## Open questions

Open questions live in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md), section 1. The ids that belong to this doc: for cast economy and Temper NQ-02-9; for verbs, Sculptings and strands none (CQ-25 and VX-18 were closed on 2026-12-06 by the ground-blood design; ground blood's rows are listed in [GROUND_BLOOD.md](GROUND_BLOOD.md)); for visuals NQ-09-2; for school states and the Blood Lust sets SS-14; for the blood moveset BM-1 (BM-3 went with the pins on 2026-11-27; stage 2 raised no question; BM-2 was built as recommended with the stage 3 framework; BM-4, BM-61, BM-89 and BM-90 were built to their recommendations in the closing pass as BM-122, BM-117, BM-118 and BM-119, builder's calls the owner judges in section 4). Sound UN-13 is answered (Funeral Bell becomes struck iron) and recorded in [SOUND.md](SOUND.md), with the cast events (UN-12, B35): each manipulation's cast sound is its own `manipulation.<id>.cast` event, shared by player and entity casts.

## Proof owed and known gaps

Play and tune (the full rows are in section 4 of [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md)):

- PR-16: play Temper: the dry penalty, first casts, how fast a school runs dry, the scar refill at 0.1 x tier. Again after LP-14 is built.
- Tune the numbers built on 2026-11-14: half charge to cast (CB-6), the Osseous Bloom cap of 20 (CB-8), Beacon 0.8 a pulse (CB-9), Endless Hour's 1,200 ticks (CB-10), the Surge, Candle and Rib gourd rates (CB-2), bone block 9 (CQ-16).
- Read the text P03 changed: the Exsanguinate, Grave Debt, Osseous Bloom and Endless Hour descriptions, Blood Eclipse's Absorption line, the Sanguine Surge skill text, "Discount floor" and the two refund source names.
- LP-6: see whether stacked discounts still feel worth collecting under the 0.4x floor.
- Feel a Staff form swap with an empty school (312.5 mL instead of 250), and check the reading of "a tank" for Staff rings (CQ-8).
- PR-13 (CQ-57), PR-14 (CQ-58), PR-20, PR-21 (CQ-61), PR-22: the verbs, the first conversions, the three lashes and the eight held manipulations, the Staff and mining, Living Land and the cling are unplayed. CL-21 (whether converted memories keep their R cast) is decided after PR-20.
- UN-41: the lash has not been tuned by hand in `lashTuningClient`. The three lash profiles (UN-24), the small lash calls (UN-27) and the eight rebuilt held manipulations (UN-28, UN-29) are first values and unplayed. The single-player cases no client had shown are staged in `strandReviewClient` since 2026-11-15 (UN-42, `-PstrandOnly=lash-vertical,javelin-recall,lash-tap-gloam-ambush,gloam-charged,searing-heat,flame-paint-claimed,ice-hand-moving,flare-flash-moving`); the owner still judges them.
- PR-31: the blood moveset (2026-11-25) is unplayed. Feel it and tune `moveset-tuning.json` in `movesetTuningClient` (sitting 15 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)); the builders' calls are BM-12 to BM-39. Its 50 stills are in `build/moveset-tuning-client/screenshots/`. The guard, the rush and a family's heavy were seen from a second client in closing pass C7 (BM-123).
- PR-32: the blood moveset, stage 2 (2026-11-25), is unplayed. Aim and hold on the tool yard in `movesetTuningClient` (sitting 16 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)); the builders' calls are BM-41 to BM-51. The preview was seen only at GUI scale 3, a cell hand's preview not at all, and a watcher drew a memory answering unasked only in closing pass C7 (BM-123).
- PR-42 and PR-43: the Staff Cradle and the owner's correction (2026-11-27) are unplayed: sitting 26 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md), its builders' calls BM-127, BM-128, BM-131 to BM-133 and BM-138 to BM-143 (BM-126, BM-129, BM-130 and BM-134 went with the correction). The correction's 31 stills are in `build/moveset-stage3-stills/moveset-at-the-cradle/`. Its 12 stills (`build/moveset-stage3-stills/staff-cradle/`, `-PmovesetOnly=cradle,closing-reliquary`) show the block empty and seated, the screen with a family, a variant, a fitting and an unlearned slot, the Vanity, a fitted Staff and its axe form, and the cut-back Reliquary. Seen only at 1280 by 720, GUI scale 3; the communion's click at the Cradle is not staged (BM-91). After the client proof's fixes `test` and the strand server ran again, the combined grid did not.
- PR-33: the whole moveset (the stage 3 framework and its closing pass, 2026-11-26) is unplayed: sitting 25 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md), its builders' calls BM-53 to BM-55, BM-57, BM-59, BM-116, BM-120 and BM-121 (BM-58, the Reliquary's moveset row, went with the row on 2026-11-27; BM-56, BM-60 and BM-119 with the pins and the ring the same day). Its 106 stills (`build/moveset-stage3-stills/closing/`, `-PmovesetOnly=closing` and the `<school>-form` shots) show the HUD with each Temper's family, the Reliquary's eight drawers with moves known and unknown, every socket tooltip, a gesture family and a variant family, both fans, and each weapon form's guard and movement. Seen only at 1280 by 720, GUI scale 3; the Thelemic, Possession and Crossbar radials were not captured after the centre-text change.
- PR-34 to PR-37: the blood moveset, stage 3, batch A (2026-11-26), is unplayed: one sitting a school (Animus, Flammeus, Congeatio, Ferric; sittings 17 to 20 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)), its builders' calls BM-62 to BM-85 and BM-117. Stills of every new move in both views and of each school's Reliquary drawer are in `build/moveset-stage3-stills/<school>/` (68, 50, 63 and 76); the closing pass added the first-person Updraft jet and hang, the plunge's tail, the Retort's collar from the front, the brake's print, the Grasp's re-tap, the dry course and the Lodestone count. Not seen: a first-person slam, the flurry in flight from the side, the tide breaking at water and a drop (BM-87). The five sourced cast files were never listened to (UN-44).
- PR-38 to PR-41: the blood moveset, stage 3, batch B (2026-11-26), is unplayed: one sitting a school (Ductilis, Lux, Mortem, Tenebris; sittings 21 to 24 of [CORE_LOOP_PLAYTEST.md](CORE_LOOP_PLAYTEST.md)), its builders' calls BM-96 to BM-115 and BM-118. Stills of every new move in both views and of each school's Reliquary drawer are in `build/moveset-stage3-stills/<school>/` (54, 85, 73 and 50); the closing pass added the Living Crossbow, Spear, Sickle and Claws with their school guard and movement, the Wake's stoop and pull-up close and the cross-up's split. Not seen: the communion chosen by a click in the fan (BM-91). The four sourced cast files were never listened to (UN-44). The full runs owed after the client proofs were made by batch B's review fixes and again by the closing pass.
- PR-25 (merged with UN-43): one two-client session, sitting 13. The moveset was seen from a second client in closing pass C7 (`tools/review/review-onlooker.ps1`, 78 pairs in `build/moveset-stage3-stills/onlooker/`, BM-123): the guards, movements, one heavy a Temper, seven forms' guards and the open grip match within a tick. Still unseen from a second client: the lashes and their whip aim, the twin, fields of dark from outside, the javelin in flight, the lights and taps; no played session, latency or dedicated server. G-2b and F-16 (pets, puppets and a PvP-off player spared) have not been seen in a client either.
- NQ-04-4: the Blood Lash's charged crack roots anything, bosses included, and sits outside the binding limit. Play it on a boss after LP-16 is built.
- PR-26: the new particles have been seen only in review stills (`build/harbinger-station-review/screenshots/`, `build/fungal-station-client-review/screenshots/`, `build/overnight/P17-verify1-shots/`, `build/overnight/P18-verify1-shots/`). Sweep batches B and E and several D1 and D2 sites were never seen in a client. The Unstained rite bursts read thin.
- VX-17 and PR-7: the capture pack was taken on 2026-11-15 (B19): the three lashes and eight held forms first and third person (`build/strand-client-review/screenshots/`), from a second player (`build/onlooker-observer/screenshots/`) and every visual form on a stand (`build/visceral-review-client/screenshots/`). The re-grade of the 18 stale rows is [the 2026-11-15 addendum](audits/2026-11-11-visual-balance/2026-11-15-a-row-review-and-regrade.md). The owner has not watched them yet, and the 43 A rows still need the casting harness (`tools/review/casting-animation-review.init.gradle`), which needs a server and two clients at once. Blood Eclipse's field of dark did not show from outside.
- PR-8: cast impacts, the basics and the infusion veins are owed one played session; the `-PcastingImpactsOnly` and `-PcastingBasicsOnly` harness runs are the only evidence. Blood Rush's effect particles linger into the following harness scenes (a fixture artifact, not a bug).
- PR-27: each texel batch is judged as it lands. FX-6 and V-3b are owed a glance: the three resized sprites (before in `build/overnight/P16/png-before/`) and Ferric rust on 127 tiles.
- Casting v2 (`wiki/Casting-Animation-Validation.md`): the night and WIDE captures passed in the close-out; still open are the crouch waist pivot and a few small items under "Final: minor (deferred)" in `.superpowers/sdd/2026-10-19-casting-animations-v2/progress.md`, plus a side or rear camera review and Animus and Flammeus Perfectus first-person fists sitting low.

Known gaps:

- Nothing in either balance pass has been playtested; every number in plan §2, §10 and §11.1 is a starting value. Pass 2 deferred items (§11.4) include `mayAlter` gaps in Glacial Rampart and Rimebound Sentence, Congeatio's vanilla x5 freeze bonus, unsaved `EntityIronPillar.pulled`, and several GameTests that use fallback contexts or skip positive paths. The second boss list that section named went with `ConstrictorCordEntity` and the one boss definition (G-2c).
- The conjuration dispel refund is free blood under any discount above 10% (PT-25, open as NQ-04-15). A death during Endless Hour does not restart its cooldown. Nothing drives `DrudgeActions.graveDebt` in a test.
- The twelve deferred lash minors (UN-56) were built on 2026-11-15; item (10), damping 0, already passed the units straight through.
- Sound: every cast plays one of 19 vanilla cues through `ManipulationCastSounds`, Funeral Bell plays `BELL_BLOCK`, and held Projection and Absorption are silent.
- The option this doc used to name for the Outpouring's real-effect hook (`cast_outpouring.realEffectMinRank`) is nowhere under `src/main/java` (checked 2026-11-14).
- Shader changes (outpouring veins, `blood_infusion_veins`, `engram_sigil`) need a client launch to prove they compile; offline validators miss driver errors (`AGENTS.md`). PR-28 accepts proof on NVIDIA alone for now; the VX-4 shapes 12 to 15 were proven in a client launch on 2026-11-15.
- The engram weaving ledger lists deferred minors (`.superpowers/sdd/2026-10-15-somatic-loom-engram-weaving/progress.md`); no file carries CR CR LF endings any more (FX-22, done; ruled 2026-11-13). One loom test file still mixes CRLF and LF and is normalised if it is ever edited.
- `HEMOMANCY_REFERENCE.md` §8.2 was resynced in both passes, but the catalogue's "Still Arts" accents and the 2026-10-19 and 2026-10-20 presentation work are described only in the wiki and specs.
- The `AGENTS.md` lines quoted under "Architecture rules" are stale on two points (the `Reach.STRICT` clause, Ferric's 128 tiles). The A-4 line in `AGENTS.md` was brought up to date on 2026-11-15.

## History

| Date | Event | Source |
|---|---|---|
| 2026-09-07 | Earlier manipulation balance pass | `HEMOMANCY_REFERENCE.md` "Manipulation balance pass, 7 September 2026" |
| 2026-09-09, 09-16 | Formation/established/dissolution visual lifecycle; `CastingClips` 40 three-pose tracks and the restrained-motion revision | `HEMOMANCY_REFERENCE.md` §8 intro and "Casting presentations"; `wiki/Casting-Animation-Validation.md` |
| 2026-10-09 | Hematic Riposte standard written; visual catalogue graded; balance pass 1 built (plan §10); tier 1 to 3 touch-ups implemented in source | [`MANIPULATION_VISUALS.md`](MANIPULATION_VISUALS.md), [`archive/audits/MANIPULATION_VISUAL_CATALOGUE.md`](archive/audits/MANIPULATION_VISUAL_CATALOGUE.md), [`archive/audits/MANIPULATION_BALANCE_PLAN.md`](archive/audits/MANIPULATION_BALANCE_PLAN.md) |
| 2026-10-09 to 10-10 | Balance pass 2 built (plan §11; `superpowers/plans/2026-10-09-manipulation-balance-pass-2.md`) | plan §11 |
| 2026-10-11 | Somatic Loom witnessed weave designed (tiers, echo casts, Cortical dome) | `superpowers/specs/2026-10-11-somatic-loom-weave-design.md` |
| 2026-10-15 | Engram Weaving replaces the loom fight | `superpowers/specs/2026-10-15-somatic-loom-engram-weaving-design.md`, [`engram-weaving/README.md`](engram-weaving/README.md) |
| 2026-10-19 | Casting animations v2 and the Cast Outpouring built and committed (`18dc1ec92`); Outpouring Revision 1 after live review | `superpowers/specs/2026-10-19-casting-animations-v2-design.md`, `2026-10-19-harbinger-cast-outpouring-design.md`, `wiki/Casting-Animations.md` |
| 2026-10-19 | Cast impacts and the body-anchored basics built (committed 2026-10-21, `3fae723d0`) | `superpowers/specs/2026-10-19-cast-impacts-design.md`, catalogue "Rebuilt 2026-10-19" rows |
| 2026-10-20 | Infusion vein overlay and melt shell built (committed 2026-10-21, `3fae723d0`); `infusionReviewClient` | `gradle/review-clients.gradle`, `shaders/core/world/blood_infusion_veins.*` |
| 2026-10-23 | Architecture consolidation records the pending decisions above | [`architecture/CONSOLIDATION_PROGRESS.md`](architecture/CONSOLIDATION_PROGRESS.md) |
| 2026-11-10 | Verb framework built (core-loop Track 1): the active verb and verb key, one reach, Sculpting hooks and dispatcher, the channel HUD; no Sculptings attached yet | [`archive/tracks/core_loop/01-verb-framework.md`](archive/tracks/core_loop/01-verb-framework.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | First four Sculptings (core-loop Track 2): Lignum Mortis, Pyretic Forge, the Tendon Line (item retired into a manipulation, Sinew Cord as its offering), Blood Binding (Constrictor Cord folded in); brazier transmutation rite and twelve recipes; infusion `sculpting` / `in_place` keys | [`archive/tracks/core_loop/02-first-conversions.md`](archive/tracks/core_loop/02-first-conversions.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | Temper and catalysts (core-loop Track 4): the spendable pool beside Temperament, the one charge, the catalyst table, scar stabilising, the HUD phials and the Scrying Temper rows | [`archive/tracks/core_loop/04-temper-and-catalysts.md`](archive/tracks/core_loop/04-temper-and-catalysts.md), `HEMOMANCY_REFERENCE.md` "Temper and catalysts" |
| 2026-11-10 | Menagerie and research (core-loop Track 5): the Blood Binding leash, the Specimen Vat and Vigor in vats and jars, the Vigil's tending, sampling costs, unread humors and study, the animal dose and taint | [`archive/tracks/core_loop/05-menagerie-and-research.md`](archive/tracks/core_loop/05-menagerie-and-research.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-12 | The three lashes differ by rope and signature (`LashStyle`): Blood Lash the tether (hold, blood back), Searing Lash the heavy whip (burst, heat), Gloam Laceration the three-tailed razor (three cuts, ambush, pierce, tap chain) | `HEMOMANCY_REFERENCE.md` 8.0.2 |
| 2026-11-12 | Four more rebuilt round their own hook: Hematic Flare (searchlight, heat, flash), Synaptic Jolt (live conductors), Blood Needle Lance (hovering volley), Crimson Flame Conjuration (painted fire, flare). Only the three lashes are strands now | `HEMOMANCY_REFERENCE.md` 8.0.2 |
| 2026-11-12 | Four held manipulations rebuilt with mechanics of their own: Blood Eclipse (carried dome of dark, flash), Glacial Grasp (hand of ice that holds and squeezes), Cruor Javelin (drawn and thrown projectile, recalled by Absorption), Ferric Spikes (steered run of blades, eruption); the attack button is a `VerbSculpting` hook | `HEMOMANCY_REFERENCE.md` 8.0.2 |
| 2026-11-12 | Held forms cut from Blood Needle Fan, Prismatic Reproof, Hemorrhage, Conductive Mark, Insatiable Hunger and Grave Debt (each repeated its own R cast in a shared shape); owner ruling that held manipulations are not bound to the five strand forms and none may be a recolour of another | `HEMOMANCY_REFERENCE.md` 8.0.2 |
| 2026-11-12 | Lash rework: the lash is a left-click tap or a held orb thrown by a mouse flick; a rope with momentum on a whip aim the client sends; the view capped while it is out; per-lash `LashProfile`; `LashTuning` and `lashTuningClient` | [`superpowers/specs/2026-11-12-lash-rework-design.md`](superpowers/specs/2026-11-12-lash-rework-design.md) |
| 2026-11-10 | Strand combat (core-loop Track 12): strands on five memories and the new Blood Lash, the snap, lash/jet/spray/plant/brand rules, the sweep impact, the strand arm, Absorption's owner and its school-state riders, the brand | [`archive/tracks/core_loop/12-strand-combat.md`](archive/tracks/core_loop/12-strand-combat.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | Farming and water (core-loop Track 7): fed ground and its one crop subscriber, scab drips, planting basins, the cloche in the Mycelial Lantern, gourds need blood, Vital Effusion's Sculpting, chum pools with the fishing hook mixin and the catch modifier | [`archive/tracks/core_loop/07-farming-and-water.md`](archive/tracks/core_loop/07-farming-and-water.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | The ground network (core-loop Track 6): stains, gouges, living veins and nodes, the catalyst feeder, worked basins and gutters, the Lux trace; four Sculptings (Vascular Dowsing, Hematic Beacon, Blood Eclipse, Sanguine Magnetism); the Left Alt ground draw and the Memory Thread's route retired | [`archive/tracks/core_loop/06-ground-network.md`](archive/tracks/core_loop/06-ground-network.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | The Living Staff and mining (core-loop Track 8): growth rings and their bands, the pickaxe form with the bond, ring-tier digging paid per block, no enchantment or durability on Living forms; Lode Draw and Hematic Hewing; the Talaromyces vein through the shared ore crawl | [`archive/tracks/core_loop/08-living-staff-and-mining.md`](archive/tracks/core_loop/08-living-staff-and-mining.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | Living Land and Venous Cling (core-loop Track 9): the Living Land Sculpting, its strike entity and block ledger; Venous Cling with server-owned cling state, client crawl, pose and roots; Hematic Cleats; Holdfast reads `ClingRules`; the `VerbSculpting.admits` pre-payment hook | [`archive/tracks/core_loop/09-living-land-and-cling.md`](archive/tracks/core_loop/09-living-land-and-cling.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-10 | Closing the core loop (core-loop Track 11): the 24 core-loop Liber pages registered and opened by Degree, item and first; nine core-loop first advancements; a Will taken whole fills Temper; the ninth-pome lock pinned for Sculptings; NPC lessons for five speakers; `CoreLoopTeachingGuardrailTest`; `/hemo test` core-loop fixtures; `coreLoopTeachingReviewClient` | [`CORE_LOOP.md`](CORE_LOOP.md), [`archive/tracks/core_loop/BUILD_LOG.md`](archive/tracks/core_loop/BUILD_LOG.md) |
| 2026-11-11 | Hematic Beacon's lines no longer end early: a random turn into a wall or back onto the line keeps the line's own heading before the tip retires (round 2, P1) | [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Known defects (round 2, P3): five Sculptings refuse protected ground before any price (CQ-2); strand pace only while a strand is out (CQ-10); Crimson Flame Conjuration, Furnace Veins, the Living Flail's frost and the Silver Dawn edit through `PlayerBlockEdits`; the Scrying Temper preview follows the pool | [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Second-wave Sculptings (round 2, P4): Sanguine Mending, Crimson Flame Conjuration, Furnace Veins, Glacial Grasp (freeze ahead of the plant, thaw), Glacial and Ferric Ramparts, Carrion Communion; narrow Sculptings ahead of a main one; two Liber pages | [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Ground network (round 2, P8): Blood Eclipse's Absorption hangs the light it takes as a field of dark (Obscures inside, veils whoever stands in it, client fog); hot gouge runs burn furnaces, smokers and blast furnaces beside them; a living vein joining two Earthen Veins carries travel for 125 mL; gouges hold water; a JEI Gouge Catalysts category | [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Strand skill line and second-wave strands (round 2, P5): eleven more strands, Blood Binding as the Animus brand, a plant running along a wet stain, Long Strand, Taut Line, Free Hand, Whipcrack, Deep Brand and Second Strand (the off-hand twin), the first-person strand arm, a Liber page | [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-11 | Visual fixes and onlookers (round 2, P11): the Tendon Line cord from the palm for every player (anchor synced to trackers), Pyretic Forge's own small forge in place of the outpouring, the refused-claim HUD mark, and verb presence (reach, verb, selection) synced to onlookers; protocol 49 | [`archive/tracks/core_loop/BUILD_LOG_ROUND2.md`](archive/tracks/core_loop/BUILD_LOG_ROUND2.md) |
| 2026-11-13 | The owner answered the question sheet. Rulings recorded here for cast economy and Temper (chunk 04), the verbs, Sculptings, strands, Staff, Living Land and cling (chunk 05), visuals, particles, texels and animation time (chunk 09: the VX, FX, PR, V-3b, V-3c and A-4 rows) and the combat rules (chunk 17) | `owner_answers/04-cast-economy-and-temper.md`, `owner_answers/05-verbs-sculpting-and-strands.md`, `owner_answers/09-visuals-particles-and-texels.md` |
| 2026-11-14 | Overnight build: P02 (one boss definition), P03 (cost floor, refunds, single-cast fixes, Temper and regeneration numbers), P05 (CB-21, CN-13, CQ-19 for Glacial Grasp), P08 (G-2b, F-16, the combat goldens), P16, P17 and P18 (particle sweep, palette, Ferric on 127 tiles, Outpouring marks through the encoder) | [`owner_answers/BUILD_LOG_2026-11-14.md`](owner_answers/BUILD_LOG_2026-11-14.md) |
| 2026-11-14 | Docs consolidation: open questions moved to `OPEN_QUESTIONS.md`, rulings grouped by area, strand text brought up to the 2026-11-12 rework | [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) |
| 2026-11-25 | The blood moveset, stage 1: two Staff grips, the plain-blood base kit and family kits, the guard, the movement key, four pins, the open grip on two buttons, Blood Shot and Ferric as families, the HUD panel, `movesetTuningClient`; CL-20 reversed | [`superpowers/specs/2026-11-25-blood-moveset-design.md`](superpowers/specs/2026-11-25-blood-moveset-design.md), `.superpowers/sdd/2026-11-25-blood-moveset/progress.md` |
| 2026-11-25 | The blood moveset, stage 2 (the target decides): known memories answer their own targets unasked in the open grip, a block that receives blood is always fed, sneaking pours plainly, the tool ring with three ring-only memories, tool memories out of the loadout, the crosshair preview; the owner's floor rule for the tendon (BM-40) | [`superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md`](superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md), `.superpowers/sdd/2026-11-25-blood-moveset-stage2/progress.md` |
| 2026-11-26 | The owner's standing instruction for stage 3: "Keep going through stage 3 until all eight Tempers have complete loadouts for their movesets, integrated properly into the Mnemonic Reliquary, with the moves still unlocked through the Somatic Loom at the appropriate Degree for each manipulation tied to the moveset." Stage 3 is built with no approval gate per school; the calls are recorded as builder's calls | [`superpowers/specs/2026-11-26-blood-moveset-stage3-families-design.md`](superpowers/specs/2026-11-26-blood-moveset-stage3-families-design.md) "The owner's instruction" |
| 2026-11-26 | The blood moveset, stage 3 framework: school moves in `LIGHT`, `GUARD` and `MOVE`, the `MOVE` overlay, the `SCHOOL` role, weapon forms taking their Temper's guard and movement, the plain block standing in (BM-2), families as one entry with a chosen variant, the Reliquary's moveset row and fan, the HUD and radial showing who answers, the Loom coverage test; protocol 63 | [`superpowers/plans/2026-11-26-blood-moveset-stage3-framework.md`](superpowers/plans/2026-11-26-blood-moveset-stage3-framework.md), `.superpowers/sdd/2026-11-26-moveset-stage3/framework/progress.md` |
| 2026-11-26 | The blood moveset, stage 3, batch A (Animus, Flammeus, Congeatio, Ferric) on the shared hooks: every slot of the four schools has a move of its own; four new memories (Hematic Tide, Hematic Slab, Glacial Course, Ferric Recoil; 119 registered); Crystalline Bloom becomes the Rime spender, Ferric's needles lodge, the swept iron wall is retired; protocol 65 | `.superpowers/sdd/2026-11-26-moveset-stage3/batch-a/progress.md`, `superpowers/specs/2026-11-26-blood-moveset-stage3-<school>.md` |
| 2026-11-26 | The blood moveset, stage 3, batch B (Ductilis, Lux, Mortem, Tenebris): every slot of the four schools has a move of its own, so all eight Tempers have complete movesets; four new memories (Saltatory Conduction, the Specular Pane, Dead Pledge, Gravewalk; 123 registered); Radiant Wake re-ranked to Summa; White Verdict, Exsanguinate and Eclipse Well become forms (15 families, 32 forms); Hematic Flare's R cast becomes the Reveal; protocol 66 | `.superpowers/sdd/2026-11-26-moveset-stage3/batch-b/progress.md`, `superpowers/specs/2026-11-26-blood-moveset-stage3-<school>.md` |
| 2026-11-26 | The blood moveset, stage 3, closing pass: the Reliquary shows each family as it plays (a gesture table on every kit, real variants only in the fan); four defaults built as builder's calls (BM-117 to BM-122); the Loom unlock walked for every moveset owner with a real player (`MovesetUnlockGameTests`, `MovesetLoomCoverageTest`); the GameTests assert the designs' numbers (three mod fixes: the pillar's pin, a re-aim inside a hold, a dry Gravewalk's length); the playthrough suite moved to the open grip; 106 closing stills and 78 two-client pairs (fixes: marker stands untargetable, a watcher no longer ends another player's use); final runs `test` 6,877, strand 436, the grid 2,433 at three origins, `alphaCheck` green | `.superpowers/sdd/2026-11-26-moveset-stage3/progress.md` |
| 2026-11-27 | The owner's ruling: the Mnemonic Reliquary was crowded; it goes back to Thelemic memories and single Noetic memories on keys, and a new Staff station does the moveset and the fitting (out of the Scarlet Vanity), picks a family's variant and nothing more, unlocks about when the Reliquary does, and gives the ring of families its own count; the design's other calls heard and accepted as a whole | [`superpowers/specs/2026-11-27-staff-cradle-design.md`](superpowers/specs/2026-11-27-staff-cradle-design.md) |
| 2026-11-27 | The Staff Cradle built: a Degree 3 Working craft that seats the Staff (no moveset meanwhile, always handed back), carries the ring (2, 3 at D4, 4 at D6), shows each family's four slots and chooses its real variants, and sets the `hemomancy:staff_fitting` component; the Reliquary cut back to pins and Thelemic memories, the Vanity's fitting slot removed; protocol 67; runs `test` 6,909, strand 449, the grid 2,446, playthrough 439 required; 12 stills | `.superpowers/sdd/2026-11-27-staff-cradle/progress.md` |
| 2026-11-27 | The owner's correction built: the Staff Cradle sets the moveset (a Temper, that Temper's heavy family, each family's variant) and it changes only there; the Reliquary fills the radial, one selection, cast with R; the ring, the four pins, the tool ring and the G cast removed; protocol 68; runs `test` 6,921; `runStrandGameTestServer` 449 of 449 required; `runGameTestServer` 2,446 of 2,446 required; the playthrough suite 439 of 439 required with the same 10 optional failures | [`superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md`](superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md), `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/` |
| 2026-11-28 | Weapon forms in the moveset: G flicks the Cradle Temper's form (20 mL and 1 Temper, back free, a 10-tick lockout), a finisher on every form's heavy, forms off the radial and the Reliquary, the 250 mL swap gone, the verb key Y removed (grips and cell hands on the inner ring), the Living Pickaxe retired, Hematic Hewing at Degree 1, the HUD's form cell; protocol 69; runs `test` 6,960; `runStrandGameTestServer` 484 of 484 required; `runGameTestServer` 2,482 of 2,482 required; the playthrough suite 439 of 439 required with the same 10 optional failures; the client stills pass (62 stills, `-PmovesetOnly=forms`) fixed the Spear's lunge on the server and made the Axe's and Crossbow's cues bolder, then `test` 6,960 and `runStrandGameTestServer` 485 of 485 | [`superpowers/specs/2026-11-28-weapon-forms-in-the-moveset-design.md`](superpowers/specs/2026-11-28-weapon-forms-in-the-moveset-design.md), `.superpowers/sdd/2026-11-28-weapon-forms/ledger/` |
