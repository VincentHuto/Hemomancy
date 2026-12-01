package com.vincenthuto.hemomancy.client.render.entity.misc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.SteepleFlames;
import com.vincenthuto.hemomancy.common.entity.utility.PurifyingFlameEntity;
import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/** A patch of the Steeple's cleansing flame on the ground: ghost-white tongues that shed embers and ash, then die. */
public final class PurifyingFlameRenderer extends EntityRenderer<PurifyingFlameEntity> {
	private static final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap SHED = new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();

	public PurifyingFlameRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void render(PurifyingFlameEntity entity, float yaw, float partialTick, PoseStack poses,
			MultiBufferSource buffers, int light) {
		float age = AnimationTime.age(entity, partialTick);
		float life = age / PeoplesSteepleRules.GROUND_FLAME_TICKS;
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		SteepleFlames.ground(poses, buffers, camera, entity.getPosition(partialTick),
				AnimationTime.gameTime(entity.level(), (double) partialTick), life, entity.getId() * 31);
		if (SHED.put(entity.getId(), entity.tickCount) != entity.tickCount) shed(entity);
		super.render(entity, yaw, partialTick, poses, buffers, light);
	}

	@Override
	public ResourceLocation getTextureLocation(PurifyingFlameEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}

	/** Sheds a flake or an ember now and then while it burns (once per tick, however many frames draw it). */
	private static void shed(PurifyingFlameEntity entity) {
		if (SHED.size() > 256) SHED.clear();
		if (!(entity.level() instanceof ClientLevel level) || entity.tickCount % 3 != 0) return;
		SteepleFlames.shed(level, entity.position().add(0, .3, 0), Vec3.ZERO, 1, 1);
	}
}
