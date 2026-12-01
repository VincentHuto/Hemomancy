# Weapon arts stage 2: the Living forms Implementation Plan

> **For agentic workers:** steps use checkbox (`- [ ]`) syntax. One agent per task; tasks 1 to 6 run in parallel in the
> shared working tree and **never run Gradle** (one Gradle process at a time; the integrator compiles and tests).

**Goal:** Every Living weapon form with a melee stroke (Blade, Spear, Torch, Flail, Sickle, Claws) swings through weapon
arts like the Living Axe, and the Claws show a claw in both hands through the two-hand lock instead of putting a
second claw item in the off-hand slot.

**Architecture:** Each form implements `WeaponArtItem` with a per-state `WeaponMoveset` of light moves only (heavy,
channel, guard and movement empty, so every form's own use, sneak-use, G and movement key behave exactly as today).
Its moves live in one `<Form>ArtRules` class, its client motions in one `client/player/<Form>Motions` class ported
from its `LivingWeaponPlayerPose.Stroke`, and its old stroke, swing-tick and first-person entries are deleted.

**Spec:** `docs/superpowers/specs/2026-11-30-peoples-steeple-design.md` (stage 2: "Hands for stage 2 (agreed): Spear
two-handed; Claws stay as they are (already both hands); Blade, Flail, Sickle, Torch one-handed; Crossbow untouched")
and the owner's request of 2026-11-30: "make sure the living claws ... just makes it appear that the claws are in both
hands without actually replacing the item in the offhand like it currently does."

## Global Constraints

- Follow `AGENTS.md` (read the weapon-arts, two-hand-lock, player-animation, text, particle and test bullets).
- The reference is the Living Axe: `common/item/harbinger/tool/living/LivingAxeItem.java`, `LivingAxeArtRules.java`,
  `client/player/LivingAxeMotions.java`, its entries in `client/registry/WeaponArtMotionRegistrar.java` and
  `client/item/ItemClientExtensions.java` (`RenderPropLivingAxe.applyForgeHandTransform` calls
  `WeaponArtPose.firstPerson`).
- `togglesOnFlick` stays false on every Living form: G is how a form goes back to the Staff.
- `digs` is false for every form in this stage.
- A form's own `use`, `onUseTick`, `releaseUsing`, `FormGuard` and `KeepsItsSneakUse` behaviour is not changed.
- Per-hit extras that are not the weapon's attack (an extra `target.hurt`, a blood price, a heal) land **once per
  move** (`WeaponArtStrikes.repeatHit`, as `LivingToolItem.hurtEnemy` and `LivingAxeItem` do) or move into
  `strikeBonus` (flat bonus added in `DamageStages.attackers`).
- Every finisher keeps firing: hits are full player attacks at full strength through `WeaponArtStrikes.strike`, so
  `SchoolCombatEvents` captures the swing with the item's id as its ability.
- Numbers are starting values in the form's rules class; animations keep the feel of the old stroke (contact point,
  lift, follow-through) and use `SwingCurve` through `WeaponMotion.builder()`.
- `WeaponArtGuardrailTest.theOldStrokeTablesNameNoWeaponArtItem`: once a form implements `WeaponArtItem`, its class
  name may not appear (even in imports) in `LivingWeaponPlayerPose.java`, `UnstainedWeaponPlayerPose.java` or
  `PlayerAnimationRegistry.java`.
- Shared files are edited with small anchored `Edit`s (re-read and retry if another agent changed the file):
  `LivingWeaponPlayerPose.java` (delete your stroke, its `stroke()` branch and import), its test
  `LivingWeaponPlayerPoseTest.java` (delete your stroke's assertions), `mixin/core/MixinLivingEntity.java` (delete your
  swing-tick line), `ItemClientExtensions.java` (your form's first-person transform calls `WeaponArtPose.firstPerson`),
  `WeaponArtMotionRegistrar.java` (add one `<Form>Motions.register();` line after `LivingAxeMotions.register();`, plus
  any carry or trail registration).
- GameTests go in a new class per form, `src/gameTest/java/com/vincenthuto/hemomancy/gametest/Living<Form>ArtGameTests.java`,
  `@GameTestHolder("weapon_art_validation")`, `@PrefixGameTestTemplate(false)`, template `"empty"` (copy the helpers'
  pattern from `WeaponArtGameTests` and the Living-form setup from `FormFinisherGameTests`). Deterministic per
  `AGENTS.md` (seeded rolls, `thenWaitUntil`, own entities only).
- Do not edit docs (`docs/**`), `LivingWeaponCombatGameTests` or `AGENTS.md`: the integrator does.
- Do not run `gradlew`. Report every file you changed and anything you could not settle.

## Review Focus

1. A per-hit extra (Blade's +20 `hurt` and 75x blood price, Sickle's execution bonus) firing once per body in a sweep.
2. A finisher (Blade rupture, Spear Lux burst, Claws blindside critical, Sickle execution) silently no longer firing
   through a weapon-art strike.
3. The Claws' new look leaving the real off-hand item moved, deleted or usable while hidden.
4. A form's use (Spear lunge, Flail throw, Torch breath, Sickle spin/hook/mode, Blade toggle) claimed by weapon arts.
5. A form that left the stroke table but has no first-person transform, drawing at vanilla's default.

---

### Task 1: Blade

**Files:** Modify `LivingBladeItem.java`; create `LivingBladeArtRules.java` (same package), `client/player/LivingBladeMotions.java`,
`gametest/LivingBladeArtGameTests.java`; shared files as above.

- One-handed. Tame and unleashed movesets: L1 forehand cut, L2 backhand cut (ported from `BLADE_FOREHAND` /
  `BLADE_BACKHAND`), arcs about 110 degrees, radius 3 tame / 3.5 unleashed; the unleashed cuts a touch slower and
  heavier. A Blade trail (`WeaponTrailRenderer.bloodStreak()`) while unleashed.
- The unleashed +20 `target.hurt`, the heal and the 75x price land once per move; the tame +5 becomes `strikeBonus`.
- Tests: an unleashed sweep through two bodies pays the 75x price once; the unleashed full-strength weapon-art hit
  still ruptures a body at 3 Pressure (`theUnleashedBladesFullChargeHitRupturesThreePressure` pattern, driven by
  `WeaponArtService.press`); the Blade's use still toggles unleashed.

### Task 2: Spear

**Files:** Modify `LivingSpearItem.java`; create `LivingSpearArtRules.java`, `client/player/LivingSpearMotions.java`,
`gametest/LivingSpearArtGameTests.java`; modify `client/render/item/harbinger/LivingSpearItemRenderer.java` (an
`offHandGrip` like `PeoplesSteepleItemRenderer.offHandGrip`), `client/event/TwoHandedHandEvents.java` (one branch for
the Spear), shared files.

- **Two-handed** (`TakesBothHands`, always true). A two-handed carry like the Steeple's sword-spear
  (`WeaponArtMotionRegistrar` `registerCarry`, the same layout as `peoples_steeple`, adjusted to the Spear's length).
- Light chain: three thrusts from `Stroke.SPEAR` (line about 4.5 x 1), then a short sweeping haft-swing (arc 120,
  radius 3). The Illuminated lunge (hold use, release) is untouched.
- The Lux meter (`LivingSpearCombatEvents`) keeps charging and bursting on weapon-art hits.
- Tests: the Spear in hand locks the off hand (a shield is refused and stays in its slot); a thrust hits a body in
  line and spares one beside it; a weapon-art hit on a lit target bursts the full Lux meter; the lunge still starts on
  release.

### Task 3: Torch

**Files:** Modify `LivingTorchItem.java`; create `LivingTorchArtRules.java`, `client/player/LivingTorchMotions.java`,
`gametest/LivingTorchArtGameTests.java`; shared files.

- One-handed. Light chain: a jab and a swung brand (from `Stroke.TORCH`; line 3.5 x 1, then arc 100 r 3). The breath
  channel, its pose (`LivingTorchPlayerPose`) and its first-person handler are untouched.
- Tests: a jab hits in line; holding use still starts the breath (not a weapon-art move); the breath's flare finisher
  test still passes unchanged.

### Task 4: Flail

**Files:** Modify `LivingFlailItem.java`; create `LivingFlailArtRules.java`, `client/player/LivingFlailMotions.java`,
`gametest/LivingFlailArtGameTests.java`; shared files.

- One-handed, slow and heavy: L1 overhand smash (from `Stroke.FLAIL`; line 3.5 x 1.5 with a ring 1.5 where it lands),
  L2 a flat whirling sweep (arc 160 r 3.5), each with knockback. No light move while the head is thrown
  (`LivingFlailDeployment`): the moveset is empty then, and a press does nothing.
- The hold-and-throw use is untouched. Keep the flail's own in-hand rendering (`MixinPlayerItemInHandLayer`,
  `LivingFlailLayer`) working.
- Tests: the smash hits in line and knocks back; while deployed a press starts nothing; the thrown head's shatter
  finisher test still passes.

### Task 5: Sickle

**Files:** Modify `LivingSickleItem.java`; create `LivingSickleArtRules.java`, `client/player/LivingSickleMotions.java`,
`gametest/LivingSickleArtGameTests.java`; shared files.

- One-handed; the moveset follows the mode (`mode(stack)`). Short Reap: three quick reaping arcs (arc 120 r 2.8).
  Blood Hook: two slower hooking draws (arc 90 r 3.5, a little pull toward the wielder as knockback < 0 is not
  supported, so plain light knockback). From `Stroke.SICKLE`.
- The execution bonus (+3 at or below 30% health, Short Reap) becomes `strikeBonus`. Temporary pruning sickles keep
  doing nothing extra. Use (spin / hook), sneak-use (mode cycle) and pruning are untouched; the mode-dependent attack
  speed modifiers may stay (weapon arts ignores the cooldown).
- Tests: Short Reap's arc executes a body at 25% health with the bonus; Blood Hook's moveset differs from Short
  Reap's; sneak-use still cycles the mode.

### Task 6: Claws, and the mirrored off-hand look

**Files:** Modify `LivingBaghnakhItem.java`, `LivingStaffWeaponFormHelper.java`, `LivingStaffWeaponFormRules.java`,
`LivingArsenalInventoryGuard.java`, `LivingStaffWeaponFormEvents.java`, `StaffCradleBlockEntity.java`,
`mixin/core/MixinLocalPlayer.java`, `client/event/ClientInputEvents.java` (+ `ClientTickEvents.java`),
`common/item/TakesBothHands.java`, `mixin/core/MixinPlayerItemInHandLayer.java`, `client/event/TwoHandedHandEvents.java`,
`client/player/WeaponArtPose.java`, `client/player/WeaponArtMotions.java`, `client/event/WeaponArtInput.java`,
`common/item/weaponart/WeaponArtItem.java`; create `LivingClawsArtRules.java`, `client/player/LivingClawsMotions.java`,
`gametest/LivingClawsArtGameTests.java`; tests `LivingStaffPairedClawRulesTest.java` (replace),
`ClinicalBloodProgressionGameTests.observationalDropKeepsTransformedStaffAndPairedOffhand` (its off-hand assertion);
shared files.

- **No second claw item, ever.** Delete the paired off-hand claw: `shouldEquipPairedOffhandClaw` and its use in
  `applyWeaponForm`, `isPairedClawForm` / `keepPairedOffhandClaw` in the sanitizer, `removePairedOffhandClaw` and its
  callers. The sanitizer then deletes any old stray off-hand claw (dev worlds only; the mod is not released).
- **Both hands through the lock:** the Baghnakh is `TakesBothHands`, always true, so the real off-hand item stays in
  its slot, hidden and unusable, and comes back untouched (the owner's option C).
- **The look:** a new default on `TakesBothHands`, `boolean mirroredInOffHand(ItemStack stack)` (false). When true the
  client draws a copy of the main-hand stack in the off hand: third person through `MixinPlayerItemInHandLayer` (render
  the main stack on the off arm instead of hiding it); first person through `TwoHandedHandEvents` (draw the off hand
  with the main stack, posed with the off-hand context, not the arm-on-grip).
- **Alternating rakes on weapon arts:** light chain R, L, R, L (from `rake(dir)` / `RAKE_INWARD` / `RAKE_OUTWARD`;
  arc about 90 r 2.5, quick: about 2 / 2 / 3 ticks). A move struck by the off hand is marked client-side with
  `WeaponArtMotions.registerOffHand(moveId)`: third person its curves drive the off arm (the motion is authored with
  `offX/offY/offZ` for the striking arm and the weapon arm resting); first person the off-hand claw plays the motion
  mirrored while the main hand rests. The server hits the same way for either hand.
- **Held attack repeats:** replace the client auto-attack (`ClientInputEvents` baghnakh branch) with a weapon-arts
  rule: `WeaponArtItem.repeatsWhileHeld(ItemStack)` (default false); while the attack key is held and the item repeats,
  the client sends the next press as soon as the chain window opens (paced by the existing rate limiter). Delete the
  `MixinLocalPlayer` swing-arm flip.
- The blindside critical (`LivingClawsCombatEvents`, `CriticalHitEvent`) must still fire on a weapon-art strike;
  check `WeaponArtStrikes.strike` and the event's vanilla-crit inputs, and fix the strike path if it blocks it.
- Tests: forming the Claws with a shield in the off hand leaves the shield in its slot (refused while the Claws are
  out, usable again after G returns the Staff) and never creates a second claw; an empty off hand stays empty; a rake
  from behind on an Obscured body is a critical that spends it (driven by `WeaponArtService.press`); the paired-claw
  unit test is replaced by one that pins the rule "no form ever fills the off hand".

### Task 7 (integrator): integrate, test, document

- Compile; fix collisions. Update `LivingWeaponCombatGameTests` swing-tick pins (the converted forms leave
  `MixinLivingEntity`; the Axe's leftover entry goes too).
- `./gradlew.bat test`, `runWeaponArtGameTestServer`, `runStrandGameTestServer` (`FormFinisherGameTests`,
  `FormFinisherBGameTests`), the living-weapon suite; review stills of every form in both views.
- Docs: `docs/HEMOMANCY_REFERENCE.md` (weapon forms, §21.2 tools and forms tables, the attack-strokes paragraph, the
  weapon-arts and two-hand-lock paragraphs), `docs/MANIPULATIONS_AND_CASTING.md` (finishers, a stage-2 paragraph),
  `docs/OPEN_QUESTIONS.md` (WA-3 built: delete the row; add play-and-tune rows), `AGENTS.md` weapon-arts bullet.
