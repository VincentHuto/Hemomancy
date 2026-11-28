package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The row of school-state icons floating over a body: one 16-pixel icon a state it carries, side by side, each tagged
 * with its level as a Roman numeral (Lodestone's, the needles lodged in the body). The icons are the states' own mob-effect art, so the row over a mob and the
 * effect in an inventory are the same picture. Drawn from {@link WorldEffectDispatcher}.
 */
public final class SchoolStateIcons {
	private static final Map<SchoolState, RenderType> ICONS = icons();
	/** I to V, one cell each; offset toward the eye so a numeral never fights its icon for depth. */
	private static final RenderType NUMERALS = RenderType.textPolygonOffset(
			Hemomancy.rloc("textures/gui/school_state/numerals.png"));

	private record Shown(SchoolState state, int levels, float alpha) {
	}

	private SchoolStateIcons() {
	}

	private static Map<SchoolState, RenderType> icons() {
		Map<SchoolState, RenderType> types = new EnumMap<>(SchoolState.class);
		for (SchoolState state : SchoolStateIconLayout.ORDER) {
			var effect = state.effect().unwrapKey().orElseThrow().location();
			types.put(state, RenderType.text(effect.withPath(path -> "textures/mob_effect/" + path + ".png")));
		}
		return types;
	}

	public static void render(PoseStack pose, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return;
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		double time = AnimationTime.gameTime(mc.level, (double) partialTick);
		double range = SchoolStateIconLayout.RANGE * SchoolStateIconLayout.RANGE;
		var buffers = mc.renderBuffers().bufferSource();
		List<Shown> shown = new ArrayList<>();
		boolean drew = false;
		for (var entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !living.isAlive()
					|| living.position().distanceToSqr(camera) > range
					|| living == mc.player && mc.options.getCameraType().isFirstPerson()
					|| living.isInvisibleTo(mc.player)) continue;
			Map<SchoolState, SchoolCombatState.Entry> entries = SchoolStates.data(living).entries();
			if (entries.isEmpty()) continue;
			shown.clear();
			for (SchoolState state : SchoolStateIconLayout.ORDER) {
				SchoolCombatState.Entry entry = entries.get(state);
				if (entry == null || entry.expires <= time) continue;
				shown.add(new Shown(state, SchoolStateIconLayout.shown(state, entry.levels, LodgedNeedles.count(living)),
						SchoolStateIconLayout.alpha(entry.expires - time)));
			}
			if (shown.isEmpty()) continue;
			Vec3 at = living.getPosition(partialTick).subtract(camera);
			boolean named = living instanceof Player || living.hasCustomName();
			pose.pushPose();
			Vec3 plate = living.getAttachments().getNullable(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0,
					living.getViewYRot(partialTick));
			double base = plate == null ? living.getBbHeight() : plate.y;
			pose.translate(at.x + (plate == null ? 0.0D : plate.x), at.y + SchoolStateIconLayout.height(base, named),
					at.z + (plate == null ? 0.0D : plate.z));
			pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
			// As a nameplate is laid out: x to the right, y down, so the row hangs from its lower edge at y 0.
			pose.scale(SchoolStateIconLayout.PIXEL, -SchoolStateIconLayout.PIXEL, SchoolStateIconLayout.PIXEL);
			Matrix4f matrix = pose.last().pose();
			for (int i = 0; i < shown.size(); i++) {
				Shown icon = shown.get(i);
				float left = SchoolStateIconLayout.left(i, shown.size());
				int tint = FastColor.ARGB32.colorFromFloat(icon.alpha(), 1.0F, 1.0F, 1.0F);
				float inset = SchoolStateIconLayout.SOURCE_MARGIN / (float) SchoolStateIconLayout.SOURCE;
				quad(buffers.getBuffer(ICONS.get(icon.state())), matrix, left, -SchoolStateIconLayout.ICON,
						left + SchoolStateIconLayout.ICON, 0.0F, inset, inset, 1.0F - inset, 1.0F - inset, tint);
				int cell = SchoolStateIconLayout.numeral(icon.levels());
				float right = left + SchoolStateIconLayout.ICON + SchoolStateIconLayout.NUMERAL_OVERHANG;
				float bottom = SchoolStateIconLayout.NUMERAL_OVERHANG;
				quad(buffers.getBuffer(NUMERALS), matrix, right - SchoolStateIconLayout.NUMERAL_WIDTH,
						bottom - SchoolStateIconLayout.NUMERAL_HEIGHT, right, bottom,
						cell / (float) SchoolStateIconLayout.NUMERALS, 0.0F,
						(cell + 1) / (float) SchoolStateIconLayout.NUMERALS, 1.0F, tint);
			}
			pose.popPose();
			drew = true;
		}
		if (!drew) return;
		// Icons first, numerals over them.
		for (RenderType type : ICONS.values()) buffers.endBatch(type);
		buffers.endBatch(NUMERALS);
	}

	private static void quad(VertexConsumer buffer, Matrix4f matrix, float x0, float y0, float x1, float y1,
			float u0, float v0, float u1, float v1, int tint) {
		int light = LightTexture.FULL_BRIGHT;
		buffer.addVertex(matrix, x0, y0, 0.0F).setColor(tint).setUv(u0, v0).setLight(light);
		buffer.addVertex(matrix, x0, y1, 0.0F).setColor(tint).setUv(u0, v1).setLight(light);
		buffer.addVertex(matrix, x1, y1, 0.0F).setColor(tint).setUv(u1, v1).setLight(light);
		buffer.addVertex(matrix, x1, y0, 0.0F).setColor(tint).setUv(u1, v0).setLight(light);
	}
}
