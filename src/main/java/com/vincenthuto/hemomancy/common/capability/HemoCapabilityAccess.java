package com.vincenthuto.hemomancy.common.capability;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.Possession;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.spore.SporeLoad;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bestiary.SpecimenBestiaryProgress;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.InitiatoryDegree;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff.LivingStaffProgress;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.morphling.EquippedMorphling;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.summon.KnownSummons;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystem;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.LiberKnowledge;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedProgress;
import com.vincenthuto.hemomancy.common.capability.player.unstained.stillart.KnownStillArts;
import com.vincenthuto.hemomancy.common.capability.player.unstained.white_humor.WhiteHumorVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.PowerGuardrailState;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.IInitiatoryDegree;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.HarbingerEquipmentContainer;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.IHarbingerEquipment;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff.ILivingStaffProgress;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.morphling.IEquippedMorphling;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryState;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.rite.IchorianKnowledge;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.IScarItem;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarsContainer;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.summon.IKnownSummons;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.IVascularSystem;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.will.WillAmbushState;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.DialogueKnowledge;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillProgress;
import com.vincenthuto.hemomancy.common.capability.player.unstained.IUnstainedProgress;
import com.vincenthuto.hemomancy.common.capability.player.unstained.stillart.IKnownStillArts;
import com.vincenthuto.hemomancy.common.capability.player.unstained.white_humor.IWhiteHumorVolume;
import com.vincenthuto.hemomancy.common.item.harbinger.memory.LastDeathMemory;
import com.vincenthuto.hemomancy.common.tile.IBloodReservoir;
import com.vincenthuto.hemomancy.common.tile.IWhiteHumorTile;
import com.vincenthuto.hutoslib.common.book.knowledge.IBookKnowledge;
import net.minecraft.world.entity.Entity;
import com.vincenthuto.hemomancy.common.entity.menagerie.WildParasiteState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Optional;

/**
 * The only door to Hemomancy attachments. Every player carries every player attachment, so the {@code Player}
 * overloads return the attachment itself, typed as its own class. The {@code Entity}, {@code BlockEntity} and {@code ItemStack} overloads
 * stay {@code Optional}: most of those holders carry nothing.
 */
