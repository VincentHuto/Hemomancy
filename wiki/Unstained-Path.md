# The Unstained Path

*"The blood remembers. But what if we could make it forget?"*

The Unstained Path treats blood magic as **infection**, not sacred inheritance. Under Our Lady of Still Waters, you use brutal antiseptic rituals to pursue biological immortality and become something preserved, pure, and possibly no longer wholly human.

---

## Overview

**Philosophy:** Blood magic is corruption. The Fungal Entity is infection. Purity can be achieved through pain.

**Goal:** Purge the hemomantic taint, reach biological immortality, and serve as a Guardian against blood magic's spread.

The **Liber Immaculatus** uses a paginated book with chapter tabs along its right edge, contents, search, bookmarks, and a resume button, like the Liber Sanguinium. It keeps its pale paper and Clarity-gated passages. Short windows show a shorter two-page spread when space permits; narrow windows show one centered page. Longer entries continue onto additional pages.

**Trading with the Unstained.** The Zealot, the Guardian and the Acolyte trade clean materials through the Trade box in their dialogue. They won't deal with a Harbinger at the first Degree or above: their Trade box shows only a refusal. A player on neither path can trade with them. They also refuse anything stained by blood craft. The other way round, the Crimson Troupe turns away anyone the Unstained have washed: no trade, lessons or talk, only the steps of Liberation (see [Crimson Troupe](Crimson-Troupe.md)).

**Key Features:**
- Progressive purification stages (Clarity system)
- Hemolytic Solution-based rituals
- Copper and white aesthetics
- Defensive combat doctrine: Guardians favor blunt weapons, while the long-reach Silthmere Glaive and universal Absolution Dagger remain sanctioned
- Defensive and anti-corruption abilities
- Biological immortality (configurable)
- Service to Our Lady of Still Waters

---

## The Path to Purity

Unlike the Harbingers' eight Degrees, the Unstained climb two meters in turn: **Purity** (0 to 100), then **Clarity** (0 to 100).

### Start here

**Prerequisites:**
- Activated blood volume (clicked Mortal Display)
- May have experimented with blood magic (not required)
- Desire to be free of corruption

**First Steps:**
1. Use **Hemolytic Solution** at an **Unstained Podium** to suppress the infection
2. Perform **Lethean Baptism** to begin the Unstained path and start Purity
3. At full Purity, offer **Consecrated Copper** at the Podium to prepare Clarity
4. Perform **Clarity Ascension** to unlock Clarity and the advanced Silver Ward

**What Happens:**
- Lethean Baptism begins Purity; the Podium alone does not
- Clarity remains locked until Consecrated Copper preparation and Clarity Ascension
- Founding a bloodline closes ordinary cure; defeating the infection unleashed by Annetta's fatal Harbinger encounter can unlock an exceptional founder-severance rite
- You officially begin purging the infection

---

## Purification Stages

Purity starts at the Rite of Lethean Baptism: 50, minus 10 for each Harbinger Degree you held (0 from Degree 5 up; a founder who completed the Severed Covenant starts at 0). Blood magic costs more as Purity rises.

| Stage | Purity | Blood magic |
|---|---|---|
| Begun | under 25 | normal cost |
| Tainted | 25 | 1.10x cost |
| Cleansing | 50 | 1.25x cost |
| Absolved | 75 | 1.50x cost |
| Purified | 100 | blocked |

**How Purity rises** (`PurityGainEvents`):
- Killing a Hemomancy mob +0.75, an undead +0.25, another monster +0.10, and +0.25 more if you took no damage in the last 5 seconds.
- The Tears of Silthmere on the Altar of Cleansing +25 once; a Lethean Poppy Wreath on the Altar +5, repeatable.
- Any advancement +1.5.
- With Hemolysis active: picking up experience +0.1, sleeping through the night +5.
- Breeding animals +0.75, planting crops, saplings or flowers +0.10, healing a tamed animal +1.0.
- Five minutes without a blood manipulation +1.0; a minute with your blood empty or dormant +0.30.

