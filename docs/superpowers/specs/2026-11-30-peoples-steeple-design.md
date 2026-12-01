# Weapon arts, the two-hand lock, the People's Steeple and the Living Axe: design

Date: 2026-11-30. Status: written from the owner's answers of 2026-11-30, awaiting the owner's approval.

## Intent

Two things, one built on the other.

**A shared melee attack layer ("weapon arts").** Today every melee weapon in the mod swings with vanilla's attack:
one target at arm's reach, a cooldown, and combos that exist only as a client animation (`SwingComboTracker`,
`LivingWeaponPlayerPose`, `UnstainedWeaponPlayerPose`). The owner wants the attacking cleaned up into one system
that gives a weapon its own animations, reach and swing effects, and makes **one-handed or two-handed** a property
any weapon can have. The Living Axe and the People's Steeple are its first users; the other Living forms and the
Unstained weapons move onto it in later stages.

**The People's Steeple.** A late-game Unstained greatsword modelled on Helphen's Steeple with the colours turned
around: solid pale silver, pale-blue stones, a copper and verdigris grip, burning with a cleansing ghost-white flame.
Two literal modes the player toggles between: a one-handed **greatsword** (large, slow, deliberate arcs) and a
two-handed **sword-spear** whose hilt telescopes out into a haft (quick pokes, thrusts and spins, then charges; the
owner pointed at the Convergence Mod's Guardian's Spearblade for the way it transforms). In either mode, holding
sneak and right-click wreathes the blade in pale bluish-white flame for about 30 seconds.

The owner wants a Harbinger weapon (the Axe) and an Unstained weapon (the Steeple) to test the system with.

## Goals

1. **Weapon arts:** a weapon declares, per state, a light chain, a heavy, and optionally a weapon guard, a weapon
   movement and a channel. The server plays each move, picks the targets on its strike ticks and chains the combo;
   every client draws it from the same cue.
2. **The two-hand lock:** any item can declare that in its current state it takes both hands.
3. **The People's Steeple**, complete: model with the telescoping hilt, both movesets, the form switch, flame
   wreathing, ghost-flame visuals, sounds, item, advancement, text.
4. **The Living Axe** on weapon arts: one-handed while tame, two-handed while unleashed, with a haft-extension
   animation on unleash; its swings, reach and swing effects move onto weapon arts.

## Non-goals (this build)

- Moving the other Living forms (Blade, Spear, Claws, Flail, Sickle, Torch) and the Unstained dagger, glaive and
  warhammer onto weapon arts. Those are **stage 2** and **stage 3**, each with its own plan; their swings stay as
  they are until then.
- Writing weapon guards or weapon movements for any weapon. The slots are built and left empty (the owner's
  "slots now, content later").
- Survival access to the Steeple: no recipe, loot or story hook. The owner will lock it down later; for now anyone
  may wield it at full strength. It sits on the WIP creative tab.
- Any change to the blood moveset: the Staff's weapon grip, the Temper's guard and movement, the Staff Cradle,
  `FormFlick`.

## Anti-goals (a failure even if it works)

