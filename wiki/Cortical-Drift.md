# Cortical Drift

The Cortical Drift is an End biome built around one thing: a brain the size of a small island, hollow, wired inside with nerve fiber, and quietly arcing lightning between its own synapses years after whatever occupied it went still. Two broken, gently tilted rings of smaller islands orbit that Vagrant Mind. They are strung to one another by sagging cable bridges anchored in the same black-blue-yellow-white tissue the brain is made of, so the whole formation reads as one nervous system held in orbit rather than unrelated landmarks scattered through the void.

It's also the Ferric Ductilis school's natural home turf: the bridge network is wired for conduction, not just decoration.

## How to find it

Cortical Drift generates in the End among the scattered outer islands — it's woven into TerraBlender's outer-End tables rather than living in its own pocket dimension. You will not stumble into a complete formation beside the dragon fight. Each generated archipelago takes its actual Vagrant Mind placement as its centre, then grows two broken rings of small flat-topped islands around it: bone-white crust over deep blue stone, yellow ganglion seams, tapering undersides hung with stalactite spikes, and nerve cables sagging around the orbit through floating ganglion knots. The archipelago feature is invoked throughout the End and performs its own Mind-candidate check, allowing one orbital system to cross biome borders without islands or cables being sliced at chunk edges.

Whether a given world generates any Cortical Drift at all, and how common it is, is controlled by server config (`enableCorticalDriftEndRegion` and `corticalDriftEndRegionWeight`) and requires a restart to change.

## Blocks

The biome's terrain and structures are built from ten blocks that function as a shared material language rather than random decoration — you'll see the same four colors everywhere, from the ground under your feet to the brain's shell to the bridge anchors:

| Block | What it's for |
|---|---|
| **Neural Tissue** | The black bulk stone — deep strata and the core of every bridge anchor |
| **Axonal Slate** | Deep blue banded stone just under the surface crust |
| **Myelin Sheath** | The white/bone surface crust you actually walk on |
| **Ganglion Matter** | Yellow, faintly glowing (light level 6) — seams in the crust and anchor cores |
| **Cortical Folds** | Ridged gray-white skin, used only on the Vagrant Mind's exterior |
| **Nerve Fiber** | Thin cable segment, oriented along its run |
| **Nerve Bundle** | Thick, multi-strand cable segment for the heavier bridges |
| **Synaptic Node** | White, brightly lit (light level 10) — every branch point and bridge terminus, and the block that makes the whole network conduct |
| **Dura Membrane** | Translucent skin stretched over cavity openings |
| **Dendrite Growth** | Small decorative cross-model growth scattered on the surface |

None of these have special drops beyond themselves — they're a building and crafting material, not a farming target. A heads-up: the current textures are early placeholders and are due for a proper hand-drawn pass, so don't read the art as final.

## The Vagrant Mind

At the centre of each archipelago sits the Vagrant Mind: one colossal brain, roughly 150 to 250 blocks across, grown rather than built — nobody constructed it, and no faction claims to know who or what it belonged to. Minds keep their normal structure placement frequency even when a natural End island crosses their space. During generation, only intersecting vanilla End Stone inside a slightly expanded version of the Mind's joined-lobe silhouette is opened to air before the organ is placed. The irregular clearance follows the cerebrum, cerebellum, and brainstem rather than cutting a box or sphere, leaving an organic terrain lip around the finished structure while protecting authored blocks and unrelated structures. Its exterior is a ridged shell of gyri divided by a gently wandering sagittal sulcus of exposed neural tissue. The seam remains closed instead of opening a straight window into the hollow interior. Beneath the rear cerebrum, the paired cerebellar hemispheres have a narrow median cleft and their own crosswise folia, making them read as two folded lobes. They taper into an elongated, narrow brainstem that descends well below the rest of the organ, giving the underside a distinct silhouette instead of one rounded cerebral lump. Inside, it's hollow, and the cavity is fully explorable: a web of nerve fiber and nerve bundle is strung between anchor points across the inner shell, meeting at synaptic nodes that still spark with lightning on their own, unprompted, the same way the bridges outside do.

It's worth the detour. The fissure entrance is usually visible from a distance once you know to look for it, and the interior is one of the biome's few enclosed, walkable spaces rather than open void terrain.

## The bridge network

Every island in a given stretch of the Drift is connected to at least one other by a sagging fiber-cable bridge; a few well-placed hub islands carry three to five bundles at once, which is usually a sign you've found a more important junction. Where a cable lands, expect a knot of neural tissue and axonal slate shot through with ganglion matter, capped by a bright synaptic node — that's the anchor, and it's a reliable place to look for the next bridge onward.

One honest limitation: the network doesn't stretch forever. Each orbital system is planned from one Vagrant Mind placement, so its islands are wired locally rather than being connected to the next Mind's orbit across the void.

## The storm

