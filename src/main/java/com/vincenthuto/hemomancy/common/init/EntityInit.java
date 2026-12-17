package com.vincenthuto.hemomancy.common.init;

import com.vincenthuto.hemomancy.common.entity.PossessionEchoEntity;
import com.vincenthuto.hemomancy.common.entity.npc.court.CourtMemberEntity;
import com.vincenthuto.hemomancy.common.entity.npc.court.CourtRole;
import net.minecraft.world.entity.monster.Monster;
import com.vincenthuto.hemomancy.common.entity.mob.monster.HunterFungusEntity;
import com.vincenthuto.hemomancy.common.entity.mob.monster.AntibodyEntity;
import net.minecraft.world.entity.Mob;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileSpiderEntity;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileWolfEntity;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileDonkeyEntity;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileHorseEntity;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileGolemEntity;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileBlazeEntity;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileEndermanEntity;
import com.vincenthuto.hemomancy.common.entity.mob.facsimile.FacsimileBatEntity;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.boss.annetta.AnnettaKnowlesEntity;
import com.vincenthuto.hemomancy.common.entity.boss.annetta.LatentAnnettaInfectionEntity;
import com.vincenthuto.hemomancy.common.entity.boss.annetta.StainedPriestessEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.MycophantEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.MycophantGlobEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.MycophantHazardEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.MycophantLanceEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.NaeglerophaeonEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperTheCrownedRefusalEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperTheEveningStarEntity;
import com.vincenthuto.hemomancy.common.entity.boss.saint.hemorath.HemorathEntity;
import com.vincenthuto.hemomancy.common.entity.boss.saint.putriciel.PutricielEntity;
import com.vincenthuto.hemomancy.common.entity.boss.saint.seraphae.ContainmentAnchorEntity;
import com.vincenthuto.hemomancy.common.entity.boss.saint.seraphae.SeraphaeEntity;
import com.vincenthuto.hemomancy.common.entity.boss.saint.seraphae.SeraphaeFragmentEntity;
import com.vincenthuto.hemomancy.common.entity.weave.FrayedThreadEntity;
import com.vincenthuto.hemomancy.common.entity.weave.ThreadBoltEntity;
import com.vincenthuto.hemomancy.common.entity.weave.ThreadHazardEntity;
import com.vincenthuto.hemomancy.common.entity.boss.saint.velorum.VelorumEntity;
import com.vincenthuto.hemomancy.common.entity.item.EntityFlyingCharm;
import com.vincenthuto.hemomancy.common.entity.item.EntityMorphlingPolypItem;
import com.vincenthuto.hemomancy.common.entity.item.EntityQliphothSeedItem;
import com.vincenthuto.hemomancy.common.entity.mob.animal.*;
import com.vincenthuto.hemomancy.common.entity.mob.aquatic.*;
import com.vincenthuto.hemomancy.common.entity.mob.arthropod.*;
import com.vincenthuto.hemomancy.common.entity.mob.monster.*;
import com.vincenthuto.hemomancy.common.entity.mob.monster.will.WillAnchorEntity;
import com.vincenthuto.hemomancy.common.entity.mob.monster.will.WillEntity;
import com.vincenthuto.hemomancy.common.entity.npc.DrudgeEntity;
import com.vincenthuto.hemomancy.common.entity.npc.circus.*;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.*;
import com.vincenthuto.hemomancy.common.entity.npc.unstained.UnstainedAcolyteEntity;
import com.vincenthuto.hemomancy.common.entity.npc.unstained.UnstainedGuardianEntity;
import com.vincenthuto.hemomancy.common.entity.npc.unstained.UnstainedScoutEntity;
import com.vincenthuto.hemomancy.common.entity.npc.unstained.UnstainedZealotEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.*;
import com.vincenthuto.hemomancy.common.entity.summon.*;
import com.vincenthuto.hemomancy.common.entity.utility.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public class EntityInit {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE,
            Hemomancy.MOD_ID);


    public static final TagKey<EntityType<?>> HEMOMANCY_MOB = createTag("hemomancy_mob");
    public static final TagKey<EntityType<?>> SPECIMEN_JAR_CAPTURABLE = createTag("specimen_jar_capturable");
    public static final TagKey<EntityType<?>> PUPPET_ATTENTION_IMMUNE = createTag("puppet_attention_immune");
    public static final TagKey<EntityType<?>> BOSSES = createTag("bosses");

    public static final DeferredHolder<EntityType<?>, EntityType<CovenantThroneSeatEntity>> covenant_throne_seat =
            ENTITY_TYPES.register("covenant_throne_seat",
                    () -> EntityType.Builder.<CovenantThroneSeatEntity>of(CovenantThroneSeatEntity::new, MobCategory.MISC)
                            .sized(0.01F, 0.01F)
                            .clientTrackingRange(8)
                            .updateInterval(20)
                            .build(Hemomancy.rloc("covenant_throne_seat").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity>> transfusion_seat =
            ENTITY_TYPES.register("transfusion_seat",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity>of(
                                    com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity::new, MobCategory.MISC)
                            .sized(0.01F, 0.01F)
                            .clientTrackingRange(8)
                            .updateInterval(20)
                            .build(Hemomancy.rloc("transfusion_seat").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ArmatureRestraintEntity>> hematic_armature_restraint =
            ENTITY_TYPES.register("hematic_armature_restraint",
                    () -> EntityType.Builder.<ArmatureRestraintEntity>of(ArmatureRestraintEntity::new, MobCategory.MISC)
                            .sized(0.01F, 0.01F)
                            .clientTrackingRange(8)
                            .updateInterval(20)
                            .build(Hemomancy.rloc("hematic_armature_restraint").toString()));

    /** Hydra's largest head rising from its chimney when the Head-tender calls it: a set piece, never a target. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.npc.court.HydraRisingHead>> hydra_rising_head =
            ENTITY_TYPES.register("hydra_rising_head",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.npc.court.HydraRisingHead>of(
                                    com.vincenthuto.hemomancy.common.entity.npc.court.HydraRisingHead::new, MobCategory.MISC)
                            .sized(0.01F, 0.01F)
                            .fireImmune()
                            .noSummon()
                            .clientTrackingRange(10)
                            .updateInterval(4)
                            .build(Hemomancy.rloc("hydra_rising_head").toString()));

    /** A patch of the People's Steeple's cleansing flame left on the ground by a burning heavy blow. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.utility.PurifyingFlameEntity>> purifying_flame =
            ENTITY_TYPES.register("purifying_flame",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.utility.PurifyingFlameEntity>of(
                                    com.vincenthuto.hemomancy.common.entity.utility.PurifyingFlameEntity::new, MobCategory.MISC)
                            .sized(1.2F, 0.6F)
                            .clientTrackingRange(8)
                            .updateInterval(10)
                            .build(Hemomancy.rloc("purifying_flame").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<UnsettledIchorEntity>> unsettled_ichor =
            ENTITY_TYPES.register("unsettled_ichor",
                    () -> EntityType.Builder.<UnsettledIchorEntity>of(UnsettledIchorEntity::new, MobCategory.MISC)
                            .sized(0.4F, 0.4F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build(Hemomancy.rloc("unsettled_ichor").toString()));

    /** Core-loop Track 9: a column of real ground Living Land sends at an enemy and brings back. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.manipulation.LivingLandStrikeEntity>> living_land_strike =
            ENTITY_TYPES.register("living_land_strike",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.manipulation.LivingLandStrikeEntity>of(
                                    com.vincenthuto.hemomancy.common.entity.manipulation.LivingLandStrikeEntity::new, MobCategory.MISC)
                            .sized(0.9F, 0.9F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSummon()
                            .build(Hemomancy.rloc("living_land_strike").toString()));

    /** Blood moveset, stage 3 (Animus): the Hematic Tide's crest, gathered at the feet and rolled; server-driven, never saved. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity>> hematic_tide =
            ENTITY_TYPES.register("hematic_tide",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity>of(
                                    com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build(Hemomancy.rloc("hematic_tide").toString()));

    /** Blood moveset, stage 3 (Animus): the Hematic Slab, solid to bodies and projectiles while fed; never saved. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity>> hematic_slab =
            ENTITY_TYPES.register("hematic_slab",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity>of(
                                    com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity::new, MobCategory.MISC)
                            .sized(3.0F, 2.5F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .noSummon()
                            .noSave()
                            .build(Hemomancy.rloc("hematic_slab").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AwakenedIchorianSigilEntity>> awakened_ichorian_sigil =
            ENTITY_TYPES.register("awakened_ichorian_sigil",
                    () -> EntityType.Builder.<AwakenedIchorianSigilEntity>of(
                                    AwakenedIchorianSigilEntity::new, MobCategory.MISC)
                            .sized(2.5F, 2.5F)
                            .clientTrackingRange(12)
                            .updateInterval(2)
                            .build(Hemomancy.rloc("awakened_ichorian_sigil").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HumanitySpriteEntity>> daemon =
            ENTITY_TYPES.register("daemon",
                    () -> EntityType.Builder.<HumanitySpriteEntity>of(HumanitySpriteEntity::new, MobCategory.MISC)
                            .sized(1.25F, 4.25F)
                            .clientTrackingRange(32)
                            .updateInterval(1)
                            .build(Hemomancy.rloc("daemon").toString()));

    // Mobs
    public static final DeferredHolder<EntityType<?>, EntityType<UnstainedZealotEntity>> unstained_zealot = ENTITY_TYPES.register(
            "unstained_zealot",
            () -> EntityType.Builder.of(UnstainedZealotEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("unstained_zealot").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<UnstainedGuardianEntity>> unstained_guardian = ENTITY_TYPES.register(
            "unstained_guardian",
            () -> EntityType.Builder.of(UnstainedGuardianEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("unstained_guardian").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<UnstainedAcolyteEntity>> unstained_acolyte = ENTITY_TYPES.register(
            "unstained_acolyte",
            () -> EntityType.Builder.of(UnstainedAcolyteEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("unstained_acolyte").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<UnstainedScoutEntity>> unstained_scout = ENTITY_TYPES.register(
            "unstained_scout",
            () -> EntityType.Builder.of(UnstainedScoutEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("unstained_scout").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PaleIntercessionEntity>> spectral_companion = ENTITY_TYPES.register(
            "spectral_companion",
            () -> EntityType.Builder.of(PaleIntercessionEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("spectral_companion").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PhantasmalEchoEntity>> phantasmal_echo = ENTITY_TYPES.register(
            "phantasmal_echo",
            () -> EntityType.Builder.of(PhantasmalEchoEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(Hemomancy.rloc("phantasmal_echo").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerHermitEntity>> harbinger_hermit = ENTITY_TYPES.register(
            "harbinger_hermit",
            () -> EntityType.Builder.of(HarbingerHermitEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_hermit").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerAlchemistEntity>> harbinger_alchemist = ENTITY_TYPES.register(
            "harbinger_alchemist",
            () -> EntityType.Builder.of(HarbingerAlchemistEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_alchemist").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerArtificerEntity>> harbinger_artificer = ENTITY_TYPES.register(
            "harbinger_artificer",
            () -> EntityType.Builder.of(HarbingerArtificerEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_artificer").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerCicatrixAnchoriteEntity>> harbinger_cicatrix_anchorite = ENTITY_TYPES.register(
            "harbinger_cicatrix_anchorite",
            () -> EntityType.Builder.of(HarbingerCicatrixAnchoriteEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_cicatrix_anchorite").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerMnemonistEntity>> harbinger_mnemonist = ENTITY_TYPES.register(
            "harbinger_mnemonist",
            () -> EntityType.Builder.of(HarbingerMnemonistEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_mnemonist").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerVicarEntity>> harbinger_vicar = ENTITY_TYPES.register(
            "harbinger_vicar",
            () -> EntityType.Builder.of(HarbingerVicarEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_vicar").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerVoyagerEntity>> harbinger_voyager = ENTITY_TYPES.register(
            "harbinger_voyager",
            () -> EntityType.Builder.of(HarbingerVoyagerEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_voyager").toString()));

    /**
     * The Brined Court's members, one entity type per role built so far: the two Seats' roles first, then one house
     * at a time (Track 9). Each type carries its role; the rest of the member is shared.
     */
    public static final java.util.Map<CourtRole, DeferredHolder<EntityType<?>, EntityType<CourtMemberEntity>>> court_members =
            courtMembers(CourtRole.GARDENER, CourtRole.ARBOR, CourtRole.LIGHTKEEPER,
                    CourtRole.TIDEWARDEN, CourtRole.BRACED_ELDER, CourtRole.EDGE_SWIMMER, CourtRole.NURSERY_TENDER,
                    CourtRole.LINESMAN, CourtRole.LAMP_COLONY, CourtRole.HOST, CourtRole.VEILED_RESIDENT,
                    CourtRole.BELLWARDEN, CourtRole.SLEEPER, CourtRole.MARROW_TENDER, CourtRole.ROOTED_ELDER,
                    CourtRole.OFFERING_BEARER, CourtRole.KINDLED_ELDER, CourtRole.HEAD_TENDER);

    private static java.util.Map<CourtRole, DeferredHolder<EntityType<?>, EntityType<CourtMemberEntity>>> courtMembers(
            CourtRole... roles) {
        var members = new java.util.EnumMap<CourtRole, DeferredHolder<EntityType<?>, EntityType<CourtMemberEntity>>>(CourtRole.class);
        for (CourtRole role : roles) {
            // The two new bodies: the Kindled elder stands tall on its long neck; the Rooted elder lies low in its bone.
            float width = role == CourtRole.KINDLED_ELDER ? 0.9F : role == CourtRole.ROOTED_ELDER ? 0.8F : 0.6F;
            float height = role == CourtRole.KINDLED_ELDER ? 2.7F : role == CourtRole.ROOTED_ELDER ? 1.4F : 1.95F;
            members.put(role, ENTITY_TYPES.register(role.entityId(),
                    () -> EntityType.Builder.<CourtMemberEntity>of((type, level) -> new CourtMemberEntity(type, level, role),
                                    MobCategory.CREATURE)
                            .sized(width, height)
                            .build(Hemomancy.rloc(role.entityId()).toString())));
        }
        return java.util.Collections.unmodifiableMap(members);
    }

    /**
     * The Court's two followers who fight (Track 10, Tier 2): the Bloom Warden on the Arbor's body, woken by a wrong
     * against the Giving Light, and the Kindled Champion on the Kindled elder's, called out for a usurpation.
     */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.court.BloomWardenEntity>> bloom_warden =
            ENTITY_TYPES.register("bloom_warden",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.court.BloomWardenEntity>of(
                                    com.vincenthuto.hemomancy.common.entity.boss.court.BloomWardenEntity::new, MobCategory.MISC)
                            .sized(0.7F, 2.0F)
                            .build(Hemomancy.rloc("bloom_warden").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.court.KindledChampionEntity>> kindled_champion =
            ENTITY_TYPES.register("kindled_champion",
                    () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.court.KindledChampionEntity>of(
                                    com.vincenthuto.hemomancy.common.entity.boss.court.KindledChampionEntity::new, MobCategory.MISC)
                            .sized(1.0F, 2.9F)
                            .build(Hemomancy.rloc("kindled_champion").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HarbingerVotaryWayfarerEntity>> harbinger_votary_wayfarer = ENTITY_TYPES.register(
            "harbinger_votary_wayfarer",
            () -> EntityType.Builder.of(HarbingerVotaryWayfarerEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build(Hemomancy.rloc("harbinger_votary_wayfarer").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CircusFireEaterEntity>> circus_fire_eater = ENTITY_TYPES.register(
            "circus_fire_eater", () -> EntityType.Builder.of(CircusFireEaterEntity::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.95F).clientTrackingRange(10).fireImmune()
                    .build(Hemomancy.rloc("circus_fire_eater").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusStiltWalkerEntity>> circus_stilt_walker = ENTITY_TYPES.register(
            "circus_stilt_walker", () -> EntityType.Builder.of(CircusStiltWalkerEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 3.6F).clientTrackingRange(10)
                    .build(Hemomancy.rloc("circus_stilt_walker").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusAcrobatEntity>> circus_acrobat = ENTITY_TYPES.register(
            "circus_acrobat", () -> EntityType.Builder.of(CircusAcrobatEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).clientTrackingRange(10)
                    .build(Hemomancy.rloc("circus_acrobat").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusKnifeThrowerEntity>> circus_knife_thrower = ENTITY_TYPES.register(
            "circus_knife_thrower", () -> EntityType.Builder.of(CircusKnifeThrowerEntity::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.95F).clientTrackingRange(10)
                    .build(Hemomancy.rloc("circus_knife_thrower").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusFacultyEntity>> circus_strongman = ENTITY_TYPES.register("circus_strongman", () -> EntityType.Builder.of(CircusFacultyEntity::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(10).build(Hemomancy.rloc("circus_strongman").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusFacultyEntity>> circus_beast_tamer = ENTITY_TYPES.register("circus_beast_tamer", () -> EntityType.Builder.of(CircusFacultyEntity::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(10).build(Hemomancy.rloc("circus_beast_tamer").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusFacultyEntity>> circus_threadkeeper = ENTITY_TYPES.register("circus_threadkeeper", () -> EntityType.Builder.of(CircusFacultyEntity::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(10).build(Hemomancy.rloc("circus_threadkeeper").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusFacultyEntity>> circus_understudy = ENTITY_TYPES.register("circus_understudy", () -> EntityType.Builder.of(CircusFacultyEntity::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(10).build(Hemomancy.rloc("circus_understudy").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CircusCarouselEntity>> impaled_procession = ENTITY_TYPES.register(
            "impaled_procession", () -> EntityType.Builder.<CircusCarouselEntity>of(CircusCarouselEntity::new, MobCategory.MISC)
                    .sized(1.0F, 7.0F).clientTrackingRange(12).updateInterval(2)
                    .build(Hemomancy.rloc("impaled_procession").toString()));
	public static final DeferredHolder<EntityType<?>, EntityType<CircusRingmasterEntity>> circus_ringmaster = ENTITY_TYPES.register(
			"circus_ringmaster", () -> EntityType.Builder.of(CircusRingmasterEntity::new, MobCategory.CREATURE)
					.sized(0.7F, 1.8F).clientTrackingRange(12)
					.build(Hemomancy.rloc("circus_ringmaster").toString()));
	public static final DeferredHolder<EntityType<?>, EntityType<PeacockSpiderEntity>> peacock_spider = ENTITY_TYPES.register(
			"peacock_spider", () -> EntityType.Builder.of(PeacockSpiderEntity::new, MobCategory.CREATURE)
					.sized(0.7F, 0.45F).clientTrackingRange(8)
					.build(Hemomancy.rloc("peacock_spider").toString()));
	public static final DeferredHolder<EntityType<?>, EntityType<VampireBatEntity>> vampire_bat = ENTITY_TYPES.register(
			"vampire_bat", () -> EntityType.Builder.of(VampireBatEntity::new, MobCategory.AMBIENT)
					.sized(0.5F, 0.9F).fireImmune().clientTrackingRange(8)
					.build(Hemomancy.rloc("vampire_bat").toString()));

    // Boss room: Hematic Construct (inner trial minion)
    public static final DeferredHolder<EntityType<?>, EntityType<HematicConstructEntity>> hematic_construct = ENTITY_TYPES.register(
            "hematic_construct",
            () -> EntityType.Builder.of(HematicConstructEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .build(Hemomancy.rloc("hematic_construct").toString()));

    // Boss: Hollow Vessel (Saint Hemorath)
    public static final DeferredHolder<EntityType<?>, EntityType<HemorathEntity>> hemorath = ENTITY_TYPES.register(
            "hemorath",
            () -> EntityType.Builder.of(HemorathEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(Hemomancy.rloc("hemorath").toString()));

    // Boss: Seraphae (The Bound Radiance)
    public static final DeferredHolder<EntityType<?>, EntityType<SeraphaeEntity>> seraphae = ENTITY_TYPES.register(
            "seraphae",
            () -> EntityType.Builder.of(SeraphaeEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.4F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(Hemomancy.rloc("seraphae").toString()));

    // Seraphae fragment (spawned during fracturing)
    public static final DeferredHolder<EntityType<?>, EntityType<FrayedThreadEntity>> intruding_memory = ENTITY_TYPES.register(
            "intruding_memory",
            () -> EntityType.Builder.of(FrayedThreadEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1)
                    .build(Hemomancy.rloc("intruding_memory").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThreadBoltEntity>> thread_bolt = ENTITY_TYPES.register(
            "thread_bolt",
            () -> EntityType.Builder.<ThreadBoltEntity>of(ThreadBoltEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1)
                    .build(Hemomancy.rloc("thread_bolt").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThreadHazardEntity>> thread_hazard = ENTITY_TYPES.register(
            "thread_hazard",
            () -> EntityType.Builder.<ThreadHazardEntity>of(ThreadHazardEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.25F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("thread_hazard").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SeraphaeFragmentEntity>> seraphae_fragment = ENTITY_TYPES.register(
            "seraphae_fragment",
            () -> EntityType.Builder.of(SeraphaeFragmentEntity::new, MobCategory.MONSTER)
                    .sized(0.5F, 0.8F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("seraphae_fragment").toString()));

    // Containment Anchor (arena element for Seraphae fight)
    public static final DeferredHolder<EntityType<?>, EntityType<ContainmentAnchorEntity>> containment_anchor = ENTITY_TYPES.register(
            "containment_anchor",
            () -> EntityType.Builder.of(ContainmentAnchorEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.2F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("containment_anchor").toString()));

    // Boss: Annetta Knowles (The Stained Priestess)
    public static final DeferredHolder<EntityType<?>, EntityType<AnnettaKnowlesEntity>> annetta_knowles = ENTITY_TYPES.register(
            "annetta_knowles",
            () -> EntityType.Builder.of(AnnettaKnowlesEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(Hemomancy.rloc("annetta_knowles").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<StainedPriestessEntity>> stained_priestess = ENTITY_TYPES.register(
            "stained_priestess",
            () -> EntityType.Builder.of(StainedPriestessEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.2F)
                    .clientTrackingRange(10)
                    .build(Hemomancy.rloc("stained_priestess").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.annetta.AnnettaPoolEntity>> annetta_pool = ENTITY_TYPES.register(
            "annetta_pool",
            () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.annetta.AnnettaPoolEntity>of(
                            com.vincenthuto.hemomancy.common.entity.boss.annetta.AnnettaPoolEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.1F).clientTrackingRange(10).updateInterval(5)
                    .build(Hemomancy.rloc("annetta_pool").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.annetta.InfectedBoltEntity>> infected_bolt = ENTITY_TYPES.register(
            "infected_bolt",
            () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.annetta.InfectedBoltEntity>of(
                            com.vincenthuto.hemomancy.common.entity.boss.annetta.InfectedBoltEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1)
                    .build(Hemomancy.rloc("infected_bolt").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.annetta.StainedLanceEntity>> stained_lance = ENTITY_TYPES.register(
            "stained_lance",
            () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.annetta.StainedLanceEntity>of(
                            com.vincenthuto.hemomancy.common.entity.boss.annetta.StainedLanceEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1)
                    .build(Hemomancy.rloc("stained_lance").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.annetta.PriestessEruptionEntity>> priestess_eruption = ENTITY_TYPES.register(
            "priestess_eruption",
            () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.annetta.PriestessEruptionEntity>of(
                            com.vincenthuto.hemomancy.common.entity.boss.annetta.PriestessEruptionEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.5F).clientTrackingRange(10).updateInterval(20)
                    .build(Hemomancy.rloc("priestess_eruption").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<LatentAnnettaInfectionEntity>> latent_annetta_infection = ENTITY_TYPES.register(
            "latent_annetta_infection",
            () -> EntityType.Builder.of(LatentAnnettaInfectionEntity::new, MobCategory.MONSTER)
                    .sized(1.6F, 4.5F)
                    .clientTrackingRange(10)
                    .build(Hemomancy.rloc("latent_annetta_infection").toString()));

    // Boss: Putriciel (The Rotting Saint)
    public static final DeferredHolder<EntityType<?>, EntityType<PutricielEntity>> putriciel = ENTITY_TYPES.register(
            "putriciel",
            () -> EntityType.Builder.of(PutricielEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 2.6F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(Hemomancy.rloc("putriciel").toString()));

    // Boss: Velorum (Velorum)
    public static final DeferredHolder<EntityType<?>, EntityType<VelorumEntity>> velorum = ENTITY_TYPES.register(
            "velorum",
            () -> EntityType.Builder.of(VelorumEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F)
                    .clientTrackingRange(10)
                    .build(Hemomancy.rloc("velorum").toString()));

    // Velorum's woken devotee: one of his frozen congregation, taken up off the floor in his trial
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.saint.velorum.VelorumDevoteeEntity>> velorum_devotee = ENTITY_TYPES.register(
            "velorum_devotee",
            () -> EntityType.Builder.of(com.vincenthuto.hemomancy.common.entity.boss.saint.velorum.VelorumDevoteeEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build(Hemomancy.rloc("velorum_devotee").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<VesperTheCrownedRefusalEntity>> vesper_crowned_refusal = ENTITY_TYPES.register(
            "vesper_crowned_refusal",
            () -> EntityType.Builder.of(VesperTheCrownedRefusalEntity::new, MobCategory.MONSTER)
                    .sized(4.0F, 6.0F)
                    .clientTrackingRange(12)
                    .fireImmune()
                    .build(Hemomancy.rloc("vesper_crowned_refusal").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<VesperTheEveningStarEntity>> vesper_evening_star = ENTITY_TYPES.register(
            "vesper_evening_star",
            () -> EntityType.Builder.of(VesperTheEveningStarEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 2.3F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(Hemomancy.rloc("vesper_evening_star").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MycophantEntity>> mycophant = ENTITY_TYPES.register(
            "mycophant",
            () -> EntityType.Builder.of(MycophantEntity::new, MobCategory.MONSTER)
                    .sized(4.5F, 5.0F)
                    .clientTrackingRange(12)
                    .fireImmune()
                    .build(Hemomancy.rloc("mycophant").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MycophantHazardEntity>> mycophant_hazard = ENTITY_TYPES.register(
            "mycophant_hazard",
            () -> EntityType.Builder.<MycophantHazardEntity>of(MycophantHazardEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.25F).clientTrackingRange(10).updateInterval(20)
                    .build(Hemomancy.rloc("mycophant_hazard").toString()));

    /** The Saint kit's lingering ground hazard: a footprint and a pulse, drawn by the telegraph pass. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.boss.BossGroundHazardEntity>> boss_ground_hazard = ENTITY_TYPES.register(
            "boss_ground_hazard",
            () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.BossGroundHazardEntity>of(com.vincenthuto.hemomancy.common.entity.boss.BossGroundHazardEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.25F).clientTrackingRange(10).updateInterval(20).noSummon()
                    .build(Hemomancy.rloc("boss_ground_hazard").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MycophantGlobEntity>> mycophant_glob = ENTITY_TYPES.register(
            "mycophant_glob",
            () -> EntityType.Builder.<MycophantGlobEntity>of(MycophantGlobEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2)
                    .build(Hemomancy.rloc("mycophant_glob").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MycophantLanceEntity>> mycophant_lance = ENTITY_TYPES.register(
            "mycophant_lance",
            () -> EntityType.Builder.<MycophantLanceEntity>of(MycophantLanceEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.5F).clientTrackingRange(10).updateInterval(20)
                    .build(Hemomancy.rloc("mycophant_lance").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity>> flea =
            ENTITY_TYPES.register("flea", () -> EntityType.Builder.of(
                    com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity::new, MobCategory.CREATURE)
                    .sized(0.35F, 0.38F).build("hemomancy:flea"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity>> riding_flea =
            ENTITY_TYPES.register("riding_flea", () -> EntityType.Builder.of(
                    com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity::new, MobCategory.CREATURE)
                    .sized(1.15F, 1.25F).updateInterval(1).build("hemomancy:riding_flea"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity>> riding_leech =
            ENTITY_TYPES.register("riding_leech", () -> EntityType.Builder.of(
                    com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity::new, MobCategory.WATER_CREATURE)
                    .sized(1.35F, 0.8F).updateInterval(1).build("hemomancy:riding_leech"));
    public static final DeferredHolder<EntityType<?>, EntityType<LeechEntity>> leech = ENTITY_TYPES.register("leech",
            () -> EntityType.Builder.of(LeechEntity::new, MobCategory.CREATURE).sized(0.4F, 0.1F)
                    .build(Hemomancy.rloc("leech").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BloodlickerEntity>> bloodlicker =
            ENTITY_TYPES.register("bloodlicker",
                    () -> EntityType.Builder.of(BloodlickerEntity::new, MobCategory.MONSTER)
                            .sized(1.15F, 1.45F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("bloodlicker").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BogRevenantEntity>> bog_revenant = ENTITY_TYPES.register("bog_revenant",
            () -> EntityType.Builder.of(BogRevenantEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("bog_revenant").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FargoneEntity>> fargone = ENTITY_TYPES.register("fargone",
            () -> EntityType.Builder.of(FargoneEntity::new, MobCategory.MONSTER).sized(1F, 1.8F)
                    .build(Hemomancy.rloc("fargone").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DesiccantEntity>> desiccant = ENTITY_TYPES.register(
            "desiccant",
            () -> EntityType.Builder.of(DesiccantEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.5F).build(Hemomancy.rloc("desiccant").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThirsterEntity>> thirster = ENTITY_TYPES.register("thirster",
            () -> EntityType.Builder.of(ThirsterEntity::new, MobCategory.MONSTER).sized(1F, 1.8F)
                    .build(Hemomancy.rloc("thirster").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AbhorrentThoughtEntity>> abhorrent_thought = ENTITY_TYPES
            .register("abhorrent_thought",
                    () -> EntityType.Builder.of(AbhorrentThoughtEntity::new, MobCategory.MONSTER)
                            .sized(1.5f, 3.25F)
                            .build(Hemomancy.rloc("abhorrent_thought").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ErythromyceliumEruptusEntity>> erythromycelium_eruptus = ENTITY_TYPES
            .register("erythromycelium_eruptus",
                    () -> EntityType.Builder.of(ErythromyceliumEruptusEntity::new, MobCategory.MONSTER)
                            .sized(1.5f, 3F)
                            .build(Hemomancy.rloc("erythromycelium_eruptus").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodDrunkPuppeteerEntity>> blood_drunk_puppeteer = ENTITY_TYPES
            .register("blood_drunk_puppeteer",
                    () -> EntityType.Builder
                            .of(BloodDrunkPuppeteerEntity::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.8F)
                            .build(Hemomancy.rloc("blood_drunk_puppeteer").toString()));

    public static final DeferredHolder<EntityType<?>,EntityType<com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.PhlegethosomaEntity>> phlegethosoma=ENTITY_TYPES.register("phlegethosoma",()->EntityType.Builder.of(com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.PhlegethosomaEntity::new,MobCategory.MONSTER).sized(1.35F,.85F).fireImmune().clientTrackingRange(12).updateInterval(2).build(Hemomancy.rloc("phlegethosoma").toString()));
    public static final DeferredHolder<EntityType<?>,EntityType<com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.CoagulumProjectileEntity>> coagulum_projectile=ENTITY_TYPES.register("coagulum_projectile",()->EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.CoagulumProjectileEntity>of(com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.CoagulumProjectileEntity::new,MobCategory.MISC).sized(.4F,.4F).clientTrackingRange(8).build(Hemomancy.rloc("coagulum_projectile").toString()));
    public static final DeferredHolder<EntityType<?>,EntityType<com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.TemporaryCoagulumEntity>> temporary_coagulum=ENTITY_TYPES.register("temporary_coagulum",()->EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.TemporaryCoagulumEntity>of(com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.TemporaryCoagulumEntity::new,MobCategory.MISC).sized(1.5F,1.5F).clientTrackingRange(8).build(Hemomancy.rloc("temporary_coagulum").toString()));
    public static final DeferredHolder<EntityType<?>,EntityType<ExcoriatedEntity>> excoriated=ENTITY_TYPES.register(
            "excoriated",() -> EntityType.Builder.of(ExcoriatedEntity::new,MobCategory.MONSTER)
                    .sized(1.55F,4F).fireImmune().clientTrackingRange(10).build(Hemomancy.rloc("excoriated").toString()));
    public static final DeferredHolder<EntityType<?>,EntityType<PhlegethonticBombardier>> phlegethontic_bombardier=ENTITY_TYPES.register(
            "phlegethontic_bombardier",() -> EntityType.Builder.of(PhlegethonticBombardier::new,MobCategory.MONSTER)
                    .sized(1.35F,.8F).fireImmune().clientTrackingRange(10).updateInterval(2)
                    .build(Hemomancy.rloc("phlegethontic_bombardier").toString()));
    public static final DeferredHolder<EntityType<?>,EntityType<RecallBarbEntity>> recall_barb=ENTITY_TYPES.register(
            "recall_barb",() -> EntityType.Builder.<RecallBarbEntity>of(RecallBarbEntity::new,MobCategory.MISC)
                    .sized(.3F,.5F)
                    .clientTrackingRange(10).updateInterval(1).build(Hemomancy.rloc("recall_barb").toString()));
    public static final DeferredHolder<EntityType<?>,EntityType<GoreWoundHarpoonEntity>> gore_wound_harpoon=ENTITY_TYPES.register(
            "gore_wound_harpoon",() -> EntityType.Builder.<GoreWoundHarpoonEntity>of(GoreWoundHarpoonEntity::new,MobCategory.MISC)
                    .sized(.3F,.3F).clientTrackingRange(10).updateInterval(1)
                    .build(Hemomancy.rloc("gore_wound_harpoon").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WillEntity>> will = ENTITY_TYPES
            .register("will",
                    () -> EntityType.Builder
                            .<WillEntity>of(WillEntity::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("will").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WillAnchorEntity>> will_anchor = ENTITY_TYPES
            .register("will_anchor",
                    () -> EntityType.Builder
                            .<WillAnchorEntity>of(WillAnchorEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(8)
                            .updateInterval(10)
                            .build(Hemomancy.rloc("will_anchor").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ArborOfWillEntity>> arbor_of_will = ENTITY_TYPES
            .register("arbor_of_will", () -> EntityType.Builder
                    .<ArborOfWillEntity>of(ArborOfWillEntity::new, MobCategory.MISC)
                    .sized(1.6F, 5.5F)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build(Hemomancy.rloc("arbor_of_will").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodThrallEntity>> blood_thrall = ENTITY_TYPES
            .register("blood_thrall",
                    () -> EntityType.Builder.<BloodThrallEntity>of(BloodThrallEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 0.7F)
                            .build(Hemomancy.rloc("blood_thrall").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<VeinwingVultureEntity>> veinwing_vulture = ENTITY_TYPES
            .register("veinwing_vulture",
                    () -> EntityType.Builder.<VeinwingVultureEntity>of(VeinwingVultureEntity::new, MobCategory.CREATURE)
                            .sized(0.5F, 0.8F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("veinwing_vulture").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.summon.CinderBellowsEntity>> cinder_bellows = ENTITY_TYPES.register("cinder_bellows",
            () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.summon.CinderBellowsEntity>of(com.vincenthuto.hemomancy.common.entity.summon.CinderBellowsEntity::new, MobCategory.CREATURE)
                    .sized(.9F, 2.2F).fireImmune().clientTrackingRange(8).build(Hemomancy.rloc("cinder_bellows").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MarrowSpitterEntity>> marrow_spitter = ENTITY_TYPES
            .register("marrow_spitter",
                    () -> EntityType.Builder.<MarrowSpitterEntity>of(MarrowSpitterEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("marrow_spitter").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<GoreboundHulkEntity>> gorebound_hulk = ENTITY_TYPES
            .register("gorebound_hulk",
                    () -> EntityType.Builder.<GoreboundHulkEntity>of(GoreboundHulkEntity::new, MobCategory.CREATURE)
                            .sized(0.9F, 2.4F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("gorebound_hulk").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MnemonistPuppetEntity>> mnemonist_puppet = ENTITY_TYPES
            .register("mnemonist_puppet",
                    () -> EntityType.Builder.<MnemonistPuppetEntity>of(MnemonistPuppetEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("mnemonist_puppet").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<RingmasterPatternEntity>> ringmaster_pattern = ENTITY_TYPES
            .register("ringmaster_pattern",
                    () -> EntityType.Builder.<RingmasterPatternEntity>of(RingmasterPatternEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("ringmaster_pattern").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ScarletMummerEntity>> scarlet_mummer = ENTITY_TYPES
            .register("scarlet_mummer",
                    () -> EntityType.Builder.<ScarletMummerEntity>of(ScarletMummerEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.9F)
                            .clientTrackingRange(8)
                            .build(Hemomancy.rloc("scarlet_mummer").toString()));

	public static final DeferredHolder<EntityType<?>, EntityType<SanguineHoundEntity>> sanguine_hound = ENTITY_TYPES
			.register("sanguine_hound",
					() -> EntityType.Builder.<SanguineHoundEntity>of(SanguineHoundEntity::new, MobCategory.CREATURE)
							.sized(0.65F, 0.85F)
							.clientTrackingRange(10)
							.build(Hemomancy.rloc("sanguine_hound").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<DrudgeEntity>> drudge = ENTITY_TYPES
            .register("drudge",
                    () -> EntityType.Builder.<DrudgeEntity>of(DrudgeEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.5F)
                            .build(Hemomancy.rloc("drudge").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<EnthralledDollEntity>> enthralled_doll = ENTITY_TYPES
            .register("enthralled_doll",
                    () -> EntityType.Builder.<EnthralledDollEntity>of(EnthralledDollEntity::new, MobCategory.MONSTER)
                            .sized(0.5F, 0.5F)
                            .build(Hemomancy.rloc("enthralled_doll").toString()));


    public static final DeferredHolder<EntityType<?>, EntityType<ChitonEntity>> chiton = ENTITY_TYPES.register(
            "chiton", () -> EntityType.Builder.of(ChitonEntity::new, MobCategory.valueOf("HEMOMANCY_PELAGIC_BENTHOS"))
                    .sized(0.65F, 0.22F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("chiton").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PyrosomeEntity>> pyrosome = ENTITY_TYPES.register(
            "pyrosome", () -> EntityType.Builder.of(PyrosomeEntity::new, MobCategory.valueOf("HEMOMANCY_PYROSOMES"))
                    .sized(0.8F, 1.5F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("pyrosome").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PelagicHerringEntity>> pelagic_herring = ENTITY_TYPES.register(
            "pelagic_herring", () -> EntityType.Builder.of(PelagicHerringEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.45F, 0.32F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("pelagic_herring").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<IceFishEntity>> ice_fish = ENTITY_TYPES.register(
            "ice_fish", () -> EntityType.Builder.of(IceFishEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5F, 0.35F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("ice_fish").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SiphonophoreEntity>> siphonophore = ENTITY_TYPES.register(
            "siphonophore", () -> EntityType.Builder.of(SiphonophoreEntity::new, MobCategory.WATER_CREATURE)
                    .sized(0.65F, 1.25F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("siphonophore").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodyBellyCombJellyEntity>> bloody_belly_comb_jelly = ENTITY_TYPES.register(
            "bloody_belly_comb_jelly", () -> EntityType.Builder.of(BloodyBellyCombJellyEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.7F, 0.8F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("bloody_belly_comb_jelly").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HagfishEntity>> hagfish = ENTITY_TYPES.register(
            "hagfish", () -> EntityType.Builder.of(HagfishEntity::new, MobCategory.valueOf("HEMOMANCY_PELAGIC_BENTHOS"))
                    .sized(0.6F, 0.3F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("hagfish").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<VampireSquidEntity>> vampire_squid = ENTITY_TYPES.register(
            "vampire_squid", () -> EntityType.Builder.of(VampireSquidEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.9F, 1.2F).clientTrackingRange(8).updateInterval(3)
                    .build(Hemomancy.rloc("vampire_squid").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BarbedUrchinEntity>> barbed_urchin = ENTITY_TYPES.register(
            "barbed_urchin",
            () -> EntityType.Builder.of(BarbedUrchinEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(1F, 1F).build(Hemomancy.rloc("barbed_urchin").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ChalybeateSnailEntity>> chalybeate_snail = ENTITY_TYPES.register(
            "chalybeate_snail",
            () -> EntityType.Builder.of(ChalybeateSnailEntity::new, MobCategory.valueOf("HEMOMANCY_PELAGIC_BENTHOS"))
                    .sized(0.9F, 0.45F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("chalybeate_snail").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodLanternJellyEntity>> blood_lantern_jelly = ENTITY_TYPES.register(
            "blood_lantern_jelly",
            () -> EntityType.Builder.of(BloodLanternJellyEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.6F, 0.85F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("blood_lantern_jelly").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MnemonicWhaleEntity>> mnemonic_whale = ENTITY_TYPES.register(
            "mnemonic_whale",
            () -> EntityType.Builder.of(MnemonicWhaleEntity::new, MobCategory.WATER_CREATURE)
                    .sized(MnemonicWhaleTuning.HITBOX_WIDTH, MnemonicWhaleTuning.HITBOX_HEIGHT)
                    .clientTrackingRange(10)
                    .build(Hemomancy.rloc("mnemonic_whale").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BrinedVotaryEntity>> brined_votary = ENTITY_TYPES.register(
            "brined_votary",
            () -> EntityType.Builder.of(BrinedVotaryEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("brined_votary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismCuttleEntity>> prism_cuttle = ENTITY_TYPES.register(
            "prism_cuttle",
            () -> EntityType.Builder.of(PrismCuttleEntity::new, MobCategory.WATER_CREATURE)
                    .sized(0.7F, 0.55F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(Hemomancy.rloc("prism_cuttle").toString()));


    public static final DeferredHolder<EntityType<?>, EntityType<LumpOfThoughtEntity>> lump_of_thought = ENTITY_TYPES.register(
            "lump_of_thought",
            () -> EntityType.Builder.of(LumpOfThoughtEntity::new, MobCategory.MONSTER)
                    .sized(1F, 1F).build(Hemomancy.rloc("lump_of_thought").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MorphlingPolypEntity>> morphling_polyp = ENTITY_TYPES.register(
            "morphling_polyp",
            () -> EntityType.Builder.of(MorphlingPolypEntity::new, MobCategory.MONSTER)
                    .sized(1F, 1F).build(Hemomancy.rloc("morphling_polyp").toString()));

    /** The Gardens' immune response: summoned against one body the network reads as foreign (GardensNetwork). */
    public static final DeferredHolder<EntityType<?>, EntityType<AntibodyEntity>> antibody = ENTITY_TYPES.register("antibody",
            () -> EntityType.Builder.of(AntibodyEntity::new, MobCategory.MONSTER).sized(0.6F, 0.9F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("antibody").toString()));

    /** The shadow a possessing Silentium leaves at the rite: no hitbox, never hurt (PossessionService). */
    public static final DeferredHolder<EntityType<?>, EntityType<PossessionEchoEntity>> possession_echo = ENTITY_TYPES.register("possession_echo",
            () -> EntityType.Builder.<PossessionEchoEntity>of(PossessionEchoEntity::new, MobCategory.MISC).sized(0.6F, 1.8F)
                    .clientTrackingRange(10).noSummon().fireImmune()
                    .build(Hemomancy.rloc("possession_echo").toString()));

    /** The network's hunters: converge on a stranger's heard footsteps (GardensNetwork). */
    public static final DeferredHolder<EntityType<?>, EntityType<HunterFungusEntity>> hunter_fungus = ENTITY_TYPES.register("hunter_fungus",
            () -> EntityType.Builder.of(HunterFungusEntity::new, MobCategory.MONSTER).sized(0.9F, 0.9F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("hunter_fungus").toString()));

    // The Gardens' warped copies of Earth creatures (the Archive's fauna; Section 4 possesses them).
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileBatEntity>> facsimile_bat = ENTITY_TYPES.register("facsimile_bat",
            () -> EntityType.Builder.of(FacsimileBatEntity::new, MobCategory.AMBIENT).sized(0.5F, 0.9F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_bat").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileEndermanEntity>> facsimile_enderman = ENTITY_TYPES.register("facsimile_enderman",
            () -> EntityType.Builder.of(FacsimileEndermanEntity::new, MobCategory.MONSTER).sized(0.6F, 2.9F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_enderman").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileBlazeEntity>> facsimile_blaze = ENTITY_TYPES.register("facsimile_blaze",
            () -> EntityType.Builder.of(FacsimileBlazeEntity::new, MobCategory.MONSTER).sized(0.6F, 1.8F).fireImmune().clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_blaze").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonFireballEntity>> crimson_fireball = ENTITY_TYPES.register("crimson_fireball",
            () -> EntityType.Builder.<CrimsonFireballEntity>of(CrimsonFireballEntity::new, MobCategory.MISC).sized(0.3125F, 0.3125F)
                    .clientTrackingRange(4).updateInterval(10)
                    .build(Hemomancy.rloc("crimson_fireball").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileGolemEntity>> facsimile_golem = ENTITY_TYPES.register("facsimile_golem",
            () -> EntityType.Builder.of(FacsimileGolemEntity::new, MobCategory.CREATURE).sized(1.4F, 2.7F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_golem").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileHorseEntity>> facsimile_horse = ENTITY_TYPES.register("facsimile_horse",
            () -> EntityType.Builder.of(FacsimileHorseEntity::new, MobCategory.CREATURE).sized(1.3964844F, 1.6F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_horse").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileDonkeyEntity>> facsimile_donkey = ENTITY_TYPES.register("facsimile_donkey",
            () -> EntityType.Builder.of(FacsimileDonkeyEntity::new, MobCategory.CREATURE).sized(1.3964844F, 1.5F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_donkey").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileWolfEntity>> facsimile_wolf = ENTITY_TYPES.register("facsimile_wolf",
            () -> EntityType.Builder.of(FacsimileWolfEntity::new, MobCategory.CREATURE).sized(0.6F, 0.85F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_wolf").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FacsimileSpiderEntity>> facsimile_spider = ENTITY_TYPES.register("facsimile_spider",
            () -> EntityType.Builder.of(FacsimileSpiderEntity::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(8)
                    .build(Hemomancy.rloc("facsimile_spider").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FunglingEntity>> fungling = ENTITY_TYPES.register("fungling",
            () -> EntityType.Builder.of(FunglingEntity::new, MobCategory.MONSTER).sized(1F, 1F)
                    .build(Hemomancy.rloc("fungling").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ToothPecksEntity>> tooth_pecks = ENTITY_TYPES.register("tooth_pecks",
            () -> EntityType.Builder.of(ToothPecksEntity::new, MobCategory.MONSTER).sized(0.6F, 0.45F)
                    .build(Hemomancy.rloc("tooth_pecks").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HemolymphopodaEntity>> hemolymphopoda = ENTITY_TYPES.register(
            "hemolymphopoda",
            () -> EntityType.Builder.of(HemolymphopodaEntity::new, MobCategory.AMBIENT).sized(0.9F, 0.3F)
                    .build(Hemomancy.rloc("hemolymphopoda").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<LanternTickEntity>> ordinary_tick = ENTITY_TYPES.register(
            "ordinary_tick", () -> EntityType.Builder.of(LanternTickEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 0.35F).clientTrackingRange(8).build("hemomancy:ordinary_tick"));

    public static final DeferredHolder<EntityType<?>, EntityType<LanternTickEntity>> lantern_tick = ENTITY_TYPES.register(
            "lantern_tick",
            () -> EntityType.Builder.of(LanternTickEntity::new, MobCategory.MONSTER).sized(0.55F, 0.35F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("lantern_tick").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MyelinBorerEntity>> myelin_borer = ENTITY_TYPES.register("myelin_borer",
            () -> EntityType.Builder.of(MyelinBorerEntity::new, MobCategory.MONSTER).sized(0.9F, 0.4F)
                    .build(Hemomancy.rloc("myelin_borer").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MortarboundEntity>> mortarbound = ENTITY_TYPES.register("mortarbound",
            () -> EntityType.Builder.of(MortarboundEntity::new, MobCategory.MONSTER).sized(0.9F, 3.0F)
                    .build(Hemomancy.rloc("mortarbound").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<NaeglerophaeonEntity>> naeglerophaeon = ENTITY_TYPES.register("naeglerophaeon",
            () -> EntityType.Builder.of(NaeglerophaeonEntity::new, MobCategory.MONSTER).sized(1.8F, 1.6F)
                    .clientTrackingRange(10).build(Hemomancy.rloc("naeglerophaeon").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ChitiniteEntity>> chitinite = ENTITY_TYPES.register("chitinite",
            () -> EntityType.Builder.of(ChitiniteEntity::new, MobCategory.CREATURE).sized(1F, 0.3F)
                    .build(Hemomancy.rloc("chitinite").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FerventChitiniteEntity>> fervent_chitinite = ENTITY_TYPES.register("fervent_chitinite",
            () -> EntityType.Builder.of(FerventChitiniteEntity::new, MobCategory.CREATURE).sized(1F, 0.3F)
                    .build(Hemomancy.rloc("fervent_chitinite").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<VenomRibCentipedeEntity>> venom_rib_centipede = ENTITY_TYPES.register(
            "venom_rib_centipede",
            () -> EntityType.Builder.of(VenomRibCentipedeEntity::new, MobCategory.MONSTER)
                    .sized(1.85F, 0.55F)
                    .clientTrackingRange(10)
                    .build(Hemomancy.rloc("venom_rib_centipede").toString()));


    public static final DeferredHolder<EntityType<?>, EntityType<ChthonianEntity>> chthonian = ENTITY_TYPES.register("chthonian",
            () -> EntityType.Builder.of(ChthonianEntity::new, MobCategory.MONSTER).sized(1F, 1F)
                    .build(Hemomancy.rloc("chthonian").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ChthonianQueenEntity>> chthonian_queen = ENTITY_TYPES.register(
            "chthonian_queen",
            () -> EntityType.Builder.of(ChthonianQueenEntity::new, MobCategory.MONSTER)
                    .sized(1F, 1F).build(Hemomancy.rloc("chthonian_queen").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HollowhindEntity>> hollowhind = ENTITY_TYPES.register(
            "hollowhind",
            () -> EntityType.Builder.of(HollowhindEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.4F).build(Hemomancy.rloc("hollowhind").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SanguineRamEntity>> sanguine_ram = ENTITY_TYPES.register(
            "sanguine_ram",
            () -> EntityType.Builder.of(SanguineRamEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.5F).build(Hemomancy.rloc("sanguine_ram").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<VerdigrisMothEntity>> verdigris_moth = ENTITY_TYPES.register(
            "verdigris_moth",
            () -> EntityType.Builder.of(VerdigrisMothEntity::new, MobCategory.AMBIENT)
                    .sized(0.7F, 0.35F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(Hemomancy.rloc("verdigris_moth").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ChoirKeeperEntity>> choir_keeper = ENTITY_TYPES.register(
            "choir_keeper",
            () -> EntityType.Builder.of(ChoirKeeperEntity::new, MobCategory.AMBIENT)
                    .sized(0.8F, 1.5F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(Hemomancy.rloc("choir_keeper").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<OsteophageEntity>> osteophage = ENTITY_TYPES.register(
            "osteophage", () -> EntityType.Builder.of(OsteophageEntity::new, MobCategory.AMBIENT)
                    .sized(0.8F, 1.2F).clientTrackingRange(10).updateInterval(2)
                    .build(Hemomancy.rloc("osteophage").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<LuminalCicadaEntity>> luminal_cicada = ENTITY_TYPES.register(
            "luminal_cicada",
            () -> EntityType.Builder.of(LuminalCicadaEntity::new, MobCategory.AMBIENT)
                    .sized(0.45F, 0.3F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(Hemomancy.rloc("luminal_cicada").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HematicBurrowerEntity>> hematic_burrower = ENTITY_TYPES.register(
            "hematic_burrower",
            () -> EntityType.Builder.of(HematicBurrowerEntity::new, MobCategory.CREATURE)
                    .sized(0.65F, 0.35F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(Hemomancy.rloc("hematic_burrower").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ScarletSerpentEntity>> scarlet_serpent = ENTITY_TYPES.register(
            "scarlet_serpent",
            () -> EntityType.Builder.of(ScarletSerpentEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.35F)
                    .clientTrackingRange(8)
                    .build(Hemomancy.rloc("scarlet_serpent").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HemojellyEntity>> hemojelly = ENTITY_TYPES.register(
            "hemojelly",
            () -> EntityType.Builder.of(HemojellyEntity::new, MobCategory.WATER_CREATURE)
                    .sized(0.7F, 0.9F).build(Hemomancy.rloc("hemojelly").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<VenousStriderEntity>> venous_strider = ENTITY_TYPES.register(
            "venous_strider",
            () -> EntityType.Builder.of(VenousStriderEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).build(Hemomancy.rloc("venous_strider").toString()));

    // Projectiles
    public static final DeferredHolder<EntityType<?>, EntityType<EntityFlyingCharm>> flying_charm = ENTITY_TYPES.register(
            "flying_charm",
            () -> EntityType.Builder.<EntityFlyingCharm>of(EntityFlyingCharm::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(4).updateInterval(4)
                    .build(Hemomancy.rloc("flying_charm").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<DirectedBloodOrbEntity>> directed_blood_orb = ENTITY_TYPES.register(
            "directed_blood_orb",
            () -> EntityType.Builder.<DirectedBloodOrbEntity>of(DirectedBloodOrbEntity::new, MobCategory.MISC)
                    .setTrackingRange(150).setUpdateInterval(12).setShouldReceiveVelocityUpdates(true).sized(0.5F, 0.5F)
                    .build(Hemomancy.rloc("directed_blood_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodCloudCarrierEntity>> blood_cloud_carrier = ENTITY_TYPES.register(
            "blood_cloud_carrier",
            () -> EntityType.Builder.<BloodCloudCarrierEntity>of(BloodCloudCarrierEntity::new, MobCategory.MISC)
                    .setTrackingRange(150).setUpdateInterval(12).setShouldReceiveVelocityUpdates(true).sized(0.5F, 0.5F)
                    .build(Hemomancy.rloc("blood_cloud_carrier").toString()));
    /** Sunburst's Bloom and Marrowplume's Whale Fall: a short-lived aura patch that places no blocks and never saves. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.vincenthuto.hemomancy.common.entity.utility.MorphlingFieldEntity>> morphling_field = ENTITY_TYPES.register("morphling_field",
            () -> EntityType.Builder.<com.vincenthuto.hemomancy.common.entity.utility.MorphlingFieldEntity>of(
                    com.vincenthuto.hemomancy.common.entity.utility.MorphlingFieldEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.25F).clientTrackingRange(8).updateInterval(20).noSave()
                    .build(Hemomancy.rloc("morphling_field").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CloudEntityBlood>> blood_cloud = ENTITY_TYPES.register("blood_cloud",
            () -> EntityType.Builder.<CloudEntityBlood>of(CloudEntityBlood::new, MobCategory.MISC).setTrackingRange(150)
                    .setUpdateInterval(12).setShouldReceiveVelocityUpdates(true).sized(0.5F, 0.5F)
                    .build(Hemomancy.rloc("blood_cloud").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<EntityIronPillar>> iron_pillar = ENTITY_TYPES.register("iron_pillar",
            () -> EntityType.Builder.<EntityIronPillar>of(EntityIronPillar::new, MobCategory.MISC).sized(0.75F, 2.8F)
                    .build(Hemomancy.rloc("iron_pillar").toString()));

    // Ferric Rampart uses a thin oriented player shape.
    public static final DeferredHolder<EntityType<?>, EntityType<EntityIronWall>> ferric_rampart = ENTITY_TYPES.register("ferric_rampart",
            () -> EntityType.Builder.<EntityIronWall>of(EntityIronWall::new, MobCategory.MISC).sized(1.6F, 2.8F)
                    .build(Hemomancy.rloc("ferric_rampart").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<EntityIronSpike>> iron_spike = ENTITY_TYPES.register("iron_spike",
            () -> EntityType.Builder.<EntityIronSpike>of(EntityIronSpike::new, MobCategory.MISC).sized(1.4F, 1.5F)
                    .build(Hemomancy.rloc("iron_spike").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<EntityMorphlingPolypItem>> morphling_polyp_item = ENTITY_TYPES
            .register("morphling_polyp_item", () -> EntityType.Builder
                    .<EntityMorphlingPolypItem>of(EntityMorphlingPolypItem::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .build(Hemomancy.rloc("morphling_polyp_item").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<EntityQliphothSeedItem>> qliphoth_seed_item = ENTITY_TYPES
            .register("qliphoth_seed_item", () -> EntityType.Builder
                    .<EntityQliphothSeedItem>of(EntityQliphothSeedItem::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .build(Hemomancy.rloc("qliphoth_seed_item").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodBoltEntity>> blood_bolt = ENTITY_TYPES.register("blood_bolt",
            () -> EntityType.Builder.<BloodBoltEntity>of(BloodBoltEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(4).setUpdateInterval(20)
                    .build(Hemomancy.rloc("blood_bolt").toString()));

	public static final DeferredHolder<EntityType<?>, EntityType<LivingSickleHookEntity>> living_sickle_hook =
			ENTITY_TYPES.register("living_sickle_hook",
					() -> EntityType.Builder.<LivingSickleHookEntity>of(LivingSickleHookEntity::new, MobCategory.MISC)
							.sized(0.9F, 0.35F).clientTrackingRange(8).updateInterval(1)
							.build(Hemomancy.rloc("living_sickle_hook").toString()));
	public static final DeferredHolder<EntityType<?>, EntityType<LivingFlailHeadProjectileEntity>> living_flail_head =
			ENTITY_TYPES.register("living_flail_head",
					() -> EntityType.Builder.<LivingFlailHeadProjectileEntity>of(
								LivingFlailHeadProjectileEntity::new, MobCategory.MISC)
							.sized(0.85F, 0.85F).clientTrackingRange(12).updateInterval(1)
							.build(Hemomancy.rloc("living_flail_head").toString()));
	public static final DeferredHolder<EntityType<?>, EntityType<VesperScuteProjectileEntity>> vesper_scute_projectile =
			ENTITY_TYPES.register("vesper_scute_projectile",
					() -> EntityType.Builder.<VesperScuteProjectileEntity>of(VesperScuteProjectileEntity::new, MobCategory.MISC)
							.sized(0.65F, 0.24F).clientTrackingRange(12).updateInterval(1)
							.build(Hemomancy.rloc("vesper_scute_projectile").toString()));
	public static final DeferredHolder<EntityType<?>, EntityType<VeinwingFeatherEntity>> veinwing_feather =
			ENTITY_TYPES.register("veinwing_feather",
					() -> EntityType.Builder.<VeinwingFeatherEntity>of(VeinwingFeatherEntity::new, MobCategory.MISC)
							.sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1)
							.build(Hemomancy.rloc("veinwing_feather").toString()));
	public static final DeferredHolder<EntityType<?>, EntityType<CircusKnifeProjectileEntity>> circus_knife =
			ENTITY_TYPES.register("circus_knife",
					() -> EntityType.Builder.<CircusKnifeProjectileEntity>of(CircusKnifeProjectileEntity::new, MobCategory.MISC)
							.sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1)
							.build(Hemomancy.rloc("circus_knife").toString()));

    /** A thrown Cruor Javelin: drawn in the world pass from a keyed cue, so it has no renderer of its own. */
    public static final DeferredHolder<EntityType<?>, EntityType<CruorJavelinEntity>> cruor_javelin = ENTITY_TYPES.register(
            "cruor_javelin",
            () -> EntityType.Builder.<CruorJavelinEntity>of(CruorJavelinEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(6).setUpdateInterval(20)
                    .build(Hemomancy.rloc("cruor_javelin").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodNeedleEntity>> blood_needle = ENTITY_TYPES.register(
            "blood_needle",
            () -> EntityType.Builder.<BloodNeedleEntity>of(BloodNeedleEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(4).setUpdateInterval(20)
                    .build(Hemomancy.rloc("blood_needle").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodShotEntity>> blood_shot = ENTITY_TYPES.register("blood_shot",
            () -> EntityType.Builder.<BloodShotEntity>of(BloodShotEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(4).setUpdateInterval(20)
                    .build(Hemomancy.rloc("blood_shot").toString()));



    public static final DeferredHolder<EntityType<?>, EntityType<SanguisLanceaEntity>> sanguis_lancea = ENTITY_TYPES.register(
            "sanguis_lancea", () -> EntityType.Builder.<SanguisLanceaEntity>of(SanguisLanceaEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(20)
                    .build(Hemomancy.rloc("sanguis_lancea").toString()));

    /** The Living Harpoon's chained head (2026-12-10): session state, never saved. */
    public static final DeferredHolder<EntityType<?>, EntityType<HarpoonHeadEntity>> harpoon_head = ENTITY_TYPES.register(
            "harpoon_head", () -> EntityType.Builder.<HarpoonHeadEntity>of(HarpoonHeadEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2)
                    .build(Hemomancy.rloc("harpoon_head").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HemolyticVialEntity>> hemolytic_vial_projectile = ENTITY_TYPES.register(
            "hemolytic_vial_projectile",
            () -> EntityType.Builder.<HemolyticVialEntity>of(HemolyticVialEntity::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(4).setUpdateInterval(10)
                    .build(Hemomancy.rloc("hemolytic_vial_projectile").toString()));

    public static TagKey<EntityType<?>> createTag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc(name));
    }

    @SubscribeEvent
    public static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(excoriated.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ExcoriatedSpawnRules::canSpawn,RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(phlegethontic_bombardier.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                PhlegethonticBombardier::canSpawn,RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(chiton.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.CHITON), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(pyrosome.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.PYROSOME), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ice_fish.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                IceFishEntity::canSpawnHere, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(pelagic_herring.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.HERRING), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(siphonophore.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.SIPHONOPHORE), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(bloody_belly_comb_jelly.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.COMB_JELLY), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(hagfish.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.HAGFISH), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(vampire_squid.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.VAMPIRE_SQUID), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(chalybeate_snail.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitat.suitable(level, pos,
                        com.vincenthuto.hemomancy.common.worldgen.terrain.pelagic.PelagicHabitatRules.Species.SNAIL), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        Hemomancy.LOGGER.info("[Hemomancy] Registering spawn placements...");
        event.register(EntityInit.chitinite.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChitiniteEntity::canSpawnInCave,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.fervent_chitinite.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FerventChitiniteEntity::canSpawnInCave,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.barbed_urchin.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BarbedUrchinEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.blood_lantern_jelly.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BloodLanternJellyEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.prism_cuttle.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PrismCuttleEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.mnemonic_whale.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MnemonicWhaleEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.hemolymphopoda.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HemolymphopodaEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.bog_revenant.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BogRevenantEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.fargone.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FargoneEntity::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.abhorrent_thought.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AbhorrentThoughtEntity::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.desiccant.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DesiccantEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.hollowhind.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HollowhindEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(flea.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
                        && level.getRawBrightness(pos, 0) > 8, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EntityInit.leech.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.verdigris_moth.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VerdigrisMothEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.choir_keeper.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChoirKeeperEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(osteophage.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, OsteophageEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
		event.register(EntityInit.peacock_spider.get(), SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PeacockSpiderEntity::canSpawnHere,
				RegisterSpawnPlacementsEvent.Operation.OR);
		event.register(EntityInit.vampire_bat.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VampireBatEntity::canSpawnHere,
				RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.luminal_cicada.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LuminalCicadaEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.hematic_burrower.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HematicBurrowerEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.morphling_polyp.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MorphlingPolypEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.scarlet_serpent.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ScarletSerpentEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.hemojelly.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HemojellyEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.venous_strider.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VenousStriderEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.lantern_tick.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternTickEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        // Dimension-biome mobs: listed in the Gardens biome files but need SpawnPlacements so the engine can place them.
        event.register(EntityInit.thirster.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ThirsterEntity::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.lump_of_thought.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LumpOfThoughtEntity::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.erythromycelium_eruptus.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ErythromyceliumEruptusEntity::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.blood_drunk_puppeteer.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BloodDrunkPuppeteerEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.chthonian.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChthonianEntity::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.chthonian_queen.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChthonianQueenEntity::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.venom_rib_centipede.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VenomRibCentipedeEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_bat.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FacsimileBatEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_enderman.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_blaze.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_golem.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_horse.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_donkey.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_wolf.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.facsimile_spider.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.hunter_fungus.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.fungling.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FunglingEntity::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(EntityInit.myelin_borer.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MyelinBorerEntity::canSpawnHere,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EntityInit.mortarbound.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MortarboundEntity::canSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        Hemomancy.LOGGER.info("[Hemomancy] Spawn placements registered successfully!");
    }

    @SubscribeEvent
    public static void onAttributeCreate(EntityAttributeCreationEvent event) {
        event.put(phlegethosoma.get(),com.vincenthuto.hemomancy.common.entity.boss.phlegethosoma.PhlegethosomaEntity.attributes().build());
        event.put(excoriated.get(),ExcoriatedEntity.setAttributes().build());
        event.put(EntityInit.myelin_borer.get(), MyelinBorerEntity.setAttributes().build());
        event.put(EntityInit.mortarbound.get(), MortarboundEntity.attributes().build());
        event.put(EntityInit.naeglerophaeon.get(), NaeglerophaeonEntity.attributes().build());
        event.put(phlegethontic_bombardier.get(),PhlegethonticBombardier.createAttributes().build());
        event.put(EntityInit.hematic_construct.get(), HematicConstructEntity.setAttributes().build());
        event.put(EntityInit.blood_cloud.get(), BloodConstructEntity.setAttributes().build());
        event.put(EntityInit.iron_pillar.get(), BloodConstructEntity.setAttributes().build());
        event.put(EntityInit.ferric_rampart.get(), BloodConstructEntity.setAttributes().build());
        event.put(EntityInit.iron_spike.get(), BloodConstructEntity.setAttributes().build());
        event.put(flea.get(), com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity.fleaAttributes().build());
        event.put(riding_flea.get(), com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity.mountAttributes().build());
        event.put(riding_leech.get(), com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity.mountAttributes().build());
        event.put(EntityInit.leech.get(), LeechEntity.setAttributes().build());
        event.put(EntityInit.bloodlicker.get(), BloodlickerEntity.setAttributes().build());
        event.put(EntityInit.bog_revenant.get(), BogRevenantEntity.setAttributes().build());
        event.put(EntityInit.fargone.get(), FargoneEntity.setAttributes().build());
        event.put(EntityInit.fungling.get(), FunglingEntity.setAttributes().build());
        event.put(EntityInit.antibody.get(), AntibodyEntity.setAttributes().build());
        event.put(EntityInit.hunter_fungus.get(), HunterFungusEntity.setAttributes().build());
        event.put(EntityInit.facsimile_bat.get(), FacsimileBatEntity.setAttributes().build());
        event.put(EntityInit.facsimile_enderman.get(), FacsimileEndermanEntity.setAttributes().build());
        event.put(EntityInit.facsimile_blaze.get(), FacsimileBlazeEntity.setAttributes().build());
        event.put(EntityInit.facsimile_golem.get(), FacsimileGolemEntity.setAttributes().build());
        event.put(EntityInit.facsimile_horse.get(), FacsimileHorseEntity.setAttributes().build());
        event.put(EntityInit.facsimile_donkey.get(), FacsimileDonkeyEntity.setAttributes().build());
        event.put(EntityInit.facsimile_wolf.get(), FacsimileWolfEntity.setAttributes().build());
        event.put(EntityInit.facsimile_spider.get(), FacsimileSpiderEntity.setAttributes().build());
        event.put(EntityInit.thirster.get(), ThirsterEntity.setAttributes().build());
        event.put(EntityInit.chitinite.get(), ChitiniteEntity.setAttributes().build());
        event.put(EntityInit.fervent_chitinite.get(), FerventChitiniteEntity.setAttributes().build());
        event.put(EntityInit.chthonian.get(), ChthonianEntity.setAttributes().build());
        event.put(EntityInit.chthonian_queen.get(), ChthonianQueenEntity.setAttributes().build());
        event.put(EntityInit.lump_of_thought.get(), LumpOfThoughtEntity.setAttributes().build());
        event.put(EntityInit.barbed_urchin.get(), BarbedUrchinEntity.setAttributes().build());
        event.put(EntityInit.chalybeate_snail.get(), ChalybeateSnailEntity.setAttributes().build());
        event.put(EntityInit.blood_lantern_jelly.get(), BloodLanternJellyEntity.setAttributes().build());
        event.put(EntityInit.mnemonic_whale.get(), MnemonicWhaleEntity.setAttributes().build());
        event.put(EntityInit.brined_votary.get(), BrinedVotaryEntity.setAttributes().build());
        event.put(EntityInit.prism_cuttle.get(), PrismCuttleEntity.setAttributes().build());
        event.put(chiton.get(), PelagicAnimal.attributes(8, 0.1).build());
        event.put(pyrosome.get(), PelagicAnimal.attributes(8, 0.13).build());
        event.put(pelagic_herring.get(), PelagicHerringEntity.setAttributes().build());
        event.put(ice_fish.get(), IceFishEntity.setAttributes().build());
        event.put(siphonophore.get(), PelagicAnimal.attributes(6, 0.09).build());
        event.put(bloody_belly_comb_jelly.get(), PelagicAnimal.attributes(5, 0.11).build());
        event.put(hagfish.get(), PelagicAnimal.attributes(10, 0.16).build());
        event.put(vampire_squid.get(), PelagicAnimal.attributes(8, 0.16).build());
        event.put(EntityInit.hemolymphopoda.get(), HemolymphopodaEntity.setAttributes().build());
        event.put(EntityInit.lantern_tick.get(), LanternTickEntity.setAttributes().build());
        event.put(EntityInit.ordinary_tick.get(), LanternTickEntity.setAttributes().build());
        event.put(EntityInit.abhorrent_thought.get(), AbhorrentThoughtEntity.setAttributes().build());
        event.put(EntityInit.erythromycelium_eruptus.get(), ErythromyceliumEruptusEntity.setAttributes().build());
        event.put(EntityInit.blood_drunk_puppeteer.get(), BloodDrunkPuppeteerEntity.setAttributes().build());
        event.put(EntityInit.will.get(), WillEntity.setAttributes().build());
        event.put(EntityInit.morphling_polyp.get(), MorphlingPolypEntity.setAttributes().build());
        event.put(EntityInit.enthralled_doll.get(), EnthralledDollEntity.setAttributes().build());
        event.put(EntityInit.blood_thrall.get(), BloodThrallEntity.setAttributes().build());
        event.put(EntityInit.veinwing_vulture.get(), VeinwingVultureEntity.setAttributes().build());
        event.put(EntityInit.cinder_bellows.get(), com.vincenthuto.hemomancy.common.entity.summon.CinderBellowsEntity.setAttributes().build());
        event.put(EntityInit.marrow_spitter.get(), MarrowSpitterEntity.setAttributes().build());
        event.put(EntityInit.gorebound_hulk.get(), GoreboundHulkEntity.setAttributes().build());
        event.put(EntityInit.mnemonist_puppet.get(), MnemonistPuppetEntity.setAttributes().build());
        event.put(EntityInit.ringmaster_pattern.get(), RingmasterPatternEntity.setAttributes().build());
        event.put(EntityInit.scarlet_mummer.get(), ScarletMummerEntity.setAttributes().build());
		event.put(EntityInit.sanguine_hound.get(), SanguineHoundEntity.setAttributes().build());
        event.put(EntityInit.drudge.get(), DrudgeEntity.setAttributes().build());
        event.put(EntityInit.unstained_zealot.get(), UnstainedZealotEntity.setAttributes().build());
        event.put(EntityInit.unstained_guardian.get(), UnstainedGuardianEntity.setAttributes().build());
        event.put(EntityInit.unstained_acolyte.get(), UnstainedAcolyteEntity.setAttributes().build());
        event.put(EntityInit.unstained_scout.get(), UnstainedScoutEntity.setAttributes().build());
        event.put(EntityInit.spectral_companion.get(), PaleIntercessionEntity.setAttributes().build());
        event.put(EntityInit.phantasmal_echo.get(), PhantasmalEchoEntity.setAttributes().build());
        event.put(EntityInit.harbinger_hermit.get(), HarbingerHermitEntity.setAttributes().build());
        event.put(EntityInit.harbinger_alchemist.get(), HarbingerAlchemistEntity.setAttributes().build());
        event.put(EntityInit.harbinger_artificer.get(), HarbingerArtificerEntity.setAttributes().build());
        event.put(EntityInit.harbinger_cicatrix_anchorite.get(), HarbingerCicatrixAnchoriteEntity.setAttributes().build());
        event.put(EntityInit.harbinger_mnemonist.get(), HarbingerMnemonistEntity.setAttributes().build());
        event.put(EntityInit.harbinger_vicar.get(), HarbingerVicarEntity.setAttributes().build());
        event.put(EntityInit.harbinger_voyager.get(), HarbingerVoyagerEntity.setAttributes().build());
        court_members.values().forEach(type -> event.put(type.get(), CourtMemberEntity.setAttributes().build()));
        event.put(EntityInit.bloom_warden.get(), com.vincenthuto.hemomancy.common.entity.boss.court.BloomWardenEntity.setAttributes().build());
        event.put(EntityInit.kindled_champion.get(), com.vincenthuto.hemomancy.common.entity.boss.court.KindledChampionEntity.setAttributes().build());
        event.put(EntityInit.harbinger_votary_wayfarer.get(), HarbingerVotaryWayfarerEntity.setAttributes().build());
		event.put(EntityInit.circus_fire_eater.get(), CircusFireEaterEntity.setAttributes().build());
		event.put(EntityInit.circus_ringmaster.get(), CircusRingmasterEntity.setAttributes().build());
		event.put(EntityInit.circus_stilt_walker.get(), CircusStiltWalkerEntity.setAttributes().build());
		event.put(EntityInit.circus_strongman.get(), CircusFacultyEntity.setAttributes().build());
		event.put(EntityInit.circus_beast_tamer.get(), CircusFacultyEntity.setAttributes().build());
		event.put(EntityInit.circus_threadkeeper.get(), CircusFacultyEntity.setAttributes().build());
		event.put(EntityInit.circus_understudy.get(), CircusFacultyEntity.setAttributes().build());
		event.put(EntityInit.circus_acrobat.get(), CircusAcrobatEntity.setAttributes().build());
		event.put(EntityInit.circus_knife_thrower.get(), CircusKnifeThrowerEntity.setAttributes().build());
        event.put(EntityInit.hemorath.get(), HemorathEntity.setAttributes().build());
        event.put(EntityInit.seraphae.get(), SeraphaeEntity.setAttributes().build());
        event.put(EntityInit.seraphae_fragment.get(), SeraphaeFragmentEntity.setAttributes().build());
        event.put(EntityInit.intruding_memory.get(), FrayedThreadEntity.setAttributes().build());
        event.put(EntityInit.annetta_knowles.get(), AnnettaKnowlesEntity.setAttributes().build());
        event.put(EntityInit.stained_priestess.get(), StainedPriestessEntity.setAttributes().build());
        event.put(EntityInit.latent_annetta_infection.get(), LatentAnnettaInfectionEntity.setAttributes().build());
        event.put(EntityInit.putriciel.get(), PutricielEntity.setAttributes().build());
        event.put(EntityInit.velorum.get(), VelorumEntity.setAttributes().build());
        event.put(EntityInit.velorum_devotee.get(), com.vincenthuto.hemomancy.common.entity.boss.saint.velorum.VelorumDevoteeEntity.setAttributes().build());
        event.put(EntityInit.vesper_crowned_refusal.get(), VesperTheCrownedRefusalEntity.setAttributes().build());
        event.put(EntityInit.vesper_evening_star.get(), VesperTheEveningStarEntity.setAttributes().build());
        event.put(EntityInit.mycophant.get(), MycophantEntity.setAttributes().build());
        event.put(EntityInit.desiccant.get(), DesiccantEntity.setAttributes().build());
        event.put(EntityInit.hollowhind.get(), HollowhindEntity.setAttributes().build());
        event.put(EntityInit.sanguine_ram.get(), SanguineRamEntity.createAttributes().build());
        event.put(EntityInit.verdigris_moth.get(), VerdigrisMothEntity.setAttributes().build());
        event.put(EntityInit.choir_keeper.get(), ChoirKeeperEntity.setAttributes().build());
        event.put(osteophage.get(), OsteophageEntity.setAttributes().build());
		event.put(EntityInit.peacock_spider.get(), Spider.createAttributes().build());
		event.put(EntityInit.vampire_bat.get(), VampireBatEntity.setAttributes().build());
        event.put(EntityInit.luminal_cicada.get(), LuminalCicadaEntity.setAttributes().build());
        event.put(EntityInit.hematic_burrower.get(), HematicBurrowerEntity.setAttributes().build());
        event.put(EntityInit.scarlet_serpent.get(), ScarletSerpentEntity.setAttributes().build());
        event.put(EntityInit.hemojelly.get(), HemojellyEntity.setAttributes().build());
        event.put(EntityInit.venous_strider.get(), VenousStriderEntity.setAttributes().build());
        event.put(EntityInit.tooth_pecks.get(), ToothPecksEntity.setAttributes().build());
        event.put(EntityInit.venom_rib_centipede.get(), VenomRibCentipedeEntity.setAttributes().build());
    }
}
