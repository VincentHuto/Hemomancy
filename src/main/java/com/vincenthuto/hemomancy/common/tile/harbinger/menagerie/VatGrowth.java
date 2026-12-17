package com.vincenthuto.hemomancy.common.tile.harbinger.menagerie;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.menagerie.WildParasite;
import com.vincenthuto.hemomancy.common.entity.mob.arthropod.LanternTickEntity;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodSampleData;
import com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData;
import com.vincenthuto.hemomancy.common.mission.alchemist.BloodResearch;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

final class VatGrowth {
    static final TagKey<EntityType<?>> CULTIVATABLE = TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc("vat_cultivatable"));
    private final CompoundTag specimen;
    private final float health;
    private final boolean brood;
    private int fedSeconds;

    private VatGrowth(CompoundTag specimen, float health, boolean brood, int fedSeconds) {
        this.specimen = specimen;
        this.health = health;
        this.brood = brood;
        this.fedSeconds = fedSeconds;
    }

    CompoundTag specimen() {
        return specimen.copy();
    }

    int progress() {
        return fedSeconds * 1000 / VatGrowthRules.seconds(brood);
    }

    double feedPerSecond() {
        return VatGrowthRules.cost(health, brood) / VatGrowthRules.seconds(brood);
    }

    static boolean seed(ServerLevel level, SpecimenVatBlockEntity vat, ServerPlayer player,
                        ItemStack vial, InteractionHand hand) {
        if (!eligible(vat, player)) return false;
        EntityType<?> source = BloodSampleData.entityType(vial);
        if (source == null || !source.is(CULTIVATABLE) || !BloodSampleData.cultivationSource(vial)) {
            return refuse(player, "seed_source");
        }
        if (!BloodResearch.knows(player, EntityType.getKey(source))) return refuse(player, "seed_unread");
        if (source == EntityInit.flea.get() || source == EntityInit.leech.get()
                || source == EntityInit.ordinary_tick.get() || source == EntityInit.riding_flea.get()
                || source == EntityInit.riding_leech.get()) return refuse(player, "parasite_jar_required");
        if (!start(level, vat, player, source)) return false;
        if (!player.getAbilities().instabuild) {
            ItemStack empty = BloodSampleData.emptyVessel(vial);
            vial.shrink(1);
            if (vial.isEmpty()) player.setItemInHand(hand, empty);
            else if (!player.addItem(empty)) player.drop(empty, false);
        }
        return true;
    }

    static boolean startParasite(ServerLevel level, SpecimenVatBlockEntity vat, ServerPlayer player, ItemStack jar) {
        if (!eligible(vat, player)) return false;
        WildParasite kind = SpecimenJarData.parasite(jar);
        if (kind == null) return false;
        EntityType<?> type = kind.grownType();
        if (type == null) return refuse(player, "parasite_needs_roost");
        if (!start(level, vat, player, type)) return false;
        SpecimenJarData.setParasite(jar, null);
        return true;
    }

    private static boolean start(ServerLevel level, SpecimenVatBlockEntity vat, ServerPlayer player, EntityType<?> type) {
        if (!(type.create(level) instanceof Mob specimen)) return refuse(player, "seed_source");
        try {
            if (!vat.fits(specimen)) return refuse(player, "seed_fit");
            HemoCapabilityAccess.markVatGrown(specimen);
            claimMount(vat, player, specimen);
            CompoundTag saved = SpecimenJarData.captureEntity(specimen);
            if (saved.isEmpty()) return refuse(player, "seed_source");
            vat.beginGrowth(new VatGrowth(saved, specimen.getMaxHealth(), false, 0), player);
            HarbingerAdvancementGranter.grantIfNotDone(player, HarbingerAdvancementGranter.ADV_IN_GLASS);
            return true;
        } finally {
            specimen.discard();
        }
    }

    static boolean brood(ServerLevel level, SpecimenVatBlockEntity vat, ServerPlayer player, SpecimenVatBlockEntity.NurseryParents selected) {
        if (!eligible(vat, player)) return false;
        Pair pair = pairs(level, vat, player).stream().filter(entry -> entry.positions().equals(selected)).findFirst().orElse(null);
        if (pair == null) return refuse(player, "nursery_needs_parents");
        var first = pair.first();
        var second = pair.second();
        var type = first.kept().type();
        if (!(type.create(level) instanceof Mob specimen)) return false;
        try {
            if (!vat.fits(specimen)) return refuse(player, "seed_fit");
            var inherited = BroodRules.inherits(first.kept().inheritedSchool(), second.kept().inheritedSchool(),
                    level.random.nextDouble());
            if (inherited != null) HemoCapabilityAccess.getAnimalTaint(specimen).inherited = inherited;
            HemoCapabilityAccess.markVatBorn(specimen);
            claimMount(vat, player, specimen);
            CompoundTag saved = SpecimenJarData.captureEntity(specimen);
            if (saved.isEmpty()) return false;
            long now = level.getGameTime();
            for (SpecimenVessel parent : java.util.List.of(first, second)) {
                parent.kept().spendVigor(20, now);
                parent.kept().restUntil(now + BroodRules.REST_TICKS);
                com.vincenthuto.hemomancy.common.util.BlockEntitySync.markAndSync((net.minecraft.world.level.block.entity.BlockEntity) parent);
            }
            vat.beginGrowth(new VatGrowth(saved, specimen.getMaxHealth(), true, 0), player);
            HarbingerAdvancementGranter.grantIfNotDone(player, HarbingerAdvancementGranter.ADV_FIRST_BROOD);
            return true;
        } finally {
            specimen.discard();
        }
    }

    record Pair(SpecimenVessel first, SpecimenVessel second) {
        SpecimenVatBlockEntity.NurseryParents positions() {
            return new SpecimenVatBlockEntity.NurseryParents(first.vesselPos(), second.vesselPos());
        }
    }

    static java.util.List<Pair> pairs(ServerLevel level, SpecimenVatBlockEntity vat, ServerPlayer player) {
        var owner = vat.buffer().owner() == null ? player.getUUID() : vat.buffer().owner();
        long now = level.getGameTime();
        var parents = vat.beside().stream().distinct().filter(level::isLoaded).map(level::getBlockEntity)
                .filter(SpecimenVessel.class::isInstance).map(SpecimenVessel.class::cast)
                .map(SpecimenVessel::vessel).distinct().filter(parent -> {
                    if (!Objects.equals(owner, parent.buffer().owner())) return false;
                    KeptSpecimen kept = parent.kept();
                    if (!kept.living() || kept.paired() || kept.resting(now)
                            || !SpecimenBrood.breeds(kept.type()) || !kept.type().is(CULTIVATABLE)
                            || kept.specimen().getInt("Age") < 0) return false;
                    kept.settle(now, true);
                    return kept.vigor() >= BroodRules.BROOD_VIGOR;
                }).toList();
        var pairs = new java.util.ArrayList<Pair>();
        for (int a = 0; a < parents.size(); a++) {
            SpecimenVessel first = parents.get(a);
            for (int b = a + 1; b < parents.size(); b++) {
                SpecimenVessel second = parents.get(b);
                if (first.kept().type() == second.kept().type()) pairs.add(new Pair(first, second));
            }
        }
        return pairs;
    }

    private static void claimMount(SpecimenVatBlockEntity vat, ServerPlayer player, Mob specimen) {
        var owner = vat.buffer().owner() == null ? player.getUUID() : vat.buffer().owner();
        if (specimen instanceof com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity mount) {
            mount.claim(owner);
        } else if (specimen instanceof LanternTickEntity tick && tick.ordinaryTick()) {
            tick.livingTank().setOwner(owner);
        }
    }

    private static boolean eligible(SpecimenVatBlockEntity vat, ServerPlayer player) {
        if (!ProgressionGates.hasDegree(player, 3)) return refuse(player, "needs_degree");
        if (!SpecimenVessels.mayHandle(vat, player)) return false;
        return !vat.occupied() || refuse(player, "nursery_occupied");
    }

    static boolean refuse(ServerPlayer player, String reason) {
        player.displayClientMessage(Component.translatable("message.hemomancy.menagerie." + reason), true);
        return false;
    }

    boolean second(SpecimenVatBlockEntity vat, long now) {
        double feed = feedPerSecond();
        if (vat.buffer().getBloodVolume() < feed - 1.0E-7) return false;
        vat.buffer().subtractBloodVolume(feed);
        fedSeconds++;
        if (fedSeconds < VatGrowthRules.seconds(brood)) return false;
        vat.kept().keep(specimen, health, 20, now);
        return true;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("Specimen", specimen.copy());
        tag.putFloat("Health", health);
        tag.putBoolean("Brood", brood);
        tag.putInt("FedSeconds", fedSeconds);
        return tag;
    }

    static VatGrowth load(CompoundTag tag) {
        CompoundTag specimen = tag.getCompound("Specimen");
        float health = tag.getFloat("Health");
        if (specimen.isEmpty() || !Float.isFinite(health) || health <= 0) return null;
        boolean brood = tag.getBoolean("Brood");
        int paid = Math.clamp(tag.getInt("FedSeconds"), 0, VatGrowthRules.seconds(brood) - 1);
        return new VatGrowth(specimen, health, brood, paid);
    }
}
