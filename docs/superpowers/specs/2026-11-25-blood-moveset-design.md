# The blood moveset: a base kit, families and two grips

Status: **design approved by the owner, 2026-11-25. Nothing built.**

This covers the whole direction and specifies stage 1 in full. Stages 2 and 3 are outlined at the end and get a short
design of their own when they are reached.

Lines marked **(owner)** are the owner's decisions from the design conversation of 2026-11-25. Lines marked
**(my call)** are the writer's and are open to change on review. Every number is a first value for hand tuning.

## Why

The owner wants the player to feel in full control of their blood, the way Prototype and inFAMOUS feel: fast, smooth,
clean, instinctive. Swapping between a strike, a guard and a dash should take no thought.

Today it does not work that way.

- One memory is selected at a time. What held Projection does, and what R casts, both follow that one selection.
- Changing what the blood does means a verb flip (Y) or a selection step (radial or cycle key).
- Each manipulation is an island. The lash, the javelin and the ice hand are each good alone, and nothing hands off to
  anything else. The player finds the best one and holds it.
- Guarding and moving compete with attacking for the one selected slot. Hematic Riposte, Blood Rush, Venous Cling and
  the Tendon Line are each a selection.

## Goals

- A fixed set of inputs that always does something: light strike, heavy strike, guard, movement.
- No selection step between attacking, guarding and moving.
- Plain blood fills every slot from the start. A chosen family replaces only the slots it has a move of its own for.
- A few auxiliary manipulations on keys, usable at will.
- Projection and Absorption become tools for the world, on two buttons, with no toggle.
- The Living Staff is the focus. No Staff in hand, no moveset.

## Non-goals

- Stage 1 does not regroup the roster into multi-slot families. That is stage 3, one school at a time.
- Stage 1 does not build target-decides Projection. That is stage 2.
- No new schools, no new Tempers, no change to prices beyond the new moves' own first values.
- No change to rites, Saints, Wills, machines or the ground network.

## Anti-goals

- A slot filled with a recolour of another slot's move. A family with no move of its own for a slot leaves that slot
  to plain blood (the 2026-11-12 ruling stands).
- A second selection the player has to manage in a fight.
- Blood as a mana bar. Every move still pays through `BloodAccounting`, Temper still never refuses, and nothing makes
  blood.

## What the owner decided (2026-11-25)

- The moveset is a plain-blood base kit plus an overlay. Plain blood always supplies the whip, the shot, the riposte
  and wall, the rush, the cling and the tendon. The overlay replaces only the slots where it has its own mechanic.
- The overlay's unit is a **family**. The player equips a set number of families and auxiliaries in the loadout that
  exists today, each slot holding either a whole family or one auxiliary.
- One family is active at a time. The cycle key and the radial pick it, as they pick a memory today.
- Family forms (Blood Shot to Guided, Mortar, Halo; the Avatar tiers) are how a slot is customised, without spending
  an auxiliary key.
- Projection and Absorption stay utility tools, not part of the arsenal. This reverses CL-20.
- The Living Staff is the focus for the moveset. With the Staff planted in a rite the moveset is gone.
- The input map below "looks pretty good".
- The tool side goes to "both": unambiguous targets answer on their own, and a small ring is kept for the memories that
  act on any block face (stage 2).
- Build order: the combat slice, then tools, then families. Built by Opus 5.5 medium agents in a workflow, in parallel
  where possible.

## Approaches

1. **Combat slice first, then tools, then families (picked).** Stage 1 proves the feel on mechanics that already
   exist. The cost is that families stay mostly one move wide until stage 3.
2. **A throwaway spike first.** The fastest route to feeling the inputs, but the held mechanics already exist, so
   stage 1 is nearly as quick and nothing is thrown away.
3. **Everything in one run.** The whole vision at once, on top of a core loop the owner has not yet played, and with
   family designs the owner wants to rule on one at a time.

## The design

### 1. Two grips

The Staff is held in one of two grips. The grip is player state beside the active verb, saved with it.

- **Weapon grip** (the default): the moveset.
- **Open grip**: the two verbs.

Y flips the grip while a Staff is in the main hand **(owner, as part of the input map)**. With a cell hand or an empty
hand, Y does what it does today (conjure, dispel, flip the verb).

The grip must read at a glance: a different held pose in both views, and a mark on the HUD **(my call)**.

### 2. The input map (owner)

