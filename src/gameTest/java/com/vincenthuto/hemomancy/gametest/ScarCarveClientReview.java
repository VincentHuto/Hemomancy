package com.vincenthuto.hemomancy.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.ChamberOfWillClientData;
import com.vincenthuto.hemomancy.client.data.ScarCarveClientData;
import com.vincenthuto.hemomancy.client.render.cinematic.CinematicShot;
import com.vincenthuto.hemomancy.client.render.world.chamberofwill.ChamberSkyCrack;
import com.vincenthuto.hemomancy.client.render.world.chamberofwill.ChamberSkyThemeRegistry;
import com.vincenthuto.hemomancy.client.render.world.scarcarve.ScarCarveView;
import com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.ChamberVisitService;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarving;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarvingRules;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Opt-in stills of the scar carve, restricted to the disposable scar-carve-review world (Tasks 6 and 8 of the
 * 2026-11-29 scar-carving plan). Task 6: the Mind Spike's crack resting under the Will default sky, resting under the
 * Mnemonic Lowtide, frozen mid-tear, and absent under the Vesper fight sky with the room still cracked. Task 8: the cut
 * opening on the crack, the brain with a tier-1 stencil, a layer half cut, a stray flashing, layer two lit after layer
 * one closed, a tier-3 scar finished, and the body kneeling seen from outside. The player is sent into their own
 * Chamber on an admin visit and the room is cracked on the server; the carve's stills set the owner's client carve
 * state directly, as the server's packet would, so they show the view without a server session. Each still is taken a
 * fixed number of ticks after the client first sees the crack. Logs {@code SCAR_CARVE_REVIEW captured N} (30, including the scalpel, catalyst fragments and finished scar) and stops
 * the client.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ScarCarveClientReview {
	private static final String PROPERTY = "hemomancy.scarCarveReview";
	/** Ticks in the Chamber before the room is cracked, past the crack's arming window so the tear plays. */
	private static final int CRACK_AFTER = 80;
	private static boolean setupQueued;
	private static int chamberTicks = -1;
	private static int crackTicks = -1;
	private static int captured;

	private ScarCarveClientReview() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("scar-carve-review")) return;
		if (mc.screen instanceof AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.setScreen(new TitleScreen());
			return;
		}
		if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
		mc.options.pauseOnLostFocus = false;
		if (mc.screen instanceof PauseScreen) mc.setScreen(null);
		if (!setupQueued) {
			setupQueued = true;
			mc.getSingleplayerServer().execute(() -> {
				ServerPlayer player = player(mc);
				HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(4);
				HemoCapabilityAccess.getBloodVolume(player).setActive(true);
				player.setGameMode(GameType.CREATIVE);
				boolean entered = ChamberVisitService.beginAdminVisit(player);
				Hemomancy.LOGGER.info("SCAR_CARVE_REVIEW setup visit={}", entered);
			});
			return;
		}
		if (!mc.level.dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)) return;
		chamberTicks++;
		if (chamberTicks == CRACK_AFTER) crackTheRoom(mc);
		if (crackTicks < 0 && chamberTicks > CRACK_AFTER && ChamberOfWillClientData.skyCracked()) crackTicks = 0;
		if (crackTicks < 0) {
			if (chamberTicks > CRACK_AFTER + 400) {
				Hemomancy.LOGGER.info("SCAR_CARVE_REVIEW the client never saw the crack; captured {}", captured);
				mc.stop();
			}
			return;
		}
		int t = crackTicks++;
		// The tear runs 50 ticks; the resting stills wait past it.
		if (t == 70) capture(mc, "crack-resting-will-default");
		if (t == 72) theme(mc, ChamberOfWillManager.THEME_MNEMONIC_LOWTIDE);
		// the seal a hidden crack plays, frozen at three moments: the whip stitch part way across the open gash, the
		// thread hauled and the lips half shut, and the shut seam cooling under the stitching
		if (t == 74) ChamberSkyCrack.holdSeal(0.3F);
		if (t == 79) capture(mc, "crack-seal-whip-stitch");
		if (t == 80) ChamberSkyCrack.holdSeal(0.58F);
		if (t == 84) capture(mc, "crack-seal-hauled");
		if (t == 85) ChamberSkyCrack.holdSeal(0.74F);
		if (t == 89) capture(mc, "crack-seal-shut");
		if (t == 90) {
			ChamberSkyCrack.holdSeal(-1.0F);
			// a hidden crack opening again: its stitching surfaced and straining, then the rip bursting through it
			ChamberSkyCrack.holdSuturedTear(0.09F);
		}
		if (t == 93) capture(mc, "crack-reopen-straining");
		if (t == 94) ChamberSkyCrack.holdSuturedTear(0.2F);
		if (t == 97) capture(mc, "crack-reopen-ripping");
		if (t == 98) ChamberSkyCrack.holdTear(-1.0F);
		if (t == 100) capture(mc, "crack-resting-mnemonic-lowtide");
		if (t == 102) {
			theme(mc, ChamberOfWillManager.THEME_WILL_DEFAULT);
			ChamberSkyCrack.holdTear(0.42F);
		}
		if (t == 130) capture(mc, "crack-mid-tear");
		if (t == 132) {
			ChamberSkyCrack.holdTear(-1.0F);
			theme(mc, ChamberOfWillManager.THEME_VESPER_FIGHT);
		}
		if (t == 160) capture(mc, "crack-absent-vesper-fight");
		if (t == 162) {
			mc.getSingleplayerServer().execute(() -> {
				ServerPlayer player = player(mc);
				ChamberOfWillManager.get(mc.getSingleplayerServer()).clearSkyThemeOverride(player);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.vivianite_scalpel.get()));
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ItemInit.scar_pattern.get()));
			});
			look(mc, OPEN_YAW, OPEN_PITCH);
		}
		if (t == 170) ScarCarveView.reviewOpening(0.7F);
		if (t == 190) capture(mc, "carve-cut-opening");
		if (t == 192) {
			ScarCarveView.reviewOpening(-1.0F);
			carve(TIER_ONE, 1, 0, 0L, 0L);
		}
		// the flight in takes 46 ticks: the brain deep inside the crack, the crack swelling, its mouth, just inside
		if (t == 198) capture(mc, "carve-flight-1-brain-in-the-crack");
		if (t == 208) capture(mc, "carve-flight-2-crack-swelling");
		if (t == 216) capture(mc, "carve-flight-3-at-the-mouth");
		if (t == 223) capture(mc, "carve-flight-4-inside-the-void");
		// the grid comes up as the view arrives over the crown
		if (t == 240) capture(mc, "carve-brain-tier1-stencil");
		if (t == 242) {
			sampleStroke(mc, 0);
			mc.options.keyUse.setDown(true);
			mc.player.startUsingItem(InteractionHand.MAIN_HAND);
		}
		if (t >= 244 && t <= 252 && t % 2 == 0) sampleStroke(mc, (t - 242) / 2);
		if (t == 256) capture(mc, "carve-scalpel-in-the-incision");
		if (t == 257) {
			mc.options.keyUse.setDown(false);
			mc.player.stopUsingItem();
		}
		if (t == 260) capture(mc, "carve-layer-half-cut");
		if (t == 262) {
			look(mc, OPEN_YAW + 6.0F, OPEN_PITCH + 4.0F);
			ScarLayers layers = layers(mc, TIER_ONE);
			carve(TIER_ONE, 1, 0, strokeMask(REVIEW_STROKE.length), 1L << groundCell(layers));
		}
		if (t == 264) capture(mc, "carve-stray-flash");
		if (t == 266) pay(mc, TIER_ONE, 1, false);
		if (t == 280) capture(mc, "carve-layer-offering-fragments");
		if (t == 294) capture(mc, "carve-layer-two-lit");
		if (t == 295) carve(TIER_TWO, 1, 0, 0L, 0L);
		if (t == 297) capture(mc, "carve-three-offering-arc");
		if (t == 298) carve(TIER_THREE, 1, 0, 0L, 0L);
		if (t == 304) capture(mc, "carve-four-offering-arc");
		if (t == 306) {
			int count = layers(mc, TIER_THREE).count();
			carve(TIER_THREE, count, count - 1, layers(mc, TIER_THREE).mask(count), 0L);
		}
		if (t == 310) capture(mc, "carve-tier3-finished");
		if (t == 311) pay(mc, TIER_THREE, layers(mc, TIER_THREE).count(), true);
		if (t == 325) capture(mc, "carve-final-catalyst-fragments");
		if (t == 340) capture(mc, "carve-final-groove-glow");
		if (t == 347) capture(mc, "carve-finished-pullback");
		if (t == 350) {
			int count = layers(mc, TIER_THREE).count();
			carve(TIER_THREE, count + 1, count, 0L, 0L);
			// from in front of the kneeling body and to its right, looking back at it
			Vec3 body = mc.player.position();
			Vec3 camera = body.add(2.2D, 1.6D, -2.8D);
			float[] look = CinematicShot.lookAngles(camera, body.add(0.0D, 0.7D, 0.0D));
			ScarCarveView.reviewShot(camera, new float[] {look[0], look[1], 0.0F});
		}
		if (t == 366) capture(mc, "carve-body-kneeling");
		if (t == 368) {
			ScarCarveView.reviewShot(null, null);
			ScarCarveClientData.set(false, null, 0, 0, 0L, 0L, 0.0F, 0.0F);
		}
		if (t == 425) openSurvivalCarve(mc);
		if (t == 490) {
			require(ScarCarveView.inside() && ScarCarveClientData.isActive(), "the server-backed survival carve arrived at the brain");
			require(mc.player.experienceLevel == 8 && mc.player.getArmorValue() > 0
					&& mc.player.getFoodData().getFoodLevel() < 20, "the survival HUD has data to draw");
			capture(mc, "carve-survival-hud-hidden");
			pressInventory();
		}
		if (t == 497) {
			require(!ScarCarveClientData.isActive() && ScarCarveView.out() && mc.screen == null,
					"E started the server-confirmed return flight without opening inventory");
			capture(mc, "carve-withdraw-key-return");
			pressInventory();
		}
		if (t == 549) {
			require(!ScarCarveView.out() && mc.screen == null, "the camera returned without a queued inventory screen");
			capture(mc, "carve-survival-hud-restored");
			pressInventory();
		}
		if (t == 553) {
			require(mc.screen instanceof InventoryScreen, "E opens normal inventory after returning");
			Hemomancy.LOGGER.info("SCAR_CARVE_REVIEW verified server withdrawal and restored inventory binding");
			Hemomancy.LOGGER.info("SCAR_CARVE_REVIEW captured {}", captured);
			mc.stop();
		}
	}

	private static void pressInventory() {
		KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_E));
	}

	private static void require(boolean condition, String description) {
		if (!condition) throw new IllegalStateException("SCAR_CARVE_REVIEW " + description);
	}

	private static void openSurvivalCarve(Minecraft mc) {
		mc.getSingleplayerServer().execute(() -> {
			ServerPlayer player = player(mc);
			player.setGameMode(GameType.SURVIVAL);
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			player.setExperienceLevels(8);
			player.getFoodData().setFoodLevel(13);
			HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(500.0D);
			player.setItemInHand(InteractionHand.OFF_HAND, ItemScarPattern.createTemplatePattern(TIER_ONE));

			ChamberOfWillManager manager = ChamberOfWillManager.get(player.getServer());
			BlockPos bowl = manager.cellPos(manager.idFor(player.getUUID())).offset(2, 1, 0);
			var level = player.serverLevel();
			level.setBlockAndUpdate(bowl, BlockInit.iron_brazier.get().defaultBlockState().setValue(BrazierBlock.RITUAL_PHASE, 1));
			ItemStack offering = ItemScarPattern.getRecipeForScarId(TIER_ONE, level).offering(1).getItems()[0].copyWithCount(1);
			require(level.getBlockEntity(bowl) instanceof IronBrazierBlockEntity brazier
					&& (ItemStack.isSameItemSameComponents(brazier.getOfferingForMatching(), offering)
						|| brazier.insertOffering(null, offering)), "the survival review has a lit offering");
			require(ScarCarving.begin(player), "the server started the survival review carve");
		});
	}

	private static final ResourceLocation TIER_ONE = Hemomancy.rloc("scar_blight");
	private static final ResourceLocation TIER_TWO = Hemomancy.rloc("scar_marrow");
	private static final ResourceLocation TIER_THREE = Hemomancy.rloc("scar_chimera");
	/** The look the carve opens on: the crack's centre. */
	private static final float OPEN_YAW = 180.0F;
	private static final float OPEN_PITCH = -30.0F;

	/** The owner's carve state as the server's packet would set it, centred on the opening look. */
	private static void carve(ResourceLocation scar, int layer, int kept, long opened, long strays) {
		ScarCarveClientData.set(true, scar, layer, kept, opened, strays, OPEN_YAW, OPEN_PITCH);
	}

	private static void pay(Minecraft mc, ResourceLocation scar, int layer, boolean finish) {
		var recipe = ItemScarPattern.getRecipeForScarId(scar, mc.level);
		ItemStack stack = recipe.offering(layer).getItems()[0];
		ScarCarveClientData.set(!finish, scar, finish ? 0 : layer + 1, layer, 0L, 0L, OPEN_YAW, OPEN_PITCH, stack);
	}

	private static void look(Minecraft mc, float yaw, float pitch) {
		mc.player.setYRot(yaw);
		mc.player.setXRot(pitch);
		mc.player.yRotO = yaw;
		mc.player.xRotO = pitch;
	}

	private static ScarLayers layers(Minecraft mc, ResourceLocation scar) {
		ScarRecipe recipe = ItemScarPattern.getRecipeForScarId(scar, mc.level);
		if (recipe == null) throw new IllegalStateException("SCAR_CARVE_REVIEW no recipe for " + scar);
		return recipe.layers();
	}

	private static final int[] REVIEW_STROKE = {3, 10, 17, 25, 34, 35};

	private static void sampleStroke(Minecraft mc, int sample) {
		int cell = REVIEW_STROKE[sample];
		float u = (cell % ScarLayers.SIZE + 0.5F) / ScarLayers.SIZE;
		float v = (cell / ScarLayers.SIZE + 0.5F) / ScarLayers.SIZE;
		look(mc, OPEN_YAW + (u - 0.5F) * ScarCarvingRules.YAW_SPAN,
				OPEN_PITCH + (v - 0.5F) * ScarCarvingRules.PITCH_SPAN);
		carve(TIER_ONE, 1, 0, strokeMask(sample + 1), 0L);
	}

	private static long strokeMask(int count) {
		long mask = 0L;
		for (int sample = 0; sample < count; sample++) mask |= 1L << REVIEW_STROKE[sample];
		return mask;
	}

	/** A cell of uncut ground near the grid's middle, for a stray. */
	private static int groundCell(ScarLayers layers) {
		for (int cell : new int[] {27, 28, 35, 36, 19, 20, 43, 44}) {
			if (layers.layerAt(cell) == 0) return cell;
		}
		for (int cell = 0; cell < 64; cell++) {
			if (layers.layerAt(cell) == 0) return cell;
		}
		return 0;
	}

	/** Under the Will default sky, stand at the Arbor's entry facing it, and crack the room as the Spike would. */
	private static void crackTheRoom(Minecraft mc) {
		mc.getSingleplayerServer().execute(() -> {
			ServerPlayer player = player(mc);
			ChamberOfWillManager manager = ChamberOfWillManager.get(mc.getSingleplayerServer());
			manager.setSkyThemeOverride(player, ChamberOfWillManager.THEME_WILL_DEFAULT);
			BlockPos cell = manager.cellPos(manager.idFor(player.getUUID()));
			player.teleportTo(player.serverLevel(), cell.getX() + 0.5D, cell.getY() + 1.0D, cell.getZ() + 3.0D,
					180.0F, -14.0F);
			boolean fresh = manager.crackSky(player.getUUID());
			manager.ensureArborOfWill(player.serverLevel(), player.getUUID());
			manager.syncTo(player);
			Hemomancy.LOGGER.info("SCAR_CARVE_REVIEW cracked fresh={} skyCracked={}", fresh,
					manager.skyCracked(player.getUUID()));
		});
	}

	private static void theme(Minecraft mc, ResourceLocation theme) {
		mc.getSingleplayerServer().execute(() -> ChamberOfWillManager.get(mc.getSingleplayerServer())
				.setSkyThemeOverride(player(mc), theme));
	}

	private static ServerPlayer player(Minecraft mc) {
		return mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
	}

	private static void capture(Minecraft mc, String name) {
		captured++;
		Hemomancy.LOGGER.info("SCAR_CARVE_REVIEW {} theme={} skyCracked={} showsCrack={} yaw={} pitch={} carve={} out={}",
				name, ChamberSkyThemeRegistry.activeTheme().id(), ChamberOfWillClientData.skyCracked(),
				ChamberSkyThemeRegistry.showsCrack(), mc.player.getYRot(), mc.player.getXRot(),
				ScarCarveClientData.isActive(), ScarCarveView.out());
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
				message -> Hemomancy.LOGGER.info("SCAR_CARVE_REVIEW {}", message.getString()));
	}
}
