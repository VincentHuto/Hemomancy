# Hemomancy entity model standard

Use this standard for new and revised Hemomancy entities, especially NPCs, companions, bosses and alternate forms. It applies to the parts of the work requested. A specific art direction or technical constraint takes precedence. Record any departure that affects editing, appearance or reuse.

**A humanoid NPC must be able to act before it ever becomes a boss.** The ordinary form needs a recognizable silhouette, a characteristic stance, functional joints and the same finish as its most elaborate form. The player should be able to tell what the character is doing from the body alone.

## Start with the character

1. Read the relevant [lore](LORE_REFERENCE.md), [mechanics](HEMOMANCY_REFERENCE.md) and feature doc. Inspect the existing model, PNGs, held items, renderer, animation code, encounter timings and nearby faction examples where available. Reconcile old drafts with current assets and the user's latest edits.
2. Identify what the player should recognize at a distance, what the character does with their hands and where their weight rests. Choose a few features that carry that identity. Check the silhouette without glow, particles or labels.
3. Preserve accepted proportions, poses, texture work and props outside the requested change. Keep source projects and earlier user edits recoverable. For an art-only request, work in a separate output folder and leave Java, registries and runtime assets alone.

### Working through a roster

- Check the registry, role definitions and renderer before counting designs. List the base character, forms, summons, props and runtime layers separately. Include only the requested categories. For a one-at-a-time review, finish the current character and its requested forms, deliver the evidence and wait for the user's verdict before advancing.
- Start each design with a short description of the role, signature action, support points and features that must survive the redesign. Compare its unlit silhouette with its closest faction neighbor. If the difference disappears without color, change the proportions, posture or movement. A recolored Strongman was too close to the original to read as a distinct puppet.
- Decide what a transformation means. The split Beast needs a separately turning neck, jaw and outer eye for each half of the original face. The defeated Ringmaster needs his familiar mask, glove silhouette and skull cane to remain recognizable even as the strings pull his head up. Give a new body a reason to move differently.
- Trace effects to their source. The Cinder Bellows produces flame in its chest. Show the intake, compression and path to the mouth. Use existing faction examples for the flame palette. Adding a handheld torch changes what the player thinks the creature does.
- Before regenerating, compare the saved project with the last generated version. Preserve hand edits to poses, UVs, textures and clips. Fix recurring mistakes in the shared construction or mirroring logic, then retest every affected form in scope. Flag other affected projects for review before changing approved work.

## Form and construction

- Use editable Blockbench **Modded Entity** projects and cuboids for the primary models. Keep cube bounds on the 0.25-unit grid, with no dimension below 0.25. Use whole-unit dimensions where possible for clean pixel boundaries. Use pivots and bone rotations to pose the model.
- Establish the head, ribcage, pelvis, limb lengths and stance before adding trim. Shape the transition between shoulders, waist and hips. Check negative space between arms and torso, between the legs and around important props. A broad or square silhouette is appropriate when it expresses the character.
- Build clothing as connected garments. Collars meet the neck, lapels follow the chest, sleeves meet cuffs, boots enclose ankles and coat tails emerge from the waist. Use fitted overlaps or inset lining where a bend exposes the interior. Avoid coincident visible faces, floating decorations and stacks of trim that hide the underlying shape.
- Model handles, heads, clasps and other identifying details in depth. Match the corresponding item when one exists. Check the grip from both sides and keep the thumb, palm and fingers in contact. A prop that rests on the floor must reach it in that pose.
- Give alternate forms a shared visual identity and a clear change in posture, silhouette or behavior. Retain equivalent articulation and compatible bone names wherever the anatomy is shared. A transformed feature should affect how the creature moves.

## NPC rig and posing

Use stable, descriptive names and distinct left and right chains. Preserve existing export names when required. This is the minimum functional hierarchy for a humanoid. Equivalent intermediary groups are fine.

```text
Root
  Pelvis
    Torso
      Chest
        Neck (where present)
          Head
            Headwear, jaw and facial features
        Shoulder                  [each arm]
          Upper arm
            Elbow
              Forearm
                Wrist
                  Hand
                    Thumb and fingers or articulated grip
                    One-handed prop
    Hip                           [each leg]
      Thigh
        Knee
          Lower leg
            Ankle
              Foot
    Coat tails or hanging cloth
```

