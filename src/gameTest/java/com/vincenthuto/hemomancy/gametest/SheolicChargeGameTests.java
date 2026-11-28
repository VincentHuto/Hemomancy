package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.armor.ability.SheolicBastionBloodlustArmorAbilityHandler;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sheolic set's charges (SS-11 to SS-13): what spends a school state level and what it pays the wearer. */
@GameTestHolder(Hemomancy.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SheolicChargeGameTests {
    private static final String ARENA = "ductilis_arena";

    private static <T extends Mob> T body(GameTestHelper h, EntityType<T> type, int x) {
        T mob = h.spawn(type, new BlockPos(x, 3, 3));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        mob.setHealth(100);
        return mob;
    }

    private static ServerPlayer wearer(GameTestHelper h, boolean dressed) {
        ServerPlayer player = DuctilisGameTests.player(h);
        // A new player shrugs off every hit for its first three seconds; these tests need the hits to land.
        try {
            var grace = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            grace.setAccessible(true);
            grace.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        if (dressed) dress(player);
        return player;
    }

    private static void dress(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ItemInit.sheolic_blood_lust_helm.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ItemInit.sheolic_blood_lust_chest.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ItemInit.sheolic_blood_lust_legs.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ItemInit.sheolic_blood_lust_boots.get()));
    }

    private static void struckBy(GameTestHelper h, ServerPlayer player, LivingEntity attacker) {
        player.invulnerableTime = 0;
        player.hurt(h.getLevel().damageSources().mobAttack(attacker), 4);
    }

    private static int left(LivingEntity body, Holder<MobEffect> effect) {
        MobEffectInstance held = body.getEffect(effect);
        return held == null ? 0 : held.getDuration();
    }

    private static void rime(ServerPlayer player, LivingEntity target, int levels) {
        SchoolStates.apply(SchoolHitContext.direct(Hemomancy.rloc("cruor_probe"), EnumBloodTemper.CONGEATIO, null, player),
                player, target, SchoolState.RIME, 200, levels);
    }

    @GameTest(templateNamespace="hemomancy", template=ARENA, batch="sheolic_charges", timeoutTicks=40)
    public static void aChargedEnemysHitSpendsOneChargeIntoItsWard(GameTestHelper h) {
        var player = wearer(h, true);
        var attacker = body(h, EntityType.COW, 5);
        try {
            SchoolStates.apply(player, attacker, SchoolState.LODESTONE, 200);
            rime(player, attacker, 2);
            h.assertTrue(SchoolStates.has(attacker, SchoolState.LODESTONE) && SchoolStates.levels(attacker, SchoolState.RIME) == 2,
                    "Fixture did not lay Lodestone and two Rime levels");
            struckBy(h, player, attacker);
            h.assertTrue(!SchoolStates.has(attacker, SchoolState.LODESTONE), "The hit did not spend the Lodestone charge");
            h.assertTrue(SchoolStates.levels(attacker, SchoolState.RIME) == 2, "One hit spent more than one charge");
            int ward = left(player, MobEffects.DAMAGE_RESISTANCE);
            h.assertTrue(ward > 70 && ward <= 80, "A Ferric charge paid " + ward + " ticks of Resistance, not 80");
            h.assertTrue(player.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() == 0, "The ward was not level I");
            struckBy(h, player, attacker);
            h.assertTrue(SchoolStates.levels(attacker, SchoolState.RIME) == 1, "The second hit did not take one Rime level");
            h.assertTrue(left(player, EffectInit.clotted_footing) > 70, "A Congeatio charge paid no Clotted Footing");
            h.assertTrue(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= .5, "Clotted Footing does not resist knockback");
            struckBy(h, player, attacker);
            int footing = left(player, EffectInit.clotted_footing);
            h.assertTrue(!SchoolStates.has(attacker, SchoolState.RIME) && footing > 150 && footing <= 160,
                    "A second Congeatio charge did not add four seconds to the same ward (" + footing + ")");
            h.succeed();
        } finally { player.discard(); attacker.discard(); }
    }

    @GameTest(templateNamespace="hemomancy", template=ARENA, batch="sheolic_charges", timeoutTicks=40)
    public static void anEnemyTheWearerKillsGivesUpEveryCharge(GameTestHelper h) {
        var player = wearer(h, true);
        var victim = body(h, EntityType.COW, 5);
        try {
            for (int i = 0; i < 3; i++) SchoolStates.apply(player, victim, SchoolState.PRESSURE, 200);
            SchoolStates.apply(player, victim, SchoolState.NECROSIS, 200);
            h.assertTrue(SchoolStates.levels(victim, SchoolState.PRESSURE) == 3 && SchoolStates.has(victim, SchoolState.NECROSIS),
                    "Fixture did not lay three Pressure levels and Necrosis");
            victim.invulnerableTime = 0;
            victim.hurt(h.getLevel().damageSources().playerAttack(player), 1);
            h.assertTrue(victim.isAlive() && SchoolStates.levels(victim, SchoolState.PRESSURE) == 3
                    && !player.hasEffect(MobEffects.REGENERATION), "The wearer's own hit spent a charge");
            victim.setHealth(1);
            victim.invulnerableTime = 0;
            victim.hurt(h.getLevel().damageSources().playerAttack(player), 50);
            h.assertTrue(!victim.isAlive(), "Fixture did not kill the victim");
            int regeneration = left(player, MobEffects.REGENERATION);
            h.assertTrue(regeneration > 230 && regeneration <= 240,
                    "Three Animus charges paid " + regeneration + " ticks of Regeneration, not 240");
            h.assertTrue(player.hasEffect(MobEffects.ABSORPTION) && player.getAbsorptionAmount() > 0,
                    "The Mortem charge paid no Absorption");
            h.succeed();
        } finally { player.discard(); victim.discard(); }
    }

    @GameTest(templateNamespace="hemomancy", template=ARENA, batch="sheolic_charges", timeoutTicks=40)
    public static void bastionStanceHarvestsEveryChargeNearbyAndOnlyTheFullSetSpends(GameTestHelper h) {
        var player = wearer(h, false);
        var burning = body(h, EntityType.COW, 5);
        var marked = body(h, EntityType.COW, 7);
        try {
            SchoolStates.apply(player, burning, SchoolState.SEARING, 200);
            h.assertTrue(SchoolStates.has(burning, SchoolState.SEARING), "Fixture did not lay Searing");
            struckBy(h, player, burning);
            h.assertTrue(SchoolStates.has(burning, SchoolState.SEARING) && !player.hasEffect(MobEffects.DAMAGE_BOOST),
                    "A player without the full set spent a charge");
            dress(player);
            SchoolStates.apply(player, marked, SchoolState.ILLUMINATED, 200);
            SchoolStates.apply(player, marked, SchoolState.OBSCURED, 200);
            SchoolHitHelper.charge(null, marked, 1);
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
            SheolicBastionBloodlustArmorAbilityHandler.activateBastionStance(player);
            h.assertTrue(!SchoolStates.has(burning, SchoolState.SEARING) && !SchoolStates.has(marked, SchoolState.ILLUMINATED)
                    && !SchoolStates.has(marked, SchoolState.OBSCURED) && !com.vincenthuto.hemomancy.common.damage.SchoolStates.charged(marked),
                    "The stance left a charge on an enemy within reach");
            h.assertTrue(left(player, MobEffects.DAMAGE_BOOST) > 70, "The Flammeus charge paid no Strength");
            h.assertTrue(left(player, MobEffects.DIG_SPEED) > 70, "The Ductilis charge paid no Haste");
            h.assertTrue(SchoolStates.has(player, SchoolState.VEILED), "The Tenebris charge did not veil the wearer");
            h.assertTrue(!player.hasEffect(MobEffects.POISON), "The Lux charge cleansed nothing");
            SchoolStates.apply(player, burning, SchoolState.LODESTONE, 200);
            struckBy(h, player, burning);
            h.assertTrue(SchoolStates.has(burning, SchoolState.LODESTONE) && !player.hasEffect(MobEffects.DAMAGE_RESISTANCE),
                    "A hit the stance swallowed spent a charge");
            h.succeed();
        } finally { player.discard(); burning.discard(); marked.discard(); }
    }
}
