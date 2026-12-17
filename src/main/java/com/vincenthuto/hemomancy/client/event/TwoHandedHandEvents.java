package com.vincenthuto.hemomancy.client.event;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.player.FirstPersonArm;
import com.vincenthuto.hemomancy.client.render.item.harbinger.LivingAxeItemRenderer;
import com.vincenthuto.hemomancy.client.render.item.unstained.PeoplesSteepleItemRenderer;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Vector3f;

/**
 * First person under the two-hand lock: the busy off hand's item is not drawn, and the off arm is drawn on the weapon's
 * grip instead, following the main hand's transform through every weapon-art motion. A pair worn on both hands (the
 * Living Claws) draws its main-hand stack in the off hand instead.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class TwoHandedHandEvents {
	/** The free arm drawn smaller than life, so it closes on the haft without filling the view. */
	private static final float OFF_ARM_SCALE = .62F;

	private TwoHandedHandEvents() {
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void renderHand(RenderHandEvent event) {
		var player = Minecraft.getInstance().player;
		if (player == null || !TwoHandLock.locked(player)) return;
		if (event.getHand() == InteractionHand.OFF_HAND) {
			event.setCanceled(true);
			if (TwoHandLock.mirrored(player)) drawMirrored(event, player);
			return;
		}
		if (TwoHandLock.mirrored(player)) return;
		// The Crasis Gauge's glance has the off arm up at the face; it is drawn there, not on the haft.
		if (com.vincenthuto.hemomancy.client.player.CrasisGlance.progress(event.getPartialTick()) > 0.001F) return;
		Vector3f grip = offHandGrip(event, player);
		if (grip != null) {
			FirstPersonArm.draw(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), grip,
					player.getMainArm() == HumanoidArm.LEFT, -1, OFF_ARM_SCALE);
		}
	}

	/**
	 * A pair worn on both hands: the off hand draws the main-hand stack where the off-hand item would be, posed for that
	 * hand and in its own display context, so the weapon's hand transform plays a move struck by the off hand there.
	 */
	private static void drawMirrored(RenderHandEvent event, LocalPlayer player) {
		ItemStack stack = player.getMainHandItem();
		HumanoidArm arm = player.getMainArm().getOpposite();
		boolean right = arm == HumanoidArm.RIGHT;
		PoseStack poses = event.getPoseStack();
		poses.pushPose();
		if (!IClientItemExtensions.of(stack).applyForgeHandTransform(poses, player, arm, stack, event.getPartialTick(),
				event.getEquipProgress(), 0)) {
			poses.translate(right ? .56F : -.56F, -.52F - event.getEquipProgress() * .6F, -.72F);
		}
		Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(player, stack,
				right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !right, poses,
				event.getMultiBufferSource(), event.getPackedLight());
		poses.popPose();
	}

	/** The main hand's item pose rebuilt as vanilla builds it, then the weapon's own off-hand grip read from it. */
	@Nullable
	private static Vector3f offHandGrip(RenderHandEvent event, LocalPlayer player) {
		ItemStack stack = event.getItemStack();
		HumanoidArm arm = player.getMainArm();
		boolean right = arm == HumanoidArm.RIGHT;
		var held = new PoseStack();
		if (!IClientItemExtensions.of(stack).applyForgeHandTransform(held, player, arm, stack, event.getPartialTick(),
				event.getEquipProgress(), event.getSwingProgress())) {
			return null;
		}
		var context = right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
		var mc = Minecraft.getInstance();
		mc.getItemRenderer().getModel(stack, mc.level, player, player.getId()).getTransforms().getTransform(context)
				.apply(!right, held);
		held.translate(-.5F, -.5F, -.5F);
		if (stack.getItem() instanceof PeoplesSteepleItem) return PeoplesSteepleItemRenderer.offHandGrip(stack, context, held);
		if (stack.getItem() instanceof LivingAxeItem) return LivingAxeItemRenderer.offHandGrip(stack, context, held);
		if (stack.getItem() instanceof com.vincenthuto.hemomancy.common.item.unstained.tool.SilthmereGlaiveItem) {
			return com.vincenthuto.hemomancy.client.render.item.unstained.SilthmereGlaiveItemRenderer.offHandGrip(held);
		}
		if (stack.getItem() instanceof com.vincenthuto.hemomancy.common.item.unstained.tool.UnstainedWarhammerItem) {
			return com.vincenthuto.hemomancy.client.render.item.unstained.UnstainedWarhammerItemRenderer.offHandGrip(held);
		}
		if (stack.getItem() instanceof com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonItem) {
			return com.vincenthuto.hemomancy.client.render.item.harbinger.LivingHarpoonItemRenderer.offHandGrip(stack, context, held);
		}
		if (stack.getItem() instanceof com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearItem) {
			return com.vincenthuto.hemomancy.client.render.item.harbinger.LivingSpearItemRenderer.offHandGrip(stack, context, held);
		}
		return null;
	}
}