Verdigris Aura is the early defence; it grows with Purity.

**The cure.** The first Rite of the Closed Vein at Purified strips blood magic for good: your Degree goes, your blood is emptied and made dormant, and your loadout and summons are cleared. Your bloodline is left alone.

### Clarity

At full Purity, offer Consecrated Copper at the Unstained Podium, then perform the Rite of Clarity Ascension. Clarity has five stages: Awakened (0), Discerning (25), Vigilant (50), Resolute (75) and Enlightened (100). Silver Ward is the advanced defence; it grows with Clarity.

### Clarity and Preserved Biology

After Clarity Ascension, bodily processes diminish gradually with Clarity rather than changing all at once:

- Instant Health potions and Regeneration restore progressively less health, reaching 25% effectiveness at 100 Clarity.
- Poison deals progressively less damage, reaching 25% damage at 100 Clarity.
- Hunger drains progressively more slowly, reaching 35% of normal exhaustion at 100 Clarity.
- Purity alone provides none of these effects, and unrelated healing, drowning, and ordinary damage remain unchanged.

The lore's other Fully Purified traits (a bloodless coma and waking, halted aging, sensing illness, a healing touch, plants growing near you) are not in the game.

**Warning:** Late-stage whispers from Our Lady suggest that she is becoming **autoimmune** and attacking clean tissue.

### Still Arts

The Unstained counter-arts. No rite grants one; each comes with a clarity-stage advancement (and a login catch-up):

| Clarity stage | Arts |
|---|---|
| Awakened | Silver Rebuke, Lethean Mute |
| Discerning | Still Pulse, Pale Diagnosis |
| Vigilant | Memory Shear, Absolving Step |
| Resolute | Quietus Bell, Pale Intercession |
| Enlightened | Autoimmune Edge |

Use Still Art (default R) casts the selected art; Open Radial (default Z) opens the Still Art wheel to pick one.

---

## Core Mechanics

### Hemolytic Solution

The Unstained antiseptic. Used at an Unstained Podium it suppresses the infection, the step before the Rite of Lethean Baptism. The recipe is in JEI.

### White Humor Purification

Pour a Pale Humor Flask (bottled White Humor from the Pallid Retort) on the ground to make a White Humor pool with 32 charges. Items dropped in it are purified one charge each: Blood Crystal Shards into Cleansed Blood Crystal Shards, Consecrated Copper Ingots into Pale Silver Ingots, Venous Stone into Cleansed Stone, Sanguine Glass and Panes into their cleansed forms. Clean witnesses within 4 blocks (bloomed Lethean Poppies, pale candles, unwaxed copper) speed it up and slowly take on the shed taint.

### Weapons and armour

See **Unstained Equipment** below. The Unstained fight with the warhammer, the Silthmere Glaive and the Absolution Dagger; they shun ordinary blades.

---

## Lethean Water

**Lethean Dew** and **Tears of Silthmere** are sacred fluids associated with Our Lady of Still Waters.

### Lethean Dew
- Clear, cold water from sacred springs
- Found in specific biomes/structures
- Used in purification rituals
- Heals Unstained more effectively than normal healing
- Can be collected and stored

**Effects:**
- Strong healing for Unstained
- Removes minor corruption
- Grants temporary purity boost
- Calming effect (removes negative mental status)

### Tears of Silthmere
- Rare, more potent version
- Found only in special locations
- Used in high-level purification
- Grants temporary Guardian abilities
- High healing value

**Effects:**
- Healing and cleansing
- Temporary purity spike
- Enhanced Guardian powers
- Can revive from near-death

---

## Our Lady of Still Waters

The Pale Lady is the entity that guides the Unstained: a localized force of nature, analogous to a white blood cell defending against infection.

### Her Nature
- **Not a goddess**: She is a force, not a deity
- Defensive immune response to the Fungal Entity
- Represents stillness, preservation, clarity
- Associated with water, copper, white/silver

### Her Guidance
- Whispers to Purified and higher
- Messages emphasize:
  - Purity over power
  - Preservation over growth
  - Stillness over movement
  - Clarity over passion

