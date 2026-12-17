# Sound

## What it is

Every sound the mod plays: the events in `sounds.json`, the vanilla `SoundEvents` calls still in code, and the silent
moments that should have a sound. Most moments still borrow a vanilla sound. The 2026-11-13 audit
([audits/2026-11-13-sound/README.md](audits/2026-11-13-sound/README.md)) has one row per moment with a target sound and
search phrases; it is a dated snapshot and is not edited.

## Where it lives

- `common/init/SoundInit.java` registers the events; `assets/hemomancy/sounds.json` defines them; files are under
  `assets/hemomancy/sounds/`; subtitles are `subtitle.hemomancy.*` keys in `en_us.json`.
- **Cast events.** Each manipulation that sounds on cast has one `manipulation.<id>.cast` event, listed in
  `ManipulationCastSounds.CAST_EVENTS` and registered as `SoundInit.MANIPULATION_CAST`. `ManipulationCastSounds` plays it for player casts (the ids in `PLAYER_CASTS`; the rest
  sound from their own code) and `EntityCasts` plays it for a Will's or Vesper's cast, through `playEntityCast`. In
  `sounds.json` each event aliases the vanilla cue it used before, with that cue's volume and pitch, so a sourced file
  replaces the cue with a data change only. Since the blood moveset's batch A (2026-11-26) five cast events play a
  sourced file (`hematic_tide`, `hematic_slab`, `cauterizing_rebuke`, `glacial_course`, `ferric_recoil`), and since its
  batch B the same day four more (`saltatory_conduction`, `specular_pane`, `dead_pledge`, `gravewalk`), nine in all; each
  is listed in `ManipulationCastSoundsTest.SOURCED`, which every other event's vanilla alias is still checked against. All share
  the subtitle `subtitle.hemomancy.manipulation.cast`.
  `ManipulationCastSoundsTest` and `EntityCastGuardrailTest` pin this.
- **Credits.** [SOUND_CREDITS.md](SOUND_CREDITS.md) has one row per file under `assets/hemomancy/sounds/`.
  `SoundCreditsTest` fails on a file with no row, a row with no file, or a sourced row with no allowed licence.
- **Audit tools.** `tools/sound_audit/` (local, untracked): `inventory.py` rebuilds the raw inventory,
  `render.py` the audit files. The candidates come from the purchased Gamemaster Audio Pro Sound Collection in
  `game_audio_pro/` (gitignored, never committed): `gap_index.py` groups its wavs into name families
  (`gap/families.txt`), `gap/match_*.json` holds the matched families per priority 1 event, and `gap_audition.py`
  builds `gap/audition.html` (the area list) and one `gap/audition_<area>.html` page per audit area; they play the library files in place, share one store of picks and export `gap_picks.json`. The older Freesound
  pull (`pull_candidates.py`, `candidates/audition.html`) is kept for the library's gaps.
- `removed_assets/` (untracked) keeps every file a sound change replaced, under its old path.

## Sourcing routine

1. Re-run `python tools/sound_audit/inventory.py`, so the audit rows point at today's lines.
2. Take the owner's pick for the event (UN-44, from `gap/audition.html`, saved as `gap_picks.json`). Game Audio Pro is
   the source; a Freesound CC0 or Sonniss GDC file comes in only where the library has nothing that fits (UN-18, as
   amended 2026-11-25).
3. Work from the original file. A Game Audio Pro or Sonniss file is always edited before it goes in (trimmed, layered
   or processed), never committed raw, because the repository is public.
4. Downmix a positional sound to mono OGG Vorbis. Music and non-positional UI may stay stereo.
5. Trim to the length the moment needs, at the pitch the code plays it (a cue played at pitch 0.6 lasts 1/0.6 times
   its file).
6. Name it after its event (`entity/<mob>/<cue>N.ogg`), point the event at it in `sounds.json`, and drop the vanilla
   alias.
7. Add its row to [SOUND_CREDITS.md](SOUND_CREDITS.md) in the same change.
8. Check the timbre rule below before it goes in.

## Rulings that bind

- **UN-11 A (2026-11-14).** Priority 1 only, shared sets first, then by area. Shared sets first: palette, heartbeat,
  living weapon wake and rest, block types, puppet voices, casts.
