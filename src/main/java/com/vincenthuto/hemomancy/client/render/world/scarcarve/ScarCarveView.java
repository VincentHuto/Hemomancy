package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import java.util.Set;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.ChamberOfWillClientData;
import com.vincenthuto.hemomancy.client.data.ScarCarveClientData;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.cinematic.CameraTakeover;
import com.vincenthuto.hemomancy.client.render.cinematic.CinematicShot;
import com.vincenthuto.hemomancy.client.render.world.chamberofwill.ChamberSkyCrack;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.carve.ChamberCrackRules;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarvingRules;
import com.vincenthuto.hemomancy.common.entity.utility.ArborOfWillEntity;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.VivianiteScalpelItem;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.scar.ScarCarveWithdrawPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * The owner's view during a scar carve (2026-11-29). While {@link ScarCarveClientData} holds an open carve the camera
 * leaves the body and flies into the crack. The brain hangs {@link #REACH} blocks out along the crack's direction from
 * the eye, so it is seen deep inside the open crack, dead centre, from the first frame. The view flies at it: the
 * crack swells until its mouth passes the edges of the screen ({@link #PASS} of the way), and only then is the sky
 * the void's own; the Chamber falls away behind, and the view rises over the brain and tips down onto it. It flies
 * back out the same way when the carve ends.
 * The body stays in the Chamber, kneeling. While the view is out the mouse turns the look only inside the carve's
 * window ({@link #turn}), which is the blade's aim the server reads; movement is held (sneak passes, so the player can
 * withdraw), the gameplay HUD layers over the grid hide, and the camera is borrowed into third person so the body is drawn and the
 * first-person hand is not. It also widens the sky's crack while the opening cut is held on it, and seals it as the
 * view comes back.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ScarCarveView {
	/** How far out along the crack's direction the brain hangs from the eye the carve opened at. */
	public static final double REACH = 48.0D;
	/** Ticks of the flight in through the crack to the brain, and of the flight home. */
	private static final int FLIGHT_TICKS = 46;
	/** The share of the flight at which the view passes the crack's mouth, into the void. */
	private static final float PASS = 0.58F;
	/** The share of the flight, past the mouth, over which the crack's inside gives way to the void's own sky. */
	private static final float VEIL = 0.12F;
	/** How near the crack's plane has come by its mouth, as a share of its resting distance: its lips are off screen. */
	private static final double MOUTH_NEAR = 0.02D;
	/** The flight's line bends up over the room on its way out, and comes at the brain from this far short of it. */
	private static final double FLIGHT_LIFT = 5.0D;
	private static final double FLIGHT_SHORT = 9.0D;
	/** How wide of the Arbor's trunk the flight passes when the Arbor stands in its way, and how far it looks for one. */
	private static final double ARBOR_CLEAR = 4.5D;
	private static final double ARBOR_SEARCH = 24.0D;
	/** The 8x8 grid's side across the crown, in blocks: a cell is a quarter block. */
	public static final double GRID = 2.0D;
	/** How high the grid floats over the analytic crown, clear of the voxels. */
	static final double GRID_LIFT = 2.0D / 16.0D;
	/** The camera over the brain: above its crown, and back toward the viewer's side (+z). */
	private static final double VIEW_HEIGHT = 3.0D;
	private static final double VIEW_BACK = 1.3D;
	private static final double DEGREES_PER_UNIT = 0.15D;
	/** The crosshair's readouts go too: the look still points at the Arbor, whose fruit names would sit on the grid. */
	private static final Set<ResourceLocation> HIDDEN = Set.of(VanillaGuiLayers.HOTBAR, VanillaGuiLayers.CROSSHAIR,
			VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.FOOD_LEVEL,
			VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.SELECTED_ITEM_NAME,
			Hemomancy.rloc("arbor_fruit_name"), Hemomancy.rloc("verb_preview"));
	/** Labels that sit over the crack while the opening cut is held on it (the Arbor stands between it and the eye). */
	private static final Set<ResourceLocation> HIDDEN_WHILE_OPENING = Set.of(Hemomancy.rloc("arbor_fruit_name"),
			Hemomancy.rloc("verb_preview"));
	/** How far the crack is held open this tick, 0 to 1. */
	private static float opening;

	/** Ticks of the flight: up to {@link #FLIGHT_TICKS} going in, back down to 0 coming home. */
	private static int glide;
	/** The camera has left the body: out, over the brain, or on its way back. */
	private static boolean out;
	@Nullable
	private static Vec3 brain;
	/** The unit way from the eye to the brain: the crack's own direction. */
	private static Vec3 way = Vec3.ZERO;
	/** How far aside the flight's first bend is pulled, so the line swings round the Arbor and not through it. */
	private static Vec3 swerve = Vec3.ZERO;
	/** The camera type the view borrowed third person from; null when it holds none. */
	@Nullable
	private static CameraType heldType;
	/** The blade's recent tips while it is down, newest first, {u, v}. */
	private static final ScarCarveStroke STROKE = new ScarCarveStroke();
	private static boolean bladeArmed;
	@Nullable
	private static ResourceLocation carvingScar;
	private static float previousPressure;
	private static float pressure;

	/** Review stills only: a fixed opening of the crack, and a fixed camera; negative and null let them go. */
	private static float reviewOpening = -1.0F;
	@Nullable
	private static Vec3 reviewShotPosition;
	@Nullable
	private static float[] reviewShotAngles;

	/** The carve's hold on the camera, second of {@code CameraTakeovers}. */
	public static final CameraTakeover TAKEOVER = new CameraTakeover() {
		@Override
		public Vec3 position(float partialTick) {
			return cameraPosition(partialTick);
		}

		@Override
		public float[] angles(float partialTick) {
			return cameraAngles(partialTick);
		}
	};

	private ScarCarveView() {
	}

	/** Consume the inventory binding before vanilla handles it. E is its default. */
	@SubscribeEvent
	public static void withdrawKey(ClientTickEvent.Pre event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null || (!out && !ScarCarveClientData.isActive())) return;
		if (!mc.options.keyInventory.consumeClick()) return;
		while (mc.options.keyInventory.consumeClick()) {
			// Ignore any additional presses queued in the same frame.
		}
		if (ScarCarveClientData.isActive()) {
			mc.options.keyUse.setDown(false);
			while (mc.options.keyUse.consumeClick()) {
				// Clear a queued scalpel stroke before requesting withdrawal.
			}
			PacketHandler.sendToServer(ScarCarveWithdrawPacket.INSTANCE);
		}
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			reset(mc);
			return;
		}
		// the cuts' flashes are timed on the world's clock, so they hold under /tick freeze
		boolean worldTicks = AnimationTime.worldTicks();
		if (worldTicks) ScarCarveClientData.tick();
		boolean active = ScarCarveClientData.isActive();
		ResourceLocation scar = ScarCarveClientData.scarId();
		if (scar != null && !scar.equals(carvingScar)) {
			ScarCarveOffering.clear();
			STROKE.clear();
			bladeArmed = false;
			previousPressure = pressure = 0.0F;
		}
		carvingScar = scar;
		if (active && !out) begin(mc, player);
		if (worldTicks && out) ScarCarveOffering.tick(ScarCarveClientData.pollOffering());
		if (active) {
			glide = Math.min(FLIGHT_TICKS, glide + 1);
		} else if (out && !ScarCarveOffering.holdsReturn()) {
			glide = Math.max(0, glide - 1);
			if (glide == 0) finish(mc);
		}
		if (out && mc.options.getCameraType().isFirstPerson()) borrowCamera(mc);
		opening = crackOpening(mc, player);
		ChamberSkyCrack.open(opening);
		followBlade(mc, player, active, worldTicks);
		if (worldTicks) ScarCarveRenderer.tick(mc);
		ScarCarveSounds.tick(mc, worldTicks);
	}

	private static void begin(Minecraft mc, LocalPlayer player) {
		double[] dir = ChamberCrackRules.direction(ChamberCrackRules.YAW, ChamberCrackRules.PITCH);
		way = new Vec3(dir[0], dir[1], dir[2]);
		// straight out along the crack's direction from the eye: the brain is what the crack opens onto
		brain = player.getEyePosition().add(way.scale(REACH));
		swerve = swerveRound(mc, player.getEyePosition());
		out = true;
		glide = 0;
		borrowCamera(mc);
		ChamberSkyCrack.flight(ScarCarveView::crackFlight);
	}

	private static void finish(Minecraft mc) {
		out = false;
		brain = null;
		glide = 0;
		ScarCarveOffering.clear();
		STROKE.clear();
		bladeArmed = false;
		previousPressure = pressure = 0.0F;
		releaseCamera(mc);
		ChamberSkyCrack.flight(null);
	}

	private static void reset(Minecraft mc) {
		if (out || heldType != null) finish(mc);
		glide = 0;
		opening = 0.0F;
		carvingScar = null;
		ScarCarveSounds.reset();
	}

	private static void borrowCamera(Minecraft mc) {
		CameraType type = mc.options.getCameraType();
		if (!type.isFirstPerson()) return;
		if (heldType == null) heldType = type;
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
	}

	private static void releaseCamera(Minecraft mc) {
		if (heldType == null) return;
		if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(heldType);
		heldType = null;
	}

	/**
	 * The crack opens as the cut is held on it, stays open while the view is out, and seals as the view comes back
	 * out through its mouth to the body.
	 */
	private static float crackOpening(Minecraft mc, LocalPlayer player) {
		if (reviewOpening >= 0.0F) return reviewOpening;
		if (out) return ScarCarveClientData.isActive() ? 1.0F : HemoEasing.clamp01(glide / (FLIGHT_TICKS * PASS));
		if (!player.isUsingItem() || !(player.getUseItem().getItem() instanceof VivianiteScalpelItem)) return 0.0F;
		if (!mc.level.dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL) || !ChamberOfWillClientData.skyCracked()
				|| !ChamberCrackRules.aimed(player.getYRot(), player.getXRot())) return 0.0F;
		return HemoEasing.clamp01(player.getTicksUsingItem() / (float) ScarCarvingRules.OPEN_TICKS);
	}

	private static void followBlade(Minecraft mc, LocalPlayer player, boolean active, boolean worldTicks) {
		boolean usingScalpel = player.isUsingItem() && player.getUseItem().getItem() instanceof VivianiteScalpelItem;
		if (active && !usingScalpel) bladeArmed = true;
		if (!worldTicks) return;
		previousPressure = pressure;
		boolean down = over() && bladeArmed && usingScalpel;
		pressure = Mth.clamp(pressure + (down ? 0.55F : -0.55F), 0.0F, 1.0F);
		if (down) {
			float[] tip = tip(player.getYRot(), player.getXRot());
			STROKE.record(ScarCarvingRules.cell(tip[0], tip[1]), ScarCarveRenderer.cuttableCells(mc));
		} else {
			STROKE.lift();
		}
	}

	/** The blade's tip on the grid for this look, {u, v} in 0..1, as the server reads it. */
	static float[] tip(float yaw, float pitch) {
		return ScarCarvingRules.tip(ScarCarveClientData.yaw0(), ScarCarveClientData.pitch0(), yaw, pitch);
	}

	// ---------------------------------------------------------------- camera

	/** How far the flight has come, 0 at the eye and 1 over the brain. */
	static float progress(float partialTick) {
		if (!out) return 0.0F;
		float ticks = ScarCarveClientData.isActive() || ScarCarveOffering.holdsReturn()
				? glide + partialTick : glide - partialTick;
		return HemoEasing.clamp01(ticks / FLIGHT_TICKS);
	}

	@Nullable
	private static Vec3 cameraPosition(float partialTick) {
		if (reviewShotPosition != null) return reviewShotPosition;
		LocalPlayer player = Minecraft.getInstance().player;
		if (!out || brain == null || player == null) return null;
		return flightPoint(player.getEyePosition(partialTick), HemoEasing.easeInOutCubic(progress(partialTick)));
	}

	/**
	 * The Arbor usually stands between the eye and the crack. When the straight way out would pass within
	 * {@link #ARBOR_CLEAR} of its trunk, this is how far aside the flight's first bend must be pulled for the line to
	 * clear it, on whichever side of the trunk the eye already leans to. The view keeps looking at the brain and the
	 * crack stays round it, so the flight reads as a sweep past the tree and into the wound.
	 */
	private static Vec3 swerveRound(Minecraft mc, Vec3 eye) {
		ArborOfWillEntity arbor = null;
		double nearest = Double.MAX_VALUE;
		for (ArborOfWillEntity found : mc.level.getEntitiesOfClass(ArborOfWillEntity.class,
				new AABB(eye, eye).inflate(ARBOR_SEARCH))) {
			double distance = found.distanceToSqr(eye);
			if (distance < nearest) {
				nearest = distance;
				arbor = found;
			}
		}
		double flat = Math.sqrt(way.x * way.x + way.z * way.z);
		if (arbor == null || flat < 1.0E-4D) return Vec3.ZERO;
		double fx = way.x / flat, fz = way.z / flat;
		double wx = arbor.getX() - eye.x, wz = arbor.getZ() - eye.z;
		double along = wx * fx + wz * fz;
		if (along <= 0.0D) return Vec3.ZERO;
		double px = wx - fx * along, pz = wz - fz * along;
		double off = Math.sqrt(px * px + pz * pz);
		if (off >= ARBOR_CLEAR) return Vec3.ZERO;
		// away from the trunk; dead on, to the right of the way out
		double sx = off > 0.05D ? -px / off : -fz, sz = off > 0.05D ? -pz / off : fx;
		// the first bend's pull on the line where it passes the trunk, from the curve's own weights
		double t = Math.min(0.33D, along / (flat * REACH));
		double pull = Math.max(0.12D, 3.0D * (1.0D - t) * (1.0D - t) * t);
		double aside = Math.min(22.0D, (ARBOR_CLEAR - off) / pull);
		return new Vec3(sx * aside, 0.0D, sz * aside);
	}

	/**
	 * The flight's line: out from the eye along the crack's way, lifting over the room and swinging round the Arbor,
	 * on at the brain from short of it, then up and over to the point above its crown. One curve, so the view never
	 * stops or turns a corner.
	 */
	private static Vec3 flightPoint(Vec3 eye, double t) {
		Vec3 end = viewPoint(brain);
		Vec3 lift = eye.add(way.scale(REACH * 0.33D)).add(0.0D, FLIGHT_LIFT, 0.0D).add(swerve);
		Vec3 near = brain.subtract(way.scale(FLIGHT_SHORT)).add(0.0D, FLIGHT_LIFT, 0.0D);
		double u = 1.0D - t;
		double a = u * u * u, b = 3.0D * u * u * t, c = 3.0D * u * t * t, d = t * t * t;
		return new Vec3(a * eye.x + b * lift.x + c * near.x + d * end.x, a * eye.y + b * lift.y + c * near.y + d * end.y,
				a * eye.z + b * lift.z + c * near.z + d * end.z);
	}

	@Nullable
	private static float[] cameraAngles(float partialTick) {
		if (reviewShotAngles != null) return reviewShotAngles;
		LocalPlayer player = Minecraft.getInstance().player;
		Vec3 camera = cameraPosition(partialTick);
		if (!out || brain == null || player == null || camera == null) return null;
		// the view turns from the player's own look onto the brain inside the crack, and holds it all the way in
		float[] look = CinematicShot.lookAngles(camera, brain.add(0.0D, ScarCarveBrain.top(0.0D, 0.0D), 0.0D));
		float turned = HemoEasing.smoothstep(0.0F, 0.3F, progress(partialTick));
		float yaw = Mth.rotLerp(turned, player.getViewYRot(partialTick), look[0]);
		float pitch = Mth.lerp(turned, player.getViewXRot(partialTick), look[1]);
		return new float[] {yaw, pitch, 0.0F};
	}

	/**
	 * Where the sky's crack is drawn during the flight: aimed from the camera at the brain, so the brain stays inside
	 * it; brought near faster and faster until its lips leave the screen at the mouth; then thinned away over the
	 * void's sky. Null once the view is home.
	 */
	@Nullable
	private static float[] crackFlight(float partialTick) {
		Vec3 camera = cameraPosition(partialTick);
		if (!out || brain == null || camera == null || reviewShotPosition != null) return null;
		float p = progress(partialTick);
		if (p <= 0.0F) return null;
		Vec3 aim = brain.subtract(camera).normalize();
		double through = Math.pow(HemoEasing.clamp01(p / PASS), 1.7D);
		float near = (float) Math.pow(MOUTH_NEAR, through);
		float veil = 1.0F - HemoEasing.clamp01((p - PASS) / VEIL);
		return new float[] {(float) aim.x, (float) aim.y, (float) aim.z, near, veil};
	}

	/** Places the arc parallel to the carving camera's view, with its ends alongside the upper cortex. */
	static Vec3 offeringSeat(double x, double rise) {
		double length = Math.hypot(VIEW_HEIGHT, VIEW_BACK);
		return new Vec3(x, ScarCarveBrain.top(0.0D, 0.0D) + 0.04D + rise * VIEW_BACK / length,
				-0.75D - rise * VIEW_HEIGHT / length);
	}

	private static Vec3 viewPoint(Vec3 brainCentre) {
		return brainCentre.add(0.0D, ScarCarveBrain.top(0.0D, 0.0D) + VIEW_HEIGHT, VIEW_BACK);
	}

	// ---------------------------------------------------------------- the blade's window

	/**
	 * One frame's mouse turn, in {@code Entity.turn} units, held inside the carve's window: the look may turn no further
	 * than half of {@link ScarCarvingRules#YAW_SPAN} and {@link ScarCarvingRules#PITCH_SPAN} from the look the carve
	 * opened on. Outside a carve the turn passes untouched.
	 */
	public static double[] turn(double yaw, double pitch) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || !ScarCarveClientData.isActive()) return new double[] {yaw, pitch};
		double yawOffset = Mth.wrapDegrees(player.getYRot() - ScarCarveClientData.yaw0());
		double pitchOffset = player.getXRot() - ScarCarveClientData.pitch0();
		double allowedYaw = clampTurn(yawOffset, yaw * DEGREES_PER_UNIT, ScarCarvingRules.YAW_SPAN * 0.5D);
		double allowedPitch = clampTurn(pitchOffset, pitch * DEGREES_PER_UNIT, ScarCarvingRules.PITCH_SPAN * 0.5D);
		return new double[] {allowedYaw / DEGREES_PER_UNIT, allowedPitch / DEGREES_PER_UNIT};
	}

	/**
	 * How much of a turn of {@code degrees} the look may take from {@code offset} degrees off the window's centre, so it
	 * ends within {@code half} of it. A look already outside may only turn back toward the window.
	 */
	static double clampTurn(double offset, double degrees, double half) {
		double wanted = offset + degrees;
		double held = Math.max(-half, Math.min(half, wanted));
		if (offset > half) held = Math.min(offset, held);
		if (offset < -half) held = Math.max(offset, held);
		return held - offset;
	}

	// ---------------------------------------------------------------- the body and the HUD

	@SubscribeEvent
	public static void holdInput(MovementInputUpdateEvent event) {
		if (!out && !ScarCarveClientData.isActive()) return;
		Input input = event.getInput();
		input.forwardImpulse = 0.0F;
		input.leftImpulse = 0.0F;
		input.up = input.down = input.left = input.right = false;
		input.jumping = false;
		// Sneak still withdraws alongside the inventory key.
	}

	@SubscribeEvent
	public static void hideHud(RenderGuiLayerEvent.Pre event) {
		if (out && HIDDEN.contains(event.getName())) event.setCanceled(true);
		else if (opening > 0.0F && HIDDEN_WHILE_OPENING.contains(event.getName())) event.setCanceled(true);
	}

	@SubscribeEvent
	public static void onClone(ClientPlayerNetworkEvent.Clone event) {
		ScarCarveClientData.playerCloned();
		reset(Minecraft.getInstance());
	}

	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		ScarCarveClientData.clear();
		ScarCarveRenderer.clearCaches();
		reset(Minecraft.getInstance());
	}

	@SubscribeEvent
	public static void onLevelUnload(LevelEvent.Unload event) {
		if (!event.getLevel().isClientSide()) return;
		ScarCarveClientData.levelUnloaded();
		ScarCarveRenderer.clearCaches();
		reset(Minecraft.getInstance());
	}

	// ---------------------------------------------------------------- read by the renderer and the sky

	/** Whether the camera has left the body. */
	public static boolean out() {
		return out;
	}

	/**
	 * Whether the view is past the crack's mouth, inside it: from there the sky is the void's own. Before it (and
	 * again on the way home) the Chamber's sky stands, and the void shows only through the crack.
	 */
	public static boolean inside() {
		return out && progress(AnimationTime.partialTick()) >= PASS;
	}

	/** Whether the crack's inside is still thinning away over the void, just past its mouth. */
	public static boolean passing() {
		return out && progress(AnimationTime.partialTick()) < PASS + VEIL;
	}

	/** How far the brain has come up out of the void's dark, 0 a shape deep inside the crack and 1 fully lit. */
	static float emerged(float partialTick) {
		return HemoEasing.smoothstep(0.3F, 0.9F, progress(partialTick));
	}

	/** Whether the view hangs over the brain with the carve open. */
	static boolean over() {
		return out && ScarCarveClientData.isActive() && glide >= FLIGHT_TICKS;
	}

	@Nullable
	static Vec3 brain() {
		return brain;
	}

	static ScarCarveStroke stroke() {
		return STROKE;
	}

	static float bladePressure(float partialTick) {
		return Mth.lerp(partialTick, previousPressure, pressure);
	}

	/**
	 * A point on the grid, {u, v} in 0..1 across it, {@code lift} blocks over the crown, relative to the brain's centre.
	 * Columns run along +x (screen right) and rows along +z (screen down) as the view faces the crack.
	 */
	static Vec3 gridPoint(double u, double v, double lift) {
		double x = (u - 0.5D) * GRID;
		double z = (v - 0.5D) * GRID;
		return new Vec3(x, ScarCarveBrain.top(x, z) + GRID_LIFT + lift, z);
	}

	// ---------------------------------------------------------------- review stills

	/** Review stills: holds the crack open by {@code amount}; a negative amount lets it go. */
	public static void reviewOpening(float amount) {
		reviewOpening = amount;
	}

	/** Review stills: a fixed camera; null for either lets the view have the camera again. */
	public static void reviewShot(@Nullable Vec3 position, @Nullable float[] angles) {
		reviewShotPosition = position == null || angles == null ? null : position;
		reviewShotAngles = position == null || angles == null ? null : angles;
	}
}
