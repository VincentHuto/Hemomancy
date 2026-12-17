package com.vincenthuto.hemomancy.common.entity.menagerie;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.entity.mob.arthropod.LanternTickEntity;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodSamplingCost;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.DonorBloodRules;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionDonor;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.VellumTransfusionSacItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.Objects;
import java.util.UUID;

public final class LivingTickTank {
    private static final double CAPACITY = 800;
    private static final int DAY = 24_000;
    private static final BloodAccounting.Source FEED = BloodAccounting.Source.of("living_tick_feed", Category.TOOL, false);
    private final LanternTickEntity tick;
    private UUID host;
    private ResourceLocation kind;
    private double blood;
    private double maturity;
    private long settled = -1;
    private long emptySince = -1;
    private int swollenTicks;
    private boolean feral;

    public LivingTickTank(LanternTickEntity tick) {
        this.tick = tick;
    }

    public void setOwner(UUID owner) {
        if (tick.tankOwner() == null) tick.setTankOwner(owner);
    }

    public boolean active() {
        return tick.tankOwner() != null && (tick.ordinaryTick()
                ? HemoCapabilityAccess.isCultivated(tick) : HemoCapabilityAccess.isVatBorn(tick));
    }

    public boolean mature() {
        return maturity >= 500;
    }

    public void tick(ServerLevel level) {
        if (!active()) return;
        settle(level.getGameTime());
        if (!feral && host != null && tick.tickCount % 20 == 0
                && level.getEntity(host) instanceof Animal animal && eligibleHost(animal)) {
            if (tick.distanceToSqr(animal) > 4) {
                if (tick.distanceToSqr(animal) <= 64) tick.getNavigation().moveTo(animal, 0.85);
            } else if (!BloodSamplingCost.recentlyDrawn(animal) && blood <= CAPACITY
                    && animal.getHealth() - 2 >= animal.getMaxHealth() * 0.5F
                    && level.getPlayerByUUID(tick.tankOwner()) instanceof ServerPlayer keeper) {
                float before = animal.getHealth();
                BloodSamplingCost.charge(keeper, animal, 2F);
                float paid = Math.max(0, before - animal.getHealth());
                if (paid > 0) {
                    HemoCapabilityAccess.addTickFeedingDamage(animal, paid);
                    add(paid * 50.0, EntityType.getKey(animal.getType()), level.getGameTime());
                }
            }
        }
        if (blood > CAPACITY && ++swollenTicks >= 200) {
            blood = 0;
            kind = null;
            emptySince = level.getGameTime();
            swollenTicks = 0;
            host = null;
            level.sendParticles(com.vincenthuto.hemomancy.common.particle.HemoParticleData.bloodCell(
                    new com.vincenthuto.hutoslib.client.particle.util.ParticleColor(142, 18, 42)), tick.getX(), tick.getY() + 0.5, tick.getZ(),
                    16, 0.8, 0.4, 0.8, 0.12);
            show(level, "burst");
        }
        if (blood <= CAPACITY) swollenTicks = 0;
        tick.setTankAppearance(active() && mature(), (float) (blood / CAPACITY));
    }

    private void settle(long now) {
        if (settled >= 0 && blood > 0) {
            long emptiedAt = settled + (long) Math.ceil(blood * DAY / 50.0);
            blood = Math.max(0, blood - Math.max(0, now - settled) * 50.0 / DAY);
            if (blood == 0) emptySince = Math.min(emptiedAt, now);
        }
        settled = now;
        if (blood <= 0) {
            kind = null;
            if (emptySince < 0) emptySince = now;
            if (mature() && now - emptySince >= DAY) {
                feral = true;
                host = null;
            }
        }
    }

    private void add(double ml, ResourceLocation incoming, long now) {
        if (!(ml > 0)) return;
        if (blood <= 0) kind = incoming;
        else if (!Objects.equals(kind, incoming)) kind = null;
        double previous = blood;
        blood += ml;
        if (previous < 720 && blood >= 720 && tick.level() instanceof ServerLevel level) show(level, "full");
        maturity = Math.min(500, maturity + ml);
        emptySince = -1;
        feral = false;
        settled = now;
        tick.setTankAppearance(mature(), (float) (blood / CAPACITY));
    }

    private boolean eligibleHost(Animal animal) {
        return animal.isAlive() && !animal.isBaby() && !animal.isInvulnerable()
                && (animal.getType() == EntityType.COW || animal.getType() == EntityType.PIG || animal.getType() == EntityType.SHEEP);
    }

    public boolean mayHandle(Player player) {
        return com.vincenthuto.hemomancy.common.tile.BloodDrawRights.isKeeperOrKin(player, tick.tankOwner());
    }

    public boolean feral() {
        return feral;
    }

