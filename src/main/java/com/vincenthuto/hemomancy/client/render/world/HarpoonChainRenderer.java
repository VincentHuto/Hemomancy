package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.model.item.LivingHarpoonModel;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.data.HarpoonHeadClientState;
import com.vincenthuto.hemomancy.client.render.HemoRenderTypes;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import com.vincenthuto.hemomancy.client.render.item.harbinger.HarpoonSocket;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Living Harpoon's chain (2026-12-10): real iron links, drawn one by one from the empty socket of the harpoon in the
 * thrower's hands (the owner, 2026-12-11) to the head's shank, for every head this client sees. The Staff draws the
 * holder's blood up its shaft and pays the chain out of its socket: the links leaving the socket are wet arterial blood, swollen a little and glistening, and over the first few blocks they darken, clot and
 * harden into rusted hematic iron toward the head. Each link is a thin stadium of four bars, about three and a half
 * pixels long, turned a quarter about the chain from the last so they read as interlocking. Slack (the head lodged and
 * waiting, or holding a thrower who has stopped) it hangs in a shallow sag; taut (hauling, being dragged, reeling) it
 * pulls straight. Blood sheds from the socket as a few custom blood cells. One static render type,
 * {@link HemoRenderTypes#HARPOON_CHAIN}; drawn from {@link WorldEffectDispatcher} after entities (so the socket recorded as
 * the thrower's harpoon is drawn is this frame's) and before translucent blocks, so water over a sunken chain tints it.
 *
 * <p>{@link #frame} is shared with the head's entity renderer, so the chain's last link meets the shank it hangs from.
 */
public final class HarpoonChainRenderer {
	/** Head scale against the item model, and where its tip is set ahead of the entity's position in flight. */
	public static final float HEAD_SCALE = 0.75F;
	private static final double TIP_AHEAD = 0.18D;
	/** How far short of the face it struck a head stops (HarpoonHeadEntity.onHitBlock backs it off that much). */
	private static final double BLOCK_STANDOFF = 0.05D;
	/** A body's skin: this share of the way from its centre to its box's face, kept within these (blocks). */
	private static final double SKIN_SHARE = 0.55D, SKIN_MIN = 0.12D, SKIN_MAX = 0.6D;
	/** One link: outer length and width, wire thickness, and the pitch between interlocked links (blocks). */
	private static final double LINK_LENGTH = 3.5D / 16.0D, LINK_WIDTH = 2.25D / 16.0D, WIRE = 0.75D / 16.0D;
	private static final double PITCH = LINK_LENGTH - 2.0D * WIRE * 0.9D;
	/** Wet blood for the first stretch, hardening to iron by {@link #IRON_BY}. */
	private static final double WET_UNTIL = 0.55D, CLOT_BY = 2.4D, IRON_BY = 4.2D;
	private static final double DRAW_DISTANCE = 96.0D;
	/** In first person, links nearer the eye than this are left out (the chain leaves the socket, left of centre, farther). */
	private static final double FIRST_PERSON_NEAR = 0.45D;
	/** In first person, links a block from the eye are drawn this size, growing to full size over the next blocks: at the
	 * socket, about a block and a half off, a link is a little wider than the shaft, as it is in third person. */
	private static final double FIRST_PERSON_LINK = 0.4D, FIRST_PERSON_GROW = 3.0D;
	private static final ParticleColor SHED = new ParticleColor(150, 8, 18);

	private static final Map<HarpoonHeadEntity, Slack> SLACK = new WeakHashMap<>();
	/** Scratch for the chain's sampled line, one link and its light, reused every frame (the render thread only). */
	private static double[] pathX = new double[64], pathY = new double[64], pathZ = new double[64], along = new double[64];
	private static final Link LINK = new Link();
	private static final BlockPos.MutableBlockPos LIGHT_AT = new BlockPos.MutableBlockPos();

	private record Slack(float value, double time, long dripTick) {
	}

	/** Where a head is drawn: its tip, the direction it points, and its shank's end (where the chain hangs). */
	public record Frame(Vec3 tip, Vec3 direction, Vec3 shank) {
	}

	private HarpoonChainRenderer() {
	}

	public static void render(PoseStack poseStack, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) return;
		List<HarpoonHeadEntity> heads = HarpoonHeadClientState.all();
		if (heads.isEmpty()) return;
		Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		VertexConsumer buffer = null;
		double time = AnimationTime.gameTime(level, (double) partialTick);
		boolean drew = false;
		for (HarpoonHeadEntity head : heads) {
			if (head.isRemoved() || head.level() != level || head.position().distanceToSqr(cam) > DRAW_DISTANCE * DRAW_DISTANCE
					|| !(level.getEntity(head.ownerId()) instanceof Player owner)) continue;
			if (buffer == null) buffer = buffers.getBuffer(HemoRenderTypes.HARPOON_CHAIN);
			drew |= drawChain(poseStack.last().pose(), poseStack.last(), buffer, level, mc, owner, head, cam, time, partialTick);
		}
		if (drew) buffers.endBatch(HemoRenderTypes.HARPOON_CHAIN);
	}

	/**
	 * Where the chain leaves {@code owner} (the owner, 2026-12-11): the empty socket of the harpoon in their hands, as it is
	 * drawn this frame ({@link HarpoonSocket}), so the head flies out of the Staff and the chain pays out behind it; at the
	 * weapon hand when the harpoon was not drawn just now.
	 */
	public static Vec3 socket(Player owner, float partialTick) {
		Vec3 drawn = HarpoonSocket.of(owner, partialTick);
		return drawn != null ? drawn : HarpoonSocket.hand(owner, partialTick);
	}

	/** The thrower's sternum, a little ahead of the chest along the body's facing: whence the head's heading is read. */
	public static Vec3 sternum(Player owner, float partialTick) {
		Vec3 feet = owner.getPosition(partialTick);
		float bodyYaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
		if (owner.getPose() == Pose.SWIMMING || owner.isFallFlying()) {
			Vec3 look = owner.getViewVector(partialTick);
			return feet.add(0.0D, owner.getBbHeight() * 0.5D, 0.0D).add(look.scale(0.15D));
		}
		double chest = owner.getBbHeight() * (owner.isCrouching() ? 0.62D : 0.71D);
		return feet.add(-Mth.sin(bodyYaw) * 0.17D, chest, Mth.cos(bodyYaw) * 0.17D);
	}

	/** The head's drawn frame this frame: buried in a body it is lodged in, else on its own position and heading. */
	public static Frame frame(HarpoonHeadEntity head, float partialTick) {
		Vec3 at = head.getPosition(partialTick);
		Entity owner = head.level().getEntity(head.ownerId());
		Vec3 from = owner instanceof Player player ? sternum(player, partialTick) : at.subtract(head.getLookAngle());
		Vec3 direction;
		Vec3 tip;
		LivingEntity body = head.lodgedBody();
		HarpoonHeadEntity.State state = head.state();
		if (body != null && (state == HarpoonHeadEntity.State.LODGED_BODY || state == HarpoonHeadEntity.State.HAULING)) {
			Vec3 centre = body.getPosition(partialTick).add(0.0D, body.getBbHeight() * 0.5D, 0.0D);
			direction = safe(centre.subtract(from), head);
			// Set at the body's skin on the thrower's side, point, belly and beard sunk in, so only the beard's heel, the
			// collar and the shank stand out toward the thrower; a body thinner than that is run through.
			tip = centre.subtract(direction.scale(skin(body, centre, direction, partialTick)))
					.add(direction.scale(depth(LivingHarpoonModel.BODY_SURFACE_Y)));
		} else if (state == HarpoonHeadEntity.State.LODGED_BLOCK) {
			direction = heading(head, partialTick);
			// The head stops a little short of the face it struck; the point and belly go in, the beard hooks at the face.
			tip = at.add(direction.scale(BLOCK_STANDOFF + depth(LivingHarpoonModel.BLOCK_SURFACE_Y)));
		} else {
			direction = safe(at.subtract(from), head);
			tip = at.add(direction.scale(TIP_AHEAD));
		}
		double length = (LivingHarpoonModel.SHANK_BASE_Y - LivingHarpoonModel.TIP_Y) / 16.0D * HEAD_SCALE;
		return new Frame(tip, direction, tip.subtract(direction.scale(length)));
	}

	/** Blocks from the point back to model y {@code surfaceY}, at the head's drawn scale. */
	private static double depth(float surfaceY) {
		return (surfaceY - LivingHarpoonModel.TIP_Y) / 16.0D * HEAD_SCALE;
	}

	/**
	 * How far in front of the body's centre its skin is on the thrower's side, along {@code direction}: part of the way to
	 * where the chain's line enters its box (this frame's), since a mob's box is deeper than its body (a zombie's torso is
	 * half its box, an iron golem's about half), kept between a small and a large body's.
	 */
	private static double skin(LivingEntity body, Vec3 centre, Vec3 direction, float partialTick) {
		Vec3 moved = body.getPosition(partialTick).subtract(body.position());
		AABB box = body.getBoundingBox().move(moved);
		double reach = body.getBbWidth() + body.getBbHeight() + 1.0D;
		double toFace = box.clip(centre.subtract(direction.scale(reach)), centre).map(face -> face.distanceTo(centre)).orElse(0.0D);
		return Mth.clamp(toFace * SKIN_SHARE, SKIN_MIN, SKIN_MAX);
	}

	private static Vec3 heading(HarpoonHeadEntity head, float partialTick) {
		float yaw = Mth.rotLerp(partialTick, head.yRotO, head.getYRot()) * Mth.DEG_TO_RAD;
		float pitch = Mth.lerp(partialTick, head.xRotO, head.getXRot()) * Mth.DEG_TO_RAD;
		// An arrow's rotation as AbstractArrow sets it from its motion: yaw is atan2(dx, dz), pitch atan2(dy, horizontal).
		return new Vec3(Mth.sin(yaw) * Mth.cos(pitch), Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch)).normalize();
	}

	private static Vec3 safe(Vec3 direction, HarpoonHeadEntity head) {
		return direction.lengthSqr() < 1.0E-6D ? head.getLookAngle() : direction.normalize();
	}

	private static boolean drawChain(Matrix4f matrix, PoseStack.Pose pose, VertexConsumer buffer, ClientLevel level,
			Minecraft mc, Player owner, HarpoonHeadEntity head, Vec3 cam, double time, float partialTick) {
		Vec3 start = socket(owner, partialTick);
		Vec3 end = frame(head, partialTick).shank();
		double span = end.distanceTo(start);
		if (span < 0.05D) return false;
		float slack = slack(head, owner, time);
		boolean firstPerson = owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();

		// The chain's line, sagging by its slack, sampled finely enough to walk link by link along it.
		int samples = Math.max(8, (int) Math.ceil(span * 4.0D));
		double depth = slack * Math.min(1.8D, 0.04D + span * 0.07D);
		int points = samples + 1;
		if (pathX.length < points) {
			pathX = new double[points];
			pathY = new double[points];
			pathZ = new double[points];
			along = new double[points];
		}
		for (int i = 0; i < points; i++) {
			double t = (double) i / samples;
			pathX[i] = Mth.lerp(t, start.x, end.x);
			pathY[i] = Mth.lerp(t, start.y, end.y) - 4.0D * t * (1.0D - t) * depth;
			pathZ[i] = Mth.lerp(t, start.z, end.z);
			along[i] = i == 0 ? 0.0D : along[i - 1] + Math.sqrt(square(pathX[i] - pathX[i - 1])
					+ square(pathY[i] - pathY[i - 1]) + square(pathZ[i] - pathZ[i - 1]));
		}
		double total = along[points - 1];

		Vec3 axis = end.subtract(start).normalize();
		// The side: axis cross up, normalised, or east when the chain hangs near plumb.
		double sideX = 1.0D, sideZ = 0.0D;
		if (Math.abs(axis.y) <= 0.95D) {
			double flat = Math.sqrt(axis.x * axis.x + axis.z * axis.z);
			sideX = -axis.z / flat;
			sideZ = axis.x / flat;
		}
		int segment = 0;
		// Each link's size, and the next link a pitch of that size on: in first person the links near the eye are drawn
		// smaller, as the harpoon in the hands is, so the first links leave the socket in proportion with the shaft.
		double s = 0.5D * PITCH * (firstPerson ? FIRST_PERSON_LINK : 1.0D), size = 1.0D;
		for (int k = 0; s < total; k++, s += PITCH * size) {
			while (segment < points - 2 && along[segment + 1] < s) segment++;
			double f = (s - along[segment]) / Math.max(1.0E-6D, along[segment + 1] - along[segment]);
			double cx = Mth.lerp(f, pathX[segment], pathX[segment + 1]);
			double cy = Mth.lerp(f, pathY[segment], pathY[segment + 1]);
			double cz = Mth.lerp(f, pathZ[segment], pathZ[segment + 1]);
			double eye = Math.sqrt(square(cx - cam.x) + square(cy - cam.y) + square(cz - cam.z));
			size = firstPerson ? Mth.lerp(Mth.clamp((eye - 1.0D) / FIRST_PERSON_GROW, 0.0D, 1.0D), FIRST_PERSON_LINK, 1.0D) : 1.0D;
			if (firstPerson && eye < FIRST_PERSON_NEAR) continue;
			double tx = pathX[segment + 1] - pathX[segment], ty = pathY[segment + 1] - pathY[segment];
			double tz = pathZ[segment + 1] - pathZ[segment];
			double unit = unit(tx, ty, tz);
			tx *= unit;
			ty *= unit;
			tz *= unit;
			// Each link's plane is turned a quarter from the last, so they hang interlocked.
			double dot = sideX * tx + sideZ * tz;
			double ax = sideX - tx * dot, ay = -ty * dot, az = sideZ - tz * dot;
			unit = unit(ax, ay, az);
			ax *= unit;
			ay *= unit;
			az *= unit;
			double nx = ty * az - tz * ay, ny = tz * ax - tx * az, nz = tx * ay - ty * ax;
			unit = unit(nx, ny, nz);
			nx *= unit;
			ny *= unit;
			nz *= unit;
			if ((k & 1) == 1) {
				double swapX = ax, swapY = ay, swapZ = az;
				ax = nx;
				ay = ny;
				az = nz;
				nx = -swapX;
				ny = -swapY;
				nz = -swapZ;
			}
			LINK.frame(tx, ty, tz, ax, ay, az, nx, ny, nz);
			drawLink(matrix, pose, buffer, level, cam, cx - cam.x, cy - cam.y, cz - cam.z, s, k, head.getId(), size);
		}
		shed(level, head, start, axis, time);
		return true;
	}

	private static double square(double value) {
		return value * value;
	}

	/** One over the vector's length, or 0 for one too short to point anywhere (as {@link Vec3#normalize} gives zero). */
	private static double unit(double x, double y, double z) {
		double length = Math.sqrt(x * x + y * y + z * z);
		return length < 1.0E-4D ? 0.0D : 1.0D / length;
	}

	/** How slack the chain is, 0 bar-taut to 1 hanging, eased toward its state's own over a few ticks. */
	private static float slack(HarpoonHeadEntity head, Player owner, double time) {
		float target = switch (head.state()) {
			case FLYING -> 0.35F;
			case LODGED_BODY -> 1.0F;
			case LODGED_BLOCK -> owner.position().subtract(owner.xo, owner.yo, owner.zo).length() > 0.12D ? 0.0F : 1.0F;
			case HAULING -> 0.0F;
			case REELING -> 0.12F;
		};
		Slack last = SLACK.get(head);
		float value = target;
		long dripTick = Long.MIN_VALUE;
		if (last != null) {
			float rate = (float) Math.min(1.0D, Math.max(0.0D, time - last.time()) * 0.25D);
			value = Mth.lerp(rate, last.value(), target);
			dripTick = last.dripTick();
		}
		SLACK.put(head, new Slack(value, time, dripTick));
		return value;
	}

	/** Now and then a drop of the chain's blood sheds where it leaves the body. */
	private static void shed(ClientLevel level, HarpoonHeadEntity head, Vec3 start, Vec3 axis, double time) {
		Slack slack = SLACK.get(head);
		long tick = (long) time;
		if (slack == null || slack.dripTick() == tick || tick % 5 != Math.floorMod(head.getId(), 5)) return;
		SLACK.put(head, new Slack(slack.value(), slack.time(), tick));
		Vec3 at = start.add(axis.scale(0.08D));
		level.addParticle(HemoParticleData.bloodCell(SHED), at.x, at.y - 0.02D, at.z, axis.x * 0.01D, -0.035D, axis.z * 0.01D);
	}

	private static void drawLink(Matrix4f matrix, PoseStack.Pose pose, VertexConsumer buffer, ClientLevel level, Vec3 cam,
			double cx, double cy, double cz, double s, int index, int seed, double size) {
		// Wet blood swells the newest links a little; iron is thin and crisp.
		double wetness = 1.0D - com.vincenthuto.hemomancy.common.util.HemoEasing.smoothstep((float) ((s - WET_UNTIL) / (CLOT_BY - WET_UNTIL)));
		double wire = WIRE * size * (1.0D + 0.28D * wetness);
		double half = LINK_LENGTH * size * 0.5D;
		double halfWidth = LINK_WIDTH * size * 0.5D;
		boolean iron = s >= CLOT_BY;
		int jitter = (int) (((index * 2654435761L + seed * 40503L) >>> 8) & 0xFF);
		int r, g, b;
		if (!iron) {
			// Bright arterial blood darkening to clot: on the near-white wet half of the sheet.
			double t = com.vincenthuto.hemomancy.common.util.HemoEasing.smoothstep((float) ((s - WET_UNTIL * 0.4D) / (CLOT_BY - WET_UNTIL * 0.4D)));
			r = (int) Mth.lerp(t, 226, 92);
			g = (int) Mth.lerp(t, 26, 14);
			b = (int) Mth.lerp(t, 30, 20);
		} else {
			// Clotted iron cooling to its own colours: the iron half drawn warmer near the clot, plain beyond.
			double t = com.vincenthuto.hemomancy.common.util.HemoEasing.smoothstep((float) ((s - CLOT_BY) / (IRON_BY - CLOT_BY)));
			r = (int) Mth.lerp(t, 196, 236 - (jitter & 15));
			g = (int) Mth.lerp(t, 96, 230 - (jitter & 15));
			b = (int) Mth.lerp(t, 96, 234 - (jitter & 15));
		}
		LIGHT_AT.set(cx + cam.x, cy + cam.y, cz + cam.z);
		int light = LevelRenderer.getLightColor(level, LIGHT_AT);
		if (wetness > 0.5D) light = Math.max(light & 0xFFFF, 9 << 4) | (light & 0xFFFF0000);
		float u0 = (iron ? 16 : 0) + (jitter % 13), v0 = (jitter >> 4) % 13;
		Link k = LINK;
		k.colour(r, g, b, light, (float) (0.15D + 0.45D * wetness));
		// The two long sides and the two rounded ends; the sides stop short of the ends' outer face, so the corners
		// read chamfered. Wet blood catches the light on its upper faces; hardened iron barely does.
		double side = halfWidth - wire * 0.5D;
		double end = half - wire * 0.5D;
		double sideLength = LINK_LENGTH * size - wire * 1.2D;
		double endWidth = LINK_WIDTH * size - wire * 2.0D;
		box(matrix, pose, buffer, k, cx + k.bx * side, cy + k.by * side, cz + k.bz * side, sideLength, wire, wire, u0, v0);
		box(matrix, pose, buffer, k, cx - k.bx * side, cy - k.by * side, cz - k.bz * side, sideLength, wire, wire, u0 + 1, v0 + 2);
		box(matrix, pose, buffer, k, cx + k.ax * end, cy + k.ay * end, cz + k.az * end, wire, endWidth, wire, u0 + 2, v0 + 1);
		box(matrix, pose, buffer, k, cx - k.ax * end, cy - k.ay * end, cz - k.az * end, wire, endWidth, wire, u0, v0 + 3);
	}

	/**
	 * The link being drawn: its tangent ({@code a}), across ({@code b}) and normal ({@code n}), its colour, light and
	 * sheen. One instance, refilled for every link (the render thread only), so a chain allocates nothing per link.
	 */
	private static final class Link {
		double ax, ay, az, bx, by, bz, nx, ny, nz;
		int r, g, b, light;
		float sheen;

		void frame(double ax, double ay, double az, double bx, double by, double bz, double nx, double ny, double nz) {
			this.ax = ax;
			this.ay = ay;
			this.az = az;
			this.bx = bx;
			this.by = by;
			this.bz = bz;
			this.nx = nx;
			this.ny = ny;
			this.nz = nz;
		}

		void colour(int r, int g, int b, int light, float sheen) {
			this.r = r;
			this.g = g;
			this.b = b;
			this.light = light;
			this.sheen = sheen;
		}
	}

	/** A box centred on {@code c}: {@code l} along the link's tangent, {@code w} across it, {@code d} along its normal. */
	private static void box(Matrix4f matrix, PoseStack.Pose pose, VertexConsumer buffer, Link k, double cx, double cy, double cz,
			double l, double w, double d, float u, float v) {
		double hax = k.ax * l * 0.5D, hay = k.ay * l * 0.5D, haz = k.az * l * 0.5D;
		double hbx = k.bx * w * 0.5D, hby = k.by * w * 0.5D, hbz = k.bz * w * 0.5D;
		double hnx = k.nx * d * 0.5D, hny = k.ny * d * 0.5D, hnz = k.nz * d * 0.5D;
		face(matrix, pose, buffer, k, cx + hnx, cy + hny, cz + hnz, hax, hay, haz, hbx, hby, hbz, k.nx, k.ny, k.nz, u, v);
		face(matrix, pose, buffer, k, cx - hnx, cy - hny, cz - hnz, hbx, hby, hbz, hax, hay, haz, -k.nx, -k.ny, -k.nz, u + 1, v);
		face(matrix, pose, buffer, k, cx + hbx, cy + hby, cz + hbz, hnx, hny, hnz, hax, hay, haz, k.bx, k.by, k.bz, u, v + 1);
		face(matrix, pose, buffer, k, cx - hbx, cy - hby, cz - hbz, hax, hay, haz, hnx, hny, hnz, -k.bx, -k.by, -k.bz, u + 1, v + 1);
		face(matrix, pose, buffer, k, cx + hax, cy + hay, cz + haz, hbx, hby, hbz, hnx, hny, hnz, k.ax, k.ay, k.az, u + 2, v);
		face(matrix, pose, buffer, k, cx - hax, cy - hay, cz - haz, hnx, hny, hnz, hbx, hby, hbz, -k.ax, -k.ay, -k.az, u, v + 2);
	}

	/** A quad centred on {@code c} spanning {@code x} and {@code y} (half extents), facing {@code n}. */
	private static void face(Matrix4f matrix, PoseStack.Pose pose, VertexConsumer buffer, Link k, double cx, double cy, double cz,
			double xx, double xy, double xz, double yx, double yy, double yz, double nx, double ny, double nz, float u, float v) {
		// A face turned to the sky is lifted toward white by the sheen: the gloss of wet blood, the dull of iron.
		float lift = k.sheen * (float) Math.max(0.0D, ny);
		int r = Math.min(255, (int) (k.r + (255 - k.r) * lift * 0.55F));
		int g = Math.min(255, (int) (k.g + (255 - k.g) * lift * 0.35F));
		int b = Math.min(255, (int) (k.b + (255 - k.b) * lift * 0.35F));
		float u0 = u / 32.0F, u1 = (u + 2.0F) / 32.0F, v0 = v / 16.0F, v1 = (v + 2.0F) / 16.0F;
		float fx = (float) nx, fy = (float) ny, fz = (float) nz;
		vertex(matrix, pose, buffer, cx - xx - yx, cy - xy - yy, cz - xz - yz, r, g, b, u0, v0, k.light, fx, fy, fz);
		vertex(matrix, pose, buffer, cx + xx - yx, cy + xy - yy, cz + xz - yz, r, g, b, u1, v0, k.light, fx, fy, fz);
		vertex(matrix, pose, buffer, cx + xx + yx, cy + xy + yy, cz + xz + yz, r, g, b, u1, v1, k.light, fx, fy, fz);
		vertex(matrix, pose, buffer, cx - xx + yx, cy - xy + yy, cz - xz + yz, r, g, b, u0, v1, k.light, fx, fy, fz);
	}

	private static void vertex(Matrix4f matrix, PoseStack.Pose pose, VertexConsumer buffer, double x, double y, double z,
			int r, int g, int b, float u, float v, int light, float nx, float ny, float nz) {
		buffer.addVertex(matrix, (float) x, (float) y, (float) z).setColor(r, g, b, 255).setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
	}
}
