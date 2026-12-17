package com.vincenthuto.hemomancy.common.item.harbinger;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.item.unstained.CleansingHemolymphItem;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import java.util.*;

public final class BloodSampleData {
    public static boolean examinable(ItemStack stack) {
        return stack.getItem() instanceof CleansingHemolymphItem
                || ConsecratedSyringeItem.getSaintType(stack) != null
                || com.vincenthuto.hemomancy.common.item.component.AhaematicSample.readable(stack)
                || entityType(stack) != null;
    }
    private BloodSampleData() {}
    /** Which individual a sample came from (core-loop Track 5): a creature's UUID, or a kept creature's vessel and Vigor band. */
    public static final String TAG_DONOR = "donor";
    public static String donor(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(TAG_DONOR);
    }
    public static String fieldDonor(net.minecraft.world.entity.Entity donor) {
        return (com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess.isCultivated(donor) ? "cultivated:" : "")
                + donor.getStringUUID();
    }

    /** Old field vials already carry a real donor UUID. Vessel and expedition records have named prefixes. */
    public static boolean cultivationSource(ItemStack stack) {
        if (!(stack.getItem() instanceof BloodVialItem) || !isFilled(stack)) return false;
        if (stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                .contains(com.vincenthuto.hemomancy.common.rite.succession.SuccessionSamples.KEY)) return false;
        String donor = donor(stack);
        if (donor.equals("expedition:" + rawSource(stack))) return true;
        try {
            UUID.fromString(donor);
            return true;
        } catch (IllegalArgumentException noFieldDonor) {
            return false;
        }
    }

    public record Profile(ResourceLocation sourceEntityId, List<EnumBloodTemper> tempers,
                          List<ResourceLocation> properties, boolean identified) {
        public Profile {
            tempers = tempers.stream().distinct().sorted().toList();
            properties = properties.stream().distinct().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
        }
    }
    public static boolean isFilled(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return stack.getItem() instanceof CleansingHemolymphItem
                || ConsecratedSyringeItem.getSaintType(stack) != null
                || com.vincenthuto.hemomancy.common.item.component.AhaematicSample.is(stack)
                || data.contains(BloodVialItem.TAG_ENTITY_TYPE) || data.getBoolean(BloodVialItem.TAG_STATE);
    }
    public static boolean isSpecimenVessel(ItemStack stack) {
        return stack.getItem() instanceof BloodVialItem
                || stack.getItem() instanceof CleansingHemolymphItem
                || stack.getItem() instanceof ConsecratedSyringeItem
                || stack.is(ItemInit.ahaematic_colloid.get());
    }
    /** A complete source-bearing vial; resolution may fail when its source mod is absent. */
    public static boolean isStorableSample(ItemStack stack) {
        if (com.vincenthuto.hemomancy.common.mission.alchemist.ConcentratedBlood.is(stack)) return true;
        if (!isSpecimenVessel(stack) || (sourceId(stack) == null && !com.vincenthuto.hemomancy.common.item.component.AhaematicSample.is(stack))) return false;
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return !tag.contains(BloodVialItem.TAG_STATE) || tag.getBoolean(BloodVialItem.TAG_STATE);
    }
    public static String rawSource(ItemStack stack) {
        if (stack.getItem() instanceof CleansingHemolymphItem) return "hemomancy:cleansing_hemolymph";
        var saint = ConsecratedSyringeItem.getSaintType(stack);
        if (saint != null) return "hemomancy:saint/" + saint.name().toLowerCase(Locale.ROOT);
        var ahaematic = com.vincenthuto.hemomancy.common.item.component.AhaematicSample.get(stack);
        if (ahaematic != null) return ahaematic.source();
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(BloodVialItem.TAG_ENTITY_TYPE);
    }
    public static ResourceLocation sourceId(ItemStack stack) {
        String raw = rawSource(stack);
        return raw.contains(":") ? ResourceLocation.tryParse(raw) : null;
    }
    public static EntityType<?> entityType(ItemStack stack) {
        if (stack.getItem() instanceof CleansingHemolymphItem
                || stack.getItem() instanceof ConsecratedSyringeItem
                || com.vincenthuto.hemomancy.common.item.component.AhaematicSample.is(stack)) return null;
        var id = sourceId(stack);
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }
    public static ItemStack emptyVessel(ItemStack sample) {
        var empty = sample.is(ItemInit.ahaematic_colloid.get()) ? new ItemStack(ItemInit.bloody_vial.get()) : sample.copyWithCount(1);
        var tag = sample.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.remove(BloodVialItem.TAG_ENTITY_TYPE);
        tag.remove(BloodVialItem.TAG_STATE);
        tag.remove(TAG_DONOR);
        tag.remove(com.vincenthuto.hemomancy.common.rite.succession.SuccessionSamples.KEY);
        if (tag.isEmpty()) empty.remove(DataComponents.CUSTOM_DATA);
        else empty.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        empty.remove(DataComponentInit.BLOOD_SAMPLE_IDENTIFIED.get());
        empty.remove(DataComponentInit.AHAEMATIC_SAMPLE.get());
        return empty;
    }
    public static boolean identified(ItemStack stack) {
        return stack.getOrDefault(DataComponentInit.BLOOD_SAMPLE_IDENTIFIED.get(), false);
    }
    /** Call from the server-side examination transaction only. */
    public static boolean identify(ItemStack stack) {
        if (!isSpecimenVessel(stack) || !examinable(stack)) return false;
        stack.set(DataComponentInit.BLOOD_SAMPLE_IDENTIFIED.get(), true);
        return true;
    }
    public static Profile profile(ItemStack stack, boolean clientSide) {
        var saint = ConsecratedSyringeItem.getSaintType(stack);
        if (saint != null) return new Profile(sourceId(stack),
                List.of(saint.getPrimaryTemper(), saint.getSecondaryTemper()), List.of(), identified(stack));
        if (stack.getItem() instanceof CleansingHemolymphItem) return new Profile(sourceId(stack), List.of(),
                List.of(Hemomancy.rloc("blood_properties/aquatic")), identified(stack));
        var definition = BloodProfileData.profile(entityType(stack), clientSide);
        return new Profile(sourceId(stack), definition.tempers(), definition.properties(), identified(stack));
    }
}