public final class HemoCapabilityAccess {
public static com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.AntecedentResearch antecedent(Player player) { return player.getData(HemoAttachmentTypes.ANTECEDENT); }
public static com.vincenthuto.hemomancy.common.mission.alchemist.ClinicalBloodProgress clinicalBlood(Player player) {
    return player.getData(HemoAttachmentTypes.CLINICAL_BLOOD);
}
public static com.vincenthuto.hemomancy.common.capability.player.harbinger.station.StationUpgradeProgress stationUpgrades(Player player) {
    return player.getData(HemoAttachmentTypes.STATION_UPGRADES);
}
public static com.vincenthuto.hemomancy.common.capability.player.shared.inventory.OwedStacks scaleGripReturns(Player player) {
    return player.getData(HemoAttachmentTypes.SCALE_GRIP_RETURNS);
}
public static com.vincenthuto.hemomancy.common.capability.player.shared.inventory.OwedStacks owedRewards(Player player) {
    return player.getData(HemoAttachmentTypes.OWED_REWARDS);
}
public static com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.IssuedScarLessons issuedScarLessons(Player player) {
    return player.getData(HemoAttachmentTypes.ISSUED_SCAR_LESSONS);
}
public static boolean hasOwedRewards(Player player) {
    return player.hasData(HemoAttachmentTypes.OWED_REWARDS);
}

public static ThelemicMemoryState thelemicMemory(Player player) {
    return player.getData(HemoAttachmentTypes.THELEMIC_MEMORY);
}

public static com.vincenthuto.hemomancy.common.capability.player.shared.migration.PlayerDataVersion dataVersion(Player player) {
    return player.getData(HemoAttachmentTypes.DATA_VERSION);
}

public static com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusProgress circusProgress(Player player) {
    return player.getData(HemoAttachmentTypes.CIRCUS_PROGRESS);
}

public static com.vincenthuto.hemomancy.common.capability.player.harbinger.court.CourtProgress courtProgress(Player player) {
    return player.getData(HemoAttachmentTypes.COURT_PROGRESS);
}

public static com.vincenthuto.hemomancy.common.capability.player.harbinger.voyager.WhaleSongProgress whaleSong(Player player) {
    return player.getData(HemoAttachmentTypes.WHALE_SONG);
}

/** Whether the player has Long Dive state at all; read it first where creating the attachment would be a side effect. */
public static boolean hasWhaleSong(Player player) {
    return player.hasData(HemoAttachmentTypes.WHALE_SONG);
}

public static com.vincenthuto.hemomancy.common.encounter.ChamberAccess chamberAccess(Player player) {
    return player.getData(HemoAttachmentTypes.CHAMBER_ACCESS);
}

public static com.vincenthuto.hemomancy.common.entity.npc.dialogue.PendingWhisperInbox pendingWhispers(Player player) {
    return player.getData(HemoAttachmentTypes.PENDING_WHISPERS);
}

/** Whether the player has a whisper inbox yet; unlike {@link #pendingWhispers} it never creates one. */
public static boolean hasPendingWhispers(Player player) {
    return player.hasData(HemoAttachmentTypes.PENDING_WHISPERS);
}

public static com.vincenthuto.hemomancy.common.capability.player.shared.cooldown.PlayerCooldowns cooldowns(Player player) {
    return player.getData(HemoAttachmentTypes.COOLDOWNS);
}

public static DialogueKnowledge dialogueKnowledge(Player player) {
    return player.getData(HemoAttachmentTypes.DIALOGUE_KNOWLEDGE);
}

/** Rapport and restock windows from trading with NPCs. Server state; nothing syncs it. */
public static com.vincenthuto.hemomancy.common.capability.player.shared.trade.NpcTradeLedger npcTrades(Player player) {
    return player.getData(HemoAttachmentTypes.NPC_TRADE_LEDGER);
}

private HemoCapabilityAccess() {}

/** Whether the entity has ever carried school-combat state; a read through {@link #getSchoolCombat} would create it. */
public static boolean hasSchoolCombat(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.SCHOOL_COMBAT);
}

public static com.vincenthuto.hemomancy.common.damage.SchoolCombatState getSchoolCombat(Entity entity) {
    return entity.getData(HemoAttachmentTypes.SCHOOL_COMBAT);
}

/** A chunk's fed-ground stamps (core-loop Track 7), or null when nothing in it was ever fed: reading adds nothing. */
@javax.annotation.Nullable
public static com.vincenthuto.hemomancy.common.world.farm.FedGroundStamps findFedGround(net.minecraft.world.level.chunk.LevelChunk chunk) {
    return chunk.hasData(HemoAttachmentTypes.FED_GROUND) ? chunk.getData(HemoAttachmentTypes.FED_GROUND) : null;
}

/** A chunk's fed-ground stamps, made on first write; the caller marks the chunk unsaved. */
public static com.vincenthuto.hemomancy.common.world.farm.FedGroundStamps getFedGround(net.minecraft.world.level.chunk.LevelChunk chunk) {
    return chunk.getData(HemoAttachmentTypes.FED_GROUND);
}

/** A chunk's blood pools (ground blood), or null when none was ever laid in it: reading adds nothing. Both sides. */
@javax.annotation.Nullable
public static com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolChunk findBloodPools(net.minecraft.world.level.chunk.LevelChunk chunk) {
    return chunk.hasData(HemoAttachmentTypes.BLOOD_POOLS) ? chunk.getData(HemoAttachmentTypes.BLOOD_POOLS) : null;
}

/** A chunk's blood pools, made on first write; the caller marks the chunk unsaved and syncs it. */
public static com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolChunk getBloodPools(net.minecraft.world.level.chunk.LevelChunk chunk) {
    return chunk.getData(HemoAttachmentTypes.BLOOD_POOLS);
}

/** Saves and sends a chunk's blood pools after a change: marked unsaved, then synced to the clients watching it. */
public static void markBloodPoolsChanged(net.minecraft.world.level.chunk.LevelChunk chunk) {
    chunk.setUnsaved(true);
    chunk.syncData(HemoAttachmentTypes.BLOOD_POOLS);
}

