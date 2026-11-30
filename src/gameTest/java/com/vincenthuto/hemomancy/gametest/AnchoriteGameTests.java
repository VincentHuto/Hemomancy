package com.vincenthuto.hemomancy.gametest;

import com.mojang.authlib.GameProfile;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.VeinMasonScarLesson;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@GameTestHolder(Hemomancy.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnchoriteGameTests {
    private static final String EMPTY_TEMPLATE = "bastion/mobs/empty";

    private AnchoriteGameTests() {}

    @GameTest(templateNamespace = "minecraft", template = EMPTY_TEMPLATE, timeoutTicks = 40)
    public static void canonicalScarTiersLoadFromRegistry(GameTestHelper helper) {
        Map<Integer, String[]> families = Map.of(
                1, new String[]{"heart", "pyre", "feral", "halo", "blight", "rime", "thorn", "shade"},
                2, new String[]{"marrow", "sol", "flux", "veil", "wither", "glacier", "anvil", "moon"},
                3, new String[]{"phoenix", "corona", "chimera", "transcendence", "oblivion", "descendence", "crucible", "eye"});
        for (var family : families.entrySet()) for (String name : family.getValue()) {
            var recipe = ItemScarPattern.getRecipeForScarId(Hemomancy.rloc("scar_" + name), helper.getLevel());
            helper.assertTrue(recipe != null && recipe.getTier() == family.getKey(), "wrong loaded tier for " + name);
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = EMPTY_TEMPLATE, timeoutTicks = 40)
    public static void strongestTemperRewardsCarryTierTwoAndThreeTemplates(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "anchorite-test"), ClientInformation.createDefault());
        HemoCapabilityAccess.getBloodTemperament(player).setTemper(Map.of(EnumBloodTemper.LUX, 20F));
        ResourceLocation tierTwo = Hemomancy.rloc("scar_veil");
        ResourceLocation tierThree = Hemomancy.rloc("scar_transcendence");
        helper.assertTrue(ItemScarPattern.getScarIds(VeinMasonScarLesson.strongestForPlayer(player, 2).patternStack())
                .equals(java.util.List.of(tierTwo)), "tier-two reward did not select Veil");
        helper.assertTrue(VeinMasonScarLesson.strongestForPlayer(player, 2).catalyst(helper.getLevel()).is(Items.ENDER_PEARL),
                "tier-two reward did not include Veil's authored catalyst");
        helper.assertTrue(ItemScarPattern.getScarIds(VeinMasonScarLesson.strongestForPlayer(player, 3).patternStack())
                .equals(java.util.List.of(tierThree)), "tier-three reward did not select Transcendence");
        player.discard();
        helper.succeed();
    }

    /**
     * Every lesson's offerings are its scar recipe's layers, one each, in order, and its catalyst is the last of them,
     * so a tier-three lesson never carries a tier-one catalyst (2026-11-29).
     */
    @GameTest(templateNamespace = "minecraft", template = EMPTY_TEMPLATE, timeoutTicks = 40)
    public static void lessonOfferingsFollowTheScarRecipe(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "anchorite-kit"), ClientInformation.createDefault());
        for (EnumBloodTemper temper : EnumBloodTemper.values()) {
            HemoCapabilityAccess.getBloodTemperament(player).setTemper(Map.of(temper, 20F));
            for (int tier = 1; tier <= 3; tier++) {
                VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.strongestForPlayer(player, tier);
                ScarRecipe recipe = ItemScarPattern.getRecipeForScarId(lesson.patternScarId(), helper.getLevel());
                helper.assertTrue(recipe != null && recipe.getTier() == tier, lesson.patternScarId() + " has a tier-" + tier + " recipe");
                List<ItemStack> offerings = lesson.offerings(helper.getLevel());
                helper.assertTrue(offerings.size() == recipe.layers().count(),
                        lesson.patternScarId() + ": one offering per layer, found " + offerings.size());
                for (int layer = 1; layer <= offerings.size(); layer++) {
                    helper.assertTrue(recipe.offering(layer).test(offerings.get(layer - 1)),
                            lesson.patternScarId() + " layer " + layer + " offering " + offerings.get(layer - 1));
                }
                ItemStack catalyst = lesson.catalyst(helper.getLevel());
                helper.assertTrue(recipe.offering(recipe.layers().count()).test(catalyst),
                        lesson.patternScarId() + "'s catalyst is its last layer's offering, not " + catalyst);
            }
        }
        player.discard();
        helper.succeed();
    }
}