Storm cloud hangs among the islands: separate, torn banks of every size, with the open End sky between them. They gather thickest round the brain, in a ragged collar at different heights, cling under and beside the rims of some islands, trail thin along some of the nerve cables, and drift slowly round the brain above and below the rings. The brain's own soft violet light catches the sides of the banks that face it.

Lightning bounces between the nerves and the cloud. A bolt leaps from a synaptic node into the nearest bank, the light flickers inside it and jumps to a bank or two beside it, and a return stroke comes down to another node, followed by a nerve arc between the two. Sheet lightning glows in the banks between strikes. Fly into a bank and the world closes to a few dozen blocks of violet murk, opening again as you leave it.

The storm is ambience: it does no damage and changes nothing about the fight inside the Mind. Two client settings control it: **Render Cortical Storm** turns it off, and **Cortical Storm Detail** (3 to 8, default 5) trades how finely the cloud is drawn against frame time.

## Ductilis synergy

This is the payoff for Ferric Ductilis players: synaptic nodes are registered as conductors, so conduction-based manipulations — Storm and its kin — chain along the bridge network exactly like they would through wired-up iron construction blocks. Standing on one island and triggering a conduction cast can carry current down a bridge, into a hub, and out along every bundle it connects to, node by node, with no special setup required. Between that and the Vagrant Mind's own internal web, the Cortical Drift is built to be fought and cast in, not just looked at.

## Myelin Borers

Something lives on the cables. Myelin Borers are blind, segmented grubs that scrunch along exposed
nerve fibers and connections rather than walking the islands. New Vagrant Minds place a few on the
middle of their interior web, and natural spawns require a cable directly underfoot. Most of the time
they are busy repairing: find a span with a chunk missing and, given a little time, a Borer will close
it back up. Pale gold light gathers around the repair; red sparks and fragments mark one chewing a cable.
When a route crosses a missing section, the grub vanishes into a red-gold ball of Ductilis lightning
and zaps to a nearby cable before reforming.

They will not bother you unless you bother the network. Break a fiber, bundle or synaptic node near
one, or hit a Borer, and every Borer within sixteen blocks turns: they start tearing cables out of the
bridges instead of mending them, and they will come after you, biting with Neural Overload that stacks
if they land repeated hits. Leave them alone for about thirty seconds and they calm down and start
repairing the damage. They never eat synaptic nodes, so the hubs and anchors always survive and a
wrecked stretch of bridge can always grow back.

Killing one drops **Ganglion Clusters**. Four of them around a Myelin Sheath crafts a **Synaptic
Node** — and since synaptic nodes are ductilis conductors, that is how you extend the conduction
network yourself: build your own junctions and cable runs and chain Ferric Ductilis casts wherever you
want them.

The practical advice is simple. If you want the bridges intact for travelling, mine somewhere else.

## Naeglerophaeon

Exploring the Mind does not summon its miniboss. Find the **Dormant Ganglion**, a maroon-and-ivory knot pulsing among the inner Synaptic Nodes. An on-screen warning appears within eight blocks: breaking this knot will awaken **Naeglerophaeon**. Ordinary mining, cutting nerves, and killing Myelin Borers leave it dormant. Borers still defend their network.

Break the Ganglion when you are ready. It drops no item, and only the person who breaks it receives the opening cinematic. Nearby players keep their camera and movement control, but can join the shared fight. Peaceful difficulty and blocked emergence leave the knot available for another attempt.

If no living Survival/Adventure player remains within the Mind and its 16-block margin for **30 seconds**, the fight resets without rewards and the knot returns. The next attempt begins at full health. Synaptic Nodes destroyed by the abandoned boss regrow into empty space; your construction and ordinary mining remain. Defeating Naeglerophaeon permanently clears that Mind. Existing generated Minds can acquire the knot without regenerating their terrain.

A deep-maroon cluster of luminous red and yellow orbs swims freely through the Vagrant Mind.
Twelve ivory tendrils trail behind **Naeglerophaeon**, joined near their roots by thin red membranes.
Pulses travel outward through the tendril nodes and spark at their tips. A much longer crimson
capture tendril carries steady yellow-white lights. While roaming, the tendrils open slowly and
snap inward together to propel it. While tracking prey, they tuck close as its body sways from
side to side. When it turns, the outer tendril joints and long crimson tail follow through after
the core instead of rotating as a rigid cluster.

It also tends the web. When a Myelin Borer chews a repairable one-block gap, Naeglerophaeon
may leave its patrol to close it with yellow-white Ductilis lightning. Once the encounter is awake, cutting a fiber or bundle
yourself provokes it: it does not stop fighting. It turns on whoever made the cut, flashes, and
strikes them with lightning that leaves Neural Overload behind. Then it seals the gap from range,
or comes back to mend it once the fight is over.

### Phase one