- Put each pivot at the actual bend. Center both ends of a sleeve on the same elbow axis in the straight test pose. Check that the outer edges, seams and highlight bands continue across the join. **Two cubes can touch and still look dislocated.** Reject a sideways step, a visible hole or a sliding cuff.
- Test both sides independently. Flex the shoulder, elbow, wrist, hip, knee and ankle through the intended range, including the deepest bend. Check the outside of the bend for gaps and the inside for heavy clipping. Leave room for the neck and jaw to turn.
- Pose the character with purpose. Show balance through the hips, spine and shoulders, a clear gaze and appropriate elbow and knee bends. A seated character needs thigh support and hanging shins. A crouch needs lowered hips and adjusted ankles. Keep planted feet stable, allow the heel to lift on a deliberate step and let the hand guide the prop.
- Give movable details their own pivots where they attach. Parent a bell to the last tail segment, a jaw to its hinge and a claw to its wrist. Use a chain for flexible extensions. Check both ends of cords and tethers as their anchors separate.
- Adapt the same principles to nonhumanoids. Check each load-bearing leg, wing fold, tentacle base, jaw, fin or other functional joint according to the anatomy.

### Hands and contact

1. **Name sides from the character's perspective.** Label each additional pair by position. Unpose the wrist and inspect the palm, back and thumb edge. In a front view with palms facing the viewer and fingers pointing up, both thumbs point outward. In a relaxed stance with palms facing the thighs, thumbs lead forward. Screen position alone cannot establish handedness.
2. **Check the whole hand after mirroring.** Identify the thumb base, index, middle, ring and little finger in order. The index borders the thumb. Knuckles bend toward the palm and the thumb opposes the fingers. Check rotation signs, pivots, fingertip order and texture cues. Moving the thumb alone can leave a reversed fist. Test the free hand, gripping hand and every extra pair independently.
3. **Test a grasp in motion.** The palm and thumb pad meet the handle on opposing sides of the grasp. Check each intended finger contact and joint through a wrist roll, full reach and recovery. Hide the prop for one inspection, then restore it and check the clearance around the cuff, torso and face. Check a planted cane at the floor as well as at the grip.
4. **Give a shared prop one transform.** For a bowl, tray or bar, define both support points in the prop's local coordinates. Drive the object from a common parent or one hand and solve the other arm to its contact. Track both points through the full gesture. A level bowl can still slide off one palm.

For automated checks, transform landmarks through the full bone hierarchy. Define **D** from wrist to knuckles, **P** from the back of the hand through the palm and **V** from little knuckle to index knuckle. Calibrate the sign of `dot(cross(D, P), V)` on a visually verified hand in the same coordinate system. Opposite hands should give opposite signs. Check the thumb base against that same index side. For a curling digit, measure the fingertip's motion toward the palm relative to its own knuckle. Treat a flat hand or a near-zero result as a case for visual inspection. Save labeled close-ups so a reviewer can check the result without the prop obscuring it.

### Joint fit and surface flicker

- In a temporary test pose, straighten one chain at a time. Then sample partial and deep bends, for example 45°, 90° and 112° where anatomy allows. Rotate the camera around both sides of the hinge. Check the shoulder under the sleeve, the inner elbow, the wrist inside the cuff, the back of the knee and the ankle inside the boot. Repeat with the neighboring joints moving together.
- Bridge a gap with an inset hinge or lining centered on the bend. Keep the outer garment continuous. Check that the lining stays inside the silhouette when straight and fills the opening when bent. A volume intersection test can pass while the visible sleeve steps sideways.
- **Check geometry separately from UVs.** For each sampled pose, transform face corners and outward normals into a common space. Find co-facing faces on the same plane, project them onto that plane and test for overlap with positive area. A shared edge is fine. Record the cube names, faces, clip and time for each suspect pair. Inspect near-coplanar faces in motion too.
- Start with layered hair, sleeves, cuffs, forearm shells, elbow inserts, hems and coat tails. Trim the duplicate surface or inset the lining on the quarter grid. Recheck the joint from a grazing angle and at gameplay distance. Moving a UV island cannot cure two surfaces competing for depth.

## Texture and UV contract

