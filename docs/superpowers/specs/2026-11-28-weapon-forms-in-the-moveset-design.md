# Weapon forms in the moveset, and grips on the radial

Status: **design approved by the owner, 2026-11-28. Nothing built.** Lines marked **(owner)** are the owner's decisions of
2026-11-28; the rest are the writer's proposals.

## Why

The Living Staff's weapon forms sit beside the moveset instead of in it. A form is an R cast on the radial that costs
250 mL to take out, replaces the light and heavy strikes, and follows its own Temper, not the one set at the Staff
Cradle. The owner's reference, Prototype, treats its arm forms as the moveset: swapping one instantly changes what the
attacks do. Separately, the verb key (Y) clutters the binds; the owner plays on a one-handed keyboard.

## What the owner decided (2026-11-28)

- **A form is the Temper's weapon**: a second stance of the Temper set at the Cradle, flicked out and back mid-fight.
- **G flicks the active Temper's form out and back.** It stays out until flicked back, until the grip changes or until
  the Cradle is opened.
- **Y is removed.** Grips change on the radial's inner ring:

  | Selected on the inner ring | With the Staff in hand |
  |---|---|
  | Blood Projection or Blood Absorption | open grip |
  | Living Staff, in open grip | weapon grip |
  | Living Staff, in weapon grip | the Staff is dismissed |
  | Living Staff, with a form out | back to the Staff, weapon grip |
  | Living Staff, with no Staff | conjured, as today |

- **Cell hands, without the Staff:** selecting a verb with an empty hand conjures its hand; selecting the other verb
  swaps the hand; selecting the same verb again dismisses it.
- **Ferric's form is the Axe.** The Living Pickaxe is retired (to `removed_assets/`), and Hematic Hewing moves from
  Summa to Mediocritas (Degree 1), keeping its ring tiers and its price by block hardness, so the Staff digs from the
  bond.

## Each Temper's form

| Temper | Form | Learned |
|---|---|---|
| Animus | Living Blade | graft, Degree 1 |
| Flammeus | Living Torch | graft, Degree 1 |
| Congeatio | Living Flail | graft, Degree 1 |
| Ferric | Living Axe | graft, Degree 1 |
| Ductilis | Living Crossbow | graft, Degree 1 |
| Lux | Living Spear | graft, Degree 1 |
| Mortem | Living Sickle | Vesper's memory, Degree 7 to 8 |
| Tenebris | Living Claws | graft, Degree 1 |
| Plain blood (no Temper) | none | |

G with no form for the active Temper does nothing, and the moveset HUD says why ("no form for this Temper", "learn the
Blade by grafting"), as fallbacks already do.

## The form's stance

While a form is out, in weapon grip:

- **Light (left click):** the weapon's own swing. Every hit lays the Temper's state, as it does today.
- **Heavy (right click):** the weapon's own use (the torch's breath, the flail's throw, the spear's lunge, the
  crossbow's draw and shot, the sickle's reap and hook, the blade's and axe's unleash). Each gains a **finisher**: a
  payoff on bodies that carry the Temper's state, spending it (table below).
- **Guard and movement:** the Temper's school moves, unchanged (the sickle keeps its mode switch on sneak-use).
- **The Cradle's heavy family does not apply while the form is out**; flicking back restores it at once.

Proposed finishers (each spends the state it reads; numbers are first values for the builder):

| Form | Use | Finisher |
|---|---|---|
| Blade | the unleash | a full-charge hit on 3 Pressure ruptures it (built today) |
| Torch | the breath | a Searing body in the cone flares once, taking burst damage per second of Searing left |
| Flail | the thrown head | Set bodies (3 Rime) in the impact shatter for bonus damage |
| Axe | the unleashed swing | needled bodies in the swing have their needles ripped out, damage per needle |
| Crossbow | the bolt's chain | the chain jumps only along Disrupted bodies and goes one hop further per level |
| Spear | the lunge | the lunge passes through Illuminated bodies and spends the light to strike each |
| Sickle | the Blood Hook | a hooked Necrotic body is drained: the hook heals the caster by its banked Necrosis |
| Claws | the auto-rake | a rake on an Obscured body from behind spends it for a guaranteed critical |

## The flick

- G flicks out the active Temper's form; G again flicks back to the Staff. Instant, with the existing conjure cue.
- **Price:** 20 mL and 1 Temper of the school to flick out (the existing dry rule applies: dearer, never refused);
  flicking back is free. A 10-tick lockout between flicks. Weapons Master lowers the price instead of the old swap
  toll; the ring 5 discount stays.
- The old 250 mL swap, forms on the radial and R toggling a form are removed. Forms leave the radial and the
  Reliquary; they are known, not equipped.
- Everything that returns the Staff today (blood failure, death, logout, dimension change, toss, container rules,
  Persistent Arsenal) keeps working.

## Constraints

- AGENTS.md binds. The moveset package names no manipulation; the finishers live in each form's or school's own
  classes and go through the damage stages; blood through `BloodAccounting`; Temper never refuses.
- The key G is a `KeyMapping` with the moveset's input code; the flick is one guarded, paced payload calling a service.
- Y's key mapping, `BloodVerbKeyPacket` and `VerbSelection.press` are removed; the inner ring's paths take over.
- Teaching text, the Liber (The Two Verbs, the Staff pages, Staff mining), NPC lessons and docs that name Y, the
  pickaxe, the 250 mL swap or forms on the radial are made true.
- Removed code and assets go to `removed_assets/`.

## Answered (owner, 2026-11-28)

1. **Mortem's form stays endgame**: the Sickle remains Vesper's reward at Degree 7 to 8, "to feel special" and keep "a
   bit of fun mystery". Until then a Mortem moveset has no form, and the HUD says so without naming the Sickle.
2. **The finisher table is approved as written.** The Crossbow's "one hop further per level" reads Disrupted's level;
   while Disrupted has one level the chain goes one hop further on a Disrupted body.

## Proof

`./gradlew.bat test`, `runStrandGameTestServer`, `runGameTestServer` and the playthrough suite green. GameTests: G
flicks the Cradle Temper's form and back; the price and lockout; no form for an unknown or missing graft; each
finisher spends its state; the inner ring's grip and cell-hand rules; Y gone; Hewing learnable at Degree 1; nothing
references the pickaxe. Client stills of each form flicked out mid-fight and each finisher.