It circles you, reversing direction now and then, and keeps swimming instead of freezing between
attacks. Hit it hard enough in a short burst and it darts sideways out of your swing.

- **Lightning.** The core brightens for one second before firing red-purple lightning. Solid
  terrain blocks the shot.
- **Capture.** Within twelve blocks, its long tendril can swing forward, wrap your torso, and reel
  you toward the core over five seconds. Your view grows darker and redder as you approach, while
  the core's eyes shine yellow through it. The hold also siphons your blood to heal the boss.
  Strike the gripping section or the core: eight damage breaks the hold, and allies can help. You
  can still look around and attack while held. Reaching the core causes a four-heart discharge
  before armor, then throws you away; this attack can kill you. Terrain that blocks the pull breaks
  the hold instead of dragging you through blocks.
- **Lunge.** The tendrils flare wide and a glowing line marks its path. Then it snaps them shut and
  shoots along that line. Step off the line. If it slams into terrain instead, it is stunned for a
  moment.
- **Lash.** Staying pressed against the core is not safe. When it coils its tendrils tight, back off
  more than five blocks: they burst outward in a spinning starburst that knocks you away and
  overloads your nerves.
- **Tip sparks.** From range it flicks a string of sparks off its tendril tips. Each one strikes
  where you were standing when it fired, so keep moving.
- **Conduction.** It charges a synaptic node near you, then lightning runs outward along the
  connected fibers and bundles. Get off the bridge or move well away from the cable.

### Phase two

At half health it shudders, blazes violet, and sends a pulse through every nearby node; it cannot
be hurt during that moment. From then on it attacks more often, circles closer, and lunges twice.
It also gains two more moves:

- **Nerve dive.** It shrinks into a synaptic node, travels through the web as a signal it cannot be
  hit in, and bursts out of another node to attack. The destination node flickers just before it
  emerges.
- **Core nova.** It curls its tendrils into a trembling cocoon while the core turns white-hot, then
  releases a ring of lightning out to ten blocks. Get terrain between you and the core.

### Overload

At one tenth of its health, no single blow can finish it. It abandons you and rises to the centre
of the Mind's nerve web. There it points straight up and throws its tendrils open like a
wind-turned umbrella, its long tail hanging and writhing with light. Every pulse that climbs the
tail ends in a blast that burns out one of the Mind's synaptic nodes. Each burned node spits two
to six homing sparks that chase you. They are slower than a sprint, so keep running and use
terrain to break them. You can still wound it here, but it will not die until the web is gone.

When the last node burns out, it goes **Drained**. Grey, dark and harmless, it drifts from one
burned node to the next, twitching. This is your chance to finish it.

The Mind's resident does not respawn after defeat and does not appear in Peaceful mode.
Minds generated before this encounter was added can still house one. A Mind whose resident has been defeated keeps its fibers and bundles but loses its original synaptic nodes, so place crafted nodes there before using it for Axonal Transduction.

Defeating it drops one **Naeglerophaeon Ganglion**. Place that ganglion beside a blank Hematic Memory in the **Somatic Loom**, prepare four **Neurotic enzymes**, and project **600 mL blood** to weave **Memory of Axonal Transduction**. Absorb it through the Iron Brazier. Learning requires Degree 6; using it requires 65 Ductilis alignment.

Enable this passive through your manipulation controls and touch a **Synaptic Node**. For a base entry cost of **150 mL**, your body becomes a yellow-white electrical impulse inside the nerve network. Build continuous one-block-wide runs of **Nerve Fibers or Bundles**, with nodes at your entrances and exits. Natural and player-built routes work in every dimension.

Finish using an open station and put away any item held on your inventory cursor before entering. While dissolved, you cannot move inventory stacks, drop items or collect items and experience from the world.

Hold forward to travel toward where you look along the run at **32 blocks per second**; turn the camera around to reverse while still holding forward. Backward travels away from where you look. Simple bends follow the cable automatically. Release to stop; look into the desired branch at a fork. Sneaking bypasses entry while physical, or slows signal travel to **6 blocks per second**. There is **no upkeep or duration limit**. A severed run stops you rather than letting you jump its gap.

Another node reforms you above or beside it. Leave clear space for your full body. If the exit is blocked, remain a signal and backtrack. You must leave contact with an arrival node before it can draw you in again, including after reconnecting. Disabling the passive or losing its eligibility returns you safely to your entry, as does interrupted-session recovery.

During travel, nearby nodes glow **bright yellow**, fibers appear **dull white**, and the surrounding world becomes **deep red and black**. Nerve highlights fade within sixteen blocks, including buried routes. Your view provides enough orientation to follow the network, but ordinary terrain remains hard to read. Attacking, casting and working blocks are unavailable while dissolved.

**Old Synaptic Step tools are dormant.** Dismantle one in a crafting grid to recover its ganglion for the Loom.