- **UN-13 A (2026-11-14).** No bell, brass or copper timbres on Harbinger content. Funeral Bell and Velorum's toll
  become struck iron. Copper stays for Unstained. Not built yet: Funeral Bell's cast event still aliases the vanilla
  bell until its iron file arrives.
- **UN-18 A (2026-11-14).** Sound files come from Sonniss GDC bundles and Freesound CC0, every file with a credits row.
  Sonniss files go in edited, never raw, because the repo is on GitHub.
- **UN-18 amended (2026-11-25, owner).** The owner bought the Gamemaster Audio Pro Sound Collection because the
  Freesound clips were too inconsistent. It is the source for every new sound; Freesound CC0 and Sonniss GDC fill only
  what it lacks. The library lives in `game_audio_pro/`, is gitignored and is never committed or redistributed; its
  files go in edited, never raw, with a `Game Audio Pro` credits row naming the library file. Files already shipped
  from Freesound stay.
- **UN-14 A (2026-11-14).** Putriciel has no voice. His body gets non-vocal sounds of his own (mould tearing, a sac
  creak). Not built yet (Sound S5).
- **UN-12 (2026-11-14, accepted default).** One `manipulation.<id>.cast` event per manipulation, read by player casts and
  by `EntityCasts`, each aliasing today's vanilla cue until its file arrives. An entity's cast of a manipulation that
  has a player cue uses the player's cue. Built in B35.
- **UN-16 (2026-11-14, accepted default).** `entity.mycophant.teleport` is now `entity.mycophant.split`. The death file
  is trimmed so it ends with the 6 s yield scene; the untrimmed file is in `removed_assets/`. The quiet yield cue is a
  Sound S5 row. Built in B35.
- **UN-17 (2026-11-14, accepted default).** A termite chews with one quiet wood knock a second, not the zombie's door
  bang every 8 ticks. On a Stained Priestess plunge only the first and last thorn of the line sound. Built in B35.
- **UN-70 (2026-11-14, accepted default).** A credits file with one row per shipped file (file, source, author, licence,
  link) and a test that every file has a row. Files that predate it read "source not recorded" for the owner to fill
  in. Built in B35.
- **UN-36 (2026-11-14, accepted default).** The seven same-day fixes of 2026-11-13 stay as built: 17 positional files
  downmixed to mono, the "not enough blood" refusal audible through `rite.cancel`, the Loom's Staff charge every 8
  ticks, no doubled hurt sound on Velorum and Seraphae, Putriciel's ambient silent in fire stages, one moth brush
  scrape, `sclerite_block` on METAL.

## Calls made without the user

- B35: the shared cast subtitle reads "Blood manipulation cast".
- 2026-11-25: Game Audio Pro files follow the Sonniss rule (edited, never raw) because the repository is public; the
  library's licence was not read for this. The matcher skipped the Retro, cartoon, music, announcer and toy folders.
- B35: the death file is cut to 3.6 s, not 6 s. The code plays it at pitch 0.6, so 3.6 s of file lasts 6 s in game. The
  last 0.8 s fades out.
- B35: the four thorns of the ring round the plunging spear are silent too; the line's first and last thorn and the
  plunge's own impact carry the move.
- B35: the termite's knock is vanilla `block.wood.hit` at volume 0.3, pitch 1.3 to 1.6, every 20 ticks.
- B35: two doubled cues the audit marked as droppable were dropped: the flint-and-steel over Crimson Flame's TNT
  priming (TNT plays its own primed sound) and Umbral Rend's cast-table sweep on top of its own sweep (its own sweep now
  plays `manipulation.umbral_rend.cast`).
- Blood moveset (2026-11-25): no new sound file. A blocked hit on the blood guard plays Hematic Riposte's parry event
  (melee) or swat event (a projectile) at volume 0.55 and pitch 0.75 to 0.85, quieter and lower than the parry; the
  guard's raise is silent. The movement key's rush plays Blood Rush's cast event through `ManipulationCastSounds`.
  Blood Shot's Mortar-ready cue is vanilla `HONEY_BLOCK_SLIDE` at 0.8, pitch 0.6, a stand-in for the sound pass
  (BM-10 in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md)).