- **An off-hand item is ever moved, dropped or lost.** While a weapon is two-handed the off-hand item stays in its
  slot, hidden and unusable, and comes back untouched (the owner's ruling, option C).
- Hits that land where the animation doesn't show them.
- **Treating the Temper's guard or movement as part of a weapon.** They are the moveset's own key-driven actions,
  not tied to what is held, and weapon arts neither runs nor knows about them (the owner's correction of 2026-11-30).
- A Living form that stops coming out of the Staff and going back with G.
- Flame that reads as orange campfire fire or vanilla soul fire; vanilla particle clouds; blood red on the Steeple;
  copper or brass on the Axe.

## Approaches considered

1. **A server-run move system (picked).** Each weapon state is a list of moves with wind-up, strike window, hit
   shape, lunge and recovery; the client reports presses and the server plays the move. Hits match the animation and
   hold in multiplayer. Largest build.
2. **Vanilla's swing plus extras.** Count swings on the server and add hits. Cheap, but vanilla hits one target at
   arm's reach, so lunges and long pokes land where they don't appear to. Rejected.
3. **The Living Staff's blood moveset.** Built around blood prices, Tempers and the Staff Cradle, and the Temper's
   actions are not weapon actions. Ruled out.

## The owner's rulings (2026-11-30)

- Moves: approach 1. Off-hand: option C.
- The Steeple's two modes are literal modes. In the **sword-spear** the off-hand can never be used. In the
  **greatsword** the off-hand gets right-click as usual (option A): a usable off-hand item takes plain right-click,
  and the charged heavy fires only with an empty or passive off-hand.
- Living forms still come out of the Living Staff and go back with G. Only the two-handing, the attack animations,
  the weapon reach and the swing effects move to weapon arts.
- The Axe switches hands with its state: **tame one-handed, unleashed two-handed**, with a brief haft-extension
  animation like the Steeple's.
- **Weapon guard:** a weapon's guard takes sneak + hold right-click while that weapon is out **only if it defines a
  special guard (its own animation and effect)**. Otherwise that input goes to the Temper moveset's guard process,
  exactly as today.
- Weapon guards and movements for every weapon: later. The Steeple and the Axe: now.
- Order: stage 1 (weapon arts, the lock, the Steeple, the Axe), stage 2 (the other Living forms), stage 3 (the
  Unstained dagger, glaive and warhammer).
- Hands for stage 2 (agreed): Spear two-handed; Claws stay as they are (already both hands); Blade, Flail, Sickle,
  Torch one-handed; Crossbow untouched (not melee).

## The design

### 1. Weapon arts

A weapon implements an interface (for example `WeaponArtItem`) that hands the system the **moveset for the stack's
current state**:

| Slot | Input | Required |
|---|---|---|
| Light chain | left-click | yes |
| Heavy | hold right-click and release, or a press for a weapon whose heavy is a toggle | no |
| Weapon guard | sneak + hold right-click | no; only a weapon with a special guard defines one |
| Weapon movement | the movement key | no |
| Channel | sneak + hold right-click | no; a weapon with a channel has no weapon guard |

A weapon that leaves a slot empty does not claim its input: the input does what it does today (for a Living form,
sneak + hold right-click runs the Temper's guard through `FormGuard`, the movement key runs `MoveService`, plain use
runs the item's own `use`). Weapon arts never calls into the blood moveset and the moveset never calls weapon arts;
they share only the physical keys.

**A move** is a record of plain numbers: wind-up ticks, strike window (first and last active tick), recovery ticks,
the chain window (when the next light press links), a **hit shape** (an arc with angle and radius, a line with
length and width, or a ring with radius), a damage multiplier, knockback, a forward lunge, and how much the move
slows the wielder. A move also names its **pose** (third and first person) and its **swing effect** (what it draws
and plays on its strike ticks).

**Input.** On the client, a left-click with a weapon-art item in the main hand is taken from vanilla (the attack
key event is cancelled, as `ClientInputEvents.onLashTap` does) and sent as a light press, **unless the crosshair is
on a block and the weapon digs**: then it mines as usual (the Axe is a digging tool; `LivingDigging` still pays per
block). A weapon that doesn't dig always swings. Use, sneak-use and the movement key are claimed only for slots the
weapon defines.

**Server.** A per-player session (a UUID map cleared through `TransientServerStateEvents`) runs the move tick by
tick. On strike ticks it gathers targets inside the hit shape, measured from the wielder's position and look (a spin
turns with the move; a thrust's line points where it started) and passing the strict
`ManipulationCombatHelper.canHarm`. Each target is hit **once per move**.

**A hit is a full player attack.** It runs the item's enchantments, `hurtEnemy`, the attack events and durability,
counts as fully charged (the move's own wind-up stands in for vanilla's cooldown), and gets no vanilla sweep. The
move's damage multiplier is applied in an attacker stage of `DamageStages`. So the school capture
(`SchoolCombatEvents.attack` → `SchoolDamage.captureSwing`, with the item's id as its ability) and every payoff keyed
on it, such as the Axe's needle rip (`LivingFormFinishers` `AXE_RIP`), keep working unchanged. One computed hit
also replaces the second `hurt` calls that i-frames swallow today.

A light press inside the chain window queues the next link; a press outside it, or after the last link, starts the
chain over. A heavy's damage scales with how long it was held, from its minimum hold to full charge.

**Clients.** Every move start is sent to the wielder and everyone tracking them as a cue (move id, start tick, chain
index), so every client plays the same animation from the same clock; the wielder's client starts on the press and
is corrected by the cue. Payloads go through `PacketHandler` (protocol bump, new `payload-registry.txt`); serverbound
presses are paced through `ServerboundRateLimiter` and checked with `ServerboundGuards`. Payloads only decode,
validate and call the service.

**Animation.** Each move's poses are `SwingCurve`s sampled through `AnimationTime`, so they freeze under
`/tick freeze`. Third person is one new `PlayerAnimationRegistry.THIRD_PERSON` entry for weapon arts, ranked where
`living_weapon_stroke` and `unstained_weapon_swing` sit today. First person goes through the item's hand transform,
plus a second arm on the grip when the weapon is two-handed.

**Swing trail.** No sword-trail renderer exists. Build one generic ribbon that samples a held weapon's base and tip
each frame (`HeldWeaponPose` already records where a held weapon is), fading over a few ticks, drawn from
`WorldEffectDispatcher`. A move's swing effect says whether it draws a trail and in which material.

**Ownership of the old code.** Once a weapon is on weapon arts, its entries leave `LivingWeaponPlayerPose` /
`UnstainedWeaponPlayerPose`, `SwingComboTracker` and the old registry entries. The old classes shrink stage by stage
and are deleted when stage 3 empties them. A guardrail test pins that a weapon-art item is not also mapped by the old
stroke code.

### 2. The two-hand lock

An interface in `common/item` (for example `TakesBothHands`, `boolean takesBothHands(ItemStack)`), outside the
moveset package and naming no weapon. While the main-hand stack answers true:

- **The off-hand item stays in its slot.** Nothing moves it, ever.
- **It cannot be used:** server and client refuse off-hand right-click on air, blocks and entities, and off-hand
  use-item starts (shield, bow, food, torch).
- **It is hidden** in first and third person; the second arm is posed on the grip instead.
- **The swap-hands key is refused**, so the weapon never lands in the off-hand mid-state.
- **A verb cannot conjure its cell hand into the busy off-hand.** R casts that need no hand still work.
- **Passive off-hand effects still work** (a Totem of Undying still saves its holder). *(Builder's call: the hand is
  busy, not emptied.)*
- The lock is read from the main-hand stack every time, never stored, so dropping, changing hotbar slot or changing
  state ends it at once.

### 3. The People's Steeple

#### Model: the telescoping hilt

Source `outputs/peoples-steeple/PeoplesSteeple.bbmodel` (box UV, 128x128, `peoples_steeple.png`): grip Y 0-16
(pommel point, bell pommel, crown, lower grip, binding, upper grip, ferrule), bell guard Y 16-20, blade Y 19-65, and a
group "Cleansing ghostflame" of six flat flame planes.

- Keep the original as `outputs/peoples-steeple/PeoplesSteeple.v1.bbmodel` (the owner keeps first versions).
- Split the grip into a fixed **upper grip** (upper grip and ferrule) and a moving **lower assembly** (lower grip,
  binding, crown, bell pommel, pommel point).
- Add **two nested telescoping sleeves**, hidden inside the upper grip when retracted: verdigris copper tubes with
  pale-silver bands, each a little narrower. Fully out they add about 20 px, so the grip runs about 36 px.
- The **pommel point becomes a butt spike** in the spear mode, sliding about 3 px out of the bell pommel.
- Paint the new cubes into free atlas space in the existing palette. No new colours.
- **Remove the flat flame planes from the game mesh**; the shader flame replaces them. Keep them in the `.bbmodel` as
  a hidden group for reference.
- Bake two animations into the `.bbmodel`, about 12 ticks each. **Extend:** the pommel turns a quarter to unlock
  (0-3); the outer then inner sleeve slide out with a small overshoot (3-10); the bindings pop as they lock and the
  spike slides out (10-12). **Retract:** the reverse, inner first, then the pommel turns to lock.
- A build script in `outputs/peoples-steeple/` writes the new `.bbmodel` from v1 (pattern:
  `outputs/living-axe-longhaft/build_living_axe.py`). A baker, `tools/model_export/peoples_steeple.py`, writes the
  Java mesh, the texture and an emissive `_glow` layer for the stones (pattern: `tools/model_export/unstained_weapons.py`).
  The live animation is a pose class driven by one `extension` value 0 to 1 (pattern: `LivingBladeMorphPose`), with
  its timings from the baker's constants so the preview and the game agree.
- In hand the renderer scales it like the other Unstained weapons (about 0.4), so it stands about 1.7 blocks tall.

#### Modes and switching

- The mode is a data component on the stack (`hemomancy:steeple_form`, greatsword or spear).
- **G** (the existing moveset flick key, `KeyMappings.movesetFlick`) toggles it while the Steeple is in the main
  hand; with anything else held, G does what it does today. Paced and checked on the server.
- The switch plays extend or retract (about 12 ticks). No move starts during it; a move in progress finishes first.
- The spear mode answers `takesBothHands`; the greatsword does not.
- **Greatsword off-hand:** a usable off-hand item takes plain right-click; the charged heavy fires only with an empty
  or passive off-hand. Sneak + right-click is always the flame.

#### Moves

Starting values for the owner to tune; they live in one rules class.

**Greatsword (one hand, slow, wide, deliberate)**

| Move | Feel | Shape | Wind-up / strike / recovery (ticks) |
|---|---|---|---|
| L1 diagonal down-cut | the shoulder coils, the blade falls across the body | arc 150°, r 3.5 | 8 / 3 / 10 |
| L2 rising backhand | the cut carries round and rises | arc 140°, r 3.5 | 7 / 3 / 10 |
| L3 overhead slam | both hands meet on the grip for the fall; a short ring where it lands | line 4 x 1.5, ring 1.5 | 12 / 3 / 14 |
| Heavy: charged cleave | raised and held, then a leaping overhead cleave and a ground burst | line 4.5 x 1.5, ring 3 | min hold 15, full 30; then 4 / 4 / 16 |

**Sword-spear (two hands, quick, forward)**

| Move | Feel | Shape | Wind-up / strike / recovery (ticks) |
|---|---|---|---|
| L1-L3 pokes | short sharp thrusts from a low guard | line 5 x 1 | 3 / 2 / 4 |
| L4 spinning sweep | the haft spins once round the body | ring 3.5 | 5 / 4 / 8 |
| Heavy: charge | braced low, then a run of about 6 blocks that hits along its path and ends in a thrust | line along the run | min hold 10, full 25; then 10 run / 2 / 10 |

The greatsword slows its wielder during wind-ups. The Steeple keeps the Unstained weapons' habits: a small damage
bonus from purity, and a Pale Humor coating spent on hits through `PaleHumorFlaskItem.consumeCoatingHit`. No weapon
guard and no weapon movement in this build.

#### Flame wreathing (the channel)

- **Sneak + hold right-click** in either mode: the greatsword is raised upright while the free hand draws along the
  flat; the spear is planted and turned upright. After **40 ticks** the blade ignites; releasing early cancels with
  nothing spent.
- Like Helphen's skill, the ignition **strikes as it lights**: a small burst ring (radius 2.5).
- The flame is a data component holding the game time it ends, **600 ticks** (30 s) after ignition, so it survives a
  mode change. Channelling again while lit refreshes it. **No cost** in this build *(builder's call; an
  open-questions row asks)*.
- **While lit:** every hit adds purifying damage, more against blood-active players and infected or fungal creatures;
  every strike draws a ghost-flame trail that sheds embers and ash; the two heavies and the slam leave **lingering
  purifying flame** on the ground for about 3 s (a short-lived entity: no block is placed, broken or set alight);
  a thin flame rides the blade itself.

#### Look and sound

- **Shader flame:** the thermal flame shader (`ShaderInit.MANIPULATION_FLAME`, `ThermalRenderTypes`) with a
  ghost-white palette (white edges, pale-blue hearts, faint silver haze). If its palette is fixed in the shader, add a
  palette mode, not a parallel shader. Render types are cached constants.
- **Particles:** two new mod types through `HemoParticleData`: **ghostflame embers** (white-blue motes that rise and
  wink out) and **ash** (grey-white flakes that tumble down). No vanilla particles.
- **Sound** (`docs/SOUND.md`, edited from the Game Audio Pro library, credits rows): extend and retract clicks, heavy
  whooshes, the poke, the ignition, a soft flame loop while lit, the ground burst.

#### Item, advancement, text

- `peoples_steeple` in `ItemInit` (handheld, stacks to 1, epic, Unstained tier), renderer in `ItemClientExtensions`,
  layer in `LayerEvents`, on the WIP list in `CreativeTabInit`.
- Advancement **"The People's Steeple"** in the Unstained tree, granted the first time the item is in a player's
  inventory, hidden until earned.
- All text is lang keys in the Unstained voice (`docs/LORE_REFERENCE.md`).

### 4. The Living Axe on weapon arts

The Axe stays a Living Staff weapon form: it comes out of the Staff and goes back with G (`FormFlick`), it digs
(`LivingDigging`), its plain use still toggles unleashed (now with the haft animation), and with no weapon guard or
movement defined its sneak-use runs the Temper's guard through `FormGuard` and the movement key runs `MoveService`,
as today.

#### Model: the living haft

The current model (`assets/hemomancy/models/item/bbmodel/living_axe.bbmodel`, from
`outputs/living-axe-longhaft/build_living_axe.py`, baked by `tools/model_export/living_axe.py`) is already the long
two-handed axe: heel and rear grip (Y 0-16), a "Living haft" (16-32), the forward grip (32-44), then the head. That
becomes the **unleashed** shape. The **tame** shape is short: the living haft draws in and the rear grip and heel
ride up under the forward grip.

- The extension is organic, not mechanical: the living haft is sinew and bone that stretches, with a few bone rings
  sliding apart along it and wet tendon between them. Hematic iron, bone and flesh only; no copper or brass.
- Bake **unleash** (haft stretches down, rings part, the heel settles with a small recoil, about 10 ticks) and
  **rest** (it draws back in) into the `.bbmodel`; play them live from one `extension` value like the Steeple's.
- Keep the current `.bbmodel` as a `.v1` copy first.

#### Moves

| State | Hands | Light chain | Heavy |
|---|---|---|---|
| Tame | one | L1 forehand chop (arc 100°, r 3), L2 backhand chop (arc 100°, r 3), L3 overhead hew (line 3.5 x 1.2) | use: unleash (press, plays the extension) |
| Unleashed | two | L1 wide two-handed sweep (arc 170°, r 4), L2 reverse sweep (arc 170°, r 4), L3 hew into the ground (line 4 x 1.5, ring 3) | use: rest (press, plays the retraction) |

- Unleashed hits rip lodged needles as today (`AXE_RIP` through the school capture).
- Today's unleashed area hit (every entity within 3 blocks takes 3/n on **any** swing, mining included, from
  `onEntitySwing`) is replaced by the L3 ground ring, so mining no longer hurts what stands near.
- The current `AXE` stroke in `LivingWeaponPlayerPose` is the starting curve for the tame L1; it leaves that class.
- Swing effects: the Ferric palette's trail on the unleashed sweeps; the existing Ferric impact on the ground hew.
- Numbers in one rules class, for the owner to tune.

### 5. Documentation

- `docs/HEMOMANCY_REFERENCE.md`: weapon arts and the two-hand lock (rules), the Steeple in the Unstained weapons
  section, the Axe's new behaviour in the Living forms section.
- `docs/MANIPULATIONS_AND_CASTING.md` (or the topic doc that covers Living forms): the Axe's moves and the rule that a
  weapon guard claims sneak-use only when it defines one.
- `docs/architecture/ARCHITECTURE_STANDARDS.md`: the two systems and their guardrail tests.
- `docs/OPEN_QUESTIONS.md`: how the Steeple is won and who may wield it; the flame's cost; play-and-tune of every
  number; weapon guards and movements for each weapon; stages 2 and 3.
- `AGENTS.md`: one line each for weapon arts and the two-hand lock.

## Testing

- **Unit tests** for the pure rules: chain advance and reset, charge scaling, the hit shapes (in front inside the arc
  is in; behind or past the radius is out), the flame's expiry, the lock's answer per state, and which input each slot
  claims (an empty guard slot claims nothing).
- **GameTests** with a real player: a shield in the off-hand survives the Steeple's extend, is refused while
  two-handed, the swap key is refused, and the shield works again on retract; in greatsword mode a shield in the
  off-hand blocks on right-click; an arc hits a zombie in front and spares one behind; a heavy's damage grows with
  its hold; the flame survives a mode change and ends on time; the Axe unleashed is two-handed and tame is not; an
  unleashed Axe hit still rips needles; the Axe's sneak-use still raises the Temper's guard; mining with the Axe hurts
  nobody nearby.
- **A review client** for stills: the Steeple at rest, mid-extend, lit, and a trail; the Axe tame, mid-unleash and
  unleashed. Shader changes need a real client launch.
- `./gradlew.bat alphaCheck` green before the work is called done.

## Left to the builder

- Class and package names (by function, no top-level feature folder) and exact hook points.
- Exact animation curves within the feel described.
- The tag or predicate for "infected or fungal", reusing an existing one if it fits.
- Particle counts, trail width and flame intensity, at the Riposte bar (`docs/MANIPULATION_VISUALS.md`).