/** A chunk's scab spike placers (CQ-3), or null when nobody placed one in it: reading adds nothing. */
@javax.annotation.Nullable
public static com.vincenthuto.hemomancy.common.world.farm.ScabSpikePlacers findScabSpikePlacers(net.minecraft.world.level.chunk.LevelChunk chunk) {
    return chunk.hasData(HemoAttachmentTypes.SCAB_SPIKE_PLACERS) ? chunk.getData(HemoAttachmentTypes.SCAB_SPIKE_PLACERS) : null;
}

/** A chunk's scab spike placers, made on first write; the caller marks the chunk unsaved. */
public static com.vincenthuto.hemomancy.common.world.farm.ScabSpikePlacers getScabSpikePlacers(net.minecraft.world.level.chunk.LevelChunk chunk) {
    return chunk.getData(HemoAttachmentTypes.SCAB_SPIKE_PLACERS);
}

/** The Hematic Command on this mob, or null when it is free. Reading never creates the attachment. */
@javax.annotation.Nullable
public static com.vincenthuto.hemomancy.common.manipulation.HematicCommandState.Command getHematicCommand(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.HEMATIC_COMMAND)
            ? entity.getData(HemoAttachmentTypes.HEMATIC_COMMAND).command() : null;
}

/** Puts {@code command} on the mob, or takes the attachment off it when {@code command} is null. */
public static void setHematicCommand(Entity entity,
        @javax.annotation.Nullable com.vincenthuto.hemomancy.common.manipulation.HematicCommandState.Command command) {
    if (command == null) {
        entity.removeData(HemoAttachmentTypes.HEMATIC_COMMAND);
    } else {
        entity.getData(HemoAttachmentTypes.HEMATIC_COMMAND).set(command);
    }
}

/** The Tendon Line lead on this creature, or null when it is free. Reading never creates the attachment. */
@javax.annotation.Nullable
public static com.vincenthuto.hemomancy.common.entity.menagerie.LeashState.Leash getMenagerieLeash(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.MENAGERIE_LEASH)
            ? entity.getData(HemoAttachmentTypes.MENAGERIE_LEASH).leash() : null;
}

/** Puts {@code leash} on the creature, or takes the attachment off it when {@code leash} is null. */
public static void setMenagerieLeash(Entity entity,
        @javax.annotation.Nullable com.vincenthuto.hemomancy.common.entity.menagerie.LeashState.Leash leash) {
    if (leash == null) {
        entity.removeData(HemoAttachmentTypes.MENAGERIE_LEASH);
    } else {
        entity.getData(HemoAttachmentTypes.MENAGERIE_LEASH).set(leash);
    }
}

/** An animal's taint, or null when it was never dosed and inherited nothing. Reading never creates the attachment. */
@javax.annotation.Nullable
public static com.vincenthuto.hemomancy.common.entity.menagerie.AnimalTaintState findAnimalTaint(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.ANIMAL_TAINT) ? entity.getData(HemoAttachmentTypes.ANIMAL_TAINT) : null;
}

/** An animal's taint, made on first write. */
public static com.vincenthuto.hemomancy.common.entity.menagerie.AnimalTaintState getAnimalTaint(Entity entity) {
    return entity.getData(HemoAttachmentTypes.ANIMAL_TAINT);
}

/** The brand a strand set on this creature, or null when it carries none. Reading never creates the attachment. */
public static com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandBrand findStrandBrand(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.STRAND_BRAND) ? entity.getData(HemoAttachmentTypes.STRAND_BRAND) : null;
}

/** Brands the creature, or takes the brand off when {@code brand} is null. */
public static void setStrandBrand(Entity entity, com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandBrand brand) {
    if (brand == null) entity.removeData(HemoAttachmentTypes.STRAND_BRAND);
    else entity.setData(HemoAttachmentTypes.STRAND_BRAND, brand);
}

/** The game time until which a creature cannot be sampled again; 0 when it never was. */
public static long getSampleDrawnUntil(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.SAMPLE_DRAWN_UNTIL) ? entity.getData(HemoAttachmentTypes.SAMPLE_DRAWN_UNTIL) : 0L;
}

public static void setSampleDrawnUntil(Entity entity, long until) {
    entity.setData(HemoAttachmentTypes.SAMPLE_DRAWN_UNTIL, until);
}

