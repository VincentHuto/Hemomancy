package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.TemperAffinityRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFormFinishers;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.SyncSchoolCombatS2CPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class SchoolCombatEvents {
    /** {@code spent} is the Necrosis debt a partial Funeral Bell cashes in; the rest stays owed. */
    private record Prepared(SchoolHitContext hit, SchoolState consumed, float spent, boolean hadNecrosis,
                            boolean hadLodestone, boolean hadConductor, boolean payoff,
                            @javax.annotation.Nullable SchoolReactions.Reaction reaction,
                            @javax.annotation.Nullable LivingFormFinishers.Finisher finisher) {}
    private record Impact(long tick, SchoolHitContext hit) {}
    private static final Map<DamageSource, Map<UUID, Prepared>> PENDING = new WeakHashMap<>();
    private static final Map<LivingEntity, Impact> MAGNETIC_IMPACTS = new WeakHashMap<>();
    private SchoolCombatEvents() {}

    @SubscribeEvent public static void launch(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide) {
            if (!event.loadedFromDisk() && event.getEntity() instanceof Projectile projectile
                    && projectile.getOwner() instanceof LivingEntity owner) {
                if (com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis.blocksActions(owner)) {
                    event.setCanceled(true);
                    return;
                }
                SchoolStates.clear(owner, SchoolState.VEILED);
            }
            SchoolDamage.captureSpawn(event.getEntity());
            if (event.getEntity() instanceof LivingEntity living) SchoolStates.data(living).restore(living);
        }
    }

    @SubscribeEvent public static void attack(AttackEntityEvent event) {
        SchoolDamage.captureSwing(event.getEntity());
        SchoolStates.clear(event.getEntity(), SchoolState.VEILED);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void prepare(LivingIncomingDamageEvent event) {
        if (event.getAmount() <= 0 || event.getEntity().level().isClientSide) return;
        LivingEntity target = event.getEntity();
        MAGNETIC_IMPACTS.remove(target);
        SchoolHitContext hit = event.getSource() instanceof SchoolDamageSource source ? source.context() : null;
        SchoolState consumed = null;
        float spent = 0;
        boolean payoff = false;
        SchoolReactions.Reaction reaction = null;
        LivingFormFinishers.Finisher finisher = null;
        float damage = event.getAmount();
        float stateBonus = 0;
        if (hit != null) {
            Entity owner = event.getSource().getEntity();
            if (owner instanceof Player player && target != player
                    && !com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.canHarm(player, target)) {
                event.setCanceled(true);
                return;
            }
            if (hit.kind() == SchoolHitContext.Kind.DIRECT && owner instanceof LivingEntity caster)
                SchoolStates.clear(caster, SchoolState.VEILED);
            SchoolCombatState data = SchoolStates.data(target);
            if (hit.kind() == SchoolHitContext.Kind.REACTION && data.hasPaid(hit.rootAttack())) {
                event.setCanceled(true);
                return;
            }
            if (hit.kind() == SchoolHitContext.Kind.DIRECT && !data.hasPaid(hit.rootAttack())) {
                String ability = hit.ability().getPath();
                float bonus = 0;
                int pressure = SchoolStates.levels(target, SchoolState.PRESSURE);
                if ((ability.equals("blood_aneurysm")
                        || ability.equals("living_blade") && hit.charge() >= 0.99f
                            && SchoolStateRules.finisherReady(pressure)
                            && com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingBladeItem.wieldsUnleashed(owner))
                        && pressure > 0) {
                    // Aneurysm's rupture scales with its charge, like Bell and Lodestone; Living Blade needs full charge and
                    // the unleash (the owner's ruling on BM-151, 2026-11-28): a tame Blade lays Pressure and never ruptures.
                    bonus = SchoolStateRules.ruptureDamage(pressure)
                            * (ability.equals("blood_aneurysm") ? hit.charge() : 1);
                    consumed = SchoolState.PRESSURE;
                } else if (ability.equals("crimson_tithe") && hit.role() == SchoolHitContext.Role.EXPLOIT_STATE && pressure > 0) {
                    // The Vessel Empties consumes every Pressure level the chains laid: the gift's own payoff.
                    bonus = (float) com.vincenthuto.hemomancy.common.manipulation.saint.CrimsonTitheRules.pressureBonus(pressure);
                    consumed = SchoolState.PRESSURE;
                } else if (ability.equals("unclosing_eye") && hit.role() == SchoolHitContext.Role.EXPLOIT_STATE
                        && SchoolStates.has(target, SchoolState.ILLUMINATED)) {
                    // The Eye's Burst consumes Illumination as White Verdict does.
                    damage *= (float) com.vincenthuto.hemomancy.common.manipulation.saint.UnclosingEyeRules.ILLUMINATED_BURST;
                    consumed = SchoolState.ILLUMINATED;
                } else if (ability.equals("funeral_bell") && SchoolStates.has(target, SchoolState.NECROSIS)) {
                    var debt = data.get(SchoolState.NECROSIS);
                    bonus = debt == null ? 0 : debt.stored * hit.charge();
                    spent = bonus;
                    consumed = SchoolState.NECROSIS;
                } else if (ability.equals("bloom_of_rot") && hit.primary() == EnumBloodTemper.FLAMMEUS
                        && SchoolStates.has(target, SchoolState.NECROSIS)) {
                    // The Bloom's Ignition releases a body's banked wounds early, as the Funeral Bell does.
                    var debt = data.get(SchoolState.NECROSIS);
                    bonus = debt == null ? 0 : debt.stored;
                    spent = bonus;
                    consumed = SchoolState.NECROSIS;
                } else if (ability.equals("vitric_combustion") && SchoolStates.has(target, SchoolState.SEARING)) {
                    // The hit's charge cashes its share of the burn (blood moveset stage 3, the vitric seed); from three
                    // pulses it spends it, as a full cast on R always did, and below that it is chipped in commit.
                    var heat = data.get(SchoolState.SEARING);
                    float full = heat == null ? 0 : SchoolStateRules.combustionDamage(heat.expires, heat.nextTick, target.level().getGameTime());
                    bonus = (float) (full * com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeedRules.combustionShare(hit.charge()));
                    if (com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeedRules.spends(hit.charge()))
                        consumed = SchoolState.SEARING;
                } else if (ability.equals("umbral_rend") && SchoolStates.has(target, SchoolState.OBSCURED)) {
                    bonus = com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendManip.OBSCURED_BONUS;
                    consumed = SchoolState.OBSCURED;
                } else if (ability.equals("lodestone_collapse") && SchoolStates.has(target, SchoolState.LODESTONE)) {
                    bonus = 4 * hit.charge();
                    consumed = SchoolState.LODESTONE;
                } else if (ability.equals("prismatic_reproof") && SchoolStates.has(target, SchoolState.ILLUMINATED)) {
                    damage *= 2;
                    consumed = SchoolState.ILLUMINATED;
                } else if (ability.equals("white_verdict") && (SchoolStates.has(target, SchoolState.ILLUMINATED)
                        || SchoolStates.has(target, SchoolState.VEILED) || target.isInvisible())) {
                    damage *= 1.5f;
                    if (SchoolStates.has(target, SchoolState.ILLUMINATED)) consumed = SchoolState.ILLUMINATED;
                    payoff = true;
                } else if ((finisher = LivingFormFinishers.prepare(hit, owner, target)) != null) {
                    // A weapon form's heavy finisher (weapon forms, 2026-11-28): the form's own rules read the state and
                    // price it; it claims the root, so no reaction or Ferric shatter takes the same hit.
                    bonus = finisher.bonus();
                    consumed = finisher.consumed();
                    payoff = true;
                }
                payoff |= consumed != null;
                int rime = SchoolStates.levels(target, SchoolState.RIME);
                if (!payoff && hit.primary() == EnumBloodTemper.FERRIC && SchoolStateRules.finisherReady(rime)) {
                    bonus = SchoolStateRules.shatterDamage(rime);
                    consumed = SchoolState.RIME;
                    payoff = true;
                }
                stateBonus = bonus;
                // An authored finisher has first claim on the root; then a state struck by its opposite (SS-6, SS-7),
                // for any caster: the Phantasmal set only makes the burst stronger.
                if (!payoff && owner != target && owner instanceof LivingEntity)
                    reaction = SchoolReactions.find(target, hit.primary());
            }
            boolean fixedPayoff = event.getSource().is(HemoDamageTypes.SEARING)
                    || event.getSource().is(HemoDamageTypes.DECAY_RELEASE)
                    || hit.kind() == SchoolHitContext.Kind.REACTION
                        && (hit.ability().getPath().equals("conductive_arc") || hit.ability().getPath().equals("grave_debt")
                            || hit.ability().getPath().equals(SchoolReactions.ABILITY));
            if (!fixedPayoff && owner instanceof Player player) {
                damage *= TemperAffinityRules.damageMultiplier(player, target, hit.primary(), hit.secondary());
            }
            // Mnemonic Drowning (the whale sin): the whales drown out a marked player's craft, every school hit of theirs.
            if (owner instanceof Player marked) {
                damage *= (float) com.vincenthuto.hemomancy.common.mission.voyager.MnemonicDrowningRules.damage(
                        com.vincenthuto.hemomancy.common.mission.voyager.WhaleSin.drowning(marked));
            }
            // Gorge (SS-4): a direct hit from a full Edacious set bites harder the deeper the body's deepest state is,
            // read here, before the hit lays or spends anything. It spends nothing and is no payoff on the root.
            if (hit.kind() == SchoolHitContext.Kind.DIRECT && owner != target && SchoolStates.gorges(owner)) {
                SchoolStates.Deepest deepest = SchoolStates.deepest(target, hit.primary());
                if (deepest != null) damage *= SchoolStateRules.gorgeMultiplier(deepest.depth());
            }
            // The mix bonus (SS-5): a full Phantasmal set's direct hit feeds on every state of another school.
            if (hit.kind() == SchoolHitContext.Kind.DIRECT && owner != target && SchoolReactions.reacts(owner))
                damage *= SchoolReactions.mixMultiplier(target, hit.primary());
            // A cast that ran dry of Temper lands softer (core loop Track 4), a paroxysm's surge harder on a creature;
            // a state's payoff bonus is not scaled.
            damage *= SchoolHitContext.strengthAgainst(target instanceof Player, hit.strength());
            damage += stateBonus;
            if (hit.ability().getPath().equals("osseous_bloom"))
                damage = Math.min(com.vincenthuto.hemomancy.common.manipulation.congeatio.OsseousBloomManip.damageCap(target), damage);
            if (hit.ability().getPath().equals("exsanguinate")
                    && com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates.isBoss(target)) {
                float mastery = owner instanceof Player caster
                        ? (float) com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper.getCrimsonMasteryMultiplier(caster) : 1.0F;
                damage = Math.min(com.vincenthuto.hemomancy.common.manipulation.mortem.ExsanguinateManip.BOSS_DAMAGE_CAP * mastery, damage);
            }
            event.setAmount(damage);
        }
        PENDING.computeIfAbsent(event.getSource(), ignored -> new HashMap<>()).put(target.getUUID(),
                new Prepared(hit, consumed, spent, SchoolStates.has(target, SchoolState.NECROSIS),
                        SchoolStates.has(target, SchoolState.LODESTONE),
                        // The charge as it stood before this hit laid its own level: the arc jumps from a body that was
                        // already charged (or held Ferric's Lodestone, Ductilis's reaction), never from a fresh one.
                        SchoolStates.charged(target) || SchoolStates.has(target, SchoolState.LODESTONE), payoff,
                        reaction, finisher));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void discardCanceled(LivingIncomingDamageEvent event) {
        if (event.isCanceled()) {
            var pending = PENDING.get(event.getSource());
            if (pending != null) pending.remove(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void commit(LivingDamageEvent.Post event) {
        var pending = PENDING.get(event.getSource());
        Prepared prepared = pending == null ? null : pending.remove(event.getEntity().getUUID());
        if (prepared == null || !SchoolDamage.hasHealthOrAbsorptionDamage(event)) return;
        LivingEntity target = event.getEntity();
        SchoolHitContext hit = prepared.hit;
        SchoolCombatState data = SchoolStates.data(target);
        if (prepared.hadNecrosis && prepared.consumed != SchoolState.NECROSIS) {
            var debt = data.get(SchoolState.NECROSIS);
            boolean direct = hit != null ? hit.kind() == SchoolHitContext.Kind.DIRECT
                    : event.getSource().getEntity() instanceof LivingEntity;
            if (debt != null) {
                debt.stored = SchoolStateRules.necrosisDebt(debt.stored, event.getNewDamage(), direct);
                data.changed();
            }
        }
        if (hit == null) return;
        if (hit.kind() == SchoolHitContext.Kind.REACTION) {
            data.recordPayoff(hit.rootAttack(), target.level().getGameTime());
            return;
        }
        if (hit.kind() != SchoolHitContext.Kind.DIRECT) return;
        long now = target.level().getGameTime();
        LivingEntity caster = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
        // The switch reward (SS-9) reads the hit that landed, so a blow that kills before any state takes still counts.
        if (caster instanceof ServerPlayer switcher) SchoolSwitches.landed(switcher, target, hit, now);
        if (prepared.payoff && !data.hasPaid(hit.rootAttack())) {
            data.recordPayoff(hit.rootAttack(), now);
            if (prepared.consumed == SchoolState.NECROSIS) spendNecrosis(target, data, prepared.spent);
            else if (prepared.consumed != null) SchoolStates.clear(target, prepared.consumed);
            // A form's finisher spends what its state's meter keeps (the Axe's needles) and sends its own cue.
            if (prepared.finisher != null) LivingFormFinishers.landed(prepared.finisher, hit, target);
            else if (target.level() instanceof ServerLevel level) {
                var form = prepared.consumed == SchoolState.RIME ? ManipulationVisuals.Form.CRUOR_BREAK
                        : prepared.consumed == SchoolState.NECROSIS ? ManipulationVisuals.Form.MORTEM_BURST
                        : prepared.consumed == SchoolState.SEARING ? ManipulationVisuals.Form.IGNITION
                        : prepared.consumed == SchoolState.ILLUMINATED ? ManipulationVisuals.Form.FLARE
                        : prepared.consumed == SchoolState.OBSCURED ? ManipulationVisuals.Form.UMBRA_SLASH
                        : prepared.consumed == SchoolState.LODESTONE ? ManipulationVisuals.Form.FERRIC_IMPACT
                        : ManipulationVisuals.Form.ANIMUS_IMPACT;
                ManipulationVisuals.burst(level, form, target.position(), target.position(), 1, 16);
            }
        }
        // Before the hit lays its own state, so heat on cold (and cold on heat) bursts in place of the plain cancel.
        if (prepared.reaction != null && caster != null && !data.hasPaid(hit.rootAttack())
                && SchoolStates.has(target, prepared.reaction.spent())
                && SchoolReactionRules.ready(now, data.reactedAt)) {
            SchoolReactions.burst(hit, caster, target, prepared.reaction, now);
            data.recordPayoff(hit.rootAttack(), now);
        }
        if (!data.hasApplied(hit.rootAttack())) {
            data.recordApplication(hit.rootAttack(), now);
            // A part-charged Vitric Combustion hit chips the burn one depth step and leaves it burning (stage 3).
            if (hit.ability().getPath().equals("vitric_combustion") && prepared.consumed == null
                    && !com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeedRules.spends(hit.charge())
                    && SchoolStates.has(target, SchoolState.SEARING))
                SchoolStates.shorten(target, SchoolState.SEARING,
                        com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeedRules.CHIP_TICKS);
            if (caster != target && hit.role() == SchoolHitContext.Role.APPLY_STATE
                    && (prepared.consumed == null || prepared.consumed == SchoolState.RIME)
                    && (prepared.finisher == null || prepared.finisher.lays()))
            {
                SchoolStates.applyPrimary(hit, caster, target);
                data.recordApplication(hit.rootAttack(), SchoolStates.primaryState(hit.primary()), now);
            }
        }
        if (prepared.hadLodestone && hit.primary() == EnumBloodTemper.FERRIC)
            MAGNETIC_IMPACTS.put(target, new Impact(now, hit));
        if (caster != null && prepared.hadConductor && SchoolHitHelper.arcsFrom(hit) && !data.hasPaid(hit.rootAttack())) {
            Runnable arc = () -> {
                if (data.hasPaid(hit.rootAttack())) return;
                try (var scope = SchoolDamage.scope(hit, caster)) {
                    if (SchoolHitHelper.tryTriggerConductiveArc(caster, target, hit.primary(), hit.secondary(), event.getNewDamage()))
                        data.recordPayoff(hit.rootAttack(), now);
                }
            };
            try (var scope = SchoolDamage.scope(hit, caster)) {
                var discharge = com.vincenthuto.hemomancy.common.manipulation.ductilis.Discharge.current();
                if (discharge == null || !discharge.enqueueReaction(arc)) arc.run();
            }
        }
        // Presentation last, after every gameplay consequence of the hit has been settled.
        com.vincenthuto.hemomancy.common.manipulation.impact.CastImpacts.landed(target, event.getSource(), hit, event.getNewDamage());
    }

    /** Spend part of the Necrosis debt; whatever a partial toll leaves unpaid still releases at expiry. */
    private static void spendNecrosis(LivingEntity target, SchoolCombatState data, float spent) {
        var debt = data.get(SchoolState.NECROSIS);
        if (debt == null || debt.stored - spent <= 1.0E-4F) {
            SchoolStates.clear(target, SchoolState.NECROSIS);
            return;
        }
        debt.stored -= spent;
        data.changed();
    }

    @SubscribeEvent public static void knockback(LivingKnockBackEvent event) {
        Impact impact = MAGNETIC_IMPACTS.get(event.getEntity());
        if (impact != null && impact.tick == event.getEntity().level().getGameTime()) {
            event.setStrength(event.getStrength() * 1.25f);
            var target = event.getEntity();
            target.level().getEntitiesOfClass(com.vincenthuto.hemomancy.common.entity.summon.EntityIronPillar.class,
                    target.getBoundingBox().inflate(8), pillar -> pillar.attracts(target, impact.hit.owner()))
                    .stream().min(java.util.Comparator.comparingDouble(target::distanceToSqr)).ifPresent(pillar -> {
                        event.setRatioX(target.getX() - pillar.getX());
                        event.setRatioZ(target.getZ() - pillar.getZ());
                    });
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void expired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() == null || !event.getEffectInstance().is(EffectInit.necrosis)
                || event.getEntity().level().isClientSide) return;
        var debt = SchoolStates.data(event.getEntity()).remove(SchoolState.NECROSIS);
        if (debt != null && debt.stored > 0 && event.getEntity().isAlive()) {
            event.getEntity().hurt(HemoDamageTypes.stateDamage(event.getEntity().level(), HemoDamageTypes.DECAY_RELEASE,
                    debt.origin.newAttack().child(SchoolHitContext.Kind.REACTION), SchoolDamage.owner(event.getEntity(), debt.origin)), debt.stored);
        }
    }

    @SubscribeEvent public static void tick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity target) || target.level().isClientSide) return;
        // Most living entities never enter school combat: reading the attachment would create and save it (RT-3).
        if (!HemoCapabilityAccess.hasSchoolCombat(target)) return;
        var data = SchoolStates.data(target);
        data.observe(target.level().getGameTime());
        var heat = data.get(SchoolState.SEARING);
        if (heat != null) {
            // Never burn past the meter's deadline or without the effect, even if a removal hook was missed.
            // The tick landing exactly on the deadline still burns, as Vitric Combustion's payout assumes.
            if (!target.isAlive() || target.isInWaterOrRain() || target.fireImmune() || target.hasEffect(MobEffects.FIRE_RESISTANCE)
                    || target.level().getGameTime() > heat.expires || !target.hasEffect(SchoolState.SEARING.effect())) {
                SchoolStates.clear(target, SchoolState.SEARING);
            } else if (target.level().getGameTime() >= heat.nextTick) {
                heat.nextTick += 20;
                data.changed();
                target.hurt(HemoDamageTypes.stateDamage(target.level(), HemoDamageTypes.SEARING,
                        heat.origin.child(SchoolHitContext.Kind.PERIODIC), SchoolDamage.owner(target, heat.origin)), 1);
            }
        }
        // Only a new level's short window holds the body; the rest of the charge only slows it.
        if (SchoolStates.interrupted(target)) SchoolStates.holdInterrupt(target);
        if (data.takeDirty()) PacketHandler.sendTracking(target,
                new SyncSchoolCombatS2CPacket(target.getId(), data.syncTag(target.registryAccess())));
    }

    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof LivingEntity target
                && HemoCapabilityAccess.hasSchoolCombat(target) && !SchoolStates.data(target).isEmpty())
            PacketHandler.sendToPlayer(player, new SyncSchoolCombatS2CPacket(target.getId(),
                    SchoolStates.data(target).syncTag(target.registryAccess())));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void death(LivingDeathEvent event) {
        for (SchoolState state : SchoolState.values()) SchoolStates.clear(event.getEntity(), state);
        MAGNETIC_IMPACTS.remove(event.getEntity());
    }
}