**Use one texture pixel per Blockbench grid unit on every face.** Apply it to the body, clothing, hands, underside, attachments, small details and all forms. Choose the atlas size to fit the geometry. A 256-square atlas alone proves nothing about density.

For a cube of width X, height Y and depth Z, measure the absolute span of each UV rectangle in texture pixels before posing. Account for swapped axes on a quarter-turned UV. Mirroring changes direction only.

| Faces | Expected UV span |
| --- | --- |
| North and south | X by Y |
| East and west | Z by Y |
| Up and down | X by Z |

A 3 by 8 by 4 sleeve needs 3 by 8 fronts, 4 by 8 sides and 3 by 4 ends. A quarter-unit placement does not require a quarter-unit dimension. Avoid thin parts whose texture mapping collapses or samples adjacent pixels. Check Box UV warnings and use explicit per-face UVs when needed.

- Author pixel clusters at native resolution. Establish clean, connected shadows and highlights. Use a coherent faction palette with purposeful saturation and contrast. Velvet takes broad, soft bands, lacquer takes narrow reflections and metal takes sharper bright edges. Keep folds tied to seams, tension and the direction of the limb.
- Check front, side, rear and normally concealed faces. Keep mapped areas in bounds, separate unrelated islands, document intentional sharing and check for transparent holes, stretching, bleeding and flicker. Keep emissive masks registered to the diffuse UVs.
- Embed the texture and supply the matching external PNG. Verify identical decoded pixels. For cycling textures, retain the same per-frame UV size, supply a static fallback and verify the loop seam. Keep a separate playback project if the primary format cannot preview the effect.
- Validate the saved mapping against the actual PNG. Convert project UV coordinates to pixels using the image and declared UV sizes on each axis. Check all six faces per cuboid, including hidden caps. For Box UV, verify the layout the editor reconstructs from dimensions, offset and mirror state. If rounding collapses a thin face, change the construction or use a supported mapping that preserves the exact span. Reopen and check again.
- Inspect the diffuse texture alone, then the emissive mask alone and both together. Keep organic shading aligned with muscle, shell plates, growth or branching tissue. Reserve the brightest pixels for features the player should notice. A state-dependent glow must be removable without leaving a second painted copy of the effect.

## Motion and combat

Rig for movement even on a model-only job. Author clips when animation is in scope.

- For NPCs, select motions appropriate to the role. Consider idle, turning, walking, talking, working, presenting an item, sitting and reacting. Give each a distinct weight shift or gesture. Let the head, hands and posture express intent. Avoid synchronized movement of every part.
- For existing attacks, inspect the actual move timeline and animation code. Record wind-up, tracking lock, release, each impact, follow-up and recovery in local ticks. At 20 ticks per second, tick 14 is 0.70 seconds. Preserve the difference between releasing a projectile and its arrival.
- Give each move a readable anticipation, committed action, follow-through and recovery. Check adjacent attacks side by side. A player should distinguish them before impact. Keep a braced joint steady when appropriate. An unused pivot across an entire phase deserves inspection.
- Use secondary motion that follows the main action. Offset cloth, tendrils, claws, tails and bells along the chain. Keep contact points attached and avoid abrupt rotation reversals, joint popping and drift at loop boundaries.
- Keep gameplay travel, spawned hazards, targets and damage separate from local posing. Identify what the runtime supplies. Label proposed attacks separately and describe their tell, threatened space, timing and opportunity to respond. Art approval alone does not authorize implementation.

### Motion review after a revision

- Replay existing clips after any change to rest rotations, pivot positions, hierarchy, hands or garment depth. Check which joints actually move in the saved tracks. A densely keyed chest can hide rigid limbs. For each gesture, identify what leads, what bears weight, what counters it and what settles last.
- Record clip name, length in ticks and seconds, loop mode, important cue ticks and the source of the timing. If code fires an action immediately, label the flourish as visual timing. A later downbeat must not imply a delayed gameplay effect.
- Sample every tick, then half ticks through fast changes, contacts and short transitions. Inspect interpolation between keys and the last-to-first motion of loops, including direction and speed. For a one-shot compare its exit with the actual next pose. Review at normal speed as well as frame by frame.
- Track the planted sole or anchor in world space, accounting for travel supplied by the game. Check height **and** horizontal drift. For a swimmer, check stroke direction, body pitch and clearance through a turn. For an anchored body, keep the base fixed while the free anatomy reacts. Inspect both endpoints of flexible chains and the swept path of long props.

