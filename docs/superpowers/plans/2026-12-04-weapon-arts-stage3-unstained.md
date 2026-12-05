# Weapon arts stage 3: the Unstained dagger, glaive and warhammer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** The Absolution Dagger (and Annetta's, the same class), the Silthmere Glaive and the Unstained Warhammer swing
through weapon arts, and the old stroke code (`UnstainedWeaponPlayerPose`'s strokes, `SwingComboTracker`, the
`unstained_weapon_swing` pose) is deleted.

**Architecture:** As stage 2: each item implements `WeaponArtItem` with one light move (its old stroke had no combo),
its numbers in one `<Weapon>ArtRules` class beside the item, its look in one `client/player/<Weapon>Motions` class.
The third-person curves port exactly; the first-person transforms port verbatim through a new optional custom
first-person hook on `WeaponMotion` (the dagger's twist about its own blade and the glaive laid flat and yawed are not
expressible in the standard channels). `ArmPose` and the third-person application move out of
`UnstainedWeaponPlayerPose` into `client/player/ArmPose`, since all of weapon arts uses them.

**Tech Stack:** NeoForge 1.21.1, Java 21, GameTests (`weapon_art_validation`).

**Spec:** `docs/superpowers/specs/2026-11-30-peoples-steeple-design.md` (§1 "Ownership of the old code": the old
classes shrink stage by stage and are deleted when stage 3 empties them; order: stage 3 the Unstained dagger, glaive and
warhammer). Stage 2's plan is the template: `docs/superpowers/plans/2026-11-30-weapon-arts-stage2-living-forms.md`.

## Global Constraints

- `AGENTS.md` weapon-arts, two-hand-lock, player-animation and test bullets.
- **Hands stay as today: all three one-handed** (none declares `TakesBothHands`). The spec agreed hands for stage 2
  only; locking an off hand is a gameplay change for the owner to make (a row in `OPEN_QUESTIONS.md`).
- **Cadence matches the vanilla attack speed** (dagger -1.8, about 9 ticks; glaive -2.8, about 17; warhammer -3.4,
  about 33), so a full-strength weapon-art hit every move keeps the damage per second; each move's contact
  (`windup / total`) matches the old stroke's contact (dagger .34, glaive .41, warhammer .42).
- Per-hit extras that are not the weapon's attack: a second `hurt` becomes `strikeBonus`; a price (a Pale Humor coating
  charge) and a sound land once per move (`WeaponArtStrikes.repeatHit`).
- `digs`: true for the warhammer (a pickaxe, `BlockTags.MINEABLE_WITH_PICKAXE`), false for the others.
- No trail (the old strokes drew none).
- The Sanguis Lancea is not a weapon art and keeps its stroke; it stops consulting `SwingComboTracker` (it ignored the
  combo count).

## Review Focus

1. The glaive's cleave (two extra `hurt` calls) still firing beside the arc, so a body is hit twice.
2. A Pale Humor coating spending one charge per body in a sweep instead of one per move.
3. The warhammer's knockback doubled (the move's and the item's push).
4. The warhammer swinging at a block it should mine.
5. A first-person frame with no move playing drawing the weapon at vanilla's default rather than at rest.

---

### Task 1: the moves (server)

**Files:** create `common/item/unstained/tool/AbsolutionDaggerArtRules.java`, `SilthmereGlaiveArtRules.java`,
`UnstainedWarhammerArtRules.java`; modify the three items; create `gametest/UnstainedWeaponArtGameTests.java`; lang.

- [ ] GameTests first (`weapon_art_validation`, template `empty`, own entities, `MovesetFixtures` helpers):
  - `theDaggerThrustsDownTheLookAndSparesTheBodyBeside`: a press plays `AbsolutionDaggerArtRules.THRUST`, hurts the
    body ahead, not the one 1.5 blocks beside.
  - `theDaggersExecutionBonusIsOneHitNotTwo`: a body at half health takes one hit whose damage includes the bonus
    (`strikeBonus`), and `invulnerableTime` shows a single hurt.
  - `theGlaiveCutTakesEveryBodyInItsArcOnce`: three bodies in a 120 degree arc within 4.5 blocks, each hurt once; a
    body behind is not.
  - `aCoatedGlaiveSpendsOneChargePerCut`: two bodies in the arc spend one White Humor charge.
  - `theWarhammerMinesABlockAndSwingsAtABody`: `digs` is true; a press with a body ahead hurts it and pushes it back
    by the item's purity-scaled push only.
