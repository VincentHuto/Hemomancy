package com.vincenthuto.hemomancy.common.init;

import com.vincenthuto.hemomancy.common.block.harbinger.plant.FungalStrains;
import com.vincenthuto.hemomancy.common.item.harbinger.MorphicTonicItem;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.harbinger.AhaematicColloidItem;
import com.vincenthuto.hemomancy.common.item.harbinger.ListeningScarItem;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemory;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryPrimingRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.MemoBookFilter;
import com.vincenthuto.hemomancy.common.data.book.HemomancyBookPresentation;
import com.vincenthuto.hemomancy.common.entity.boss.saint.EnumSaintType;
import com.vincenthuto.hemomancy.common.item.harbinger.*;
import com.vincenthuto.hemomancy.common.item.harbinger.armor.*;
import com.vincenthuto.hemomancy.common.item.harbinger.bloodline.MycophantTendrilItem;
import com.vincenthuto.hemomancy.common.item.harbinger.bloodline.UnsignedLedgerItem;
import com.vincenthuto.hemomancy.common.item.harbinger.bloodline.VasculariumCharmItem;
import com.vincenthuto.hemomancy.common.item.harbinger.memories.*;
import com.vincenthuto.hemomancy.common.item.harbinger.memory.*;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.*;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.BloodHonedScar;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemMindSpike;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScar;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ScarDefinition;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.fungal.*;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.*;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.*;
import com.vincenthuto.hemomancy.common.item.shared.*;
import com.vincenthuto.hemomancy.common.item.shared.armor.*;
import com.vincenthuto.hemomancy.common.item.unstained.*;
import com.vincenthuto.hemomancy.common.item.unstained.armor.UnstainedArmorItem;
import com.vincenthuto.hemomancy.common.item.unstained.armor.UnstainedShieldItem;
import com.vincenthuto.hemomancy.common.item.unstained.armor.VestmentOfTheFinalMoltArmorItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.AbsolutionDaggerItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.AnnettasSanguisLanceaItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SilthmereGlaiveItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.UnstainedWarhammerItem;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.item.harbinger.BoundMnemonicRemnantItem;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hutoslib.common.item.ItemArmBanner;
import com.vincenthuto.hutoslib.common.item.ItemKnapper;
import com.vincenthuto.hutoslib.common.registry.HLItemInit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class ItemInit {
    public static final DeferredRegister<Item> BASEITEMS = DeferredRegister.create(Registries.ITEM,
            Hemomancy.MOD_ID);
    public static final DeferredRegister<Item> HANDHELDITEMS = DeferredRegister.create(Registries.ITEM,
            Hemomancy.MOD_ID);
    public static final DeferredRegister<Item> SPECIALITEMS = DeferredRegister.create(Registries.ITEM,
            Hemomancy.MOD_ID);
    public static final DeferredRegister<Item> SPAWNEGGS = DeferredRegister.create(Registries.ITEM,
            Hemomancy.MOD_ID);

    public static final DeferredHolder<Item, Item> CHAMBER_OF_WILL_TELEPORTER = BASEITEMS.register("chamber_of_will_teleporter",
            () -> new Item(new Item.Properties().stacksTo(1)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                        ChamberOfWillManager.teleport(serverPlayer);
                        player.getCooldowns().addCooldown(this, 40);
                    }
                    return InteractionResultHolder.success(player.getItemInHand(hand));
                }
            });

    public static final DeferredHolder<Item, Item> ganglion_cluster = BASEITEMS.register("ganglion_cluster",
            () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> naeglerophaeon_ganglion = BASEITEMS.register("naeglerophaeon_ganglion",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> synaptic_step = BASEITEMS.register("synaptic_step",
            () -> new SynapticStepItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredHolder<Item, Item> heart_pattern = BASEITEMS.register("heart_pattern",
            () -> new BannerPatternItem(
                    TagKey.create(Registries.BANNER_PATTERN, Hemomancy.rloc("pattern_item/hemomancy_heart")),
                    new Item.Properties()));

    public static final DeferredHolder<Item, Item> liber_sanguinum = SPECIALITEMS.register("liber_sanguinum",
            () -> new BloodyBookItem(new Item.Properties().stacksTo(1),
                    Hemomancy.rloc("textures/entity/book/liber_sanguinum.png"))
                    .withBookId(Hemomancy.rloc("libersanguinium"))
                    .withNotices(new com.vincenthuto.hutoslib.common.book.BookNoticeStyle("hemomancy.book.fane_discovery", "hutoslib.book.forgotten", "hutoslib.book.revealed", 0xFFB3121A))
                    .withReaderConfiguration(HemomancyBookPresentation::configure)
                    .withPageFilter(new MemoBookFilter())
                    .withKnowledgeProvider(player -> Optional.of(HemoCapabilityAccess.getLiberKnowledge(player))));

    // Book
    public static final DeferredHolder<Item, Item> unsigned_ancestral_ledger = BASEITEMS.register("unsigned_ancestral_ledger",
            () -> new UnsignedLedgerItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> liber_immaculatus = SPECIALITEMS.register("liber_immaculatus",
            () -> new UnstainedBookItem(new Item.Properties().stacksTo(1),
                    Hemomancy.rloc("textures/entity/book/liber_immaculatus.png"))
                    .withBookId(Hemomancy.rloc("liberimmaculatus"))
                    .withNotices(new com.vincenthuto.hutoslib.common.book.BookNoticeStyle("hemomancy.book.liber_discovery", "hemomancy.book.forgotten", "hemomancy.book.remembers", 0xFF8EA6CF))
                    .withReaderConfiguration(HemomancyBookPresentation::configure)
                    .withPageFilter(new MemoBookFilter())
                    .withKnowledgeProvider(player -> Optional.of(HemoCapabilityAccess.getLiberKnowledge(player))));

    public static final DeferredHolder<Item, Item> harbinger_assignment_ledger = SPECIALITEMS.register("harbinger_assignment_ledger",
            () -> new HarbingerAssignmentLedgerItem(new Item.Properties().stacksTo(1),
                    Hemomancy.rloc("textures/entity/book/harbinger_assignment_ledger.png")));

    public static final DeferredHolder<Item, Item> book_of_observances = SPECIALITEMS.register("book_of_observances",
            () -> new BookOfObservancesItem(new Item.Properties().stacksTo(1),
                    Hemomancy.rloc("textures/entity/book/book_of_observances.png")));

    public static final DeferredHolder<Item, Item> scout_field_notes = SPECIALITEMS.register("scout_field_notes",
            () -> new PreWrittenMemoItem(new Item.Properties()));
    // Base Items
    public static final DeferredHolder<Item, Item> gourd_seeds = BASEITEMS.register("gourd_seeds",
            () -> new ItemNameBlockItem(BlockInit.gourd_stem.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> raw_pelagic_herring = BASEITEMS.register("raw_pelagic_herring",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())));
    public static final DeferredHolder<Item, Item> cooked_pelagic_herring = BASEITEMS.register("cooked_pelagic_herring",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));
    /** Meat off an animal dosed with a Harbinger's blood (core-loop Track 5): blood to a Harbinger, sickness to anyone else. */
    public static final DeferredHolder<Item, Item> tainted_meat = BASEITEMS.register("tainted_meat",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.TaintedMeatItem(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()), "item.hemomancy.tainted_meat.tooltip"));
    /** A vanilla crop's harvest off over-fed ground (core-loop round two, P7): blood to a Harbinger, sickness to anyone else. */
    public static final DeferredHolder<Item, Item> tainted_harvest = BASEITEMS.register("tainted_harvest",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.TaintedMeatItem(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()), "item.hemomancy.tainted_harvest.tooltip"));
    /** Catalyst crops (core-loop round two, P7): each harvest is its own seed and a weak catalyst of its school. */
    public static final DeferredHolder<Item, Item> glowroot = BASEITEMS.register("glowroot",
            () -> new ItemNameBlockItem(BlockInit.glowroot.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> emberpod = BASEITEMS.register("emberpod",
            () -> new ItemNameBlockItem(BlockInit.emberpod.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> raw_venison = BASEITEMS.register("raw_venison",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())));
    public static final DeferredHolder<Item, Item> cooked_venison = BASEITEMS.register("cooked_venison",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build())));

    // Gourd Foods
    public static final DeferredHolder<Item, Item> gourd_slice = BASEITEMS.register("gourd_slice",
            () -> new Item(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).fast().build())));
    public static final DeferredHolder<Item, Item> gourd_stew = BASEITEMS.register("gourd_stew",
            () -> new Item(new Item.Properties().stacksTo(1).craftRemainder(Items.BOWL)
                    .food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.6F)
                            .usingConvertsTo(Items.BOWL).build())));
    public static final DeferredHolder<Item, Item> sanguine_formation = BASEITEMS.register("sanguine_formation",
            () -> new SanguineFormationItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> cured_clay_jug = BASEITEMS.register("cured_clay_jug",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> tincture_sanguine_fists = tincture("sanguine_fists", ThelemicMemory.SANGUINE_FISTS);
    public static final DeferredHolder<Item, Item> tincture_laboring_arms = tincture("laboring_arms", ThelemicMemory.LABORING_ARMS);
    public static final DeferredHolder<Item, Item> tincture_coursing_legs = tincture("coursing_legs", ThelemicMemory.COURSING_LEGS);
    public static final DeferredHolder<Item, Item> tincture_hushed_gait = tincture("hushed_gait", ThelemicMemory.HUSHED_GAIT);
    public static final DeferredHolder<Item, Item> tincture_predatory_eyes = tincture("predatory_eyes", ThelemicMemory.PREDATORY_EYES);
    public static final DeferredHolder<Item, Item> tincture_second_pulse = tincture("second_pulse", ThelemicMemory.SECOND_PULSE);
    public static final DeferredHolder<Item, Item> tincture_enduring_viscera = tincture("enduring_viscera", ThelemicMemory.ENDURING_VISCERA);
    public static final DeferredHolder<Item, Item> tincture_carrion_metabolism = tincture("carrion_metabolism", ThelemicMemory.CARRION_METABOLISM);
    public static final DeferredHolder<Item, Item> sanguine_blob = BASEITEMS.register("sanguine_blob",
            () -> new SanguineBlobItem(new Item.Properties()));

    private static DeferredHolder<Item, Item> tincture(String id, ThelemicMemory memory) {
        return BASEITEMS.register("tincture_" + id,
                () -> new ThelemicMemoryTinctureItem(new Item.Properties().rarity(Rarity.UNCOMMON), memory));
    }

    private static DeferredHolder<Item, Item> registerBloodMemoryItem(String id,
            DeferredHolder<BloodManipulation, BloodManipulation> manipulation) {
        return BASEITEMS.register(id,
                () -> new BloodMemoryItem(new Item.Properties(), manipulation));
    }

    private static DeferredHolder<Item, Item> registerScarItem(String id,
            DeferredHolder<ScarDefinition, ScarDefinition> scar) {
        return BASEITEMS.register(id,
                () -> new ItemScar(new Item.Properties().stacksTo(1), scar));
    }

    public static final DeferredHolder<Item, Item> mnemonic_blueprint = BASEITEMS.register("mnemonic_blueprint",
            () -> new MnemonicBlueprintItem(new Item.Properties().fireResistant()));
    public static final DeferredHolder<Item, Item> mnemonic_folio = BASEITEMS.register("mnemonic_folio",
            () -> new MnemonicFolioItem(new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> hematic_suture_needle = BASEITEMS.register("hematic_suture_needle",
            () -> new HematicSutureNeedleItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> stained_church_map = BASEITEMS.register("stained_church_map",
            () -> new StainedChurchMapItem(new Item.Properties().fireResistant()));
    public static final DeferredHolder<Item, Item> masons_respite_map = BASEITEMS.register("masons_respite_map",
            () -> new MasonsRespiteMapItem(new Item.Properties().fireResistant()));
    public static final DeferredHolder<Item, Item> harbinger_lodestone = BASEITEMS.register("harbinger_lodestone",
            () -> new CovenantWaybillItem(new Item.Properties().fireResistant()));
    public static final DeferredHolder<Item, Item> circus_waybill = BASEITEMS.register("circus_waybill",
            () -> new CircusWaybillItem(new Item.Properties().fireResistant()));
    public static final DeferredHolder<Item, Item> relay_chart = BASEITEMS.register("relay_chart",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.RelayChartItem(new Item.Properties().fireResistant()));
    public static final DeferredHolder<Item, Item> brine_sealed_letter = BASEITEMS.register("brine_sealed_letter",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.BrineSealedLetterItem(new Item.Properties()));

    public static final DeferredHolder<Item, Item> veins_pattern = BASEITEMS.register("veins_pattern",
            () -> new BannerPatternItem(
                    TagKey.create(Registries.BANNER_PATTERN, Hemomancy.rloc("pattern_item/hemomancy_veins")),
                    new Item.Properties()));
    public static final DeferredHolder<Item, Item> foul_paste = BASEITEMS.register("foul_paste",
            () -> new FoulPasteItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> active_smouldering_ash = SPECIALITEMS.register("active_smouldering_ash",
            () -> new ItemNameBlockItem(BlockInit.active_smouldering_ash_trail.get(), (new Item.Properties())));
    public static final DeferredHolder<Item, Item> active_befouling_ash = SPECIALITEMS.register("active_befouling_ash",
            () -> new ItemNameBlockItem(BlockInit.active_befouling_ash_trail.get(), (new Item.Properties())));
    public static final DeferredHolder<Item, Item> engram_stamp = SPECIALITEMS.register("engram_stamp",
            () -> new EngramStampItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> hematic_iron_scrap = BASEITEMS.register("hematic_iron_scrap",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> chalybeate_sclerite = BASEITEMS.register("chalybeate_sclerite",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> barbed_splinter = BASEITEMS.register("barbed_splinter",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> toxicognath = BASEITEMS.register("toxicognath",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> fargone_proboscis = BASEITEMS.register("fargone_proboscis",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> telson = BASEITEMS.register("telson",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> queens_physogastrism = BASEITEMS.register("queens_physogastrism",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> cuttlefish_chromatophores = BASEITEMS.register("cuttlefish_chromatophores",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> sclerotic_oleum = BASEITEMS.register("sclerotic_oleum",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> aculeate_vitriol = BASEITEMS.register("aculeate_vitriol",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> chromatic_sublimate = BASEITEMS.register("chromatic_sublimate",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> venous_pinion = BASEITEMS.register("venous_pinion",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> erythrocoral_fragment = BASEITEMS.register("erythrocoral_fragment",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> listening_scar = SPECIALITEMS.register("listening_scar", ListeningScarItem::new);
    public static final DeferredHolder<Item, Item> wax_cylinder = SPECIALITEMS.register("wax_cylinder", CylinderItem::new);
    public static final DeferredHolder<Item, Item> ambergris_cylinder = SPECIALITEMS.register("ambergris_cylinder", AmbergrisCylinderItem::new);
    public static final DeferredHolder<Item, Item> corpse_wax_cylinder = SPECIALITEMS.register("corpse_wax_cylinder", CylinderItem::new);
    public static final DeferredHolder<Item, Item> bound_mnemonic_remnant = BASEITEMS.register("bound_mnemonic_remnant",
            () -> new BoundMnemonicRemnantItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> mnemonic_ambergris = BASEITEMS.register("mnemonic_ambergris",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> salt_stained_voyager_log = BASEITEMS.register("salt_stained_voyager_log",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> hematic_iron_powder = BASEITEMS.register("hematic_iron_powder",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> enzyme_primer = BASEITEMS.register("enzyme_primer",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ferric_binder = BASEITEMS.register("ferric_binder",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> serpent_scale = BASEITEMS.register("serpent_scale",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> scale_grip = BASEITEMS.register("scale_grip",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> swollen_leech = BASEITEMS.register("swollen_leech",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> dried_leech = BASEITEMS.register("dried_leech",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> mosquito_brood = BASEITEMS.register("mosquito_brood",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> sampling_saddle = BASEITEMS.register("sampling_saddle",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> chitinous_husk = BASEITEMS.register("chitinous_husk",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> crimson_lacquer = BASEITEMS.register("crimson_lacquer",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> scrying_dish = BASEITEMS.register("scrying_dish",
            () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> vitality_chalice = BASEITEMS.register("vitality_chalice",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> blood_stained_stone = BASEITEMS.register("blood_stained_stone",
            () -> new BloodStainedStoneItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> sanguine_salve = BASEITEMS.register("sanguine_salve",
            () -> new SanguineSalveItem(new Item.Properties(), 25f));
    public static final DeferredHolder<Item, Item> vascular_poultice = BASEITEMS.register("vascular_poultice",
            () -> new VascularPoulticeItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> bleeding_bulb = BASEITEMS.register("bleeding_bulb",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> enthralling_filament = BASEITEMS.register("enthralling_filament",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> veinwing_harness = BASEITEMS.register("veinwing_harness",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> cinder_bellows_frame = BASEITEMS.register("cinder_bellows_frame", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> marrow_spitter_carriage = BASEITEMS.register("marrow_spitter_carriage",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> gorebound_yoke = BASEITEMS.register("gorebound_yoke",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> mnemonist_cradle = BASEITEMS.register("mnemonist_cradle",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> scarlet_gorget = BASEITEMS.register("scarlet_gorget",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> sanguine_hound_bridle = BASEITEMS.register("sanguine_hound_bridle",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    /** A length of sinew cord: the craft offering that replaced the Tendon Line item. */
    public static final DeferredHolder<Item, Item> sinew_cord = BASEITEMS.register("sinew_cord",
            () -> new Item(new Item.Properties()));
    /** The Hollowhind's and Hollowhart's hide, drained and bloodless; smoked into Insatiate Vellum (transfusion). */
    public static final DeferredHolder<Item, Item> hollow_hide = BASEITEMS.register("hollow_hide",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionMaterialItem(new Item.Properties()));
    /** Cured Hollow Hide that still wants the blood it lost: the sac's and the cannulas' stuff, and a leather (c:leathers). */
    public static final DeferredHolder<Item, Item> insatiate_vellum = BASEITEMS.register("insatiate_vellum",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionMaterialItem(new Item.Properties()));
    /** The needle every transfusion runs through, fitted to a Transfusion Chair's Drip Stand. */
    public static final DeferredHolder<Item, Item> titration_cannula = BASEITEMS.register("titration_cannula",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionMaterialItem(new Item.Properties().stacksTo(1)));
    /** A vellum bladder that carries 500 mL of one kept creature's blood to the chair, clotting as it goes. */
    public static final DeferredHolder<Item, Item> vellum_transfusion_sac = SPECIALITEMS.register("vellum_transfusion_sac",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.transfusion.VellumTransfusionSacItem(new Item.Properties()));
    /** A vat-born Lantern Tick on a cord: it drinks 250 mL of one kind and carries it alive to the chair. */
    public static final DeferredHolder<Item, Item> engorged_tick = SPECIALITEMS.register("engorged_tick",
            () -> new com.vincenthuto.hemomancy.common.item.harbinger.transfusion.EngorgedTickItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> memory_thread = BASEITEMS.register("memory_thread",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> faded_memory = BASEITEMS.register("faded_memory",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> vein_spider = BASEITEMS.register("vein_spider",
            () -> new VeinSpiderItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> zombie_husk_effigy = BASEITEMS.register("zombie_husk_effigy",
            () -> new HuskEffigyItem(new Item.Properties().rarity(Rarity.UNCOMMON), HuskEffigyRules.Profile.ZOMBIE));
    public static final DeferredHolder<Item, Item> desert_husk_effigy = BASEITEMS.register("desert_husk_effigy",
            () -> new HuskEffigyItem(new Item.Properties().rarity(Rarity.UNCOMMON), HuskEffigyRules.Profile.HUSK));
    public static final DeferredHolder<Item, Item> spider_husk_effigy = BASEITEMS.register("spider_husk_effigy",
            () -> new HuskEffigyItem(new Item.Properties().rarity(Rarity.UNCOMMON), HuskEffigyRules.Profile.SPIDER));
    public static final DeferredHolder<Item, Item> blood_crystal_shard = BASEITEMS.register("blood_crystal_shard",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> sanguine_quintessence = BASEITEMS.register("sanguine_quintessence",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> cleansed_blood_crystal_shard = BASEITEMS.register("cleansed_blood_crystal_shard",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> cleansing_hemolymph = SPECIALITEMS.register("cleansing_hemolymph",
            () -> new CleansingHemolymphItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> vivianite_cluster = BASEITEMS.register("vivianite_cluster",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> vivianite_scalpel = BASEITEMS.register("vivianite_scalpel",
            () -> new VivianiteScalpelItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> spore_sac = BASEITEMS.register("spore_sac",
            () -> new Item(new Item.Properties()));

    // Enzymes
    public static final DeferredHolder<Item, Item> vivacious_enzyme = BASEITEMS.register("vivacious_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.ANIMUS, 10));
    public static final DeferredHolder<Item, Item> ruinous_enzyme = BASEITEMS.register("ruinous_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.MORTEM, 10));
    public static final DeferredHolder<Item, Item> neurotic_enzyme = BASEITEMS.register("neurotic_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.DUCTILIS, 10));
    public static final DeferredHolder<Item, Item> ferric_enzyme = BASEITEMS.register("ferric_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.FERRIC, 10));
    public static final DeferredHolder<Item, Item> fervent_enzyme = BASEITEMS.register("fervent_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.FLAMMEUS, 10));
    public static final DeferredHolder<Item, Item> frigid_enzyme = BASEITEMS.register("frigid_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.CONGEATIO, 10));
    public static final DeferredHolder<Item, Item> incandescent_enzyme = BASEITEMS.register("incandescent_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.LUX, 10));
    public static final DeferredHolder<Item, Item> umbral_enzyme = BASEITEMS.register("umbral_enzyme",
            () -> new EnzymeItem(EnumBloodTemper.TENEBRIS, 10));
    public static final DeferredHolder<Item, Item> recycled_enzyme = BASEITEMS.register("recycled_enzyme",
            () -> new RecycledEnzymeItem());
    // Hallowed Residuum  Saint-Enzymes (hybridized, extracted from Preserved Corpus)
    public static final DeferredHolder<Item, Item> hallowed_residuum_hemorath = BASEITEMS.register("hallowed_residuum_hemorath",
            () -> new HallowedResiduumItem(EnumSaintType.HEMORATH, 20));
    public static final DeferredHolder<Item, Item> hallowed_residuum_seraphae = BASEITEMS.register("hallowed_residuum_seraphae",
            () -> new HallowedResiduumItem(EnumSaintType.SERAPHAE, 20));
    public static final DeferredHolder<Item, Item> hallowed_residuum_putriciel = BASEITEMS.register("hallowed_residuum_putriciel",
            () -> new HallowedResiduumItem(EnumSaintType.PUTRICIEL, 20));
    public static final DeferredHolder<Item, Item> hallowed_residuum_velorum = BASEITEMS.register("hallowed_residuum_velorum",
            () -> new HallowedResiduumItem(EnumSaintType.VELORUM, 20));
    /** A third of a Hallowed Residuum: all a fight through a shattered ring door leaves. */
    public static final DeferredHolder<Item, Item> hallowed_residuum_fragment_hemorath = BASEITEMS.register(
            "hallowed_residuum_fragment_hemorath", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> hallowed_residuum_fragment_seraphae = BASEITEMS.register(
            "hallowed_residuum_fragment_seraphae", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> hallowed_residuum_fragment_putriciel = BASEITEMS.register(
            "hallowed_residuum_fragment_putriciel", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> hallowed_residuum_fragment_velorum = BASEITEMS.register(
            "hallowed_residuum_fragment_velorum", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    /** The hive's memory of a Saint's gift, drawn from a cyst in the Gardens' Archive: a catalyst for its Canon Memory. */
    public static final DeferredHolder<Item, Item> recollection_hemorath = BASEITEMS.register(
            "recollection_hemorath", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredHolder<Item, Item> recollection_seraphae = BASEITEMS.register(
            "recollection_seraphae", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredHolder<Item, Item> recollection_putriciel = BASEITEMS.register(
            "recollection_putriciel", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredHolder<Item, Item> recollection_velorum = BASEITEMS.register(
            "recollection_velorum", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    // Temporary boss testing catalysts
    public static final DeferredHolder<Item, Item> saint_relic_hemorath = BASEITEMS.register("saint_relic_hemorath",
            () -> new SaintRelicItem(EnumSaintType.HEMORATH));
    public static final DeferredHolder<Item, Item> saint_relic_seraphae = BASEITEMS.register("saint_relic_seraphae",
            () -> new SaintRelicItem(EnumSaintType.SERAPHAE));
    public static final DeferredHolder<Item, Item> saint_relic_putriciel = BASEITEMS.register("saint_relic_putriciel",
            () -> new SaintRelicItem(EnumSaintType.PUTRICIEL));
    public static final DeferredHolder<Item, Item> saint_relic_velorum = BASEITEMS.register("saint_relic_velorum",
            () -> new SaintRelicItem(EnumSaintType.VELORUM));
    // Consecrated Syringe  extraction tool for Saint Sarcophagus
    public static final DeferredHolder<Item, Item> consecrated_syringe = SPECIALITEMS.register("consecrated_syringe",
            () -> new ConsecratedSyringeItem(new Item.Properties().stacksTo(1)));
    // Blood Temperament Gauge -- now part of sanguine conduit
    // Vascular Status Gauge
    public static final DeferredHolder<Item, Item> vascular_status_gauge = BASEITEMS.register("vascular_status_gauge",
            () -> new VascularStatusGaugeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> terrestrial_speculum = BASEITEMS.register("terrestrial_speculum",
            () -> new TerrestrialSpeculumItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    // Bloodline Pool Monitor - Now part of the bloodwell
    // Hematic Memories
    public static final DeferredHolder<Item, Item> drudge_electrode = BASEITEMS.register("drudge_electrode",
            () -> new DrudgeElectrodeItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> marionette_crossbar = SPECIALITEMS.register("marionette_crossbar",
            () -> new MarionetteCrossbarItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> drudge_submission_device = BASEITEMS.register("drudge_submission_device",
            () -> new DrudgeSubmissionDeviceItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> fervent_husk = BASEITEMS.register("fervent_husk",
            () -> new FerventHuskItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> hematic_memory = BASEITEMS.register("hematic_memory",
            () -> new HematicMemoryItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> memory_blood_shot = registerBloodMemoryItem("memory_blood_shot", ManipulationInit.blood_shot);
    public static final DeferredHolder<Item, Item> memory_blood_binding = registerBloodMemoryItem("memory_blood_binding", ManipulationInit.blood_binding);
    public static final DeferredHolder<Item, Item> memory_tendon_line = registerBloodMemoryItem("memory_tendon_line", ManipulationInit.tendon_line);
    public static final DeferredHolder<Item, Item> memory_blood_lash = registerBloodMemoryItem("memory_blood_lash", ManipulationInit.blood_lash);
    public static final DeferredHolder<Item, Item> memory_living_land = registerBloodMemoryItem("memory_living_land", ManipulationInit.living_land);
    public static final DeferredHolder<Item, Item> memory_hematic_tide = registerBloodMemoryItem("memory_hematic_tide", ManipulationInit.hematic_tide);
    public static final DeferredHolder<Item, Item> memory_hematic_slab = registerBloodMemoryItem("memory_hematic_slab", ManipulationInit.hematic_slab);
    public static final DeferredHolder<Item, Item> memory_venous_cling = registerBloodMemoryItem("memory_venous_cling", ManipulationInit.venous_cling);
    public static final DeferredHolder<Item, Item> memory_blood_aneurysm = registerBloodMemoryItem("memory_blood_aneurysm", ManipulationInit.blood_aneurysm);
    public static final DeferredHolder<Item, Item> memory_blood_rush = registerBloodMemoryItem("memory_blood_rush", ManipulationInit.blood_rush);
    public static final DeferredHolder<Item, Item> memory_deadly_gaze = registerBloodMemoryItem("memory_deadly_gaze", ManipulationInit.deadly_gaze);
    public static final DeferredHolder<Item, Item> memory_blood_needle = registerBloodMemoryItem("memory_blood_needle", ManipulationInit.blood_needle);
    public static final DeferredHolder<Item, Item> memory_blood_cloud = registerBloodMemoryItem("memory_blood_cloud", ManipulationInit.blood_cloud);
    public static final DeferredHolder<Item, Item> memory_activation_potential = registerBloodMemoryItem("memory_activation_potential", ManipulationInit.activation_potential);
    public static final DeferredHolder<Item, Item> memory_sanguine_ward = registerBloodMemoryItem("memory_sanguine_ward", ManipulationInit.sanguine_ward);
    public static final DeferredHolder<Item, Item> memory_hemolymphal_pulse = registerBloodMemoryItem("memory_hemolymphal_pulse", ManipulationInit.hemolymphal_pulse);
    public static final DeferredHolder<Item, Item> memory_synaptic_jolt = registerBloodMemoryItem("memory_synaptic_jolt", ManipulationInit.synaptic_jolt);
    public static final DeferredHolder<Item, Item> memory_conductive_mark = registerBloodMemoryItem("memory_conductive_mark", ManipulationInit.conductive_mark);
    public static final DeferredHolder<Item, Item> memory_vital_effusion = registerBloodMemoryItem("memory_vital_effusion", ManipulationInit.vital_effusion);
    public static final DeferredHolder<Item, Item> living_weapon_graft = BASEITEMS.register("living_weapon_graft",
            () -> new LivingWeaponGraftItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> worn_vow_fitting = BASEITEMS.register("worn_vow_fitting",
            () -> new LivingStaffFittingItem(new Item.Properties(), LivingStaffFittingHelper.WORN_VOW_VISUAL));
    public static final DeferredHolder<Item, Item> barbed_fitting = BASEITEMS.register("barbed_fitting",
            () -> new LivingStaffFittingItem(new Item.Properties(), LivingStaffFittingHelper.BARBED_VISUAL));
    public static final DeferredHolder<Item, Item> chitinite_fitting = BASEITEMS.register("chitinite_fitting",
            () -> new LivingStaffFittingItem(new Item.Properties(), LivingStaffFittingHelper.CHITINITE_VISUAL));
    public static final DeferredHolder<Item, Item> prismatic_fitting = BASEITEMS.register("prismatic_fitting",
            () -> new LivingStaffFittingItem(new Item.Properties(), LivingStaffFittingHelper.PRISMATIC_VISUAL));
    public static final DeferredHolder<Item, Item> crimson_vestment_fitting = BASEITEMS.register(
            "crimson_vestment_fitting",
            () -> new LivingStaffFittingItem(new Item.Properties(), LivingStaffFittingHelper.CRIMSON_VESTMENT_VISUAL));
    public static final DeferredHolder<Item, Item> monolithic_frame_fitting = BASEITEMS.register(
            "monolithic_frame_fitting",
            () -> new LivingStaffFittingItem(new Item.Properties(), LivingStaffFittingHelper.MONOLITHIC_FRAME_VISUAL));
    public static final DeferredHolder<Item, Item> assumed_limb_fitting = BASEITEMS.register("assumed_limb_fitting",
            () -> new LivingStaffFittingItem(new Item.Properties(), LivingStaffFittingHelper.ASSUMED_LIMB_VISUAL));
    // The Voyagers' keepsake (The Long Dive, 2026-12-10): seated, the Staff's weapon form is always the Living Harpoon.
    public static final DeferredHolder<Item, Item> whalesong_scrimshaw = BASEITEMS.register("whalesong_scrimshaw",
            () -> new LivingStaffFittingItem(new Item.Properties().rarity(Rarity.RARE), LivingStaffFittingHelper.WHALESONG_VISUAL,
                    new FittingBonus.FormOverride(LivingStaffWeaponFormRules.CONJURE_HARPOON)));
    public static final DeferredHolder<Item, Item> memory_summon_avatar = registerBloodMemoryItem("memory_summon_avatar", ManipulationInit.summon_avatar);
    public static final DeferredHolder<Item, Item> memory_crimson_flame_conjuration = registerBloodMemoryItem("memory_crimson_flame_conjuration", ManipulationInit.crimson_flame_conjuration);
    // Crude Memory Shards — pre-Somatic-Loom HUMILIS teaching items
    public static final DeferredHolder<Item, Item> crude_memory_blood_shot = BASEITEMS.register(
            "crude_memory_blood_shot",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.blood_shot));
    public static final DeferredHolder<Item, Item> crude_memory_blood_rush = BASEITEMS.register(
            "crude_memory_blood_rush",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.blood_rush));
    public static final DeferredHolder<Item, Item> crude_memory_deadly_gaze = BASEITEMS.register(
            "crude_memory_deadly_gaze",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.deadly_gaze));
    public static final DeferredHolder<Item, Item> crude_memory_sanguine_mending = BASEITEMS.register(
            "crude_memory_sanguine_mending",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.sanguine_mending));
    public static final DeferredHolder<Item, Item> crude_memory_hemorrhage = BASEITEMS.register(
            "crude_memory_hemorrhage",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.hemorrhage));
    public static final DeferredHolder<Item, Item> crude_memory_glacial_grasp = BASEITEMS.register(
            "crude_memory_glacial_grasp",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.glacial_grasp));
    public static final DeferredHolder<Item, Item> crude_memory_sanguine_ignition = BASEITEMS.register(
            "crude_memory_sanguine_ignition",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.sanguine_ignition));
    public static final DeferredHolder<Item, Item> crude_memory_void_shroud = BASEITEMS.register(
            "crude_memory_void_shroud",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.void_shroud));
    public static final DeferredHolder<Item, Item> crude_memory_hematic_flare = BASEITEMS.register(
            "crude_memory_hematic_flare",
            () -> new CrudeMemoryShardItem(new Item.Properties(), ManipulationInit.hematic_flare));
    // Organ Echoes (Visceral Mirror system)
    public static final DeferredHolder<Item, Item> memory_sanguine_mending = registerBloodMemoryItem("memory_sanguine_mending", ManipulationInit.sanguine_mending);
    public static final DeferredHolder<Item, Item> memory_hematic_flare = registerBloodMemoryItem("memory_hematic_flare", ManipulationInit.hematic_flare);
    public static final DeferredHolder<Item, Item> memory_glacial_grasp = registerBloodMemoryItem("memory_glacial_grasp", ManipulationInit.glacial_grasp);
    public static final DeferredHolder<Item, Item> memory_vascular_dowsing = registerBloodMemoryItem("memory_vascular_dowsing", ManipulationInit.vascular_dowsing);
    public static final DeferredHolder<Item, Item> memory_iron_retort = registerBloodMemoryItem("memory_iron_retort", ManipulationInit.iron_retort);
    public static final DeferredHolder<Item, Item> memory_ironhearted = registerBloodMemoryItem("memory_ironhearted", ManipulationInit.ironhearted);
    public static final DeferredHolder<Item, Item> memory_sanguine_magnetism = registerBloodMemoryItem("memory_sanguine_magnetism", ManipulationInit.sanguine_magnetism);
    public static final DeferredHolder<Item, Item> memory_lode_draw = registerBloodMemoryItem("memory_lode_draw", ManipulationInit.lode_draw);
    public static final DeferredHolder<Item, Item> memory_ferric_recoil = registerBloodMemoryItem("memory_ferric_recoil", ManipulationInit.ferric_recoil);
    public static final DeferredHolder<Item, Item> memory_hematic_hewing = registerBloodMemoryItem("memory_hematic_hewing", ManipulationInit.hematic_hewing);
    public static final DeferredHolder<Item, Item> memory_ferric_rampart = registerBloodMemoryItem("memory_ferric_rampart", ManipulationInit.ferric_rampart);
    public static final DeferredHolder<Item, Item> memory_ferric_spikes = registerBloodMemoryItem("memory_ferric_spikes", ManipulationInit.ferric_spikes);
    public static final DeferredHolder<Item, Item> memory_pyretic_forge = registerBloodMemoryItem("memory_pyretic_forge", ManipulationInit.pyretic_forge);
    public static final DeferredHolder<Item, Item> memory_umbral_step = registerBloodMemoryItem("memory_umbral_step", ManipulationInit.umbral_step);
    public static final DeferredHolder<Item, Item> memory_hematic_rebuke = registerBloodMemoryItem("memory_hematic_rebuke", ManipulationInit.hematic_rebuke);
    public static final DeferredHolder<Item, Item> memory_hematic_riposte = registerBloodMemoryItem("memory_hematic_riposte", ManipulationInit.hematic_riposte);
    public static final DeferredHolder<Item, Item> memory_searing_lash = registerBloodMemoryItem("memory_searing_lash", ManipulationInit.searing_lash);
    public static final DeferredHolder<Item, Item> memory_umbral_rend = registerBloodMemoryItem("memory_umbral_rend", ManipulationInit.umbral_rend);
    public static final DeferredHolder<Item, Item> memory_radiant_wake = registerBloodMemoryItem("memory_radiant_wake", ManipulationInit.radiant_wake);
    public static final DeferredHolder<Item, Item> memory_specular_pane = registerBloodMemoryItem("memory_specular_pane", ManipulationInit.specular_pane);
    public static final DeferredHolder<Item, Item> memory_lodestone_collapse = registerBloodMemoryItem("memory_lodestone_collapse", ManipulationInit.lodestone_collapse);
    public static final DeferredHolder<Item, Item> memory_cruor_javelin = registerBloodMemoryItem("memory_cruor_javelin", ManipulationInit.cruor_javelin);
    public static final DeferredHolder<Item, Item> memory_fruiting_contagion = registerBloodMemoryItem("memory_fruiting_contagion", ManipulationInit.fruiting_contagion);
    public static final DeferredHolder<Item, Item> memory_hematic_impressment = registerBloodMemoryItem("memory_hematic_impressment", ManipulationInit.hematic_impressment);
    //  Expanded temper memories 
    public static final DeferredHolder<Item, Item> memory_cryogenic_pulse = registerBloodMemoryItem("memory_cryogenic_pulse", ManipulationInit.cryogenic_pulse);
    public static final DeferredHolder<Item, Item> memory_glacial_rampart = registerBloodMemoryItem("memory_glacial_rampart", ManipulationInit.glacial_rampart);
    public static final DeferredHolder<Item, Item> memory_osseous_bloom = registerBloodMemoryItem("memory_osseous_bloom", ManipulationInit.osseous_bloom);
    public static final DeferredHolder<Item, Item> memory_glacial_course = registerBloodMemoryItem("memory_glacial_course", ManipulationInit.glacial_course);
    public static final DeferredHolder<Item, Item> memory_saltatory_conduction = registerBloodMemoryItem("memory_saltatory_conduction", ManipulationInit.saltatory_conduction);
    public static final DeferredHolder<Item, Item> memory_sanguine_ignition = registerBloodMemoryItem("memory_sanguine_ignition", ManipulationInit.sanguine_ignition);
    public static final DeferredHolder<Item, Item> memory_vitric_combustion = registerBloodMemoryItem("memory_vitric_combustion", ManipulationInit.vitric_combustion);
    public static final DeferredHolder<Item, Item> memory_cauterizing_rebuke = registerBloodMemoryItem("memory_cauterizing_rebuke", ManipulationInit.cauterizing_rebuke);
    public static final DeferredHolder<Item, Item> memory_scalding_updraft = registerBloodMemoryItem("memory_scalding_updraft", ManipulationInit.scalding_updraft);
    public static final DeferredHolder<Item, Item> memory_void_shroud = registerBloodMemoryItem("memory_void_shroud", ManipulationInit.void_shroud);
    public static final DeferredHolder<Item, Item> memory_gloam_laceration = registerBloodMemoryItem("memory_gloam_laceration", ManipulationInit.gloam_laceration);
    public static final DeferredHolder<Item, Item> memory_blood_eclipse = registerBloodMemoryItem("memory_blood_eclipse", ManipulationInit.blood_eclipse);
    public static final DeferredHolder<Item, Item> memory_black_veil_covenant = registerBloodMemoryItem("memory_black_veil_covenant", ManipulationInit.black_veil_covenant);
    public static final DeferredHolder<Item, Item> memory_umbral_reversal = registerBloodMemoryItem("memory_umbral_reversal", ManipulationInit.umbral_reversal);
    public static final DeferredHolder<Item, Item> memory_prismatic_reproof = registerBloodMemoryItem("memory_prismatic_reproof", ManipulationInit.prismatic_reproof);
    public static final DeferredHolder<Item, Item> memory_hematic_beacon = registerBloodMemoryItem("memory_hematic_beacon", ManipulationInit.hematic_beacon);
    public static final DeferredHolder<Item, Item> memory_lumen_suture = registerBloodMemoryItem("memory_lumen_suture", ManipulationInit.lumen_suture);
    public static final DeferredHolder<Item, Item> memory_hemorrhage = registerBloodMemoryItem("memory_hemorrhage", ManipulationInit.hemorrhage);
    public static final DeferredHolder<Item, Item> memory_lignum_mortis = registerBloodMemoryItem("memory_lignum_mortis", ManipulationInit.lignum_mortis);
    public static final DeferredHolder<Item, Item> memory_exsanguinate = registerBloodMemoryItem("memory_exsanguinate", ManipulationInit.exsanguinate);
    public static final DeferredHolder<Item, Item> memory_insatiable_hunger = registerBloodMemoryItem("memory_insatiable_hunger", ManipulationInit.insatiable_hunger);
    public static final DeferredHolder<Item, Item> memory_dead_pledge = registerBloodMemoryItem("memory_dead_pledge", ManipulationInit.dead_pledge);
    public static final DeferredHolder<Item, Item> memory_gravewalk = registerBloodMemoryItem("memory_gravewalk", ManipulationInit.gravewalk);
    public static final DeferredHolder<Item, Item> memory_grave_debt = registerBloodMemoryItem("memory_grave_debt", ManipulationInit.grave_debt);
    public static final DeferredHolder<Item, Item> memory_blackhearted = registerBloodMemoryItem("memory_blackhearted", ManipulationInit.blackhearted);
    // Saint Canon Memories  imprinted from Sainted Mausoleums via Hallowed Residuum
    public static final DeferredHolder<Item, Item> memory_crimson_tithe = registerBloodMemoryItem("memory_crimson_tithe", ManipulationInit.crimson_tithe);
    public static final DeferredHolder<Item, Item> memory_unclosing_eye = registerBloodMemoryItem("memory_unclosing_eye", ManipulationInit.unclosing_eye);
    public static final DeferredHolder<Item, Item> memory_bloom_of_rot = registerBloodMemoryItem("memory_bloom_of_rot", ManipulationInit.bloom_of_rot);
    public static final DeferredHolder<Item, Item> memory_endless_hour = registerBloodMemoryItem("memory_endless_hour", ManipulationInit.endless_hour);

    public static final DeferredHolder<Item, Item> memory_crimson_coronation = registerBloodMemoryItem("memory_crimson_coronation",
            ManipulationInit.crimson_coronation);
    public static final DeferredHolder<Item, Item> memory_sovereign_instinct = registerBloodMemoryItem("memory_sovereign_instinct",
            ManipulationInit.sovereign_instinct);
    public static final DeferredHolder<Item, Item> memory_axonal_transduction = registerBloodMemoryItem("memory_axonal_transduction",
            ManipulationInit.axonal_transduction);
    public static final DeferredHolder<Item, Item> memory_synaptic_storm = registerBloodMemoryItem("memory_synaptic_storm",
            ManipulationInit.synaptic_storm);
    public static final DeferredHolder<Item, Item> memory_living_circuit = registerBloodMemoryItem("memory_living_circuit",
            ManipulationInit.living_circuit);
    public static final DeferredHolder<Item, Item> memory_white_verdict = registerBloodMemoryItem("memory_white_verdict",
            ManipulationInit.white_verdict);
    public static final DeferredHolder<Item, Item> memory_furnace_veins = registerBloodMemoryItem("memory_furnace_veins",
            ManipulationInit.furnace_veins);
    public static final DeferredHolder<Item, Item> memory_phoenix_debt = registerBloodMemoryItem("memory_phoenix_debt",
            ManipulationInit.phoenix_debt);
    public static final DeferredHolder<Item, Item> memory_absolute_stillness = registerBloodMemoryItem("memory_absolute_stillness",
            ManipulationInit.absolute_stillness);
    public static final DeferredHolder<Item, Item> memory_rimebound_sentence = registerBloodMemoryItem("memory_rimebound_sentence",
            ManipulationInit.rimebound_sentence);
    public static final DeferredHolder<Item, Item> memory_lingering_blood_binding = registerBloodMemoryItem("memory_lingering_blood_binding", ManipulationInit.lingering_blood_binding);
    public static final DeferredHolder<Item, Item> memory_chain_blood_binding = registerBloodMemoryItem("memory_chain_blood_binding", ManipulationInit.chain_blood_binding);
    public static final DeferredHolder<Item, Item> memory_blood_lattice = registerBloodMemoryItem("memory_blood_lattice", ManipulationInit.blood_lattice);
    public static final DeferredHolder<Item, Item> memory_sanguine_marionette = registerBloodMemoryItem("memory_sanguine_marionette", ManipulationInit.sanguine_marionette);
    public static final DeferredHolder<Item, Item> memory_blood_needle_fan = registerBloodMemoryItem("memory_blood_needle_fan", ManipulationInit.blood_needle_fan);
    public static final DeferredHolder<Item, Item> memory_blood_needle_lance = registerBloodMemoryItem("memory_blood_needle_lance", ManipulationInit.blood_needle_lance);
    public static final DeferredHolder<Item, Item> memory_guided_blood_shot = registerBloodMemoryItem("memory_guided_blood_shot", ManipulationInit.guided_blood_shot);
    public static final DeferredHolder<Item, Item> memory_hematic_mortar = registerBloodMemoryItem("memory_hematic_mortar", ManipulationInit.hematic_mortar);
    public static final DeferredHolder<Item, Item> memory_sanguine_halo = registerBloodMemoryItem("memory_sanguine_halo", ManipulationInit.sanguine_halo);
    public static final DeferredHolder<Item, Item> memory_expansive_blood_cloud = registerBloodMemoryItem("memory_expansive_blood_cloud", ManipulationInit.expansive_blood_cloud);
    public static final DeferredHolder<Item, Item> memory_pursuing_blood_cloud = registerBloodMemoryItem("memory_pursuing_blood_cloud", ManipulationInit.pursuing_blood_cloud);
    public static final DeferredHolder<Item, Item> memory_sanguine_tempest = registerBloodMemoryItem("memory_sanguine_tempest", ManipulationInit.sanguine_tempest);
    public static final DeferredHolder<Item, Item> memory_soaring_updraft = registerBloodMemoryItem("memory_soaring_updraft", ManipulationInit.soaring_updraft);
    public static final DeferredHolder<Item, Item> memory_suspended_updraft = registerBloodMemoryItem("memory_suspended_updraft", ManipulationInit.suspended_updraft);
    public static final DeferredHolder<Item, Item> memory_expulsive_updraft = registerBloodMemoryItem("memory_expulsive_updraft", ManipulationInit.expulsive_updraft);
    public static final DeferredHolder<Item, Item> memory_canopy_mortis = registerBloodMemoryItem("memory_canopy_mortis", ManipulationInit.canopy_mortis);
    public static final DeferredHolder<Item, Item> memory_worked_lignum = registerBloodMemoryItem("memory_worked_lignum", ManipulationInit.worked_lignum);
    public static final DeferredHolder<Item, Item> memory_summon_avatar_arms = registerBloodMemoryItem("memory_summon_avatar_arms", ManipulationInit.summon_avatar_arms);
    public static final DeferredHolder<Item, Item> memory_summon_avatar_armor = registerBloodMemoryItem("memory_summon_avatar_armor", ManipulationInit.summon_avatar_armor);
    public static final DeferredHolder<Item, Item> memory_summon_avatar_legs = registerBloodMemoryItem("memory_summon_avatar_legs", ManipulationInit.summon_avatar_legs);
    public static final DeferredHolder<Item, Item> memory_summon_avatar_complete = registerBloodMemoryItem("memory_summon_avatar_complete", ManipulationInit.summon_avatar_complete);
    public static final DeferredHolder<Item, Item> memory_iron_choir = registerBloodMemoryItem("memory_iron_choir",
            ManipulationInit.iron_choir);
    public static final DeferredHolder<Item, Item> memory_funeral_bell = registerBloodMemoryItem("memory_funeral_bell",
            ManipulationInit.funeral_bell);
    public static final DeferredHolder<Item, Item> memory_carrion_communion = registerBloodMemoryItem("memory_carrion_communion",
            ManipulationInit.carrion_communion);
    public static final DeferredHolder<Item, Item> memory_penumbral_drift = registerBloodMemoryItem("memory_penumbral_drift",
            ManipulationInit.penumbral_drift);
    public static final DeferredHolder<Item, Item> memory_eclipse_well = registerBloodMemoryItem("memory_eclipse_well",
            ManipulationInit.eclipse_well);
    public static final DeferredHolder<Item, Item> memory_thread_ripper = registerBloodMemoryItem("memory_thread_ripper",
            ManipulationInit.thread_ripper);
    // Living
    public static final DeferredHolder<Item, Item> blood_absorption = SPECIALITEMS.register("blood_absorption",
            () -> new BloodAbsorptionItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> blood_projection = SPECIALITEMS.register("blood_projection",
            () -> new BloodProjectionItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> sporitic_thurible = SPECIALITEMS.register("sporitic_thurible",
            () -> new SporiticThuribleItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> sanguis_lancea = SPECIALITEMS.register("sanguis_lancea",
            () -> new SanguisLanceaItem(25f, 1, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> annettas_sanguis_lancea = SPECIALITEMS.register("annettas_sanguis_lancea",
            () -> new AnnettasSanguisLanceaItem(25f, 1, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> living_syringe = SPECIALITEMS.register("living_syringe",
            () -> new LivingSyringeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> living_staff = SPECIALITEMS.register("living_staff",
            () -> new LivingStaffItem(new Item.Properties().stacksTo(1)
                    .attributes(SwordItem.createAttributes(Tiers.IRON, 3.0F, -2.4F))));
    public static final DeferredHolder<Item, Item> living_blade = SPECIALITEMS.register("living_blade",
            () -> new LivingBladeItem(25f, 3, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> living_axe = SPECIALITEMS.register("living_axe",
            () -> new LivingAxeItem(25f, 1, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> living_spear = SPECIALITEMS.register("living_spear",
            () -> new LivingSpearItem(25f, 1, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    // The Whalesong Scrimshaw's weapon form (2026-12-10): no Temper of its own, flicked out under the Cradle's.
    public static final DeferredHolder<Item, Item> living_harpoon = SPECIALITEMS.register("living_harpoon",
            () -> new LivingHarpoonItem(25f, 2, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> living_baghnakh = SPECIALITEMS.register("living_baghnakh",
            () -> new LivingBaghnakhItem(25f, 1, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> living_crossbow = SPECIALITEMS.register("living_crossbow",
            () -> new LivingCrossbowItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> living_torch = SPECIALITEMS.register("living_torch",
            () -> new LivingTorchItem(25f, 1, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1).fireResistant()));
    public static final DeferredHolder<Item, Item> living_flail = SPECIALITEMS.register("living_flail",
            () -> new LivingFlailItem(25f, 2, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> living_sickle = SPECIALITEMS.register("living_sickle",
            () -> new LivingSickleItem(25f, 2, EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> blood_bolt = BASEITEMS.register("blood_bolt",
            () -> new BloodBoltItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> gore_wound_harpoon = BASEITEMS.register("gore_wound_harpoon",
            () -> new GoreWoundHarpoonItem(new Item.Properties()));
    // Blood Thrall  creature-based blood transport
    public static final DeferredHolder<Item, Item> blood_thrall_effigy = BASEITEMS.register("blood_thrall_effigy",
            () -> new BloodThrallItem(new Item.Properties().stacksTo(16)));
    // Morphlings
    public static final DeferredHolder<Item, Item> morphling_jar = SPECIALITEMS.register("morphling_jar",
            () -> new ItemMorphlingJar("morphling_jar", 6, Rarity.UNCOMMON));
    public static final DeferredHolder<Item, Item> morphling_polyp = BASEITEMS.register("morphling_polyp",
            () -> new ItemMorphlingPolyp(new Item.Properties()));
    // The eight Brined Court house strains; their table is MorphlingStrains.
    public static final DeferredHolder<Item, Item> morphling_sunburst = BASEITEMS.register("morphling_sunburst",
            () -> new SunburstMorphlingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> morphling_holdfast = BASEITEMS.register("morphling_holdfast",
            () -> new HoldfastMorphlingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> morphling_mermaids_purse = BASEITEMS.register("morphling_mermaids_purse",
            () -> new MermaidsPurseMorphlingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> morphling_dead_mans_rope = BASEITEMS.register("morphling_dead_mans_rope",
            () -> new DeadMansRopeMorphlingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> morphling_ink_cap = BASEITEMS.register("morphling_ink_cap",
            () -> new InkCapMorphlingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> morphling_hushbell = BASEITEMS.register("morphling_hushbell",
            () -> new HushbellMorphlingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> morphling_marrowplume = BASEITEMS.register("morphling_marrowplume",
            () -> new MarrowplumeMorphlingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> morphling_kinbud = BASEITEMS.register("morphling_kinbud",
            () -> new KinbudMorphlingItem(new Item.Properties().stacksTo(1)));
    /// Blood Gourds
    public static final DeferredHolder<Item, Item> dried_gourd = BASEITEMS.register("dried_gourd",
            () -> new BloodGourdItem(new Item.Properties().stacksTo(1), EnumBloodGourdTiers.DRIED));
    public static final DeferredHolder<Item, Item> blood_gourd_white = SPECIALITEMS.register("blood_gourd_white",
            () -> new BloodGourdItem(new Item.Properties().stacksTo(1), EnumBloodGourdTiers.SIMPLE));
    public static final DeferredHolder<Item, Item> blood_gourd_red = SPECIALITEMS.register("blood_gourd_red",
            () -> new BloodGourdItem(new Item.Properties().stacksTo(1), EnumBloodGourdTiers.CRIMSON));
    public static final DeferredHolder<Item, Item> blood_gourd_black = SPECIALITEMS.register("blood_gourd_black",
            () -> new BloodGourdItem(new Item.Properties().stacksTo(1), EnumBloodGourdTiers.ASHEN));
    public static final DeferredHolder<Item, Item> curved_horn = SPECIALITEMS.register("curved_horn",
            () -> new CurvedHornItem(EnumBloodGourdTiers.HORN));
    public static final DeferredHolder<Item, Item> hemorath_rib = SPECIALITEMS.register("hemorath_rib",
            () -> new HemorathRibItem(EnumBloodGourdTiers.RIB));
    // Flasks
    public static final DeferredHolder<Item, Item> blood_rock = BASEITEMS
            .register("blood_rock", () -> new BloodyFlaskItem(new Item.Properties(), 250));
    public static final DeferredHolder<Item, Item> bloody_flask = BASEITEMS.register("bloody_flask",
            () -> new BloodyFlaskItem(new Item.Properties(), 2500, true));
    /** Corpse wax, the middle wax tier: scraped from bog bodies, distilled from honeycomb with a Ruinous Enzyme. */
    public static final DeferredHolder<Item, Item> adipocere = BASEITEMS.register("adipocere",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> morphic_tonic = BASEITEMS.register("morphic_tonic",
            () -> new MorphicTonicItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> bloody_jug = BASEITEMS.register("bloody_jug",
            () -> new BloodyFlaskItem(new Item.Properties(), 5000, true));
    public static final DeferredHolder<Item, Item> hematic_microscope = BASEITEMS.register("hematic_microscope",
            () -> new HematicMicroscopeItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> bloody_vial = SPECIALITEMS.register("bloody_vial",
            () -> new BloodVialItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ahaematic_colloid = SPECIALITEMS.register("ahaematic_colloid",
         AhaematicColloidItem::new);
    public static final DeferredHolder<Item, Item> vial_rack = SPECIALITEMS.register("vial_rack",
            () -> new VialRackItem(new Item.Properties()));

    // Debug / Testing
    public static final DeferredHolder<Item, Item> structure_spawner = SPECIALITEMS.register("structure_spawner",
            () -> new StructureSpawnerItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> debug_showcase = SPECIALITEMS.register("debug_showcase",
            () -> new DebugShowcaseItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> structure_scanner = SPECIALITEMS.register("structure_scanner",
            () -> new StructureScannerItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).component(
                            DataComponentInit.STRUCTURE_SCANNER_TOOLTIP.get(),
                            new StructureScannerTooltipComponent(List.of(
                                    Component.translatable("message.hemomancy.item_init.right_click_two_corners_of_a").withStyle(ChatFormatting.GRAY),
                                    Component.translatable("message.hemomancy.item_init.to_export_it_as_recipe_json").withStyle(ChatFormatting.GRAY),
                                    Component.translatable("message.hemomancy.item_init.sneak_click_to_reset_stored_corner").withStyle(ChatFormatting.DARK_GRAY),
                                    Component.translatable("message.hemomancy.item_init.creative_mode_only").withStyle(ChatFormatting.RED))))));

    // Equipment
    // Artifacts
    public static final DeferredHolder<Item, Item> chitinite_arm_banner = SPECIALITEMS.register("chitinite_arm_banner",
            () -> new ItemArmBanner(new Item.Properties(), EnumModArmorTiers.CHITINITE.holder(),
                    Hemomancy.rloc("textures/entity/arm_banner/chitinite_arm_banner.png")));
    public static final DeferredHolder<Item, Item> marrow_crown = BASEITEMS.register("marrow_crown",
            () -> new MarrowCrownArmorItem(EnumModArmorTiers.MARROW_CROWN.holder(), ArmorItem.Type.HELMET)
    );
    public static final DeferredHolder<Item, Item> hemolymphopoda_headpiece = BASEITEMS.register("hemolymphopoda_headpiece",
            () -> new HemolymphopodaHeadpieceArmorItem(EnumModArmorTiers.CHITINITE.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> lantern_tick_helmet = BASEITEMS.register("lantern_tick_helmet",
            () -> new LanternTickHelmetArmorItem(EnumModArmorTiers.CHITINITE.holder(), ArmorItem.Type.HELMET));
    // Hematic
    public static final DeferredHolder<Item, Item> hematic_iron_helm = BASEITEMS.register("hematic_iron_helm",
            () -> new HematicIronArmorItem(EnumModArmorTiers.HEMATIC_IRON.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> hematic_iron_chestplate = BASEITEMS.register("hematic_iron_chestplate",
            () -> new HematicIronArmorItem(EnumModArmorTiers.HEMATIC_IRON.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> hematic_iron_leggings = BASEITEMS.register("hematic_iron_leggings",
            () -> new HematicIronArmorItem(EnumModArmorTiers.HEMATIC_IRON.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> hematic_iron_boots = BASEITEMS.register("hematic_iron_boots",
            () -> new HematicIronArmorItem(EnumModArmorTiers.HEMATIC_IRON.holder(), ArmorItem.Type.BOOTS));
    /** CN-10: the spurs the Armature sets into worn boots, so they grip a wall while the wearer clings. */
    public static final DeferredHolder<Item, Item> hematic_cleats = BASEITEMS.register("hematic_cleats",
            com.vincenthuto.hemomancy.common.item.harbinger.armor.HematicCleatsItem::new);

    public static final DeferredHolder<Item, Item> hematic_iron_sword = HANDHELDITEMS.register("hematic_iron_sword",
            () -> new SwordItem(EnumModToolTiers.HEMATIC_IRON, new Item.Properties()
                    .attributes(SwordItem.createAttributes(EnumModToolTiers.HEMATIC_IRON, 3.0F, -2.4F))));

    public static final DeferredHolder<Item, Item> hematic_iron_knapper = HANDHELDITEMS.register("hematic_iron_knapper",
            () -> new ItemKnapper(42f, 1, 0, EnumModToolTiers.HEMATIC_IRON, new Item.Properties()));

    // Barbed/Barbed
    public static final DeferredHolder<Item, Item> barbed_blade = SPECIALITEMS.register("barbed_blade",
            () -> new SwordItem(EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> barbed_shield = SPECIALITEMS.register("barbed_shield",
            () -> new BarbedShieldItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> barbed_helm = BASEITEMS.register("barbed_helm",
            () -> new BarbedArmorItem(EnumModArmorTiers.BARBED.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> barbed_chestplate = BASEITEMS.register("barbed_chestplate",
            () -> new BarbedArmorItem(EnumModArmorTiers.BARBED.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> barbed_leggings = BASEITEMS.register("barbed_leggings",
            () -> new BarbedArmorItem(EnumModArmorTiers.BARBED.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> barbed_boots = BASEITEMS.register("barbed_boots",
            () -> new BarbedArmorItem(EnumModArmorTiers.BARBED.holder(), ArmorItem.Type.BOOTS));
    // Chitinite
    public static final DeferredHolder<Item, Item> chitinite_mace = SPECIALITEMS.register("chitinite_mace",
            () -> new SwordItem(EnumModToolTiers.LIVING, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> chitinite_shield = SPECIALITEMS.register("chitinite_shield",
            () -> new ChitiniteShieldItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> chitinite_helm = BASEITEMS.register("chitinite_helm",
            () -> new ChitiniteArmorItem(EnumModArmorTiers.CHITINITE.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> chitinite_chestplate = BASEITEMS.register("chitinite_chestplate",
            () -> new ChitiniteArmorItem(EnumModArmorTiers.CHITINITE.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> chitinite_leggings = BASEITEMS.register("chitinite_leggings",
            () -> new ChitiniteArmorItem(EnumModArmorTiers.CHITINITE.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> chitinite_boots = BASEITEMS.register("chitinite_boots",
            () -> new ChitiniteArmorItem(EnumModArmorTiers.CHITINITE.holder(), ArmorItem.Type.BOOTS));
    // Prismatic
    public static final DeferredHolder<Item, Item> prismatic_helm = BASEITEMS.register("prismatic_helm",
            () -> new PrismaticArmorItem(EnumModArmorTiers.PRISMATIC.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> prismatic_chestplate = BASEITEMS.register("prismatic_chestplate",
            () -> new PrismaticArmorItem(EnumModArmorTiers.PRISMATIC.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> prismatic_leggings = BASEITEMS.register("prismatic_leggings",
            () -> new PrismaticArmorItem(EnumModArmorTiers.PRISMATIC.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> prismatic_boots = BASEITEMS.register("prismatic_boots",
            () -> new PrismaticArmorItem(EnumModArmorTiers.PRISMATIC.holder(), ArmorItem.Type.BOOTS));
    // Blood Lust
    // Masks
    public static final DeferredHolder<Item, Item> tengu_mask = BASEITEMS.register("tengu_mask",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> grinning_mask = BASEITEMS.register("grinning_mask",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> lodestone_faceplate = BASEITEMS.register("lodestone_faceplate",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> velorum_mask = BASEITEMS.register("velorum_mask",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> blood_lust_helm = BASEITEMS.register("blood_lust_helm",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET,
                    BloodLustArmorItem.MaskType.NONE));
    public static final DeferredHolder<Item, Item> blood_lust_helm_tengu = BASEITEMS.register("blood_lust_helm_tengu",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET,
                    BloodLustArmorItem.MaskType.TENGU));
    public static final DeferredHolder<Item, Item> blood_lust_helm_grinning = BASEITEMS.register("blood_lust_helm_grinning",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET,
                    BloodLustArmorItem.MaskType.GRINNING));
    public static final DeferredHolder<Item, Item> blood_lust_helm_lodestone = BASEITEMS.register("blood_lust_helm_lodestone",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET,
                    BloodLustArmorItem.MaskType.LODESTONE));
    public static final DeferredHolder<Item, Item> blood_lust_helm_velorum = BASEITEMS.register("blood_lust_helm_velorum",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET,
                    BloodLustArmorItem.MaskType.VELORUM));
    public static final DeferredHolder<Item, Item> blood_lust_chest = BASEITEMS.register("blood_lust_chest",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.CHESTPLATE,
                    BloodLustArmorItem.MaskType.NONE));
    public static final DeferredHolder<Item, Item> blood_lust_legs = BASEITEMS.register("blood_lust_legs",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.LEGGINGS,
                    BloodLustArmorItem.MaskType.NONE));
    public static final DeferredHolder<Item, Item> blood_lust_boots = BASEITEMS.register("blood_lust_boots",
            () -> new BloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.BOOTS,
                    BloodLustArmorItem.MaskType.NONE));
    public static final DeferredHolder<Item, Item> edacious_blood_lust_helm = BASEITEMS.register("edacious_blood_lust_helm",
            () -> new EdaciousBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> edacious_blood_lust_chest = BASEITEMS.register("edacious_blood_lust_chest",
            () -> new EdaciousBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> edacious_blood_lust_legs = BASEITEMS.register("edacious_blood_lust_legs",
            () -> new EdaciousBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> edacious_blood_lust_boots = BASEITEMS.register("edacious_blood_lust_boots",
            () -> new EdaciousBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.BOOTS));
    public static final DeferredHolder<Item, Item> sheolic_blood_lust_helm = BASEITEMS.register("sheolic_blood_lust_helm",
            () -> new SheolicBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> sheolic_blood_lust_chest = BASEITEMS.register("sheolic_blood_lust_chest",
            () -> new SheolicBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> sheolic_blood_lust_legs = BASEITEMS.register("sheolic_blood_lust_legs",
            () -> new SheolicBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> sheolic_blood_lust_boots = BASEITEMS.register("sheolic_blood_lust_boots",
            () -> new SheolicBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.BOOTS));
    public static final DeferredHolder<Item, Item> phantasmal_blood_lust_helm = BASEITEMS.register("phantasmal_blood_lust_helm",
            () -> new PhantasmalBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> phantasmal_blood_lust_chest = BASEITEMS.register("phantasmal_blood_lust_chest",
            () -> new PhantasmalBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> phantasmal_blood_lust_legs = BASEITEMS.register("phantasmal_blood_lust_legs",
            () -> new PhantasmalBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> phantasmal_blood_lust_boots = BASEITEMS.register("phantasmal_blood_lust_boots",
            () -> new PhantasmalBloodLustArmorItem(EnumModArmorTiers.BLOODLUST.holder(), ArmorItem.Type.BOOTS));
    // Silent Archon
    public static final DeferredHolder<Item, Item> silent_archon_helm = BASEITEMS.register("silent_archon_helm",
            () -> new SilentArchonArmorItem(EnumModArmorTiers.SILENT_ARCHON.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> silent_archon_chestplate = BASEITEMS.register("silent_archon_chestplate",
            () -> new SilentArchonArmorItem(EnumModArmorTiers.SILENT_ARCHON.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> silent_archon_leggings = BASEITEMS.register("silent_archon_leggings",
            () -> new SilentArchonArmorItem(EnumModArmorTiers.SILENT_ARCHON.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> silent_archon_boots = BASEITEMS.register("silent_archon_boots",
            () -> new SilentArchonArmorItem(EnumModArmorTiers.SILENT_ARCHON.holder(), ArmorItem.Type.BOOTS));
    // Harbinger one-offs
    public static final DeferredHolder<Item, Item> venous_strider_sabatons = BASEITEMS.register("venous_strider_sabatons",
            () -> new VenousStriderSabatonsItem(EnumModArmorTiers.VENOUS_STRIDER.holder(), ArmorItem.Type.BOOTS));
    public static final DeferredHolder<Item, Item> covenant_mantle = BASEITEMS.register("covenant_mantle",
            () -> new CovenantMantleArmorItem(EnumModArmorTiers.COVENANT_MANTLE.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> ringmaster_topper = BASEITEMS.register("ringmaster_topper",
            () -> new RingmasterTopperItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));

    // Scars
    public static final DeferredHolder<Item, Item> self_reflection_mirror = BASEITEMS.register("self_reflection_mirror",
            () -> new ItemSelfReflectionMirror(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> mind_spike = BASEITEMS.register("mind_spike",
            () -> new ItemMindSpike(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> runic_motif_paper = BASEITEMS.register("runic_motif_paper",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> scar_pattern = BASEITEMS.register("scar_pattern",
            () -> new ItemScarPattern(new Item.Properties()));
    // Functional Spores
    public static final DeferredHolder<Item, Item> rhizovitta_communis = BASEITEMS.register("rhizovitta_communis",
            () -> new RhizovittaCommunisItem(new Item.Properties().stacksTo(1), ScarInit.rhizovitta_communis));
    public static final DeferredHolder<Item, Item> talaromyces_minus = BASEITEMS.register("talaromyces_minus",
            () -> new TalaromycesMinusItem(new Item.Properties().stacksTo(1), ScarInit.talaromyces_minus));
    public static final DeferredHolder<Item, Item> noctifly_agaric = BASEITEMS.register("noctifly_agaric",
            () -> new NoctiflyAgaricItem(new Item.Properties().stacksTo(1), ScarInit.noctifly_agaric));
    public static final DeferredHolder<Item, Item> antiphonomyces_resonans = BASEITEMS.register("antiphonomyces_resonans",
            () -> new AntiphonomycesResonansItem(new Item.Properties().stacksTo(1), ScarInit.antiphonomyces_resonans));
    public static final DeferredHolder<Item, Item> putrivora_resolvens = BASEITEMS.register("putrivora_resolvens",
            () -> new PutrivoraResolvensItem(new Item.Properties().stacksTo(1), ScarInit.putrivora_resolvens));
    public static final DeferredHolder<Item, Item> oculiflora_reticularis = BASEITEMS.register("oculiflora_reticularis",
            () -> new OculifloraReticularisItem(new Item.Properties().stacksTo(1), ScarInit.oculiflora_reticularis));
    public static final DeferredHolder<Item, Item> cryostroma_perdurans = BASEITEMS.register("cryostroma_perdurans",
            () -> new CryostromaPerduransItem(new Item.Properties().stacksTo(1), ScarInit.cryostroma_perdurans));
    public static final DeferredHolder<Item, Item> saprovitta_vestigium = BASEITEMS.register("saprovitta_vestigium",
            () -> new SaprovittaVestigiumItem(new Item.Properties().stacksTo(1), ScarInit.saprovitta_vestigium));

    // ── Hyphal substrate — crafting ingredient for the Mycelial Crucible ──────
    public static final DeferredHolder<Item, Item> hyphal_substrate = BASEITEMS.register("hyphal_substrate",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    // ── Immature fungal scar — produced by Phase 1 of the Mycelial Crucible ──
    // A single item; temper, threshold, and target-scar identity are stored
    // as custom NBT data so each cultivation run carries its own metadata.
    public static final DeferredHolder<Item, Item> immature_fungal_scar = BASEITEMS.register("immature_fungal_scar",
            () -> new ItemImmatureFungalScar(new Item.Properties().stacksTo(1)));

    // Spores: each plants its fungal strain on its substrate (core-loop round two, P7), and is still a culture and a catalyst.
    public static final DeferredHolder<Item, Item> vivacious_spores = BASEITEMS.register("vivacious_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.VIVACIOUS).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));
    public static final DeferredHolder<Item, Item> fervent_spores = BASEITEMS.register("fervent_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.FERVENT).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));
    public static final DeferredHolder<Item, Item> neurotic_spores = BASEITEMS.register("neurotic_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.NEUROTIC).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));
    public static final DeferredHolder<Item, Item> incandescent_spores = BASEITEMS.register("incandescent_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.INCANDESCENT).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));
    public static final DeferredHolder<Item, Item> ruinous_spores = BASEITEMS.register("ruinous_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.RUINOUS).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));
    public static final DeferredHolder<Item, Item> frigid_spores = BASEITEMS.register("frigid_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.FRIGID).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));
    public static final DeferredHolder<Item, Item> ferric_spores = BASEITEMS.register("ferric_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.FERRIC).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));
    public static final DeferredHolder<Item, Item> umbral_spores = BASEITEMS.register("umbral_spores",
            () -> new ItemNameBlockItem(BlockInit.strain(FungalStrains.UMBRAL).get(), new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16)));

    // ── Regular Scars (8 tempers × 3 tiers = 24 scars) ──
    // Each scar has focused upsides and real downsides; magnitude escalates with tier.

    // ── ANIMUS — Vitality / Healing ──
    public static final DeferredHolder<Item, Item> scar_heart = registerScarItem("scar_heart", ScarInit.scar_heart);
    public static final DeferredHolder<Item, Item> scar_marrow = registerScarItem("scar_marrow", ScarInit.scar_marrow);
    public static final DeferredHolder<Item, Item> scar_phoenix = registerScarItem("scar_phoenix", ScarInit.scar_phoenix);
    public static final DeferredHolder<Item, Item> scar_pyre = registerScarItem("scar_pyre", ScarInit.scar_pyre);
    public static final DeferredHolder<Item, Item> scar_sol = registerScarItem("scar_sol", ScarInit.scar_sol);
    public static final DeferredHolder<Item, Item> scar_corona = registerScarItem("scar_corona", ScarInit.scar_corona);
    public static final DeferredHolder<Item, Item> scar_feral = registerScarItem("scar_feral", ScarInit.scar_feral);
    public static final DeferredHolder<Item, Item> scar_flux = registerScarItem("scar_flux", ScarInit.scar_flux);
    public static final DeferredHolder<Item, Item> scar_chimera = registerScarItem("scar_chimera", ScarInit.scar_chimera);
    public static final DeferredHolder<Item, Item> scar_halo = registerScarItem("scar_halo", ScarInit.scar_halo);
    public static final DeferredHolder<Item, Item> scar_veil = registerScarItem("scar_veil", ScarInit.scar_veil);
    public static final DeferredHolder<Item, Item> scar_transcendence = registerScarItem("scar_transcendence", ScarInit.scar_transcendence);
    public static final DeferredHolder<Item, Item> scar_blight = registerScarItem("scar_blight", ScarInit.scar_blight);
    public static final DeferredHolder<Item, Item> scar_wither = registerScarItem("scar_wither", ScarInit.scar_wither);
    public static final DeferredHolder<Item, Item> scar_oblivion = registerScarItem("scar_oblivion", ScarInit.scar_oblivion);
    public static final DeferredHolder<Item, Item> scar_rime = registerScarItem("scar_rime", ScarInit.scar_rime);
    public static final DeferredHolder<Item, Item> scar_glacier = registerScarItem("scar_glacier", ScarInit.scar_glacier);
    public static final DeferredHolder<Item, Item> scar_descendence = registerScarItem("scar_descendence", ScarInit.scar_descendence);
    public static final DeferredHolder<Item, Item> scar_thorn = registerScarItem("scar_thorn", ScarInit.scar_thorn);
    public static final DeferredHolder<Item, Item> scar_anvil = registerScarItem("scar_anvil", ScarInit.scar_anvil);
    public static final DeferredHolder<Item, Item> scar_crucible = registerScarItem("scar_crucible", ScarInit.scar_crucible);
    public static final DeferredHolder<Item, Item> scar_blood_honed = BASEITEMS.register("scar_blood_honed",
            () -> new BloodHonedScar(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> scar_shade = registerScarItem("scar_shade", ScarInit.scar_shade);
    public static final DeferredHolder<Item, Item> scar_moon = registerScarItem("scar_moon", ScarInit.scar_moon);
    public static final DeferredHolder<Item, Item> scar_eye = registerScarItem("scar_eye", ScarInit.scar_eye);

    // Charm / conduit-scale progression
    public static final DeferredHolder<Item, Item> sanguine_conduit = BASEITEMS.register("sanguine_conduit",
            () -> new ItemSanguineConduit(BlockInit.sanguine_conduit.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> charm_of_vascularium = BASEITEMS.register("charm_of_vascularium",
            () -> new VasculariumCharmItem(new Item.Properties(), EnumBloodTemper.ANIMUS, 0));
    // The Alchemist gives the first Gauge at D2 (CrasisGaugeGift); a lost one is built round a Crasis Lens.
    public static final DeferredHolder<Item, Item> crasis_lens = BASEITEMS.register("crasis_lens",
            () -> new CrasisLensItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> crasis_gauge = BASEITEMS.register("crasis_gauge",
            () -> new CrasisGaugeItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> mycophant_tendril = BASEITEMS.register("mycophant_tendril",
            () -> new MycophantTendrilItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    // Qliphoth Reagent
    public static final DeferredHolder<Item, Item> qliphoth_seed = BASEITEMS.register("qliphoth_seed",
            () -> new QliphothSeedItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> qliphoth_pome = BASEITEMS.register("qliphoth_pome",
            () -> new QliphothPomeItem(new Item.Properties().rarity(Rarity.UNCOMMON)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.8F).alwaysEdible().build())));
    public static final DeferredHolder<Item, Item> monolith_fragment = BASEITEMS.register("monolith_fragment",
            () -> new MonolithFragmentItem(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final DeferredHolder<Item, Item> monolith_imbued_cloth = BASEITEMS.register("monolith_imbued_cloth",
            () -> new MonolithImbuedClothItem(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final DeferredHolder<Item, Item> memory_of_vesper = BASEITEMS.register("memory_of_vesper",
            () -> new MemoryOfVesperItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    public static final DeferredHolder<Item, Item> orb_of_perspective = BASEITEMS.register("orb_of_perspective",
            () -> new OrbOfPerspectiveItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    public static final DeferredHolder<Item, Item> fungal_spine = BASEITEMS.register("fungal_spine",
            () -> new FungalSpineItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> fruiting_lure = BASEITEMS.register("fruiting_lure",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    //Armature upgrades
    public static final DeferredHolder<Item, Item> vicars_consecration_kit = BASEITEMS.register("vicars_consecration_kit",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> monolithic_cornerstone = BASEITEMS.register("monolithic_cornerstone",
            () -> new MonolithicCornerstoneItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    //Alembic Upgrade kits
    public static final DeferredHolder<Item, Item> hematic_condenser_kit = BASEITEMS.register("hematic_condenser_kit",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> sanguine_athanor_kit = BASEITEMS.register("sanguine_athanor_kit",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    //Resonant Forge upgrade kit
    public static final DeferredHolder<Item, Item> centrifugal_governor_kit = BASEITEMS.register("centrifugal_governor_kit",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> fractionating_rotor_kit = BASEITEMS.register("fractionating_rotor_kit",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> precision_governor_kit = BASEITEMS.register("precision_governor_kit",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> master_cam_kit = BASEITEMS.register("master_cam_kit",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    //Enzymatic Scriptorium upgrade items
    public static final DeferredHolder<Item, Item> rubricators_quill = BASEITEMS.register("rubricators_quill",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> palimpsest_burin = BASEITEMS.register("palimpsest_burin",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    //Somatic Loom upgrade items
    public static final DeferredHolder<Item, Item> ganglionic_harness = BASEITEMS.register("ganglionic_harness",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> cortical_crown = BASEITEMS.register("cortical_crown",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    //Sanguine Condenser upgrade items
    public static final DeferredHolder<Item, Item> clotting_lattice = BASEITEMS.register("clotting_lattice",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> druse_heart = BASEITEMS.register("druse_heart",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Unstained Our Lady of Still Waters materials
    public static final DeferredHolder<Item, Item> hemolytic_solution = BASEITEMS.register("hemolytic_solution",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> hemolytic_plating = BASEITEMS.register("hemolytic_plating",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> consecrated_copper_ingot = BASEITEMS.register("consecrated_copper_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> pale_humor_flask = BASEITEMS.register("pale_humor_flask",
            () -> new PaleHumorFlaskItem(new Item.Properties(), 500));
    public static final DeferredHolder<Item, Item> hemolytic_vial = BASEITEMS.register("hemolytic_vial",
            () -> new HemolyticVialItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> draught_of_still_waters = BASEITEMS.register("draught_of_still_waters",
            () -> new DraughtOfStillWatersItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> draught_of_still_mercy = BASEITEMS.register("draught_of_still_mercy",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> pallid_infusion = BASEITEMS.register("pallid_infusion",
            () -> new PallidInfusionItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> lethean_dew = BASEITEMS.register("lethean_dew",
            () -> new LetheanDewItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> lethean_brew = BASEITEMS.register("lethean_brew",
            () -> new LetheanBrewItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> tears_of_silthmere = BASEITEMS.register("tears_of_silthmere",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> lethean_poppy_wreath = BASEITEMS.register("lethean_poppy_wreath",
            () -> new BlockItem(BlockInit.lethean_poppy_wreath.get(), new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> silver_chalice = BASEITEMS.register("silver_chalice",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> pallid_icon = BASEITEMS.register("pallid_icon",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> pale_silver_ingot = BASEITEMS.register("pale_silver_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> pale_distillate = BASEITEMS.register("pale_distillate",
            () -> new Item(new Item.Properties().stacksTo(16)));

    // Unstained
    public static final DeferredHolder<Item, Item> unstained_helm = BASEITEMS.register("unstained_helm",
            () -> new UnstainedArmorItem(EnumModArmorTiers.UNSTAINED.holder(), ArmorItem.Type.HELMET));
    public static final DeferredHolder<Item, Item> unstained_chestplate = BASEITEMS.register("unstained_chestplate",
            () -> new UnstainedArmorItem(EnumModArmorTiers.UNSTAINED.holder(), ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> unstained_leggings = BASEITEMS.register("unstained_leggings",
            () -> new UnstainedArmorItem(EnumModArmorTiers.UNSTAINED.holder(), ArmorItem.Type.LEGGINGS));
    public static final DeferredHolder<Item, Item> unstained_boots = BASEITEMS.register("unstained_boots",
            () -> new UnstainedArmorItem(EnumModArmorTiers.UNSTAINED.holder(), ArmorItem.Type.BOOTS));
    public static final DeferredHolder<Item, Item> vestment_of_the_final_molt = BASEITEMS.register(
            "vestment_of_the_final_molt",
            () -> new VestmentOfTheFinalMoltArmorItem(EnumModArmorTiers.UNSTAINED.holder(),
                    ArmorItem.Type.CHESTPLATE));
    public static final DeferredHolder<Item, Item> unstained_warhammer = HANDHELDITEMS.register("unstained_warhammer",
            () -> new UnstainedWarhammerItem(8f, -3.4f, EnumModToolTiers.UNSTAINED,
                    new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> unstained_shield = HANDHELDITEMS.register("unstained_shield",
            () -> new UnstainedShieldItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> absolution_dagger = HANDHELDITEMS.register("absolution_dagger",
            () -> new AbsolutionDaggerItem(EnumModToolTiers.UNSTAINED, -4, -1.8f,
                    new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> annettas_absolution_dagger = HANDHELDITEMS.register("annettas_absolution_dagger",
            () -> new AbsolutionDaggerItem(EnumModToolTiers.UNSTAINED, -4, -1.8f,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> silthmere_glaive = HANDHELDITEMS.register("silthmere_glaive",
            () -> new SilthmereGlaiveItem(4, -2.8f, EnumModToolTiers.UNSTAINED,
                    new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> peoples_steeple = HANDHELDITEMS.register("peoples_steeple",
            () -> new com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> pale_silver_bell = HANDHELDITEMS.register("pale_silver_bell",
            () -> new PaleSilverBellItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> lethean_chalice = SPECIALITEMS.register("lethean_chalice",
            () -> new LetheanChaliceItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    // Spawn Eggs
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_myelin_borer = SPAWNEGGS.register("spawn_egg_myelin_borer",
            () -> new DeferredSpawnEggItem(EntityInit.myelin_borer, 0xD8D5C4, 0xC9A227, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_mortarbound = SPAWNEGGS.register("spawn_egg_mortarbound",
            () -> new DeferredSpawnEggItem(EntityInit.mortarbound, 0x18282C, 0xD8D5C4, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_naeglerophaeon = SPAWNEGGS.register("spawn_egg_naeglerophaeon",
            () -> new DeferredSpawnEggItem(EntityInit.naeglerophaeon, 0x2A152C, 0xFFE84A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_leech = SPAWNEGGS.register("spawn_egg_leech",
            () -> new DeferredSpawnEggItem(EntityInit.leech, 7761777, 4206080, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_bog_revenant = SPAWNEGGS.register("spawn_egg_bog_revenant",
            () -> new DeferredSpawnEggItem(EntityInit.bog_revenant, 0x314032, 0xC4B48A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_fargone = SPAWNEGGS.register("spawn_egg_fargone",
            () -> new DeferredSpawnEggItem(EntityInit.fargone, 7352833, 7958646, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_thirster = SPAWNEGGS.register("spawn_egg_thirster",
            () -> new DeferredSpawnEggItem(EntityInit.thirster, 3093151, 9515521, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_fungling = SPAWNEGGS.register("spawn_egg_fungling",
            () -> new DeferredSpawnEggItem(EntityInit.fungling, 7798794, 15711418, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_erythromycelium_eruptus = SPAWNEGGS.register("spawn_egg_erythromycelium_eruptus",
            () -> new DeferredSpawnEggItem(EntityInit.erythromycelium_eruptus, 7798794, 12235264, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_chitinite = SPAWNEGGS.register(
            "spawn_egg_chitinite",
            () -> new DeferredSpawnEggItem(EntityInit.chitinite, 3617335, 8553354, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_fervent_chitinite = SPAWNEGGS.register(
            "spawn_egg_fervent_chitinite",
            () -> new DeferredSpawnEggItem(EntityInit.fervent_chitinite, 3617335, 12124160, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_chthonian = SPAWNEGGS.register(
            "spawn_egg_chthonian",
            () -> new DeferredSpawnEggItem(EntityInit.chthonian, 7488841, 2170666, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_chthonian_queen = SPAWNEGGS.register(
            "spawn_egg_chthonian_queen",
            () -> new DeferredSpawnEggItem(EntityInit.chthonian_queen, 7488841, 12235264, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_lump_of_thought = SPAWNEGGS.register(
            "spawn_egg_lump_of_thought",
            () -> new DeferredSpawnEggItem(EntityInit.lump_of_thought, 6094848, 11315361, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_abhorrent_thought = SPAWNEGGS.register(
            "spawn_egg_abhorrent_thought",
            () -> new DeferredSpawnEggItem(EntityInit.abhorrent_thought, 12124160, 4259840, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_barbed_urchin = SPAWNEGGS.register(
            "spawn_egg_barbed_urchin",
            () -> new DeferredSpawnEggItem(EntityInit.barbed_urchin, 12124160, 4259840, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_chiton = SPAWNEGGS.register(
            "spawn_egg_chiton", () -> new DeferredSpawnEggItem(EntityInit.chiton, 0x424F47, 0x9B5149, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_pyrosome = SPAWNEGGS.register(
            "spawn_egg_pyrosome", () -> new DeferredSpawnEggItem(EntityInit.pyrosome, 0x467F86, 0xE593B2, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_pelagic_herring = SPAWNEGGS.register(
            "spawn_egg_pelagic_herring", () -> new DeferredSpawnEggItem(EntityInit.pelagic_herring, 0x68828A, 0xE4CFB8, new Item.Properties()));

    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_ice_fish = SPAWNEGGS.register(
            "spawn_egg_ice_fish", () -> new DeferredSpawnEggItem(EntityInit.ice_fish, 0xCBDDDE, 0x5B8093, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_siphonophore = SPAWNEGGS.register(
            "spawn_egg_siphonophore", () -> new DeferredSpawnEggItem(EntityInit.siphonophore, 0x663E70, 0xE9AAB7, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_bloody_belly_comb_jelly = SPAWNEGGS.register(
            "spawn_egg_bloody_belly_comb_jelly", () -> new DeferredSpawnEggItem(EntityInit.bloody_belly_comb_jelly, 0x37294C, 0xB62E4C, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_hagfish = SPAWNEGGS.register(
            "spawn_egg_hagfish", () -> new DeferredSpawnEggItem(EntityInit.hagfish, 0x5F4654, 0xC69B9E, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_vampire_squid = SPAWNEGGS.register(
            "spawn_egg_vampire_squid", () -> new DeferredSpawnEggItem(EntityInit.vampire_squid, 0x481829, 0xE88E36, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_chalybeate_snail = SPAWNEGGS.register(
            "spawn_egg_chalybeate_snail",
            () -> new DeferredSpawnEggItem(EntityInit.chalybeate_snail, 0x2C3032, 0xB35348, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_morphling_polyp = SPAWNEGGS.register(
            "spawn_egg_morphling_polyp",
            () -> new DeferredSpawnEggItem(EntityInit.morphling_polyp, 6881280, 0, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_blood_drunk_puppeteer = SPAWNEGGS.register(
            "spawn_egg_blood_drunk_puppeteer",
            () -> new DeferredSpawnEggItem(EntityInit.blood_drunk_puppeteer, 12124160, 12152064, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_will = SPAWNEGGS.register(
            "spawn_egg_will",
            () -> new DeferredSpawnEggItem(EntityInit.will, 0x241327, 0xB65C84, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_enthralled_doll = SPAWNEGGS.register(
            "spawn_egg_enthralled_doll",
            () -> new DeferredSpawnEggItem(EntityInit.enthralled_doll, 12124160, 12564912, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_veinwing_vulture = SPAWNEGGS.register(
            "spawn_egg_veinwing_vulture",
            () -> new DeferredSpawnEggItem(EntityInit.veinwing_vulture, 0x5A0B1B, 0xC04050, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_marrow_spitter = SPAWNEGGS.register(
            "spawn_egg_marrow_spitter",
            () -> new DeferredSpawnEggItem(EntityInit.marrow_spitter, 0xE7D6C3, 0x8A1020, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_gorebound_hulk = SPAWNEGGS.register(
            "spawn_egg_gorebound_hulk",
            () -> new DeferredSpawnEggItem(EntityInit.gorebound_hulk, 0x3A0508, 0xAA1A22, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_mnemonist_puppet = SPAWNEGGS.register(
            "spawn_egg_mnemonist_puppet",
            () -> new DeferredSpawnEggItem(EntityInit.mnemonist_puppet, 0x2B2028, 0xA64C5C, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_scarlet_mummer = SPAWNEGGS.register(
            "spawn_egg_scarlet_mummer",
            () -> new DeferredSpawnEggItem(EntityInit.scarlet_mummer, 0x550916, 0xE9B51D, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_phlegethosoma = SPAWNEGGS.register("spawn_egg_phlegethosoma", () -> new DeferredSpawnEggItem(EntityInit.phlegethosoma, 0x21090E, 0xAC3026, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_excoriated = SPAWNEGGS.register(
            "spawn_egg_excoriated", () -> new DeferredSpawnEggItem(EntityInit.excoriated, 0x2D060A, 0xC4A180, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_phlegethontic_bombardier = SPAWNEGGS.register(
            "spawn_egg_phlegethontic_bombardier",
            () -> new DeferredSpawnEggItem(EntityInit.phlegethontic_bombardier, 0x20191A, 0x8D1824, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_sanguine_hound = SPAWNEGGS.register(
            "spawn_egg_sanguine_hound",
            () -> new DeferredSpawnEggItem(EntityInit.sanguine_hound, 0x5A0712, 0xD74A50, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_hemolymphopoda = SPAWNEGGS.register(
            "spawn_egg_hemolymphopoda",
            () -> new DeferredSpawnEggItem(EntityInit.hemolymphopoda, 6579558, 4875998, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_lantern_tick = SPAWNEGGS.register(
            "spawn_egg_lantern_tick",
            () -> new DeferredSpawnEggItem(EntityInit.lantern_tick, 0x261315, 0xE1F58A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_hematic_burrower = SPAWNEGGS.register(
            "spawn_egg_hematic_burrower",
            () -> new DeferredSpawnEggItem(EntityInit.hematic_burrower, 0x3A2520, 0x8A1020, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_desiccant = SPAWNEGGS.register(
            "spawn_egg_desiccant",
            () -> new DeferredSpawnEggItem(EntityInit.desiccant, 0xC2A66E, 0x8B1A1A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_hollowhind = SPAWNEGGS.register(
            "spawn_egg_hollowhind",
            () -> new DeferredSpawnEggItem(EntityInit.hollowhind, 0xC8BBA9, 0x6E1E2A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_sanguine_ram = SPAWNEGGS.register(
            "spawn_egg_sanguine_ram",
            () -> new DeferredSpawnEggItem(EntityInit.sanguine_ram, 0x542634, 0xC79E87, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_verdigris_moth = SPAWNEGGS.register(
            "spawn_egg_verdigris_moth",
            () -> new DeferredSpawnEggItem(EntityInit.verdigris_moth, 0xBEE8A8, 0xB04475, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_choir_keeper = SPAWNEGGS.register(
            "spawn_egg_choir_keeper",
            () -> new DeferredSpawnEggItem(EntityInit.choir_keeper, 0x252333, 0x55C29A, new Item.Properties()));

    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_osteophage = SPAWNEGGS.register(
            "spawn_egg_osteophage", () -> new DeferredSpawnEggItem(EntityInit.osteophage,
                    0xD2C7AE, 0x343133, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_peacock_spider = SPAWNEGGS.register(
            "spawn_egg_peacock_spider",
            () -> new DeferredSpawnEggItem(EntityInit.peacock_spider, 0x17212B, 0x28B9C7, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_vampire_bat = SPAWNEGGS.register(
            "spawn_egg_vampire_bat",
            () -> new DeferredSpawnEggItem(EntityInit.vampire_bat, 0x21151B, 0x8F182B, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_luminal_cicada = SPAWNEGGS.register(
            "spawn_egg_luminal_cicada",
            () -> new DeferredSpawnEggItem(EntityInit.luminal_cicada, 0x312B24, 0xFFF49A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_venom_rib_centipede = SPAWNEGGS.register(
            "spawn_egg_venom_rib_centipede",
            () -> new DeferredSpawnEggItem(EntityInit.venom_rib_centipede, 0x2A1412, 0x8E1F2B,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_scarlet_serpent = SPAWNEGGS.register(
            "spawn_egg_scarlet_serpent",
            () -> new DeferredSpawnEggItem(EntityInit.scarlet_serpent, 0x090506, 0x8B0000, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_hemojelly = SPAWNEGGS.register(
            "spawn_egg_hemojelly",
            () -> new DeferredSpawnEggItem(EntityInit.hemojelly, 0xFF6B8A, 0xCC2244, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_blood_lantern_jelly = SPAWNEGGS.register(
            "spawn_egg_blood_lantern_jelly",
            () -> new DeferredSpawnEggItem(EntityInit.blood_lantern_jelly, 0x8B1E4D, 0xFF8AB0, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_mnemonic_whale = SPAWNEGGS.register(
            "spawn_egg_mnemonic_whale",
            () -> new DeferredSpawnEggItem(EntityInit.mnemonic_whale, 0x5A3145, 0xC26F8D, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_brined_votary = SPAWNEGGS.register(
            "spawn_egg_brined_votary",
            () -> new DeferredSpawnEggItem(EntityInit.brined_votary, 0x2B3F45, 0x8A1F2C, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_prism_cuttle = SPAWNEGGS.register(
            "spawn_egg_prism_cuttle",
            () -> new DeferredSpawnEggItem(EntityInit.prism_cuttle, 0x254C7B, 0xF05AE8, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_voyager = SPAWNEGGS.register(
            "spawn_egg_harbinger_voyager",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_voyager, 0x4A1F27, 0xC29A68, new Item.Properties()));

    /** One spawn egg per built Court role, coloured by its house. */
    public static final java.util.Map<com.vincenthuto.hemomancy.common.entity.npc.court.CourtRole, DeferredHolder<Item, DeferredSpawnEggItem>> court_member_eggs =
            courtMemberEggs();

    private static java.util.Map<com.vincenthuto.hemomancy.common.entity.npc.court.CourtRole, DeferredHolder<Item, DeferredSpawnEggItem>> courtMemberEggs() {
        var eggs = new java.util.EnumMap<com.vincenthuto.hemomancy.common.entity.npc.court.CourtRole, DeferredHolder<Item, DeferredSpawnEggItem>>(
                com.vincenthuto.hemomancy.common.entity.npc.court.CourtRole.class);
        EntityInit.court_members.forEach((role, type) -> {
            // The house's colours: linen and saffron, kelp cloth and coralline pink, cobalt and purse crimson, indigo
            // and rope violet, ink and bone, frost grey and slate, bone and marrow red, basalt and amber.
            int[] colours = switch (role.house()) {
                case KINDLING -> new int[] {0x2E2628, 0xD6842C};
                case HOLDING_STONE -> new int[] {0x7C725C, 0xB86870};
                case SHARED_WAKE -> new int[] {0x2846AA, 0x961C28};
                case WOVEN_CURRENT -> new int[] {0x423C68, 0x9C88FF};
                case VEILED_FOLD -> new int[] {0x16141A, 0xE0D8C8};
                case STILL_BELL -> new int[] {0x96A2B0, 0x58647A};
                case LAST_MARROW -> new int[] {0xE8DEC8, 0xD8343C};
                default -> new int[] {0xDECEA8, 0xD68E2E};
            };
            eggs.put(role, SPAWNEGGS.register("spawn_egg_" + role.entityId(),
                    () -> new DeferredSpawnEggItem(type, colours[0], colours[1], new Item.Properties())));
        });
        return java.util.Collections.unmodifiableMap(eggs);
    }
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_artificer = SPAWNEGGS.register(
            "spawn_egg_harbinger_artificer",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_artificer, 0x4A1218, 0xC74832,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_hermit = SPAWNEGGS.register(
            "spawn_egg_harbinger_hermit",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_hermit, 0x3A2E2A, 0x8C7355,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_alchemist = SPAWNEGGS.register(
            "spawn_egg_harbinger_alchemist",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_alchemist, 0x2F2A3A, 0xA0342C,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_cicatrix_anchorite = SPAWNEGGS.register(
            "spawn_egg_harbinger_cicatrix_anchorite",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_cicatrix_anchorite, 0x4A1C22, 0xD4C4A6,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_mnemonist = SPAWNEGGS.register(
            "spawn_egg_harbinger_mnemonist",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_mnemonist, 0x1E2230, 0xB03A44,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_vicar = SPAWNEGGS.register(
            "spawn_egg_harbinger_vicar",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_vicar, 0x1A1014, 0x9C1622,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_unstained_acolyte = SPAWNEGGS.register(
            "spawn_egg_unstained_acolyte",
            () -> new DeferredSpawnEggItem(EntityInit.unstained_acolyte, 0xE6E0D0, 0x6F8FA8,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_unstained_guardian = SPAWNEGGS.register(
            "spawn_egg_unstained_guardian",
            () -> new DeferredSpawnEggItem(EntityInit.unstained_guardian, 0xC9CED2, 0x4F7F86,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_unstained_scout = SPAWNEGGS.register(
            "spawn_egg_unstained_scout",
            () -> new DeferredSpawnEggItem(EntityInit.unstained_scout, 0xB8BDB0, 0x5E7A6C,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_unstained_zealot = SPAWNEGGS.register(
            "spawn_egg_unstained_zealot",
            () -> new DeferredSpawnEggItem(EntityInit.unstained_zealot, 0xECE7DB, 0x3E7A6C,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_ringmaster = SPAWNEGGS.register(
            "spawn_egg_circus_ringmaster",
            () -> new DeferredSpawnEggItem(EntityInit.circus_ringmaster, 0x180C10, 0xC0182A,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_fire_eater = SPAWNEGGS.register(
            "spawn_egg_circus_fire_eater",
            () -> new DeferredSpawnEggItem(EntityInit.circus_fire_eater, 0x3A1410, 0xF0802A,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_stilt_walker = SPAWNEGGS.register(
            "spawn_egg_circus_stilt_walker",
            () -> new DeferredSpawnEggItem(EntityInit.circus_stilt_walker, 0x2A1C2E, 0xC8B890,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_acrobat = SPAWNEGGS.register(
            "spawn_egg_circus_acrobat",
            () -> new DeferredSpawnEggItem(EntityInit.circus_acrobat, 0x7A1424, 0xE6D8BC,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_knife_thrower = SPAWNEGGS.register(
            "spawn_egg_circus_knife_thrower",
            () -> new DeferredSpawnEggItem(EntityInit.circus_knife_thrower, 0x262428, 0xB8BCC4,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_strongman = SPAWNEGGS.register(
            "spawn_egg_circus_strongman",
            () -> new DeferredSpawnEggItem(EntityInit.circus_strongman, 0x5A2A1C, 0xD4A878,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_beast_tamer = SPAWNEGGS.register(
            "spawn_egg_circus_beast_tamer",
            () -> new DeferredSpawnEggItem(EntityInit.circus_beast_tamer, 0x3E3018, 0xB08838,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_threadkeeper = SPAWNEGGS.register(
            "spawn_egg_circus_threadkeeper",
            () -> new DeferredSpawnEggItem(EntityInit.circus_threadkeeper, 0x201A2C, 0xC8304A,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_circus_understudy = SPAWNEGGS.register(
            "spawn_egg_circus_understudy",
            () -> new DeferredSpawnEggItem(EntityInit.circus_understudy, 0x4A4450, 0xA89CAC,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_harbinger_votary_wayfarer = SPAWNEGGS.register(
            "spawn_egg_harbinger_votary_wayfarer",
            () -> new DeferredSpawnEggItem(EntityInit.harbinger_votary_wayfarer, 0x63232A, 0x7C8B88,
                    new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_venous_strider = SPAWNEGGS.register(
            "spawn_egg_venous_strider",
            () -> new DeferredSpawnEggItem(EntityInit.venous_strider, 0xF5DEB3, 0x8B4513, new Item.Properties()));
    // Cream body with blood-red spots
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_tooth_pecks = SPAWNEGGS.register(
            "spawn_egg_tooth_pecks",
            () -> new DeferredSpawnEggItem(EntityInit.tooth_pecks, 0xF0EAD6, 0x8B0000, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_bat = SPAWNEGGS.register(
            "spawn_egg_facsimile_bat",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_bat, 0x5A4650, 0x9E7A88, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_enderman = SPAWNEGGS.register(
            "spawn_egg_facsimile_enderman",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_enderman, 0x1E1418, 0x8E3A5A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_blaze = SPAWNEGGS.register(
            "spawn_egg_facsimile_blaze",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_blaze, 0xC9A85E, 0x9E3040, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_golem = SPAWNEGGS.register(
            "spawn_egg_facsimile_golem",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_golem, 0xB8A89A, 0x7A3A48, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_horse = SPAWNEGGS.register(
            "spawn_egg_facsimile_horse",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_horse, 0x9A7A6A, 0xC8B49A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_donkey = SPAWNEGGS.register(
            "spawn_egg_facsimile_donkey",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_donkey, 0x7A6A62, 0xB89A8A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_wolf = SPAWNEGGS.register(
            "spawn_egg_facsimile_wolf",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_wolf, 0xC8BAB4, 0x9E5A6A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_facsimile_spider = SPAWNEGGS.register(
            "spawn_egg_facsimile_spider",
            () -> new DeferredSpawnEggItem(EntityInit.facsimile_spider, 0x3A2A2E, 0xA03A4A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_antibody = SPAWNEGGS.register(
            "spawn_egg_antibody",
            () -> new DeferredSpawnEggItem(EntityInit.antibody, 0xECE2D6, 0x96203A, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> spawn_egg_hunter_fungus = SPAWNEGGS.register(
            "spawn_egg_hunter_fungus",
            () -> new DeferredSpawnEggItem(EntityInit.hunter_fungus, 0x8C2A34, 0xD8C8B8, new Item.Properties()));

    public static Stream<DeferredHolder<Item, ? extends Item>> getAllItemEntriesAsStream() {

        return Stream
                .<Collection<? extends DeferredHolder<Item, ? extends Item>>>of(BASEITEMS.getEntries(),
                        SPECIALITEMS.getEntries(), HANDHELDITEMS.getEntries(), SPAWNEGGS.getEntries())
                .flatMap(Collection::stream);
    }

}
