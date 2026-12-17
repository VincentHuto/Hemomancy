package com.vincenthuto.hemomancy.client.event;

import java.util.List;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.CorticalStormClientState;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalCloudBanks;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalStormRules;
import com.vincenthuto.hemomancy.config.HemoClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The air of the Cortical Storm (design 2026-12-08, revision 2), after {@code RiteAirLayer}: inside a cloud bank the
 * terrain fog closes toward {@link CorticalStormRules#INSIDE_FOG_FAR} and takes the cloud's colour, pulsing with
 * flashes near by, by how deep in the bank the camera is (so flying through one never pops); within the storm's reach
 * the fog takes its violet haze, so far islands fade as far banks do, and a near strike lifts it a little. Everything
 * scales with the storm's presence.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class CorticalStormAir {
	private static final float BODY_RED = 0x0B / 255.0F;
	private static final float BODY_GREEN = 0x08 / 255.0F;
	private static final float BODY_BLUE = 0x12 / 255.0F;
	private static final float LIT_RED = 0x24 / 255.0F;
	private static final float LIT_GREEN = 0x1B / 255.0F;
	private static final float LIT_BLUE = 0x3D / 255.0F;
	private static final float FALLOFF_RED = 0xC7 / 255.0F;
	private static final float FALLOFF_GREEN = 0x7B / 255.0F;
	private static final float FALLOFF_BLUE = 0xFF / 255.0F;
	/** The storm's haze (the shader's far-cloud haze), and how far the fog takes it on. */
	private static final float HAZE_RED = 0.16F, HAZE_GREEN = 0.125F, HAZE_BLUE = 0.25F, STORM_HAZE = 0.5F;
	/** How near a strike lifts the fog, and by how much at most outside a bank. */
	private static final double FLASH_RANGE = 96.0D;
	private static final float FLASH_LIFT = 0.05F;
	/** How far a flash lifts the fog inside a bank toward its light (kept low: a glow, not a strobe). */
	private static final float INSIDE_FLASH_LIFT = 0.2F;

	private CorticalStormAir() {
	}

	/** The storm's presence where the camera stands, or 0 when it is not in the End or not drawn. */
	private static float presence(float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.level.dimension() != Level.END || !HemoClientConfig.renderCorticalStorm()
				|| !CorticalStormClientState.active()) return 0.0F;
		return CorticalStormClientState.presence(partialTick);
	}

	/** How closed the fog is by the bank the camera is deepest in: 0 outside every bank. */
	private static float closure(Vec3 camera, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		long time = mc.level == null ? 0L : mc.level.getGameTime();
		List<CorticalCloudBanks.Bank> banks = CorticalStormClientState.banks();
		float closed = 0.0F;
		for (CorticalCloudBanks.Bank bank : banks) {
			double[] centre = CorticalCloudBanks.centre(bank, CorticalStormClientState.anchorX(),
					CorticalStormClientState.anchorZ(), time, partialTick);
			double gap = camera.distanceTo(new Vec3(centre[0], centre[1], centre[2]));
			if (gap > bank.largest()) continue;
			closed = Math.max(closed, CorticalStormRules.fogClosure(
					CorticalCloudBanks.reach(bank, centre, camera.x, camera.y, camera.z)));
		}
		return closed;
	}

	@SubscribeEvent
	public static void colour(ViewportEvent.ComputeFogColor event) {
		float partialTick = (float) event.getPartialTick();
		float presence = presence(partialTick);
		if (presence <= 0.0F) return;
		Vec3 camera = event.getCamera().getPosition();
		float lift = CorticalStormClientState.flashNear(camera.x, camera.y, camera.z, FLASH_RANGE);
		float closed = closure(camera, partialTick);
		// The storm's haze, lifted toward a flash near by.
		float red = HAZE_RED + (FALLOFF_RED - HAZE_RED) * lift * FLASH_LIFT;
		float green = HAZE_GREEN + (FALLOFF_GREEN - HAZE_GREEN) * lift * FLASH_LIFT;
		float blue = HAZE_BLUE + (FALLOFF_BLUE - HAZE_BLUE) * lift * FLASH_LIFT;
		// Inside a bank: the cloud's own colour, pulsing with its flashes.
		float cloudRed = BODY_RED + (LIT_RED - BODY_RED) * 0.6F + (FALLOFF_RED - LIT_RED) * lift * INSIDE_FLASH_LIFT;
		float cloudGreen = BODY_GREEN + (LIT_GREEN - BODY_GREEN) * 0.6F + (FALLOFF_GREEN - LIT_GREEN) * lift * INSIDE_FLASH_LIFT;
		float cloudBlue = BODY_BLUE + (LIT_BLUE - BODY_BLUE) * 0.6F + (FALLOFF_BLUE - LIT_BLUE) * lift * INSIDE_FLASH_LIFT;
		red += (cloudRed - red) * closed;
		green += (cloudGreen - green) * closed;
		blue += (cloudBlue - blue) * closed;
		float mix = presence * (STORM_HAZE + (1.0F - STORM_HAZE) * closed);
		event.setRed(event.getRed() + (red - event.getRed()) * mix);
		event.setGreen(event.getGreen() + (green - event.getGreen()) * mix);
		event.setBlue(event.getBlue() + (blue - event.getBlue()) * mix);
	}

	@SubscribeEvent
	public static void distance(ViewportEvent.RenderFog event) {
		if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
		float partialTick = (float) event.getPartialTick();
		float presence = presence(partialTick);
		if (presence <= 0.0F) return;
		float closed = closure(event.getCamera().getPosition(), partialTick) * presence;
		if (closed <= 0.0F) return;
		float far = event.getFarPlaneDistance();
		float pulled = far + (CorticalStormRules.INSIDE_FOG_FAR - far) * closed;
		if (pulled >= far) return;
		event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), pulled * 0.1F));
		event.setFarPlaneDistance(pulled);
		event.setCanceled(true);
	}
}