```
STAFF IN HAND, WEAPON GRIP
  Left click (tap)        Light strike
  Right click (hold)      Heavy strike
    + left click            its accent
  Sneak + right click     Guard; raised just before a hit, a riposte
  Movement key            tap: rush
                          held at a wall: cling
                          held aiming far: tendon line
  R, G                    auxiliaries
  Y                       flip to open grip

STAFF IN HAND, OPEN GRIP
  Right click (hold)      Projection
  Left click (hold)       Absorption
  Y                       flip to weapon grip
```

Defaults: the movement key is Left Control, shared with vanilla sprint (the owner's ruling of 2026-11-25; my call was
Left Alt). G **(my call)** is free today
(`useContManip` is declared and never registered). All are rebindable.

### 3. Slots, the base kit and families

There are four slots: `LIGHT`, `HEAVY`, `GUARD`, `MOVE`. Each input asks the active family for its move in that slot.
If the family has none, or no family is active, plain blood answers.

**The base kit** is not equipped and takes no loadout slot. Each move in it works once its memory is known
**(my call)**, so the kit grows through the teaching that already exists:

| Slot | Plain blood | Needs known | Exists today as |
|---|---|---|---|
| `LIGHT` | the whip tap | Blood Lash | the lash tap (`LashTapPacket`) |
| `HEAVY` | the charged whip | Blood Lash | the lash's held Projection Sculpting |
| `GUARD` | the blood guard | nothing for the block, Hematic Riposte for the parry | new block; the parry is Riposte's window |
| `MOVE` | rush, cling, tendon | Blood Rush, Venous Cling, Tendon Line, each for its own part | an R cast and three Sculptings |

Those five memories stop being loadout entries. A slot whose memory is not yet known does nothing and says so once on
the action bar.

**A family** registers which slots it fills, in `ManipulationInit`, beside where Sculptings are attached today.
Stage 1 registers these, each from a mechanic that is already built:

| Family | `LIGHT` | `HEAVY` | `GUARD` |
|---|---|---|---|
| Searing Lash | its tap | its charged whip | |
| Gloam Laceration | its tap | its charged whip | |
| Glacial Grasp | | the ice hand | |
| Cruor Javelin | a click on your own stuck javelin recalls it **(my call)** | draw and throw | |
| Ferric (the Sanguine Magnetism family) | | the steered run of blades (Ferric Spikes) | the swept iron wall (Ferric Rampart) |
| Hematic Flare | | the searchlight | |
| Blood Eclipse | | the carried dome | |
| Blood Needle Lance | | the hovering volley | |
| Synaptic Jolt | | the jolt on a creature | |
| Crimson Flame Conjuration | | painted fire | |
| Blood Binding (and its forms) | | hold and constrict; the leash still follows a three-second hold | |
| Living Land | | the waking patch | |
| Glacial Rampart | | | the swept ice wall |
| Blood Shot | | see below | |

The accent of each held mechanic stays the left click during the hold, as built.

**Two families are mapped as true families in stage 1**, to prove the model **(my call)**:

- **Blood Shot.** One loadout entry brings every unlocked form. A quick press and release fires the shot, Guided once
  that form is unlocked. Held to full charge and released, it lobs the Hematic Mortar. The accent during the hold
  raises the Sanguine Halo. Each uses its own price, cooldown and unlock level from the registry.
- **Ferric.** One entry for the Sanguine Magnetism family fills `HEAVY` with Ferric Spikes and `GUARD` with Ferric
  Rampart, each once its form is unlocked.

The other ten families keep today's behaviour (forms equipped one by one through the Reliquary's hold-to-choose fan)
until stage 3 maps them.

**Weapon forms** are not touched in stage 1. Selecting one reshapes the Staff as today. While a form is out, left and
right click are the weapon's own, and the movement key and the auxiliaries still work. Guard does not, because sneak
and use already mean something on several forms. Stage 3 treats forms as families properly.

### 4. Light and heavy

These reuse what is built. The lash tap, the charged whip, the eight held mechanics and their accents keep their
rules, prices, paces and tuning (`LashTuning`, `LashProfile`, `LashStyle`, each `VerbSculpting` class).

What changes is the entry point. In weapon grip a right-click hold runs the active family's `HEAVY` (or the plain
whip) directly. It does not run the Projection chain, so it never feeds a rite, a Saint, a Will, a machine or the
ground, and it never leaves a stain **(my call)**. Those belong to open grip.

A left click on a block in weapon grip still mines, as today.

### 5. Guard

New in stage 1. Sneak and right click with the Staff in weapon grip, when there is no engram to cut back.

- **Plain block.** While held, direct hits and projectiles from the front (the Riposte's arc, 100 degrees either
  side) are halved. Each point blocked costs 4 mL, and the guard costs 2 mL a second to hold. The player walks at
  half pace. A guard that cannot be paid drops.