- B35: entity casts that had no sound (Blood Shot, Blood Needle, Deadly Gaze) now play the player's cue; Blood Cloud's
  entity cast plays `manipulation.blood_cloud.cast` (the ghast shot at volume 1) instead of level event 1016 (the ghast
  shot at volume 10).
- Blood moveset stage 3 (2026-11-26): Hematic Tide's and Hematic Slab's cast events are the first files sourced from Game
  Audio Pro without an owner pick (no `gap_picks.json` row existed for new events): a wet surge for the tide's release
  and a heavy wet lift for the slab's raise, edited as their credits rows say. The owner's listen may replace them. The
  condensed Blood Cloud, the heave and the slab's fall and burst have no sound of their own yet (a play-and-tune row).
- Blood moveset stage 3 (2026-11-26): Cautery's vent plays a sourced file
  (`manipulation/cauterizing_rebuke/cast1.ogg`: a flame ignite layered with a fireball sizzle, so the throw and the
  splash are one sound). No owner pick in `gap_picks.json` covered it; it waits on UN-44's listening like the rest.
  The Updraft's jet and slam and the vitric seed still play their R casts' vanilla aliases.
- Blood moveset stage 3 (2026-11-26): Glacial Course's cast is a skate hiss edited from two Game Audio Pro ice slides, at
  volume 0.8; it plays on the press and on the R cast, never on the paving pulses.
- Blood moveset stage 3 (Ferric, 2026-11-26): Ferric Recoil's cast event is a Game Audio Pro file, a dull iron thud with a
  wet tail. The flick plays Blood Needle's cast event at pitch 1.35; the Retort guard's turned blow and repel play Iron
  Retort's at 0.9 and 0.7; the guard's raise is silent, as the plain block's is.
- Blood moveset stage 3 (Ductilis, 2026-11-26): Saltatory Conduction's cast event is a Game Audio Pro file, a short high
  electric crack over a fast swish (volume 0.7, 16 blocks), played on each of the movement key's legs; the pinned R cast
  sounds once, through the cast path. The arc tap, the sheath, the Current, the Command and the Stare keep their
  memories' own events and cues.
- Blood moveset stage 3 (Lux, 2026-11-26): the Specular Pane's cast event is a Game Audio Pro file, a wet glassy stretch
  (forming shards over a slurp of blood and a leather creak, volume 0.75), no bell or chime, played at the raise. The
  glint plays Hematic Flare's cast event at pitch 1.6 and the glide Radiant Wake's at 1.2; the Reveal keeps its
  amethyst alias.
- Blood moveset stage 3 (Mortem, 2026-11-26): Dead Pledge's cast event is a Game Audio Pro file, a muffled knock into
  the chest with a tightening leather creak under it; it plays on the held guard's raise and on the R cast, never on a
  pledged blow or an instalment. Gravewalk's is a soil churn edited from three dirt footsteps; it plays on the key's
  press and on the R cast. Both at volume 0.8. The reaping cut, the bite, the tether, the wrench and the rise have no
  sound of their own yet (a play-and-tune row, BM-111).
- Blood moveset stage 3 (Tenebris, 2026-11-26): no new file. The slip plays Void Shroud's cast event at the caster, the
  shade step Umbral Step's at the landing, and the back press's Reversal its own cast sound and the Enderman teleport,
  as its R does. Whether either wants a file of its own waits on UN-44 (BM-115).
- Scar carving (2026-11-29): eight `scar_carving.*` events and nine files edited from Game Audio Pro without an owner
  pick (`scar_carving/*.ogg`, rows in SOUND_CREDITS.md; built by `.superpowers/sdd/2026-11-29-scar-carving/sound_build.py`).
  The Spike's impact, the rumble and the sky crack play in the world at the impact; the cut opening, and a carve whose
  layers were all kept already, play at the body. Once the view is out the camera hangs about 50 blocks from the body,
  so the blade drag (at most every 4 ticks while cells open), a stray, a layer closing and the finished scar play
  unplaced to the owner only, from `client/render/world/scarcarve/ScarCarveSounds`. No bell, brass or copper: wet
  foley, leather, an ice crack, deep booms. They wait on UN-44's listening like the rest.
