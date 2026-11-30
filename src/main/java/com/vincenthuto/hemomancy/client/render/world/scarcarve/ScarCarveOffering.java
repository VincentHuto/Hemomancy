package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import java.util.Random;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.data.ScarCarveClientData.OfferingUse;
import com.vincenthuto.hemomancy.client.render.world.BrazierFlames;
import com.vincenthuto.hemomancy.client.render.world.ItemBreakFragments;
import com.vincenthuto.hemomancy.client.render.world.rite.OfferingDissolveRules;
import com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierBlock;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The seated offering and its item fragments, from the miniature Brazier into the newly paid cut. */
final class ScarCarveOffering {
	private static final float BRAZIER_SCALE = 0.46F;
	private static final float ITEM_SCALE = 0.42F;
	private static final int FRAGMENTS = 28;
	private static final int LAND_TICKS = 24;
	private static final int FINAL_HOLD_TICKS = 32;

	@Nullable
	private static OfferingUse payment;
	private static int ticks;

	private ScarCarveOffering() {}

	static void tick(@Nullable OfferingUse consumed) {
		if (consumed != null) {
			payment = consumed;
			ticks = 0;
		} else if (payment != null) {
			ticks++;
		}
	}

	static void clear() {
		payment = null;
		ticks = 0;
	}

	static boolean holdsReturn() {
		return payment != null && payment.finished() && ticks < FINAL_HOLD_TICKS;
	}

	private static float age(float partialTick) {
		return Math.max(0.0F, ticks - 1.0F + partialTick);
	}

	static float glow(int layer, float partialTick) {
		if (payment == null || payment.layer() != layer) return 0.0F;
		float age = age(partialTick);
		float arrive = HemoEasing.smoothstep(13.0F, LAND_TICKS, age);
		float settle = HemoEasing.smoothstep(LAND_TICKS, 49.0F, age);
		return arrive * (1.0F - 0.67F * settle);
	}