- **Riposte.** If Hematic Riposte is known and off cooldown, raising the guard opens its parry window exactly as its R
  cast does today (ticks 0 to 8, `HematicRiposteEvents.arm`). A landed parry is charged Riposte's price. A window that
  catches nothing costs nothing but starts Riposte's 40-tick miss cooldown, so mashing guard still blocks but does not
  parry **(my call)**.
- **Overlay.** With a family that fills `GUARD` active, sneak and right click runs that instead: the swept ice wall
  or the iron wall, each as its Sculpting works today.
- The block is one defender-stage entry in `DamageStages`.
- The look is a focal effect of its own class, to the bar in `docs/MANIPULATION_VISUALS.md`: the forearm hardens into
  a shield of blood, built on the Riposte arm's layers. No copper, no rings.

Sanguine Ward and Iron Retort stay auxiliaries until stage 3 decides where they fold in.

### 6. The movement key

One key that reads context, like Prototype's sprint **(owner)**. Rule **(my call)**:

1. **Press: rush.** A short burst in the direction the player is moving, or along the look when standing still.
   25 mL, a 20-tick cooldown, no lingering buff. It needs Blood Rush known. The full Blood Rush cast (the dash and the
   160-tick buff) stays as an auxiliary.
2. **Still held 5 ticks later and touching a wall or ceiling: cling.** Venous Cling's rules and upkeep, unchanged.
   The cling holds after the key is released. Jump pushes off. The movement key while clinging leaps off along the
   look.
3. **Still held 5 ticks later, touching nothing, with the crosshair on a sturdy face in Tendon Line's reach: tendon.**
   The line is thrown and hauls for as long as the key is held. Arriving at a wall with the key still held becomes a
   cling. Releasing drops the line.

So a dash into a wall sticks, and a dash toward a far ledge becomes a zip. The motion is predicted on the client and
paid and limited on the server, the way the cling crawl works today.

A tuning flag chooses between rush on press (above) and rush only on a short tap, so the owner can feel both.

Venous Cling's Projection Sculpting is removed. Tendon Line's Sculptings keep only the half that leads a creature,
which is tool work in open grip.

### 7. Auxiliaries

- Four pins **(my call)**: R, G, sneak + R, sneak + G.
- Any known memory with something to cast on R can be pinned. Quick, charged, continuous and passive casts each work
  on their key as they do on R today.
- Pins are set at the Mnemonic Reliquary and do not change when the active family changes **(owner)**.
- Auxiliaries do not need the Staff **(my call)**. With the Staff planted in a rite the moveset is gone and the pins
  still cast, so an ordeal wave can be fought.
- A family's own R cast is reached by pinning that memory. This costs no extra loadout slot. Stage 3 folds each R cast
  into its family's slots. (CL-21 keeps the R casts through the first play pass.)
- A pin is a mark on an equipped entry, not an entry of its own **(my call)**. The four pins are stored as
  `MemorySlotRef`s, so a Thelemic memory can be pinned as it is cast on R today.
- A base-kit memory can be equipped and pinned for its full R cast (Blood Rush's buffed dash, Riposte's own arm). It
  then takes one slot like any pinned entry.
- Sneak is also the guard's modifier, so R and G fire the sneak pair while guarding. That is intended **(my call)**:
  the sneak pair is the pair the player reaches from behind the guard.

### 8. Open grip

- Right click holds Projection. Left click holds Absorption. There is no verb toggle with a Staff.
- Each runs the chain it runs today (rites, Saints and Wills first, then a Sculpting, then the plain verb).
- A Sculpting that belongs to a moveset slot never answers a verb. Tool Sculptings do, for the selected memory, as
  today. Stage 2 replaces that selection with target-decides.
- Left click in open grip never mines or strikes **(my call)**.
- The short tap that calls the Primal Morphling moves here (a right-click tap of 20 ticks or less that moved no blood).
- Engram tracing and Staff planting are unchanged and come first in either grip.

### 9. The loadout and the ring

One pool of slots, with today's cap (3, plus half the Degree, plus the slot skill, at most 9) **(owner: one pool, mix
and match)**.

- Every equipped entry takes exactly one slot, whatever it is used for.
- A family entry or a tool memory sits on the ring (cycle key, radial).
- An entry marked with a pin sits on its key. An entry can be both on the ring and pinned, for one slot.
- A memory that only casts on R can be equipped only by pinning it, so at most four at a time **(my call)**.
- The base kit, `conjure_staff` and the two verbs take no slot.
- With nothing selected on the ring, every slot is plain blood. The radial's centre picks that.

