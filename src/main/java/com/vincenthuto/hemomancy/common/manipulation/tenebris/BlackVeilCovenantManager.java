package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.*;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class BlackVeilCovenantManager {
	private static final List<Entry> VEILS = new ArrayList<>();

	private BlackVeilCovenantManager() {
	}

	public static void clearSessionState() {
		VEILS.clear();
	}

	public static void addVeil(ServerLevel level, BlockPos center, double radius, int durationTicks, UUID owner) {
		VEILS.add(new Entry(level.dimension(), center.immutable(), radius, level.getGameTime() + durationTicks, owner,
                SchoolDamage.context(ManipulationInit.black_veil_covenant.get(), level.getPlayerByUUID(owner))));
	}

	/** Whether the caster's own covenant still stands anywhere; a recast would only stack a second veil. */
	public static boolean hasActiveVeil(net.minecraft.world.entity.player.Player player) {
		long now = player.level().getGameTime();
		return VEILS.stream().anyMatch(entry -> entry.owner.equals(player.getUUID()) && now <= entry.expiryTick);
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		long now = player.level().getGameTime();
		boolean protectedByOwnVeil = VEILS.stream().anyMatch(entry -> entry.owner.equals(player.getUUID())
				&& entry.dimension.equals(player.level().dimension()) && now <= entry.expiryTick
				&& entry.contains(player.blockPosition()));
		if (!protectedByOwnVeil) return;
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 25, 1, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 25, 0, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 0, false, true));
	}

	public static boolean isSyntheticDarkness(Level level, BlockPos pos) {
        if (com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents.isEclipseDarkness(level, pos)) return true;
		long now = level.getGameTime();
		for (Entry entry : VEILS) {
			if (entry.dimension.equals(level.dimension()) && now <= entry.expiryTick && entry.contains(pos)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether {@code pos} is dark enough for a Tenebris reader that names its light limit. Since the blood moveset (stage
	 * 3) the synthetic part is {@link TenebrisShade}'s, so a hung field and a carried dome count as a veil or a well does.
	 */
	public static boolean isDarkEnough(Level level, BlockPos pos, int maxLightLevel) {
		return ShadeRules.dark(level.getMaxLocalRawBrightness(pos), maxLightLevel, TenebrisShade.synthetic(level, pos));
	}

	@SubscribeEvent
	public static void onLevelTick(LevelTickEvent.Post event) {
		if (!(event.getLevel() instanceof ServerLevel level)) return;
		long now = level.getGameTime();
		Iterator<Entry> iterator = VEILS.iterator();
		while (iterator.hasNext()) {
			Entry entry = iterator.next();
			if (entry.dimension.equals(level.dimension()) && now > entry.expiryTick) {
				iterator.remove();
            } else if (entry.dimension.equals(level.dimension()) && now % 5 == 0) {
                var owner = level.getPlayerByUUID(entry.owner);
                if (owner != null) for (var target : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                        new net.minecraft.world.phys.AABB(entry.center).inflate(entry.radius),
                        entity -> entry.contains(entity.blockPosition())
                                && com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.canHarm(owner, entity))) {
                    SchoolStates.apply(entry.hit, owner, target, SchoolState.OBSCURED, 25, 1);
                }
            }
		}
	}

	private record Entry(ResourceKey<Level> dimension, BlockPos center, double radius, long expiryTick, UUID owner, SchoolHitContext hit) {
		boolean contains(BlockPos pos) {
			double dx = pos.getX() + 0.5 - (center.getX() + 0.5);
			double dy = pos.getY() + 0.5 - (center.getY() + 1.0);
			double dz = pos.getZ() + 0.5 - (center.getZ() + 0.5);
			return dx * dx + dy * dy + dz * dz <= radius * radius;
		}
	}
}