## Acceptance and handoff

| Check | Evidence required |
| --- | --- |
| Project integrity | Reopen or parse the saved project. Check unique IDs, reachable cubes, valid bone and animation targets, pivots, dimensions, UVs and matching PNGs. |
| Silhouette and materials | Inspect front, three-quarter, profile and rear at gameplay scale, then close-ups of the face, joints, hands and props. Inspect each form independently. |
| Articulation | Inspect straight and flexed joints, including extreme poses and transitions. For clips, sample each game tick and inspect fast changes between keys. Check alignment visually even when overlap tests pass. |
| Motion | Review loops and one-shots at normal speed and scrub the cue frames. Verify floor contact, grip, tether endpoints, cloth clearance and return pose. Check interrupted or chained attacks where applicable. |
| Delivery | Supply editable models, embedded and external textures, preview images and, for animation work, a motion preview and clip list with cue ticks. Give absolute paths and filenames. Identify the production project and any preview-only variants. |

Report file validation, rendered review, native Blockbench playback and in-game review separately. State which checks were actually run and what remains unverified. When runtime work is authorized, check the relevant variants, scale, lighting, transitions and synced timing in the client.

For repeatable reviews, record the following with each handoff.

| Evidence | What to record |
| --- | --- |
| Saved files | Project format, bone and cube counts, faces checked, density failures, out-of-bounds UVs, overlaps, missing pixels and embedded PNG comparison. Check for cycles, duplicate IDs, orphaned cubes and stale animation targets. |
| Pose tests | Forms, clips, sample interval, bend angles, contact pairs and unresolved exceptions. Distinguish sampled results from continuous guarantees. |
| Rendered review | A turnaround, gameplay-size silhouette, hand and joint details, and a motion reel when applicable. Include the hardest intermediate pose and a clear view of each support point. |
| Native and runtime review | Record opening, texture import, timeline playback and client testing individually. Opening a project verifies loading only. Name any states or layers simulated in a separate preview. |

When a revision supersedes a draft, regenerate the PNGs, preview sheets, reel and cue sheet from the same final project. Clearly identify the file to open. Keep earlier edits recoverable outside the current delivery set.

## Crimson Troupe examples

The Crimson Troupe Ringmaster is the quality reference for this standard. His proportions and palette belong to him. Apply the same care to a stocky merchant, a seated scholar or a many-legged creature.

These examples live in the local art output folder and may be absent from a fresh checkout. The requirements above stand on their own.

- [NPC performance rig](../outputs/crimson-troupe/velvet-curtain/performances/Ringmaster_NPC_Performances.bbmodel) and [joint study](../outputs/crimson-troupe/velvet-curtain/performances/NPC_joint_study.gif) show the bent perch, independently moving knees and differentiated arm gestures.
- [True Self rig](../outputs/crimson-troupe/velvet-curtain/performances/Ringmaster_TrueSelf_Performances.bbmodel) uses the living hat as the head. The jaw, shadow claws, tethers and bell-ended tail each have a movement role.
- [Showreel](../outputs/crimson-troupe/velvet-curtain/performances/Ringmaster_showreel.mp4) and [cue sheet](../outputs/crimson-troupe/velvet-curtain/performances/Attack_cues.md) distinguish the coded finale timings from the proposed attacks. The [eye playback project](../outputs/crimson-troupe/velvet-curtain/performances/TrueSelf_Motion_and_Eyes.bbmodel) is a separate Free-format preview.
- The [isolated hand study](../outputs/crimson-troupe/hand-review/isolated.png) and [posed hand checks](../outputs/crimson-troupe/hand-review/work/verify.py) cover the Strongman and Fire Breather. Adapt the palm axes and grip landmarks to the new rig before reusing the checks.
- The [defeated Ringmaster](../outputs/crimson-troupe/puppets/ringmaster-pattern/RingmasterPattern_preview.png) shows how to preserve identity across a change of role. Its [surface audit](../outputs/crimson-troupe/puppets/ringmaster-pattern/work/audit.py) and [contact checks](../outputs/crimson-troupe/puppets/ringmaster-pattern/work/check.py) illustrate two separate tests. The scripts depend on local helpers and project-specific names.