- Sound S3/S4, first pass (2026-11-29): built from the owner's partial `gap_picks.json` (153 of the 411 priority 1
  events picked; bosses, Saints and creature voices skipped because the library is thin on creatures). 152 events, 250
  files, made by `.superpowers/sdd/2026-11-29-sound-s3/sound_build.py` (local) and registered by `register.py` beside
  it. How a pick list was read: takes of one name family are variants, one file each (at most four); takes of
  different families are layers mixed into one file, variant *i* layering take *i* of each family. Heartbeats layer one
  thud twice, 230 ms apart, the second at 0.6. Every file is trimmed of lead silence, high-passed at 35 Hz, filtered
  and pitched per family where the pick needed it (the silenced pistol under Blood Shot is pitched to 0.8 and
  low-passed at 2.2 kHz so it reads as a wet shot, not a gun), cut to the audit's length, faded, limited and peak
  normalised to -3 dBFS (loops -6 dBFS), mono. A looping event's file has a crossfaded seam. Event volumes in
  `sounds.json` are 0.85 for one-shots, 0.7 for loops, lower for frequent ticks (the termite's chew 0.4). 37 events
  that existed were repointed (6 cast events among them, now in `ManipulationCastSoundsTest.SOURCED`); 115 are new,
  each with its own subtitle. `entity.circus_carousel.*` in the audit is today's `entity.impaled_procession.*`. The
  Freesound files these replaced (the troupe's windup, phase change and finale, the procession's anchor and thread,
  Riposte's parry clang, the rite culmination boom) are in `removed_assets/`.
- Same pass: Funeral Bell's toll is held on its vanilla bell alias. The owner picked a bell take, which UN-13 A rules
  out for Harbinger content; it waits on the owner (UN-44). Eight events were marked "none fit" and keep their
  stand-ins: `magic.out_of_blood`, `item.living_spear.flare`, `station.somatic_loom.charge`,
  `station.somatic_loom.trace_retract`, `entity.erythromycelium_eruptus.swell`, `rite.brazier.memory`, `rite.floor_form`,
  `rite.sigil_awaken`.
- The Whale Song and the Living Harpoon (2026-12-10): six events and thirteen files edited from Game Audio Pro without an
  owner pick (built by `.superpowers/sdd/2026-12-10-whale-song-and-living-harpoon/sound_build.py`). The harpoon's throw
  (a grab-and-throw, a low deep whoosh and a wet slurp), lodge (a sword into a body, a flesh hit and a dull iron thud),
  chain (an iron rattle pitched to 0.65 and low-passed at 1.8 kHz, so it never rings) and reel (a crank ratchet over a
  wet slurp) play as level sounds; the chain at the thrower at most every four ticks, a little higher the faster the
  head flies, the reel at the thrower when the head turns home. The whale song is five slow low calls (door creaks,
  a hippo groan, a distant monster groan and a creak, each pitched down to 0.35 to 0.6) over a faint drone, with
  underwater echoes. `voyager.whale_song` is the cylinder's playback and carries a faint crackle and a narrow band;
  `voyager.whale_song_bed` is the same song clean, played to the recorder alone at volume 0.35 when a recording's
  counted seconds start and each time a song's length (30 s) has been counted, so copies never overlap.

## Open questions

The open sound rows are under Sound in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md): Sound S3 to S6 (the
work of UN-11, UN-13, UN-14 and UN-18, whose answers are recorded above) and UN-44 (listening to the candidates); the
blood moveset's Mortar-ready stand-in is BM-10.

## Proof owed and known gaps

- Nobody has listened to the cast events since the change. They alias the same vanilla cues, so a player cast should
  sound as before.
- 110 of the 121 files in `assets/hemomancy/sounds/` have no recorded source, including eight `.mp3` files under
  `entity/samples/` that no event plays.

## History

- 2026-11-13: the sound audit and its same-day fixes (UN-36).
- 2026-11-14: the owner answered UN-11, UN-13, UN-14 and UN-18 and accepted UN-12, UN-16, UN-17, UN-36 and UN-70.
- 2026-11-16: B35 built the cast events, the Mycophant rename and trim, the termite and thorn thinning, the two dropped
  doubles, and the credits file with its test.
- 2026-11-29: the first Sound S3/S4 pass from the owner's picks: 152 events, 250 Game Audio Pro files.