### Her Gifts
- Biological immortality
- Corruption immunity
- Guardian powers
- Lethean water

### Her Warning
Late-stage whispers hint at danger:
- *"Is this purity, or merely another form of death?"*
- *"The still waters can drown as surely as the flood."*
- *"What if the infection was never the true enemy?"*

At highest purity levels, some Unstained realize: Our Lady may be becoming **autoimmune**, attacking healthy tissue in her zeal to destroy infection. The path to perfect purity may not end where you expect.

---

## Unstained NPCs and Structures

### Unstained Churches

The Unstained gather in Unstained Churches. A church holds one Zealot, two Guardians and three to five Acolytes, an Altar of Cleansing and an Unstained Podium.

- **Zealot**: begins the cure and gives Observances.
- **Guardians**: protect the church, answer item questions and give Observances.
- **Acolytes**: lore about Our Lady and Observances.

### Interaction
- If you're Unstained, welcomed as family
- If you're a Harbinger, hostility or rejection; the Unstained will not trade with a Harbinger of the first Degree or above
- If neutral, cautious acceptance

---

## The Pallid Icon

The **Icon of Our Lady** (the Pallid Icon), crafted from a Pale Silver Ingot, a Pale Distillate and a Cleansed Blood Crystal Shard; the Lethean Font also gives one. A consecrated copy of a river relic.

**Effects:**
- Calls a brief apparition of Our Lady you can ask lore questions
- Raises Clarity once Clarity is unlocked (an offering at the Altar of Cleansing)
- Obtaining one grants *Our Lady of Still Waters*

---

## Unstained Equipment

### Armor

**Unstained armour** (helm, chestplate, leggings, boots)
- White lacquered plate over white robes with pale silver trim, a hooded glass respirator, and twin still-water vessels
- Set bonus: immunity to Blood Loss and Hemolysis
- Repaired with a Consecrated Copper Ingot

**Vestment of the Final Molt**
- The Enlightened reward chestpiece from the Rite of the Lethean Font; counts toward the Unstained set

### Weapons

**Absolution Dagger**
- Starts low with the blade pointing down, then rises upward and outward for a precise close strike
- Inherent Hemolysis and Weakness on hit, with increased damage against wounded enemies
- Annetta's dagger shares the same attack animation

**Silthmere Glaive**
- Broad horizontal sweep across the wielder's front
- Extended reach and cleaves up to two additional enemies

**Unstained Warhammer**
- Heavy overhead windup and downward blow, with the Living Axe's timing and a visible first-person lift before impact
- Slow attack speed with strong knockback
- Cripples enemies with Slowness and Weakness

**Unstained Shield**
- The Unstained's shield

---

## Progression Tips

1. **Start Early**: Begin purification before high Harbinger degrees. Reverting from Archon is traumatic.

2. **Stock Hemolytic Solution**: You'll need lots. Brew in batches.

3. **Copper and candles**: unwaxed copper and pale candles near a White Humor pool speed purification.

4. **Keep your hands clean**: five minutes without a blood manipulation is worth a full point of Purity.

5. **Carry the Right Tool**: The polearm is the battlefield standard; every initiated Unstained also carries an Absolution Dagger for close infection work.

6. **Find Lethean Water**: Locate a source and protect it. It's your best healing.

7. **Study Our Lady**: Her whispers contain warnings and wisdom. Listen.

8. **Don't Rush Purity**: Each stage changes what you can do. Read the stage details before committing.

9. **Observances**: the Zealot, the Guardians and the Acolytes give fourteen of them; the Book of Observances keeps the list.

10. **Question Everything**: Late-game whispers hint at problems. Stay aware.

---

## Philosophical Considerations

### Is This Really Better?

The mod intentionally questions whether the Unstained path is truly superior:

**Arguments For:**
- No corruption or infection
- Biological immortality
- Clear purpose and moral framework
- Immune to Fungal Entity
- Protect others from infection