### 10. Without the Staff

- **Staff planted in a rite:** no moveset. The Projection hand the rite arms, and the auxiliaries, still work.
- **Before the Staff bond:** no moveset **(owner, 2026-11-25)**. The cell hands keep the two verbs and the auxiliaries cast.
  A Sculpting that belongs to a moveset slot never answers a verb, whatever is held: not from a cell hand, not from
  the hand a rite arms. The lash tap needs the Staff in weapon grip.
  The lash is learned at Degree 0 and wakes when the first Staff is made. That makes the Staff the moment the player
  becomes dangerous, and its advancement is already "An Extension of Oneself".
- **A cell hand in the main hand:** the verbs, as today.

### 11. The HUD

A new layer in `GuiLayerRegistrar`, shown while a Staff or a form is held **(my call)**. It sits by the blood HUD and
uses its binding and palette.

```
  [ vessel and reserve, as today ]
  +---------------------------------------------+
  | (icon) Glacial Grasp              WEAPON    |   active family, grip
  |  L whip   H ice hand   G guard   M rush     |   what each slot does now
  |  [R] Hemorrhage   [G] Blood Cloud           |   pins, with a cooldown sweep
  |  [sR] Sanguine Ward   [sG] -                |
  +---------------------------------------------+
```

In open grip the slot row is replaced by the two verbs. `VerbChannelOverlay` keeps drawing the reticle and price
while something is held.

### 12. What others see

`VerbPresence` already tells onlookers the reach, the verb and the selection. It gains the grip and which slot is
held, so another client draws the right move. Nothing reads a remote player's attachments.

### 13. The tuning client

`movesetTuningClient`, a copy of the `lashTuningClient` pattern: a row in `gradle/review-clients.gradle`, a staged
arena with husks, skeletons (for the guard against arrows) and walls to cling and zip to, and `moveset-tuning.json`
read live. It holds the guard numbers, the rush numbers, the latch delay and the rush-on-press flag. The scene has a
floor and waits on client conditions, not fixed ticks.

### 14. Prices and Temper

Every moveset action pays through the memory that owns it, on the same path a Sculpting pulse uses, so the cast gates,
`BloodAccounting`, `BloodFlowLedger` and `TemperCharge` all apply. The rush pays through Blood Rush, the cling through
Venous Cling, the tendon through Tendon Line and the parry through Hematic Riposte. Temper never refuses: a dry rush
is shorter.

The plain block is the one exception **(my call)**. No memory owns it, so it pays through its own named `Source`
(recurring, reserve protected) and burns no Temper.

**Which Sculptings stay on the verbs.** Every Sculpting not in the stage 1 family table is tool work and still
answers a verb in open grip for the selected memory: the narrow freeze and kindle, the thaw, the snuff, the item draw,
the tendon's creature lead, and the plain tool memories (Vital Effusion, Sanguine Mending, Vascular Dowsing, Lode
Draw, Hematic Hewing, Pyretic Forge, Hematic Beacon, the Lignum family, Furnace Veins, Carrion Communion, Synaptic
Jolt's conductor half).

## Rulings this changes

| Ruling | Today | After |
|---|---|---|
| Core loop rule 1 | Two verbs; a selected memory sculpts the held verb | Two verbs for the world, a moveset for the fight |
| CL-20 | Held Projection stays a weapon | Reversed. Combat leaves the verbs |
| CL-2, RV-29 | Y sets the verb and conjures the hand | With a Staff, Y flips the grip. Without one, as before |
| CL-22, UN-30 | Left click is the tap, or the accent of what holds the channel | The same, in weapon grip only. In open grip it is Absorption |
| RV-31 | A short Staff tap calls the Primal Morphling | In open grip only |
| CL-1 | R casts the selected memory | R and G cast pinned auxiliaries |
| CL-23 | Blood Lash is the teaching lash | It is the base kit's strike, and needs the Staff |
| CL-4 | A claiming Sculpting runs ahead of machines | Holds in open grip. Weapon grip pours nothing |

Each is recorded under "Rulings that bind" in `CORE_LOOP.md` and `MANIPULATIONS_AND_CASTING.md` when stage 1 lands.

## Constraints

From `AGENTS.md` and `docs/architecture/ARCHITECTURE_STANDARDS.md`:

- New code sits by function: `common/manipulation/moveset/`, payloads in `common/network/capa/harbinger/manips/`,
  client input in `client/event/`, the HUD in `client/screen/overlay/`. No top-level feature folder.
