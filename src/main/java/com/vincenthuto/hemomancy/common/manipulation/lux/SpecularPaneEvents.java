package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * The Specular Pane's backstop (blood moveset, stage 3): a shot about to strike a caster whose raised pane did not catch
 * it on its way in is returned at the caster's body, by the same rules and the same return as the early catch
 * ({@link SpecularPaneGuard#backstop}); a shot the pane already returned never strikes its caster. A cancelled impact
 * flies on along the velocity the return gave it.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class SpecularPaneEvents {
	private SpecularPaneEvents() {
	}

	@SubscribeEvent
	public static void onImpact(ProjectileImpactEvent event) {
		Projectile shot = event.getProjectile();
		if (shot.level().isClientSide || !(event.getRayTraceResult() instanceof EntityHitResult hit)
				|| !(hit.getEntity() instanceof ServerPlayer player)) return;
		if (SpecularPaneGuard.backstop(player, shot)) event.setCanceled(true);
	}
}