    public InteractionResult use(ServerPlayer keeper, InteractionHand hand) {
        if (!active() || !com.vincenthuto.hemomancy.common.tile.BloodDrawRights.isKeeperOrKin(keeper, tick.tankOwner())) return InteractionResult.PASS;
        ItemStack stack = keeper.getItemInHand(hand);
        long now = keeper.level().getGameTime();
        settle(now);
        if (stack.is(ItemInit.sinew_cord.get())) {
            if (host != null) {
                host = null;
                tick.getNavigation().stop();
                report(keeper, "detached");
            } else {
                var choices = keeper.level().getEntitiesOfClass(Animal.class, tick.getBoundingBox().inflate(8), this::eligibleHost);
                choices.stream().filter(animal -> tick.distanceToSqr(animal) <= 64).min(Comparator.comparingDouble(tick::distanceToSqr))
                        .ifPresent(animal -> host = animal.getUUID());
                report(keeper, host == null ? "no_host" : "attached");
            }
            return InteractionResult.CONSUME;
        }
        if (stack.getItem() instanceof TransfusionDonor bag) {
            ResourceLocation source = bag.kind(stack);
            if (source == null && stack.getItem() instanceof VellumTransfusionSacItem && mature() && kind != null && blood > 0) {
                double ml = Math.min(blood, DonorBloodRules.SAC_ML);
                ItemStack filled = VellumTransfusionSacItem.filled(kind, ml, now);
                stack.shrink(1);
                if (stack.isEmpty()) keeper.setItemInHand(hand, filled);
                else if (!keeper.addItem(filled)) keeper.drop(filled, false);
                blood -= ml;
            } else if (source != null) {
                double amount = Math.min(Math.max(0, CAPACITY - blood), bag.freshMl(stack, now));
                if (amount > 0) {
                    bag.drain(stack, amount, now);
                    add(amount, source, now);
                }
            }
            report(keeper, "readout");
            return InteractionResult.CONSUME;
        }
        if (stack.isEmpty()) {
            report(keeper, blood >= 720 ? "full" : feral ? "feral" : "readout");
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public double project(ServerPlayer player, double amount) {
        if (!active() || !com.vincenthuto.hemomancy.common.tile.BloodDrawRights.isKeeperOrKin(player, tick.tankOwner()) || !HemoCapabilityAccess.getBloodVolume(player).isActive()) return 0;
        long now = player.level().getGameTime();
        settle(now);
        double paid = BloodAccounting.payUpkeep(player, Math.min(Math.max(0, CAPACITY - blood), amount), FEED, 1, false).paid();
        add(paid, null, now);
        return paid;
    }

    public double absorb(ServerPlayer player, double amount) {
        if (!active() || !mature() || !com.vincenthuto.hemomancy.common.tile.BloodDrawRights.isKeeperOrKin(player, tick.tankOwner()) || !HemoCapabilityAccess.getBloodVolume(player).isActive()) return 0;
        settle(player.level().getGameTime());
        if (kind != null) return 0;
        double moved = BloodFlowLedger.applyDirectIncome(player, HemoCapabilityAccess.getBloodVolume(player),
                "living_tick_draw", "blood_source.hemomancy.living_tick_draw", Category.TOOL, Math.min(blood, amount), 1);
        blood = Math.max(0, blood - moved);
        return moved;
    }

    private void show(ServerLevel level, String message) {
        if (level.getPlayerByUUID(tick.tankOwner()) instanceof ServerPlayer player) report(player, message);
    }

    private void report(ServerPlayer player, String message) {
        player.displayClientMessage(Component.translatable("message.hemomancy.living_tick." + message, Math.round(blood),
                kind == null ? Component.translatable("message.hemomancy.living_tick.ordinary")
                        : VellumTransfusionSacItem.kindName(kind)), true);
    }

    public void save(CompoundTag tag) {
        if (tick.tankOwner() == null) return;
        CompoundTag data = new CompoundTag();
        if (host != null) data.putUUID("Host", host);
        if (kind != null) data.putString("Kind", kind.toString());
        data.putDouble("Blood", blood);
        data.putDouble("Maturity", maturity);
        data.putLong("Settled", settled);
        data.putLong("EmptySince", emptySince);
        data.putInt("SwollenTicks", swollenTicks);
        data.putBoolean("Feral", feral);
        tag.put("LivingTank", data);
    }

    public void load(CompoundTag tag) {
        CompoundTag data = tag.getCompound("LivingTank");
        if (data.isEmpty()) return;
        host = data.hasUUID("Host") ? data.getUUID("Host") : null;
        kind = ResourceLocation.tryParse(data.getString("Kind"));
        blood = Math.clamp(data.getDouble("Blood"), 0, CAPACITY + 100);
        maturity = Math.clamp(data.getDouble("Maturity"), 0, 500);
        settled = data.getLong("Settled");
        emptySince = data.getLong("EmptySince");
        swollenTicks = data.getInt("SwollenTicks");
        feral = data.getBoolean("Feral");
        tick.setTankAppearance(mature(), (float) (blood / CAPACITY));
    }
}
