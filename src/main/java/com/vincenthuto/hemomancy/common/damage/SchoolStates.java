package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationChannelManager;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisChargeRules;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.ManipulationInterruptedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import javax.annotation.Nullable;

public final class SchoolStates {
    private SchoolStates() {}
    public static SchoolCombatState data(LivingEntity target) { return HemoCapabilityAccess.getSchoolCombat(target); }
    public static boolean has(LivingEntity target, SchoolState state) {
        if (!target.level().isClientSide) return target.hasEffect(state.effect());
        var entry = data(target).get(state);
        return entry != null && entry.expires > target.level().getGameTime();
    }
    public static int levels(LivingEntity target, SchoolState state) {
        if (target.level().isClientSide) {
            var entry = data(target).get(state);
            return has(target, state) && entry != null ? entry.levels : 0;
        }
        MobEffectInstance effect = target.getEffect(state.effect());
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    public static boolean canApply(@Nullable LivingEntity caster, LivingEntity target, SchoolState state) {
        if (target.level().isClientSide || !target.isAlive() || target.isSpectator()) return false;
        if (state != SchoolState.VEILED && caster != null && caster != target) {
            if (caster instanceof Player player && !ManipulationCombatHelper.canHarm(player, target)) return false;
            if (caster.isAlliedTo(target) || target.isAlliedTo(caster)) return false;
        }
        // A boss carries Disrupted's levels and conducts the arc, but is never interrupted, slowed or paralysed by them.
        return state != SchoolState.PRESSURE || !HemoEntityPredicates.NOBLOOD.test(target);
    }

    /**
     * Whether {@code body} is in the short interrupt of a new Disrupted level (the owner's ruling of 2026-11-27): only
     * the {@link DuctilisChargeRules#INTERRUPT_TICKS} after each level lands, never the whole state. A boss never is.
     * Both sides; a body outside school combat is never read, so no attachment is made for it.
     */
    public static boolean interrupted(LivingEntity body) {
        if (!body.isAlive() || !HemoCapabilityAccess.hasSchoolCombat(body)) return false;
        if (!body.level().isClientSide && !body.hasEffect(EffectInit.disrupted)) return false;
        SchoolCombatState.Entry entry = data(body).get(SchoolState.DISRUPTED);
        long now = body.level().getGameTime();
        return entry != null && entry.expires > now && DuctilisChargeRules.interrupted(now, entry.lastBuild)
                && !HemoEntityPredicates.isBoss(body);
    }

    /**
     * Whether a charged mob loses this swing to Disrupted's slow (2026-11-27): its debt, kept on the state's meter, grows
     * by each level's slow and a swing that fills it is lost, so the body lands {@link DuctilisChargeRules#pace} of its
     * swings. A player's attacks are slowed by the effect's attack speed instead; a boss is never slowed. Server side.
     */
    public static boolean losesSwing(LivingEntity body) {
        if (body.level().isClientSide || body instanceof Player || !body.hasEffect(EffectInit.disrupted)
                || HemoEntityPredicates.isBoss(body)) return false;
        SchoolCombatState.Entry entry = data(body).get(SchoolState.DISRUPTED);
        if (entry == null) return false;
        DuctilisChargeRules.Swing swing = DuctilisChargeRules.swing(entry.stored, entry.levels);
        entry.stored = swing.debt();
        return swing.lost();
    }

    /** Whether {@code body} carries any level of Disrupted: the charge the signal run, the Current and the arc read. */
    public static boolean charged(LivingEntity body) {
        return has(body, SchoolState.DISRUPTED);
    }

    /** A body's deepest state and how deep it reads (SS-3). */
    public record Deepest(SchoolState state, int depth) {}

    /**
     * The deepest hostile state on {@code target} as it stands now, a tie going to the state of {@code incoming}. Null
     * when the body carries none. Server side.
     */
    @Nullable
    public static Deepest deepest(LivingEntity target, @Nullable EnumBloodTemper incoming) {
        java.util.Map<SchoolState, Integer> depths = depths(target);
        SchoolState state = SchoolStateRules.deepest(depths, incoming == null ? null : primaryState(incoming));
        return state == null ? null : new Deepest(state, depths.get(state));
    }

    /**
     * Every hostile state {@code target} carries now and how deep each reads (SS-3). Veiled is never in it. Server
     * side.
     */
    public static java.util.Map<SchoolState, Integer> depths(LivingEntity target) {
        java.util.Map<SchoolState, Integer> depths = new java.util.EnumMap<>(SchoolState.class);
        long now = target.level().getGameTime();
        for (SchoolState state : SchoolStateRules.DEPTH_ORDER) {
            if (!target.hasEffect(state.effect())) continue;
            // The meters are read only for a state the body shows, so a body outside school combat gains no attachment.
            SchoolCombatState.Entry entry = state == SchoolState.NECROSIS || state == SchoolState.SEARING
                    ? data(target).get(state) : null;
            depths.put(state, SchoolStateRules.depth(state, levels(target, state),
                    entry == null ? 0 : entry.stored, entry == null ? 0 : entry.expires - now));
        }
        return depths;
    }

    /** Whether {@code caster} gorges: a player in a full Edacious set (SS-4). */
    public static boolean gorges(@Nullable net.minecraft.world.entity.Entity caster) {
        return caster instanceof Player player
                && com.vincenthuto.hemomancy.common.armor.ArmorSetHelper.hasFullEdaciousBloodlust(player);
    }

    /** The levels {@code caster} builds {@code state} to: three, or five in a full Edacious set (SS-1, and Disrupted). */
    public static int cap(@Nullable LivingEntity caster, SchoolState state) {
        return SchoolStateRules.cap(state, caster instanceof Player player
                && com.vincenthuto.hemomancy.common.armor.ArmorSetHelper.hasFullEdaciousBloodlust(player));
    }

    public static boolean apply(LivingEntity caster, LivingEntity target, SchoolState state, int duration) {
        return apply(caster, target, state, duration, 1);
    }

    public static boolean apply(@Nullable LivingEntity caster, LivingEntity target, SchoolState state, int duration, int levels) {
        SchoolHitContext hit = SchoolDamage.current();
        if (hit == null) hit = SchoolHitContext.direct(Hemomancy.rloc(state.name().toLowerCase(java.util.Locale.ROOT)),
                school(state), null, caster);
        return apply(hit, caster, target, state, duration, levels);
    }

    public static EnumBloodTemper school(SchoolState state) {
        return switch (state) {
            case PRESSURE -> EnumBloodTemper.ANIMUS;
            case NECROSIS -> EnumBloodTemper.MORTEM;
            case LODESTONE -> EnumBloodTemper.FERRIC;
            case SEARING -> EnumBloodTemper.FLAMMEUS;
            case RIME -> EnumBloodTemper.CONGEATIO;
            case DISRUPTED -> EnumBloodTemper.DUCTILIS;
            case ILLUMINATED -> EnumBloodTemper.LUX;
            case OBSCURED, VEILED -> EnumBloodTemper.TENEBRIS;
        };
    }

    public static boolean apply(SchoolHitContext hit, @Nullable LivingEntity caster, LivingEntity target,
                                SchoolState state, int duration, int added) {
        if (!canApply(caster, target, state)) return false;
        // A new hostile cast breaks concealment; unattended zone refreshes do not.
        if (caster != null && caster != target && state != SchoolState.VEILED
                && hit.kind() == SchoolHitContext.Kind.DIRECT && hit.equals(SchoolDamage.current()))
            clear(caster, SchoolState.VEILED);
        if (state == SchoolState.SEARING) {
            int rime = levels(target, SchoolState.RIME);
            if (rime > 0) {
                setLevels(target, SchoolState.RIME, SchoolStateRules.rimeAfterHeat(rime));
                return true;
            }
            if (!SchoolStateRules.mayIgnite(0, target.isInWaterOrRain(),
                    target.fireImmune() || target.hasEffect(MobEffects.FIRE_RESISTANCE))) return false;
        } else if (state == SchoolState.RIME && has(target, SchoolState.SEARING)) {
            clear(target, SchoolState.SEARING);
            return true;
        }
        SchoolCombatState data = data(target);
        SchoolCombatState.Entry old = data.get(state);
        long now = target.level().getGameTime();
        data.observe(now);
        // Disrupted always holds its own span: the old callers' 10-tick durations meant the interrupt, which each level gives.
        int ticks = state == SchoolState.DISRUPTED ? DuctilisChargeRules.DURATION_TICKS : duration > 0 ? duration : state.duration;
        // The humoral constitution: a paroxysm lays its school's states longer and deeper on a creature; a balanced
        // body sheds a creature's states sooner.
        ticks = HumoralStates.ticks(caster, target, state, ticks, hit.strength());
        int extra = HumoralStates.extraLevels(caster, target, state, hit.strength());
        SchoolCombatState.Entry entry = old == null ? new SchoolCombatState.Entry(hit, now, ticks) : old;
        int count = old == null ? 0 : old.levels;
        int next = switch (state) {
            case PRESSURE -> extra > 0 ? SchoolStateRules.build(count, 1 + extra, cap(caster, state))
                    : SchoolStateRules.pressure(count, false, cap(caster, state));
            case RIME -> hit.ability().getPath().equals("rimebound_sentence") && hit.charge() >= .99f
                    ? SchoolStateRules.sentenceLevels(count)
                    : SchoolStateRules.rime(count, added + extra, now, entry.lastBuild, cap(caster, state));
            case DISRUPTED -> SchoolStateRules.build(count, Math.max(1, added) + extra, cap(caster, state));
            default -> 1;
        };
        // A full stack (or a Rime too soon to build) is only refreshed: no new level, so no new interrupt.
        if ((state == SchoolState.RIME || state == SchoolState.DISRUPTED) && next == count && old != null) {
            entry.expires = Math.max(entry.expires, now + ticks);
            target.addEffect(new MobEffectInstance(state.effect(), ticks, entry.levels - 1, false, false, true), caster);
            data.changed();
            return true;
        }
        if (!target.canBeAffected(new MobEffectInstance(state.effect(), ticks, next - 1))) return false;
        if (!target.addEffect(new MobEffectInstance(state.effect(), ticks, next - 1, false, false, true), caster)
                && !target.hasEffect(state.effect())) return false;
        entry.levels = next;
        entry.expires = Math.max(entry.expires, now + ticks);
        entry.origin = hit;
        if (state == SchoolState.RIME || state == SchoolState.DISRUPTED) entry.lastBuild = now;
        data.put(state, entry);
        if (state == SchoolState.DISRUPTED) newCharge(caster, target, count, next, now);
        return true;
    }

    /** A new Disrupted level landed: its short interrupt, and the paralysis of reaching a full stack. Never on a boss. */
    private static void newCharge(@Nullable LivingEntity caster, LivingEntity target, int before, int after, long now) {
        if (HemoEntityPredicates.isBoss(target)) return;
        interrupt(target);
        SchoolCombatState data = data(target);
        if (DuctilisChargeRules.paralysesOnReaching(before, after, cap(caster, SchoolState.DISRUPTED), now,
                data.fullStackParalysedAt)
                && com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis.apply(target,
                        DuctilisChargeRules.FULL_PARALYSIS_TICKS))
            data.fullStackParalysedAt = now;
    }

    /** The interrupt of a new Disrupted level: the body lets go of what it was doing, and a player is told. */
    public static void interrupt(LivingEntity target) {
        holdInterrupt(target);
        if (target instanceof ServerPlayer player) PacketHandler.sendToPlayer(player, ManipulationInterruptedPacket.INSTANCE);
    }

    /** Keeps a body in its interrupt for a tick: nothing used, nothing swelled, no channel held. Sends nothing. */
    public static void holdInterrupt(LivingEntity target) {
        target.stopUsingItem();
        if (target instanceof net.minecraft.world.entity.monster.Creeper creeper && !creeper.isIgnited()) creeper.setSwellDir(-1);
        if (target instanceof ServerPlayer player) ManipulationChannelManager.stop(player, false);
    }

    public static void applyPrimary(SchoolHitContext hit, @Nullable LivingEntity caster, LivingEntity target) {
        SchoolState state = primaryState(hit.primary());
        apply(hit, caster, target, state, hit.duration(), hit.levels());
    }

    public static SchoolState primaryState(EnumBloodTemper temper) {
        return switch (temper) {
            case ANIMUS -> SchoolState.PRESSURE;
            case MORTEM -> SchoolState.NECROSIS;
            case FERRIC -> SchoolState.LODESTONE;
            case FLAMMEUS -> SchoolState.SEARING;
            case CONGEATIO -> SchoolState.RIME;
            case DUCTILIS -> SchoolState.DISRUPTED;
            case LUX -> SchoolState.ILLUMINATED;
            case TENEBRIS -> SchoolState.OBSCURED;
        };
    }

    public static void refresh(LivingEntity target, SchoolState state, int ticks) {
        var entry = data(target).get(state);
        if (entry == null || ticks <= 0) return;
        entry.expires = Math.max(entry.expires, target.level().getGameTime() + ticks);
        target.addEffect(new MobEffectInstance(state.effect(), ticks, entry.levels - 1, false, false, true));
        data(target).changed();
    }

    public static void clear(LivingEntity target, SchoolState state) {
        if (target.removeEffect(state.effect()) || !target.hasEffect(state.effect())) data(target).remove(state);
    }

    /**
     * Cuts {@code state} on {@code target} short by {@code ticks} (the vitric seed's chip, blood moveset stage 3): its
     * end and the effect's duration come in together, and a state with nothing left is cleared.
     */
    public static void shorten(LivingEntity target, SchoolState state, int ticks) {
        SchoolCombatState.Entry entry = data(target).get(state);
        MobEffectInstance effect = target.getEffect(state.effect());
        if (entry == null || effect == null || ticks <= 0) return;
        int left = effect.getDuration() - ticks;
        if (left <= 0) { clear(target, state); return; }
        int amplifier = effect.getAmplifier();
        // Replacing the effect is the only way to shorten it; removing it forgets the entry, so it is put back.
        if (!target.removeEffect(state.effect())) return;
        if (!target.addEffect(new MobEffectInstance(state.effect(), left, amplifier, false, false, true))) return;
        entry.expires = target.level().getGameTime() + left;
        data(target).put(state, entry);
    }

    public static void setLevels(LivingEntity target, SchoolState state, int levels) {
        SchoolCombatState.Entry entry = data(target).get(state);
        if (entry == null || levels <= 0) { clear(target, state); return; }
        int duration = (int)Math.max(1, entry.expires - target.level().getGameTime());
        // Replacing the effect is necessary when reducing an amplifier.
        if (target.hasEffect(state.effect()) && !target.removeEffect(state.effect())) return;
        if (!target.addEffect(new MobEffectInstance(state.effect(), duration, levels - 1, false, false, true))) return;
        entry.levels = levels;
        data(target).put(state, entry);
    }

    public static void removed(LivingEntity target, MobEffectInstance effect) {
        for (SchoolState state : SchoolState.values()) {
            if (effect.is(state.effect())) { data(target).remove(state); return; }
        }
    }
}