/** Whether this creature was born in a Specimen Vat's brood. Reading never creates the attachment. */
public static void addTickFeedingDamage(LivingEntity animal, float amount) {
    animal.setData(HemoAttachmentTypes.TICK_FEEDING_DAMAGE,
            animal.getData(HemoAttachmentTypes.TICK_FEEDING_DAMAGE) + amount);
}

public static float tickFeedingDamage(LivingEntity animal) {
    return animal.getData(HemoAttachmentTypes.TICK_FEEDING_DAMAGE);
}

public static WildParasiteState wildParasites(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.WILD_PARASITES) ? entity.getData(HemoAttachmentTypes.WILD_PARASITES)
            : WildParasiteState.UNCHECKED;
}

public static void setWildParasites(Entity entity, WildParasiteState state) {
    entity.setData(HemoAttachmentTypes.WILD_PARASITES, state);
}

public static boolean isCultivated(Entity entity) {
    return isVatBorn(entity) || entity.hasData(HemoAttachmentTypes.VAT_GROWN) && entity.getData(HemoAttachmentTypes.VAT_GROWN);
}

public static void markVatGrown(Entity entity) {
    entity.setData(HemoAttachmentTypes.VAT_GROWN, true);
}

public static boolean isVatBorn(Entity entity) {
    return entity.hasData(HemoAttachmentTypes.VAT_BORN) && entity.getData(HemoAttachmentTypes.VAT_BORN);
}

/** Marks this creature as born in a Specimen Vat's brood; the mark is saved with it, so it rides into a jar or a tick. */
public static void markVatBorn(Entity entity) {
    entity.setData(HemoAttachmentTypes.VAT_BORN, true);
}

/** What a Dead Pledge left owed at the player's last logout; 0 with nothing saved (BM-89). */
public static float getDeadPledgeOwed(Player player) {
    return player.hasData(HemoAttachmentTypes.DEAD_PLEDGE_OWED) ? player.getData(HemoAttachmentTypes.DEAD_PLEDGE_OWED) : 0.0F;
}

/** Saves {@code owed} for the player's return; the field is removed when nothing is owed. */
public static void setDeadPledgeOwed(Player player, float owed) {
    if (owed <= 0.0F) player.removeData(HemoAttachmentTypes.DEAD_PLEDGE_OWED);
    else player.setData(HemoAttachmentTypes.DEAD_PLEDGE_OWED, owed);
}

/** Who holds this mob with Blood Binding, for the Rite of Possession. */
public static com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.SurrogateTether getSurrogateTether(Entity entity) {
    return entity.getData(HemoAttachmentTypes.SURROGATE_TETHER);
}

// ── Blood Volume ──────────────────────────────────────────────────────────

public static BloodVolume getBloodVolume(Player player) {
    return player.getData(HemoAttachmentTypes.BLOOD_VOLUME);
}

public static Optional<IBloodVolume> getBloodVolume(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.BLOOD_VOLUME));
}

public static Optional<IBloodVolume> getBloodVolume(BlockEntity be) {
    if (be instanceof IBloodReservoir) {
        return Optional.of(com.vincenthuto.hemomancy.common.tile.ReservoirBlood.settled(be));
    }
    return Optional.empty();
}

public static Optional<IBloodVolume> getBloodVolume(ItemStack stack) {
    return Optional.ofNullable(stack.getCapability(HemoCapabilityKeys.ITEM_BLOOD_VOLUME));
}

/** Where the player's Tendon Line is rooted; transient, synced to the owner. */
public static com.vincenthuto.hemomancy.common.capability.player.harbinger.tendon.TendonAnchor getTendonAnchor(Player player) {
    return player.getData(HemoAttachmentTypes.TENDON_ANCHOR);
}

/** Whether and where the player clings (Venous Cling); transient, synced to the owner and trackers. */
public static com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingState getCling(Player player) {
    return player.getData(HemoAttachmentTypes.CLING);
}

public static SporeLoad getSporeLoad(Player player) {
    return player.getData(HemoAttachmentTypes.SPORE_LOAD);
}

public static Possession getPossession(Player player) {
    return player.getData(HemoAttachmentTypes.POSSESSION);
}