	static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera, Minecraft mc,
			ScarRecipe recipe, int kept, float time, float partialTick, float reveal) {
		ScarLayers layers = recipe.layers();
		int count = layers.count();
		if (reveal <= 0.001F || kept >= count && !holdsReturn()) return;
		float age = age(partialTick);
		float spacingScale = ScarCarveOfferingLayout.scale(count);
		for (int layer = 1; layer <= count; layer++) {
			double angle = ScarCarveOfferingLayout.angle(layer, count);
			double radius = ScarCarveOfferingLayout.RADIUS;
			double rise = ScarCarveOfferingLayout.rise(angle);
			Vec3 seat = ScarCarveView.offeringSeat(radius * Math.sin(angle), rise);
			boolean dissolving = payment != null && payment.layer() == layer && age < LAND_TICKS;
			boolean lit = dissolving ? age < OfferingDissolveRules.BREAK_TICKS : layer == kept + 1;
			drawBrazier(pose, buffers, camera, mc, seat, time, reveal * spacingScale, lit);

			Vec3 at = seat.add(0.0D, (0.46D + 0.025D * Mth.sin(time * 0.09F + layer)) * spacingScale,
					-0.19D * spacingScale);
			if (dissolving) {
				Vec3 inward = new Vec3(-seat.x, 0.0D, -seat.z).normalize();
				float lift = OfferingDissolveRules.lift(Math.min(age, OfferingDissolveRules.BREAK_TICKS));
				Vec3 lifted = at.add(inward.scale(0.22D * lift)).add(0.0D, 0.18D * lift, 0.0D);
				if (lit) {
					float scale = ITEM_SCALE * spacingScale * (1.0F + 0.15F * age / OfferingDissolveRules.BREAK_TICKS);
					drawItem(pose, buffers, camera, mc, payment.stack(), lifted, scale, time, OfferingDissolveRules.strain(age));
				} else {
					drawFragments(pose, buffers, camera, mc, lifted, layers.mask(layer), age);
				}
			} else if (layer > kept) {
				ItemStack[] possible = recipe.offering(layer).getItems();
				if (possible.length > 0) {
					ItemStack stack = possible[(int) (time / 40.0F) % possible.length];
					drawItem(pose, buffers, camera, mc, stack, at, ITEM_SCALE * spacingScale * reveal, time, 0.0F);
				}
			}
		}
		buffers.endBatch();
	}

	private static void drawBrazier(PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera,
			Minecraft mc, Vec3 seat, float time, float reveal, boolean lit) {
		pose.pushPose();
		pose.translate(seat.x, seat.y - 0.175D * reveal, seat.z);
		float scale = BRAZIER_SCALE * reveal;
		pose.scale(scale, scale, scale);
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(-22.5F));
		pose.translate(-0.5D, 0.0D, -0.5D);
		var state = BlockInit.iron_brazier.get().defaultBlockState().setValue(BrazierBlock.RITUAL_PHASE, lit ? 1 : 0);
		mc.getBlockRenderer().renderSingleBlock(state, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		pose.popPose();
		if (lit) {
			pose.translate(-0.5D, 0.0D, -0.5D);
			var left = camera.getLeftVector();
			Vec3 right = new Vec3(-left.x(), 0.0D, -left.z()).normalize();
			BrazierFlames.renderDisplay(pose, buffers, right, time);
		}
		pose.popPose();
	}

	private static void drawItem(PoseStack pose, MultiBufferSource buffers, Camera camera, Minecraft mc, ItemStack stack,
			Vec3 at, float scale, float time, float strain) {
		pose.pushPose();
		pose.translate(at.x + strain * Mth.sin(time * 3.7F), at.y, at.z);
		pose.mulPose(camera.rotation());
		pose.mulPose(Axis.YP.rotationDegrees(20.0F * Mth.sin(time * 0.065F)));
		pose.mulPose(Axis.ZP.rotationDegrees(-9.0F + 120.0F * strain * Mth.sin(time * 2.9F)));
		pose.scale(scale, scale, scale);
		mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
		pose.popPose();
	}

	private static void drawFragments(PoseStack pose, MultiBufferSource buffers, Camera camera, Minecraft mc,
			Vec3 origin, long cells, float age) {
		if (cells == 0L) return;
		var sprite = mc.getItemRenderer().getModel(payment.stack(), mc.level, null, 0).getParticleIcon();
		var consumer = buffers.getBuffer(ItemBreakFragments.TYPE);
		Random random = new Random(payment.layer() * 977L);
		for (int i = 0; i < FRAGMENTS; i++) {
			int pick = random.nextInt(Long.bitCount(cells));
			long remaining = cells;
			for (int n = 0; n < pick; n++) remaining &= remaining - 1;
			int cell = Long.numberOfTrailingZeros(remaining);
			int size = ScarLayers.SIZE;
			Vec3 target = ScarCarveView.gridPoint((cell % size + 0.5D) / size, (cell / size + 0.5D) / size, 0.014D);
			float start = random.nextFloat() * 4.5F;
			float travel = 10.0F + random.nextFloat() * 3.0F;
			float twist = random.nextFloat() * Mth.TWO_PI;
			float u = random.nextFloat() * 3.0F, v = random.nextFloat() * 3.0F;
			float half = 0.026F + random.nextFloat() * 0.027F;
			float t = (age - OfferingDissolveRules.BREAK_TICKS - start) / travel;
			if (t < 0.0F || t >= 1.0F) continue;
			double bow = Math.sin(Math.PI * t) * (1.0D - t);
			Vec3 at = origin.lerp(target, HemoEasing.smoothstep(t)).add(
					bow * 0.30D * Mth.cos(twist), bow * (0.32D + 0.22D * Mth.sin(twist)), bow * 0.33D * Mth.sin(twist));
			ItemBreakFragments.draw(pose.last(), consumer, camera.rotation(), at,
					half * (1.0F - HemoEasing.smoothstep(0.68F, 1.0F, t)), sprite, u, v);
		}
	}
}