**Arguments Against:**
- Methods are brutal (self-inflicted chemical embalming)
- Loss of all hemomantic abilities
- Physically changed, perhaps disfigured
- Late-stage hints at autoimmune disaster
- "Purity" may be its own form of death
- Living, but preserved: is that truly living?

Neither path is objectively correct. Choose based on your values and playstyle.

---

## Mutual Exclusion

**The Unstained Path and Harbinger Path are mutually exclusive.**

### Starting Unstained While Harbinger
- First White Humor Purification zeros your degree
- Lose all known manipulations
- Bloodline dissolved
- Extremely painful lore-wise
- Cannot reverse easily

### Starting Harbinger While Unstained
- First degree rite zeros your purity
- Lose Guardian status
- Corruption floods back
- Our Lady's whispers cease
- Clarity lost

### Can You Switch Back?
Technically yes, but it's devastating:
- Lose all progress in abandoned path
- Severe penalties to switching
- Lore-wise described as traumatic
- Not recommended for roleplay reasons

Choose your path and commit.

---

## Common Questions

**Q: Can Unstained use any blood magic?**
A: At low purity, weakened versions. At Guardian and above, none at all.

**Q: Do I have to give up blood magic completely?**
A: Yes, eventually. That's the point of purification.

**Q: Is biological immortality optional?**
A: Check config settings. Can be disabled if you prefer.

**Q: Can Unstained and Harbingers be friends?**
A: Lore-wise, complicated. Gameplay-wise, opposing factions but can coexist.

**Q: What happens if I drink Hemolytic Solution?**
A: Damage and poison effects. It's for external/ritual use.

**Q: Is Our Lady evil?**
A: No. She's an immune response. But immune responses can go wrong (autoimmune).

**Q: Can I serve both paths?**
A: No. They are mutually exclusive by design.

**Q: Are Unstained the "good guys"?**
A: Not necessarily. Their methods are brutal. Neither path is objectively good or evil.

---

## Observances and Quiet Work

Church Acolytes, Zealots, and Guardians offer nine persistent assignments called **Observances**. Speak to the relevant office to accept one, then return with its offering to claim the reward. The first accepted assignment grants the **Book of Observances**, which opens its own ledger of active and completed work grouped by the NPC who directed it. The **Self-Reflection Mirror** remains the separate Unstained progression screen.

- Gather four Ghost Pipe blooms.
- Weave a Lethean Poppy Wreath.
- Prepare two Hemolytic Solutions.
- Consecrate four Copper Ingots.
- Offer a Lethean Chalice after Clarity is awakened.

Observances pay substantial one-time Purity or Clarity and useful pale reagents. Acolytes teach gathering and preparation, Zealots ask for distilled water and devotional craft, and Guardians provision the church's hemolytic watch. They are deliberately non-combat objectives, making patient gathering, cultivation, restraint, and service the fastest thematic route through purification.

## Specialized Stations

The **Stillwater Condenser** has a dedicated vessel interface that turns stored glass bottles into Lethean Dew when placed directly above source water with living Ghost Pipe within four blocks. It unlocks in practice at 50 Purity. A nearby Verdigris Lattice within five blocks halves processing time and doubles each batch.

The **Verdigris Lattice** is a visible copper-and-silver ward fixture rather than a solid construction block. Its core pulses every four seconds, granting Resistance to nearby Unstained players while weakening and slowing Hemomancy creatures. Inspecting it reports its eight-block shelter and condenser effect.

The Pale Silver Pickaxe and Verdigris Censer are intentionally not part of the active path.

## Next Steps

- **[[Blood Systems]]**: Understand what you're purging
- **[[World Content]]**: Find Pallid Sanctuaries and Lethean water
- **[[Lore and Story]]**: Learn about Our Lady and the cosmic conflict
- **[[Advanced Mechanics]]**: Guardian combat techniques

---

*"The blood remembers. But in stillness, in cold clarity, in the preserving embrace of Our Lady's waters... we can make it forget. We can become clean. We can become eternal. The question is: at what cost?"*

*From the Codex of Still Waters*