/** Whether the player has ever held a possession attachment (reading it would create one). */
/** Whether the blood volume attachment exists yet; reading it would create it. */
public static boolean hasBloodVolume(Player player) {
	return player.hasData(HemoAttachmentTypes.BLOOD_VOLUME);
}

public static boolean hasPossession(Player player) {
    return player.hasData(HemoAttachmentTypes.POSSESSION);
}

/** Whether the player is possessing, without creating the attachment for everyone who never has. */
public static boolean isPossessing(Player player) {
    return player.hasData(HemoAttachmentTypes.POSSESSION) && player.getData(HemoAttachmentTypes.POSSESSION).active();
}

/** The form the player's will walks in, or null; read without creating the attachment. */
@javax.annotation.Nullable
public static com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.SurrogateForm possessionForm(Player player) {
    return player.hasData(HemoAttachmentTypes.POSSESSION) ? player.getData(HemoAttachmentTypes.POSSESSION).form() : null;
}

public static PowerGuardrailState getPowerGuardrails(Player player) {
    return player.getData(HemoAttachmentTypes.POWER_GUARDRAILS);
}

public static WillAmbushState getWillAmbushState(Player player) {
    return player.getData(HemoAttachmentTypes.WILL_AMBUSH_STATE);
}

// ── Blood Temperament ────────────────────────────────────────────────────────

public static BloodTemperament getBloodTemperament(Player player) {
    return player.getData(HemoAttachmentTypes.BLOOD_TEMPERAMENT);
}

/** Temper: the spendable pool per school (core loop Track 4). Always present on players. */
public static com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemper getBloodTemper(Player player) {
    return player.getData(HemoAttachmentTypes.BLOOD_TEMPER);
}

public static Optional<IBloodTemperament> getBloodTemperament(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.BLOOD_TEMPERAMENT));
}

public static Optional<IBloodTemperament> getBloodTemperament(BlockEntity be) {
    return Optional.of(be.getData(HemoAttachmentTypes.BLOCK_BLOOD_TEMPERAMENT));
}

// ── Vascular System ───────────────────────────────────────────────────────

public static VascularSystem getVascularSystem(Player player) {
    return player.getData(HemoAttachmentTypes.VASCULAR_SYSTEM);
}

public static Optional<IVascularSystem> getVascularSystem(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.VASCULAR_SYSTEM));
}

// ── Known Manipulations ───────────────────────────────────────────────────

public static KnownManipulations getKnownManipulations(Player player) {
    return player.getData(HemoAttachmentTypes.KNOWN_MANIPULATIONS);
}

public static Optional<IKnownManipulations> getKnownManipulations(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.KNOWN_MANIPULATIONS));
}

public static LivingStaffProgress getLivingStaffProgress(Player player) {
    return player.getData(HemoAttachmentTypes.LIVING_STAFF_PROGRESS);
}

public static Optional<ILivingStaffProgress> getLivingStaffProgress(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.LIVING_STAFF_PROGRESS));
}

public static SpecimenBestiaryProgress getSpecimenBestiary(Player player) {
    return player.getData(HemoAttachmentTypes.SPECIMEN_BESTIARY);
}

public static Optional<SpecimenBestiaryProgress> getSpecimenBestiary(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.SPECIMEN_BESTIARY));
}

public static KnownStillArts getKnownStillArts(Player player) {
    return player.getData(HemoAttachmentTypes.KNOWN_STILL_ARTS);
}

public static Optional<IKnownStillArts> getKnownStillArts(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.KNOWN_STILL_ARTS));
}

public static KnownSummons getKnownSummons(Player player) {
    return player.getData(HemoAttachmentTypes.KNOWN_SUMMONS);
}

public static Optional<IKnownSummons> getKnownSummons(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.KNOWN_SUMMONS));
}

public static LiberKnowledge getLiberKnowledge(Player player) {
    return player.getData(HemoAttachmentTypes.LIBER_KNOWLEDGE);
}

public static Optional<IBookKnowledge> getLiberKnowledge(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.LIBER_KNOWLEDGE));
}

public static IchorianKnowledge getIchorianKnowledge(Player player) {
    return player.getData(HemoAttachmentTypes.ICHORIAN_KNOWLEDGE);
}

