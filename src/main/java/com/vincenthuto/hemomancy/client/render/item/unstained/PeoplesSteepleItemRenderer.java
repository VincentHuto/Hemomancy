package com.vincenthuto.hemomancy.client.render.item.unstained;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel;
import com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteeplePose;
import com.vincenthuto.hemomancy.client.player.WeaponStateTween;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.SteepleFlames;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleFlame;
import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleRules;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/**
 * Draws the People's Steeple: the silver and verdigris pass, then an emissive pass for the pale-blue stones. The hilt is
 * posed from the stack's mode and when it last changed, so every client sees the same draw.
 */
public class PeoplesSteepleItemRenderer extends BlockEntityWithoutLevelRenderer {
	private static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/unstained_weapons/peoples_steeple.png");
	/** The pale-blue stones glow faintly. */
	private static final ResourceLocation GLOW = Hemomancy.rloc("textures/entity/unstained_weapons/peoples_steeple_glow.png");
	private static final float GUI_SCALE = .32F;
	private static final float GUI_SPEAR_SCALE = .27F;
	/** Degrees the inventory icon's tip leans toward the eye. */
	private static final float GUI_TILT = 25F;
	/** Degrees the inventory icon turns about its blade; 90 is side-on. */
	private static final float GUI_TURN = 5F;
	/** Model pixels from the upper grip to the sword's middle: the model runs from y -57 (tip) to about 7 (pommel), set a little toward the tip so the drawn-out hilt clears the slot. */
	private static final float GUI_MIDDLE_PX = 22F;
	private static final float HELD_SCALE = .50F;
	private static final float FIRST_PERSON_SCALE = .26F;
	/**
	 * Model pixels from the upper grip toward the pommel where a sword-spear is held: on the drawn-out haft just short of
	 * the butt, so the free hand closes just behind the guard (the owner's note of 2026-11-30).
	 */
	private static final float BUTT_GRIP_PX = 14F;
	/** Where the off hand holds the sword-spear, in model pixels from the upper grip: a hand below the guard, clear of the blade in first person. */
	private static final float OFF_HAND_GRIP_PX = 8F;

	private PeoplesSteepleModel model;

	public PeoplesSteepleItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
		super(dispatcher, modelSet);
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers,
			int light, int overlay) {
		if (!(stack.getItem() instanceof PeoplesSteepleItem)) return;
		boolean gui = context == ItemDisplayContext.GUI;
		if (gui) Lighting.setupForEntityInInventory();
		float extension = extension(stack);
		PeoplesSteeplePose.apply(model(), extension);
		poses.pushPose();
		transform(context, poses, extension);
		carry(context, poses, extension);
		model().renderToBuffer(poses, buffers.getBuffer(model().renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
		model().renderToBuffer(poses, buffers.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY, -1);
		var level = Minecraft.getInstance().level;
		if (level != null && context != ItemDisplayContext.GUI) {
			float burning = SteepleFlame.remaining(stack, level.getGameTime());
			if (burning > 0) {
				SteepleFlames.blade(poses, buffers, AnimationTime.gameTime(level, (double) AnimationTime.partialTick()),
						burning);
			}
		}
		poses.popPose();
		if (gui) Lighting.setupFor3DItems();
	}

	private PeoplesSteepleModel model() {
		if (model == null) {
			model = new PeoplesSteepleModel(
					Minecraft.getInstance().getEntityModels().bakeLayer(PeoplesSteepleModel.LAYER_LOCATION));
		}
		return model;
	}

	private static float extension(ItemStack stack) {
		float target = PeoplesSteepleItem.form(stack) == SteepleForm.SPEAR ? 1 : 0;
		return WeaponStateTween.extension(stack, target, PeoplesSteepleRules.SWITCH_TICKS, AnimationTime.partialTick());
	}

	/**
	 * Held as a sword-spear, the weapon hand slides down to the butt (the lower grip, drawn out with the hilt) so the
	 * blade carries across the body ahead of the free hand; as a greatsword it is held at the upper grip.
	 */
	private static void carry(ItemDisplayContext context, PoseStack poses, float extension) {
		if (!context.firstPerson() && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
				&& context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return;
		poses.translate(0, -BUTT_GRIP_PX * extension / 16F, 0);
	}

	/**
	 * Where the busy off hand closes in the sword-spear form: forward on the haft, ahead of the weapon hand at the butt.
	 * {@code poses} is the held item's pose as the item renderer receives it, and is changed.
	 */
	public static Vector3f offHandGrip(ItemStack stack, ItemDisplayContext context, PoseStack poses) {
		transform(context, poses, extension(stack));
		carry(context, poses, extension(stack));
		return poses.last().pose().transformPosition(new Vector3f(0, OFF_HAND_GRIP_PX / 16F, 0));
	}

	/** Model y 0 is the upper grip, where the hand closes; model up is -y, so everything is turned over first. */
	private static void transform(ItemDisplayContext context, PoseStack poses, float extension) {
		poses.translate(.5F, .5F, .5F);
		poses.mulPose(Axis.XP.rotationDegrees(180.0F));
		switch (context) {
			case GUI -> {
				// Diagonal across the slot with the sword's middle on the slot's centre; the drawn-out hilt of the
				// sword-spear moves the middle toward the pommel and is drawn a little smaller to fit.
				float scale = Mth.lerp(extension, GUI_SCALE, GUI_SPEAR_SCALE);
				poses.mulPose(Axis.ZP.rotationDegrees(-45.0F));
				// Tipped toward the eye and turned partly about the blade, so the flats and the guard catch the light
				// instead of lying flat side-on (the owner's choice of 2026-11-30).
				poses.mulPose(Axis.XP.rotationDegrees(GUI_TILT));
				poses.mulPose(Axis.YP.rotationDegrees(GUI_TURN));
				poses.scale(scale, scale, scale);
				poses.translate(0, (GUI_MIDDLE_PX - BUTT_GRIP_PX * .8F * extension) / 16F, 0);
			}
			case GROUND -> {
				poses.mulPose(Axis.ZP.rotationDegrees(80.0F));
				poses.scale(.3F, .3F, .3F);
			}
			case FIXED -> {
				poses.mulPose(Axis.ZP.rotationDegrees(45.0F));
				poses.scale(.35F, .35F, .35F);
			}
			case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
				// Smaller and leaned away from the eye, so the blade rises past the hand instead of filling the view.
				poses.mulPose(Axis.YP.rotationDegrees(90.0F));
				poses.mulPose(Axis.ZP.rotationDegrees(-18.0F));
				poses.scale(FIRST_PERSON_SCALE, FIRST_PERSON_SCALE, FIRST_PERSON_SCALE);
			}
			case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
				poses.mulPose(Axis.YP.rotationDegrees(90.0F));
				poses.scale(HELD_SCALE, HELD_SCALE, HELD_SCALE);
			}
			default -> poses.scale(.4F, .4F, .4F);
		}
	}
}
