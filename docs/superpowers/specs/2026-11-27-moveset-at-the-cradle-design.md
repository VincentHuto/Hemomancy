# The moveset is set at the Staff Cradle; the radial is for R casts

Status: **owner's correction, 2026-11-27. Supersedes the ring, the pins and every radial or key path that changes
the Staff's moveset.** Built 2026-11-27 (records `.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/`).

## What the owner said (2026-11-27)

- The Staff Cradle sets what the Staff does by default. The player chooses their current moveset, which is based on
  Temper, and tweaks the variations of the Staff's moves they have unlocked (Blood Needle versus Blood Fan). It does
  not take slots on the radial.
- The Mnemonic Reliquary sets the manipulations the player can use by selecting them in the radial menu and tapping
  R. The radial is not tied to any keys: one selected manipulation, which the player selects between and casts with R.
- Nothing set in the Reliquary or selected on the radial changes the Staff's moveset.
- The moveset changes only at the Cradle. The Staff keeps one moveset until the player goes back and changes it.

## The moveset (the Cradle)

- **The active Temper**: one of the eight, or none (plain blood). Set only at the Cradle with the Staff seated. None
  is the default.
- **The heavy**: for the active Temper, the player chooses one known family of that Temper whose kit fills `HEAVY`
  (Animus may also choose plain blood's whip). A Temper with one known heavy family uses it without asking.
- **Variants**: for each family, the player chooses its variant among the forms they have unlocked (the existing
  family variant state). Blood Needle versus Blood Needle Fan must be a choice here.
- Slots resolve as built, with the active family now the Cradle's chosen heavy family instead of the radial's
  selection: the chosen family's own kit moves, then the active Temper's known school moves, then plain blood.
- Stored on the player (beside the family variants), saved, copied on death, synced to the owner, sent to trackers
  through the existing presence path only where onlookers need it.

## The radial (the Reliquary)

- The Reliquary equips manipulations into the radial's slots: the pool as it was (3, plus half the Degree, plus the
  slot skill, up to 9). Noetic and Thelemic memories, any memory with an R cast, including memories that are also part
  of a moveset, and Staff weapon forms.
- In play the player selects one equipped entry on the radial (or with the cycle key), and R casts the selected one.
  The radial's centre clears the selection.
- The selected memory also gives the open grip's verbs its tool Sculpting when it has one (how Vascular Dowsing,
  Hematic Beacon and Hematic Hewing are chosen). Known tool memories still answer unasked by target, as stage 2 built.
- No pins. No keys bound to entries. G and the sneak modifier mean nothing to the radial.

## What is removed

The ring and its count (`StaffRing`, `StaffRingRules`, `StaffRingPacket`); the four pins (`AuxiliaryPin`,
`PinAuxiliaryPacket`, pin badges, per-pin charge input, the G key's cast mapping); the weapon-ring/tool-ring split of
the radial; the radial or cycle key choosing the active family; the rule that a key-only memory needs a free pin;
`AuxiliaryPins.settle` putting memories down for want of a pin. Removed code goes to `removed_assets/`.

## Unchanged

The four slots and their inputs in weapon grip; every school move, family kit and gesture; the open grip and
stage 2's unasked claims; the Staff Cradle's seating and its fitting slot; the fitted weapon forms; the Loom and
Brazier gates; a slot waking only when its memory is known.