public static Optional<IchorianKnowledge> getIchorianKnowledge(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.ICHORIAN_KNOWLEDGE));
}

public static SkillProgress getSkillProgress(Player player) {
    return player.getData(HemoAttachmentTypes.SKILL_PROGRESS);
}

public static Optional<SkillProgress> getSkillProgress(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.SKILL_PROGRESS));
}

// ── Initiatory Degree ─────────────────────────────────────────────────────

public static InitiatoryDegree getInitiatoryDegree(Player player) {
    return player.getData(HemoAttachmentTypes.INITIATORY_DEGREE);
}

public static Optional<IInitiatoryDegree> getInitiatoryDegree(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.INITIATORY_DEGREE));
}

/** Convenience helper replacing InitiatoryDegreeProvider.getPlayerDegreeNumber. */
public static int getPlayerDegreeNumber(Player player) {
    return getInitiatoryDegree(player).getDegreeNumber();
}

// ── Equipped Morphling ────────────────────────────────────────────────────

public static EquippedMorphling getEquippedMorphling(Player player) {
    return player.getData(HemoAttachmentTypes.EQUIPPED_MORPHLING);
}

public static Optional<IEquippedMorphling> getEquippedMorphling(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.EQUIPPED_MORPHLING));
}

// ── Unstained Progress ────────────────────────────────────────────────────

public static UnstainedProgress getUnstainedProgress(Player player) {
    return player.getData(HemoAttachmentTypes.UNSTAINED_PROGRESS);
}

/** Whether the player has begun purification; a player with no Unstained progress yet has not, and none is created. */
public static boolean hasBegunPurification(Player player) {
    return player.hasData(HemoAttachmentTypes.UNSTAINED_PROGRESS)
            && player.getData(HemoAttachmentTypes.UNSTAINED_PROGRESS).hasBegunPurification();
}

/**
 * Whether the player's Unstained state blocks Harbinger progress ({@code UnstainedAccessRules.blocksHarbingerProgress});
 * a player with no Unstained progress yet is not blocked, and none is created.
 */
public static boolean blocksHarbingerProgress(Player player) {
    return player.hasData(HemoAttachmentTypes.UNSTAINED_PROGRESS)
            && com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules
                    .blocksHarbingerProgress(player.getData(HemoAttachmentTypes.UNSTAINED_PROGRESS));
}

public static Optional<IUnstainedProgress> getUnstainedProgress(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.UNSTAINED_PROGRESS));
}

// ── White Humor Volume ────────────────────────────────────────────────────

public static Optional<IWhiteHumorVolume> getWhiteHumorVolume(BlockEntity be) {
    if (be instanceof IWhiteHumorTile) {
        return Optional.of(be.getData(HemoAttachmentTypes.BLOCK_WHITE_HUMOR_VOLUME));
    }
    return Optional.empty();
}

public static WhiteHumorVolume getWhiteHumorVolume(Player player) {
    return player.getData(HemoAttachmentTypes.WHITE_HUMOR_VOLUME);
}

public static Optional<IWhiteHumorVolume> getWhiteHumorVolume(Entity entity) {
    return Optional.ofNullable(entity.getCapability(HemoCapabilityKeys.WHITE_HUMOR_VOLUME));
}

// ── Visceral Organs ───────────────────────────────────────────────────────



// ── Scars ─────────────────────────────────────────────────────────────────

public static HarbingerEquipmentContainer getEquipment(Player player) {
    HarbingerEquipmentContainer equipment = player.getData(HemoAttachmentTypes.HARBINGER_EQUIPMENT);
    equipment.bindHolder(player);
    return equipment;
}

public static Optional<IHarbingerEquipment> getScar(ItemStack stack) {
    return Optional.ofNullable(stack.getCapability(HemoCapabilityKeys.ITEM_HARBINGER_EQUIPMENT));
}

public static ScarsContainer getScarState(Player player) {
    ScarsContainer scars = player.getData(HemoAttachmentTypes.SCARS);
    scars.bindHolder(player);
    return scars;
}

public static LastDeathMemory getLastDeathMemory(Player player) {
    return player.getData(HemoAttachmentTypes.LAST_DEATH_MEMORY);
}
}
