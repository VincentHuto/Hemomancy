# The Whale Song and the Living Harpoon: design

Date: 2026-12-10. Status: approved by the owner on 2026-12-10. Nothing here is built.

Lines marked **(owner)** are the owner's decisions from the design conversation. Lines marked **(my call)** were
filled in by the designer and are open to correction. Every number is a first guess that lives in a rules class and
is listed for play-and-tune.

## 1. Intent

The Voyager sub quest today ends at The Reef Watch: one observation, one report, no reward. The Voyager, the Votary
Wayfarer and the whales they sail beside say little about why the crews are out there.

This work does three things:

1. Gives the Voyagers their reason. They study Mnemonic Whales as a physical way to commune with the shared Harbinger
   mind while still on earth.
2. Adds one follow-up quest after The Reef Watch whose reward is a new Living Staff fitting, a carved ambergris whale.
3. Makes that fitting the first one that does something: it turns the Staff's weapon form into a Living Harpoon. The
   owner intends every fitting to carry a small bonus later, and this is the pattern for them.

## 2. Lore (owner)

- Whales drift and sing. Voyagers record the songs on cylinders and recover lore and abilities lost to time from
  them. The whales' bodies glow with engrams that can be read.
- Ambergris is a rare gift to be found, never plundered.
- A Voyager's harpoon is their Living Staff, grown over time into the shape a sea life asks of it: diving beside the
  whales, catching fish to eat, defending the crew. It is deliberately not a whaling tool.
- Harming a Mnemonic Whale is the great sin: an assault on the shared Harbinger connection.
- Voyagers half-believe the whales are Harbingers adrift at sea, still joined to that shared mind, the way sailors
  once saw seabirds as the souls of drowned sailors. The shared mind is the hivemind. The Voyagers do not know that,
  and no text in the game says so.
- The glowing engrams on the whale are a look only. No mechanic reads them.