- The grip and the pins are attachment state behind `HemoCapabilityAccess`. The mod is unreleased, so no migration.
- A payload decodes, validates and calls one service method. Serverbound claims go through `ServerboundGuards` and
  `ServerboundRateLimiter`. Session maps clear through `TransientServerStateEvents`. One `PROTOCOL_VERSION` bump and
  one rewrite of `payload-registry.txt` for the stage.
- Only one class runs a family's slot, as only `SculptingDispatcher` runs a Sculpting today. It names no manipulation.
  A new guardrail test pins that, and `SculptingGuardrailTest` is updated for the new Staff chain.
- Targets come from `ManipulationCombatHelper`. Hits go through `StrandHits.strike` or the damage stages.
- Poses go through `PlayerAnimationRegistry`. Animation time comes from `AnimationTime`. Text is `en_us.json` keys.
- No vanilla particles arrive. Sounds follow `docs/SOUND.md`.
- A core-loop change updates `CORE_LOOP.md`, the dated sections of `HEMOMANCY_REFERENCE.md` and
  `CORE_LOOP_TEACHING_LEDGER.md` together. Liber pages, NPC lessons and firsts that teach "select a lash and hold
  Projection" are rewritten in the same stage (`LiberPageRegistrationGuardrailTest`, `CoreLoopLessonsTest`).
- Open items go only in `docs/OPEN_QUESTIONS.md`.

## Stage 2 and stage 3, in outline

**Stage 2, the tool side.** Projection and Absorption read the target. Wood, ore, crops, dropped items, furnaces,
water, light sources and creatures each call the known memory that works them, with no selection. A small tool ring
in open grip holds the memories that act on any block face (the gouge, the light trace, Hewing, and whatever stage 1
left there). Each auto-claim needs a rule for when the plain verb wins. Tool memories leave the combat ring.

**Stage 3, the families.** One school at a time, propose then build. Each round decides what a school's families are,
which slots each fills, where each R cast goes, and which new mechanics a slot needs. It also covers the plain-blood
wave and wall the owner named, weapon forms as families, an off-hand answer, and choosing base-kit variants at the
Reliquary.

## My calls, gathered

1. The base kit's moves wake as their five memories are learned.
2. Left Control for movement (the owner's ruling of 2026-11-25, replacing my Left Alt), G for the second auxiliary.
3. Four pins, two of them behind sneak.
4. Auxiliaries work without the Staff. The moveset does not.
5. (Ruled by the owner, 2026-11-25: no moveset without the Staff.)
6. Weapon grip pours no blood into the world and leaves no stain.
7. Left click in open grip never mines or strikes.
8. The guard's numbers, and paying for the parry only when it lands.
9. The rush is its own short step (25 mL, 20 ticks), with Blood Rush's buff left on the full cast.
10. Rush on press, then latch, with a tuning flag for the alternative.
11. Blood Shot and Ferric are the two families mapped in stage 1. Blood Shot's quick, charged and accent mapping.
12. Cruor Javelin's recall becomes a click on the stuck javelin.
13. A memory that only casts on R is equipped by pinning it.
14. Weapon forms and the other ten families are left as they are until stage 3.
15. The HUD panel and the held poses for the two grips.
16. A pin is a mark on an equipped entry; every entry costs one slot.
17. The sneak pair of pins is what R and G fire from behind the guard.
18. The plain block burns no Temper.

## Left to the builder

- Class and method names, and how the Staff's use routes by grip.
- How left click holds Absorption in open grip (the verb is set, then the same item use runs).
- How client prediction and server payment split for the rush and the tendon.
- The guard's geometry and timeline, within the visual standard.
- How GameTests that drive a lash through the Projection hand are moved to the new entry points.
- Which existing tests and snapshot files need refreshing.

## How it is built

By Opus 5.5 medium agents in a workflow **(owner)**. A foundation package lands first (the grip, the slots, family
registration, the dispatcher, the Staff routing). Guard, movement, auxiliaries, open grip, the two mapped families and
the HUD with its tuning client then run in parallel, each owning its own files. Integration, the protocol bump, the
full test run, a client launch and the docs follow in order. The agents share the working tree, so only one Gradle
process runs at a time and parallel packages do not build.

## Proof

- `./gradlew.bat test` and the GameTest suites green, with new GameTests for the guard, the rush, the latch, the pins
  and the grip.
- `movesetTuningClient` launched, past the Accessibility screen, with stills of each slot in both grips.
- A second client shown the guard, the rush and a family's heavy through `tools/review/review-onlooker.ps1`.
- Feel is the owner's to judge in the tuning client. That sitting is a new play row in `docs/OPEN_QUESTIONS.md`.