- [ ] Run `runGameTestServer`: compile fails on the rules classes (RED).
- [ ] Implement: rules (one light move each), `WeaponArtItem` on the items, the dagger's execution bonus as
  `strikeBonus`, the glaive's cleave removed (the arc is the cleave), coatings and the hammer's sound once per move,
  the hammer's move knockback 0. Glaive tooltip line now says the cut strikes every enemy in its arc.
- [ ] Run the GameTests: GREEN.

### Task 2: the look (client) and the old code out

**Files:** create `client/player/ArmPose.java`, `AbsolutionDaggerMotions.java`, `SilthmereGlaiveMotions.java`,
`UnstainedWarhammerMotions.java`; modify `WeaponMotion` (optional `firstPerson` hook), `WeaponArtMotionRegistrar`,
`ItemClientExtensions` (the three call `WeaponArtPose.firstPerson`), `PlayerAnimationRegistry` (drop
`unstained_weapon_swing`), `LivingWeaponPlayerPose` (no tracker), every `UnstainedWeaponPlayerPose.ArmPose` user;
delete `UnstainedWeaponPlayerPose`, `SwingComboTracker`, `UnstainedWeaponPlayerPoseTest` (its curve checks move to a
`UnstainedWeaponMotionsTest`).

- [ ] `UnstainedWeaponMotionsTest` first: each motion rests at its ends, reaches the old stroke's contact pose at its
  move's contact, and mirrors for the left hand; `PlayerAnimationRegistryTest` without `unstained_weapon_swing` (RED).
- [ ] Implement; `WeaponArtGuardrailTest` already pins that the old tables name no weapon-art item.
- [ ] Review client stills (`weaponArtReviewClient` or the Steeple's) of each weapon mid-swing, first and third person.

### Task 3: docs

- [ ] `AGENTS.md` weapon-arts bullet and pose list, `docs/HEMOMANCY_REFERENCE.md`, the weapon-arts topic text,
  `docs/OPEN_QUESTIONS.md` (WA-4 deleted; a hands question added), `ARCHITECTURE_STANDARDS.md` if it names the old
  classes; regenerate the source-text impact map.

---

### Task 4: two hands (the owner's ruling of 2026-12-05, WA-12 option C)

"Warhammer and glaive yes should take both hands, the Warhammer should be more similar to like the living axe in use
and the glaive should be somewhat similar to the extended form of the people's steeple."

- **Warhammer** (`TakesBothHands`, always; still digs): the unleashed Living Axe's shape of chain. Wide swing, reverse
  swing, then a ground slam whose line and ring are the hew's (`Both(Line, Ring)`); the slam keeps knockback 0 (the
  item's push). Motions: the Axe's own `sweep` and two-handed `hew` builders, timed from these moves.
- **Glaive** (`TakesBothHands`, always): the sword-spear's chain with the glaive's cut kept. Poke, poke, the broad cut,
  then a spinning sweep; a held heavy run-through (`HeldMove`, as the sword-spear's). Motions: the Steeple's `poke`,
  `spin` and `runThrough`, the Axe's `sweep` for the cut.
- Both rest in the sword-spear's carry (`WeaponArtMotions.registerCarry`); first person takes the Steeple's frame at the
  rear grip, and `offHandGrip` (in each renderer, dispatched by `TwoHandedHandEvents`) puts the free hand on the haft.
- The one-handed custom first-person frames of the glaive and warhammer (stage 3) go: in two hands the carry blends
  through the standard channels. The dagger keeps its own.
- Tests first: both lock the off hand (the item stays in its slot); each chain plays in order; the glaive has a heavy;
  the slam's ring takes a body behind; review-client stills of the carry and each move, both views.