The existing lines ("nobody aboard lifts a harpoon at one", "keep your harpoon stowed", the Wayfarer's "a whale
without a harpoon in it") stay as written. They now read as the creed.

## 3. Goals, non-goals, anti-goals

**Goals**

- A standing Voyager topic on the whales, with a short echo from the Wayfarer.
- The follow-up quest, working title **The Long Dive**, with a ledger entry.
- A Clairaudiograph aboard every Survey Cog.
- The fitting, working title **Whalesong Scrimshaw**, and the Staff head that shows it.
- The Living Harpoon weapon form with its thrown, chained head.
- The whale sin, its mark and two ways to atone.
- A small general hook so a fitting can declare a bonus.

**Non-goals**

- A standing whale-study system (repeatable songs, engram reading, other lost abilities). The owner may plan it
  later; this quest would be its first entry.
- Bonuses for the seven existing fittings.
- Any change to the Living Crossbow's Gore Wound Harpoon.
- A reputation system with the Voyagers.
- Hauling yourself to a creature and riding it. The owner's first sketch had it; the later description dropped it.
- Unstained content.

**Anti-goals** (failures even if it works)

- The harpoon as a recoloured Living Spear or a variant of the Crossbow's harpoon.
- The chain drawn as a leash line or built from vanilla particles.
- A mark that milk, death or relog clears.
- A charm that can be crafted, traded for or looted.
- Any text that states the whales are the hivemind, or frames them in God or Satan terms.
- Copper, brass, bronze or silver on the harpoon, the chain or the charm. Hematic iron, bone, ambergris and lacquer
  only.

## 4. Approaches considered

**The thrown head**

- **A. Its own projectile entity (chosen, owner).** The head is a real entity like the thrown Sanguis Lancea. It
  flies, lodges in a block or a body, and every player sees it. A world renderer draws the chain link by link.
  Lodging in a moving creature needs no special work.
- **B. Session state with no entity, like the Tendon Line.** Lighter, but the Tendon Line only anchors to block
  faces. Flight, body hits and following a moving creature would all be written by hand.
- **C. Extend the Crossbow's Gore Wound Harpoon.** Least code, but it makes the new weapon a second user of another
  kit, which the owner's ruling of 2026-11-12 forbids, and its leash-line cord is under the visual bar.

**What "weapon form" means**

- **A. The form flicked out with G (chosen, owner).** With the charm seated, G always gives the harpoon instead of
  the Cradle Temper's form. The Staff's own grips and Temper moveset are untouched.
- **B. The Staff's weapon grip.** The Staff itself becomes the harpoon in the weapon grip and loses its Temper
  moveset. Rejected: a larger sacrifice and a much more invasive change to the moveset.

Everything else had one sensible way and is recorded below as a call.

## 5. The Voyager's whale topic

- A new standing topic on the Voyager's hub, working label **"What are the whales to you?"**, for every Harbinger
  branch of the tree. The purifying and Clarity branches do not get it. **(my call)**
- It covers, across a small node tree: why the crews study the whales, the songs and the cylinders, the engrams, the
  ambergris ethic, the harpoon as a Staff grown for the sea, the great sin, and the belief about Harbingers adrift
  (as belief, lightly, never confirmed).
- The Wayfarer gets one or two lines on the same subject in their own junior, uneasy register.
- Lines follow each speaker's sheet in `docs/NPC_VOICES.md`, written one speaker at a time.
- `docs/LORE_REFERENCE.md` gains the Voyager belief and the creed in the Mnemonic Whale entry.

## 6. The Long Dive (quest)

**Offer.** Any Voyager offers it once The Reef Watch is reported. The same path conditions as The Reef Watch apply
(active blood, not purifying, no Clarity). It is a Side assignment and advances no rank. **(my call)**

**Steps (owner)**

1. **Take the cylinder.** The Voyager hands the player one blank Ambergris Cylinder.
2. **Record the song.** The player swims alongside a living Mnemonic Whale with a blank Ambergris Cylinder in hand.
   After long enough the cylinder carves itself into a whale-song recording.
3. **Hear it aboard.** The player plays the recording on a Clairaudiograph.
4. **Return it.** The player gives the recording to a Voyager, who carves it scrimshaw-style into a small Mnemonic
   Whale of pale ambergris with glowing red runes and hands it back. That keepsake is the fitting.

**Recording rules (my calls)**

- Counts while all hold: the player is in water, holds a blank Ambergris Cylinder in either hand, and is within
  12 blocks of a living whale.
- Needs 60 seconds in total. Progress is kept on the player, so leaving and coming back does not reset it.
- Any blank Ambergris Cylinder works, so a lost one is replaced by crafting. The Voyager does not reissue.
- Recording only runs for a player who may use it: the quest is at step 2, or the player is atoning or replacing a
  lost charm (section 9).
- While it runs, the player hears the whale's song and sees custom glow motes drift from the whale to the cylinder.
- On completion one held blank cylinder becomes the recording.

**Playback proof (my call).** The Clairaudiograph does not know who played a cylinder. The whale song is a recording
program of the same kind as the Antecedent cylinders, and during playback it credits players within 8 blocks who are
on step 3. Any Clairaudiograph counts, not only a ship's.

**Hand-in (my calls)**

- The Voyager takes one whale-song cylinder and checks the player's own quest state, not who cut the cylinder.
- The charm is owed through the existing owed-reward delivery (living player, actual insertion, never dropped, not
  during an observational Chamber visit) before the one-time flag is set.
- Completion grants a hidden advancement, opens the harpoon's Liber page, and marks the ledger entry done.

**State (my call).** A new player attachment holds the quest steps, recording progress, whether the charm was ever
earned, and the mark. It is not the older persistent-data style The Reef Watch uses.

**The ship.** Every Survey Cog carries a Clairaudiograph, placed on deck by the code that already spawns the Voyager
after the structure is placed, since the Cog is a saved template with no generator. **(my call; the builder may edit
the template instead if that proves cleaner)**

## 7. The Whalesong Scrimshaw (fitting)

- A new Living Staff fitting, seated at the Staff Cradle like the other seven. It is never crafted, traded or
  looted.
- **On the Staff (owner):** the Staff works exactly as normal, on land and in water. Its head becomes the carved
  ambergris whale with glowing red runes. That is the fitting's only effect on the Staff itself.
- **Its bonus (owner):** while it is seated, the Staff's weapon form is always the Living Harpoon.
- **The general hook (my call):** a fitting may declare one bonus. "Overrides the weapon form" is the first kind.
  The statement that fittings are cosmetic is removed from the code comments, `AGENTS.md` and the reference.
- The other weapon forms never appear with this fitting and the harpoon never appears with another, so no
  collar-and-pommel fitting models are needed for either. The tests that enumerate fittings across forms are updated
  to say so.

## 8. The Living Harpoon (weapon form)

**Getting it out**

- With the charm seated, G flicks the harpoon out and back. This holds for any Cradle Temper, for plain blood with no
  Temper, and before the Temper's own form is learned. **(owner: "no matter what")**
- The flick costs what any form flick costs, and flicking back is free. **(my call)**
- The harpoon is a form nobody learns. It has no memory item, Loom recipe or tree node, and the tests that require
  those of a form exempt it. **(my call)**
- As with every form, the Cradle's heavy family steps aside while it is out, and it takes the Cradle Temper's
  movement and guard (plain blood's when there is no Temper). **(my call)**
- ~~Its hits carry the Cradle Temper as every other form's do, and the flick burns that Temper. With no Temper its
  hits are plain and the flick burns none.~~ **Changed by the owner on 2026-12-11:** the harpoon is a plain weapon.
  Its hits, struck or thrown, carry no Temper and no school whatever the Cradle holds, and the flick burns no Temper
  (its blood price is unchanged). It shares the Spear's style of moveset and none of Lux's states. **(owner: "just
  the moveset not the status's")**
- Today the flick refuses a player with no Cradle Temper before it looks at any form, and forms are keyed by memory
  id. The fitting's override is asked first, ahead of that refusal. The harpoon may be a registered form entry, but
  it must not appear on any memory surface: the Reliquary, the radial, the tree, the Loom, or the Liber's
  Manipulations pages. **(my call; the builder picks the mechanism)**
- Sneak and right click stays the guard, also while the head is lodged. **(my call)**
- The price of the charm is the Temper's own weapon form while it is seated.

**Melee (owner: "resemble the living spear's")**

- Two-handed, with a four-stroke light chain in the Spear's family of thrusts and sweeps. It has its own move table,
  its own keyframes and its own third-person carry pose. It does not reuse the Spear's classes.
- It has no riptide lunge. The throw takes that input.

**The throw (owner)**

- Right click draws and release throws, as a trident. The head leaves the shaft on its chain and the shaft stays in
  hand.
- **Hits a creature:** the head lodges and deals a thrown-weapon hit. Right click again drags the creature to the
  player.
- **Hits a solid block:** the player is dragged to the block at once.
- **On land** the range and both drag speeds are about a third of what they are in water. "In water" is judged from
  where the player is when they throw, and for drag speed from where the dragged body is. **(my call on how it is
  judged)**

**The throw (my calls)**

- **Recall:** left click while the head is out reels it back for free. Light strokes are refused while the head is
  out. The head also comes back on its own when it misses everything, reaches its range, loses its target, or the
  form is flicked away or dropped.
- **After a drag:** the head returns to the shaft when the body arrives. There is no latch.
- **Heavy things:** a boss, another player, or a creature over the existing mass limit cannot be dragged. The player
  is pulled to it instead, as with a block.
- **Who can be hit** follows the existing rule for what a caster's weapon may harm.
- **Range:** 48 blocks in water, 16 on land.
- **Drag speed:** about 0.9 blocks a tick in water, 0.3 on land.
- **The head is session state.** It is not saved, and it is removed on logout, death and dimension change.

**The chain and its blood (owner)**

- The chain is hematic iron formed from the player's blood. It comes out of the player and lengthens as the head
  flies. Changed by the owner on 2026-12-11: the Staff draws the blood up from the holder and pays the chain out of the
  harpoon's own empty socket, so the head leaves the Staff and the chain follows it out of the shaft; a thin lit vein
  with pulses climbing from the weapon hand to the socket shows the blood rising while the head is out. The look only:
  the chain is still measured and priced from the eyes.
- Each block of chain paid out costs blood through the normal payment path. First guess: 5 mL a block, so a full
  water throw is 240 mL of a base 5,000 mL. Reeling in is free. **(my call on the numbers)**
- If the player cannot pay, the chain stops and the head reels back. **(my call)**

**Striking a whale** is section 9.

**Look**

- A rusted hematic iron harpoon that is plainly alive: a barbed head, living tissue at the socket, the charm's red
  runes carried somewhere on the shaft. Changed by the owner on 2026-12-11: the head is a one-sided bearded blade (a
  straight back to an acute point, a broad belly cutting back into a long beard, a smaller lug above the collar, a hole
  pierced by the back), its edge down when held, not a symmetric spearhead.
- The chain is drawn as real links by its own world renderer. The newest links at the socket are wet blood and
  cool to dark iron toward the head.
- Built to `docs/MANIPULATION_VISUALS.md`, at 16 pixels a block, from a generator under `tools/model_export/`, with
  custom particles only.
- The whale's emissive layer is repainted as engram patterns. It stays a look.

**Sound.** New cast events for the throw, the lodge, the chain paying out and the reel, plus the whale's song for
the recording and the cylinder. All follow `docs/SOUND.md`, with credit rows. Iron may ring dull; nothing takes a
bell, brass or copper timbre.

## 9. The whale sin (owner)

**Trigger.** The player hits a Mnemonic Whale with the harpoon. A melee stroke and the thrown head both count, and
the hit does its damage. Harm by any other weapon is unchanged and does not mark.

**Accidents count (owner, 2026-12-10).** Any harpoon hit that lands on a whale is the sin, aimed or not: a sweep
that clips one, or a thrown head that strikes one behind its target. The harpoon's targeting does not skip whales.
The player never holds the harpoon during the quest or while atoning, so nobody is made to swim beside a whale with
one.

**What happens at once**

- The Staff and the charm dissolve. The thrown head, if out, goes with them.
- The player is marked. While marked, every manipulation deals 20% less damage and costs 10% more blood.

**What "dissolve" means (my call).**

- The held form is turned back into its Staff and the Staff stack is removed, as a dispel does.
- The fitting is destroyed. It is not kept for the next conjure, and any fitting already kept from an earlier dispel
  is not touched.
- **No refund.** An ordinary dispel returns 90% of the 1,000 mL conjure price. The sin returns nothing, so the player
  pays the full conjure again. This is the "price paid in blood" the Voyager speaks of.
- What lives on the player survives as with any dispel: the Staff bond, its growth rings and the Cradle's moveset.
  The player conjures a bare Staff as usual.

**The mark (my calls)**

- Its name is **Mnemonic Drowning** **(owner)**. The player's connection to the shared mind is being drowned out by
  a cacophony of whale noise and disapproval, and the name is also a plain pun on drowning. Its description and the
  lines about it should carry that: the whales are loud in the player's blood, and their own craft is harder to hear.
- Saved on the player. It survives death, relog and dimension change, and milk does not clear it.
- Shown as a status icon with a description that says how to atone.
- The cost rise is one row in the existing manipulation cost ledger. The damage cut sits at the one point every
  school-tagged hit passes through. The form flick's own price is outside that ledger and is not raised.

**Atoning through a Voyager (owner)**

- The player finds an Ambergris Cylinder on their own, swims with whales until it carves, and gives it to a Voyager.
- The Voyager says they hope the price paid in blood was worth it, carves a new charm, lifts the mark, and warns the
  player to be more careful.
- No playback step is needed this time. **(my call)**
- A marked player who talks to a Voyager without a recording is told what to bring. **(my call)**

**Atoning through the Mnemonist (owner)**

- A dialogue option, shown only to a marked player, lifts the mark for a large blood tithe and one Mnemonic
  Ambergris. No charm is given.
- First guess for the tithe: 1,500 mL (30% of a base 5,000 mL), paid through the normal one-off blood payment.
  **(my call)** It is a dialogue option and not a Trade card, because trades may not grant progression.
- The tithe is not reserve-protected, so the Sanguine Reserve does not raise the real threshold. The Mnemonist's
  line states the price. **(my call)**
- A player who cannot pay in full sees the option and is refused with a line. The check runs before any blood is
  taken, since a one-off payment otherwise drains what it can. **(my call)**
- A player who atoned this way can still earn a new charm from a Voyager later with a fresh recording. **(my call)**

**A lost charm (my call).** A player who earned the charm and no longer has it anywhere (carried, seated, owed, or
kept from a dispelled Staff) may bring a fresh self-sourced recording to a Voyager for a replacement, without the
scolding. The check reuses the one the Artificer uses to decide a fitting is truly gone.

## 10. Constraints

The builder follows `AGENTS.md` and `docs/architecture/ARCHITECTURE_STANDARDS.md`. The ones this work leans on most:

- Function-first packages. No top-level feature folder.
- Durable player state in an attachment, synced through the `PlayerStateSync` table.
- Blood paid only through `BloodAccounting`, with a named source.
- The Voyager's and the Mnemonist's new events go in their existing dialogue event classes. No new subscriber.
- A payload added or re-laid-out bumps the protocol version and rewrites the payload registry file.
- Player-facing text is a lang key. The Liber page is a registered literal entry.
- Bodies are moved through the existing helpers (`MoveService` for the player, the Animus force helper and its mass
  rule for creatures). Targets come from `ManipulationCombatHelper`.
- A new weapon form touches a long list of files (registries, renderers, poses, frozen id lists, guardrail tests).
  The plan must enumerate them from the Living Spear as the sibling.
- New world drawing goes through `WorldEffectDispatcher`. Render types are built once.
- A GameTest suite uses templates in its own namespace and stays deterministic.
- The mod is unreleased, so no migration is needed.

## 11. Proof

- **Unit tests** for every rules class: the quest gates, the recording counter, the flick override, the throw's
  range and speed by medium, the chain's price, the mark's two modifiers, both atonements.
- **GameTests** with a real player: the full quest; recording refused outside its conditions; playback credit; charm
  delivery and duplicate refusal; the flick giving the harpoon with no Temper, with a Temper, and with the form
  unlearned; a block hit dragging the player; a creature hit dragging the creature; a heavy target pulling the
  player; the land third; the chain refusing when blood runs out; a whale hit dissolving Staff and charm and setting
  the mark; the mark surviving death; each atonement; a lost-charm replacement.
- **A review client** row for stills of the Staff head, the harpoon, the chain in flight and lodged, and the whale's
  engram glow. Shaders are proved by a client launch.
- `./gradlew.bat alphaCheck` green at the end.

## 12. Docs to update with the build

- `docs/HEMOMANCY_REFERENCE.md`: The Reef Watch and the new quest, the Voyager and Wayfarer entries, the fitting
  section, the weapon forms, the whale.
- `docs/LORE_REFERENCE.md`: the whale entry and the Voyager creed.
- `docs/NPC_DIALOGUE_AND_TRADE.md`, `docs/NPC_VOICES.md` if a sheet changes, `docs/MANIPULATIONS_AND_CASTING.md`,
  `docs/SOUND_CREDITS.md`, `docs/TESTING.md`.
- `AGENTS.md`: fittings are no longer cosmetic; the fitting's form override in the flick.
- `docs/OPEN_QUESTIONS.md`: one row per number below and one for each look and line pass.

## 13. Left to the builder

- Class and package names, and which cylinder component carries the whale song.
- The exact node layout of the whale topic and every line's wording.
- The harpoon's stroke shapes, weights and keyframes.
- How the recall click reaches the server.
- Whether the ship's Clairaudiograph is placed in code or in the template.
- The mark's icon.

## 14. Numbers to tune in play

| What | First guess |
|---|---|
| Recording distance from a whale | 12 blocks |
| Recording time | 60 seconds in total |
| Playback credit radius | 8 blocks |
| Throw range, water / land | 48 / 16 blocks |
| Drag speed, water / land | 0.9 / 0.3 blocks a tick |
| Chain price | 5 mL a block |
| Mark: damage / cost | 20% less / 10% more (owner) |
| Mnemonist's tithe | 1,500 mL and one Mnemonic Ambergris |