## Applying the standard to the Brined Court

Read [Brined Court](BRINED_COURT.md), the house and strain table in [lore §6.3c](LORE_REFERENCE.md) and the [mechanics reference](HEMOMANCY_REFERENCE.md). Start with [CourtRole](../src/main/java/com/vincenthuto/hemomancy/common/entity/npc/court/CourtRole.java) for each resident. Check bosses and environmental presences separately. A named presence in a scene does not automatically need a combat rig.

1. **Identify the resident.** Record house, strain, stage, body, behavior, occupation and interaction states. Read the matching [model](../src/main/java/com/vincenthuto/hemomancy/client/model/entity/npc/court/) and its [source art and animation helpers](../tools/model_export/). Compare the role with another member of its house. Let the house's biology connect them while their daily work distinguishes them.
2. **Separate the layers.** Inspect [CourtMemberRenderer](../src/main/java/com/vincenthuto/hemomancy/client/render/entity/npc/court/CourtMemberRenderer.java) and [CourtStrainLayer](../src/main/java/com/vincenthuto/hemomancy/client/render/entity/npc/court/CourtStrainLayer.java). List what belongs to the base mesh, what the strain supplies and what the renderer rotates, hides or lights. Check the actual model ancestry for layer eligibility. Avoid doubling growths or applying the swim pitch twice.
3. **Fit the attachments.** Place upper growths on the upper arm or thigh and lower growths on the forearm or shin. Check head and torso anchors through turns and bends. Where a layer is supplied separately, show the base and a labeled assembled preview when available. Document any missing layer. Inspect active and resting silhouettes in clear light and a dim underwater preview.

| Role | What the review should show |
| --- | --- |
| Offering Bearer | Both palms support the bowl while walking and raising it toward a visitor. Check the space between rim, chest and chin. |
| Rooted Elder | The root mass holds still. The torso breathes, the head follows the visitor and the plumes draw in as the arms fold. |
| Edge-swimmer | Compare resting and swimming sail positions. Check the schooling flush separately from the ordinary raised sail. |
| Lamp-colony | Show how the anchored strands release to speak and settle back into the network. |

Use the Ringmaster to judge joint quality, texture discipline and expressive range. Choose the Court's materials, support points and motion from the resident's own habitat and behavior.

## Prompt appendix

Apply the Hemomancy entity standard in `docs/ENTITY_MODEL_STANDARD.md`. Use the Crimson Troupe Ringmaster as the quality reference. Follow this character's own lore, faction, anatomy and role. Inspect current models, textures, related NPCs, props and animation references first. Preserve accepted work and stay within the requested scope.

Build an editable Blockbench Modded Entity model with cuboids on a 0.25-unit grid. Keep every dimension at least 0.25 units. Use exactly one texture pixel per grid unit on every face, including props, undersides and small details. Verify the UV dimensions face by face. Hand-author clean material shading, connected highlights and purposeful folds at native resolution. Supply a matching embedded texture and external PNG.

Give each humanoid form a complete rig from root through pelvis, torso, chest, neck where present and head. Articulate each shoulder, upper arm, elbow, forearm, wrist, hand, grip, hip, thigh, knee, shin, ankle and foot independently. Check every hand from both sides, including extra pairs. Verify thumb side, finger order, inward curl and prop contact in motion. Fit clothing across straight, partial and deep bends. Scan posed faces for flicker and inspect seams, hair, cuffs and hems up close.

Identify how the body stands, swims or stays anchored. Give flexible anatomy connected pivots and preserve support points. Keep separately rendered growths and effects distinct from the base mesh. Preserve the character's identity across forms and make each silhouette and action readable without glow.

When animation is requested, give each action a distinct tell, weight shift, follow-through and recovery. Match existing release and impact ticks to current code. Label artistic timings and proposed moves separately. Review existing and new clips, loop seams, planted contacts and fast transitions between keys. Inspect every form from multiple angles at gameplay scale and close up. Deliver absolute paths, matching previews, a motion reel and cue timings as applicable. Report automated checks, rendered review, native loading, native playback and in-game verification separately. Leave Java and live assets untouched for art-only work. For a one-at-a-time roster, stop after the current character for review.
