package com.vincenthuto.hemomancy.client.render.world;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.WeaponArtClientState;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.item.harbinger.HeldWeaponPose;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The path a weapon-art blade cuts through the air: while a move that draws a trail is striking, the held weapon's grip
 * and tip are sampled each frame ({@link HeldWeaponPose}) and drawn as a ribbon between them that fades over a few
 * ticks. Each weapon says how its trail looks through a {@link Style}; a style may also shed particles off the tip.
 */
public final class WeaponTrailRenderer {
	private static final float FADE_TICKS = 8;
	private static final int MAX_SAMPLES = 24;
	/** The trail keeps drawing a little past the strike, as the blade follows through. */
	private static final int FOLLOW_TICKS = 3;
	private static final Map<Item, StyleSource> STYLES = new HashMap<>();
	private static final Map<Integer, ArrayDeque<Sample>> TRAILS = new HashMap<>();
	private static ClientLevel world;

	private WeaponTrailRenderer() {
	}

	/** How a weapon's trail looks right now: its render type, shader shape, colour and alpha, and whether it sheds. */
	public record Style(RenderType type, int shape, int color, float alpha, boolean sheds) { }

	@FunctionalInterface
	public interface StyleSource {
		@Nullable
		Style style(ItemStack stack, long gameTime);
	}

	public static void register(Item item, StyleSource source) {
		STYLES.put(item, source);
	}

	/** The Steeple's styles: a faint silver streak, or with its flame lit the full ghostflame shedding ash. */
	public static Style ghostflame(boolean lit) {
		return lit ? new Style(ThermalRenderTypes.FLAME, SteepleFlames.GHOST, 0xFFFFFF, .85F, true)
				: new Style(ThermalRenderTypes.FLAME, SteepleFlames.GHOST, 0xFFFFFF, .22F, false);
	}

	/** The Living Axe's unleashed sweeps: a dark crimson streak of living blood off the iron. */
	public static Style bloodStreak() {
		return new Style(com.vincenthuto.hemomancy.client.render.RenderTypeInit.CLAW_SLASH_GLOW, 0, 0x8C0C18, .55F, false);
	}

	/** Forgets every trail, as on leaving a world. */
	public static void clear() {
		TRAILS.clear();
		world = null;
	}

	private record Sample(Vec3 base, Vec3 tip, double time, Style style) { }

	public static void render(PoseStack poses, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) return;
		if (world != level) {
			TRAILS.clear();
			world = level;
		}
		double now = AnimationTime.gameTime(level, (double) partialTick);
		for (Player player : level.players()) sample(player, now);
		if (TRAILS.isEmpty()) return;
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		Matrix4f pose = poses.last().pose();
		ThermalRenderTypes.begin(now);
		Iterator<Map.Entry<Integer, ArrayDeque<Sample>>> trails = TRAILS.entrySet().iterator();
		while (trails.hasNext()) {
			ArrayDeque<Sample> trail = trails.next().getValue();
			trail.removeIf(sample -> now - sample.time() > FADE_TICKS);
			if (trail.size() < 2) {
				if (trail.isEmpty()) trails.remove();
				continue;
			}
			draw(buffers, pose, camera, trail, now);
		}
	}

	private static void sample(Player player, double now) {
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art)) return;
		StyleSource source = STYLES.get(stack.getItem());
		WeaponArtClientState.Cue cue = WeaponArtClientState.cue(player);
		if (source == null || cue == null) return;
		WeaponMove move = art.moveset(stack).byId(cue.moveId()).orElse(null);
		if (move == null || !move.trail()) return;
		double t = now - cue.start();
		if (t < move.windup() - 1 || t > move.windup() + move.strike() + FOLLOW_TICKS) return;
		Style style = source.style(stack, (long) now);
		if (style == null) return;
		HumanoidArm arm = player.getMainArm();
		HeldWeaponPose.Held held = HeldWeaponPose.held(player, arm, stack, Vec3.ZERO);
		Vec3 tip = HeldWeaponPose.top(player, arm, stack);
		if (held == null || tip == null) return;
		ArrayDeque<Sample> trail = TRAILS.computeIfAbsent(player.getId(), id -> new ArrayDeque<>());
		Sample last = trail.peekLast();
		if (last != null && last.tip().distanceToSqr(tip) < 1e-4) return;
		trail.addLast(new Sample(held.grip(), tip, now, style));
		while (trail.size() > MAX_SAMPLES) trail.removeFirst();
		if (style.sheds() && last != null && player.level() instanceof ClientLevel level) {
			SteepleFlames.shed(level, tip, tip.subtract(last.tip()), 1, player.getRandom().nextInt(3) == 0 ? 1 : 0);
		}
	}

	private static void draw(MultiBufferSource.BufferSource buffers, Matrix4f pose, Vec3 camera,
			ArrayDeque<Sample> trail, double now) {
		Sample previous = null;
		int index = 0, count = trail.size();
		for (Sample sample : trail) {
			if (previous != null) {
				Style style = sample.style();
				VertexConsumer vertices = buffers.getBuffer(style.type());
				float fade = (float) Math.max(0, 1 - (now - sample.time()) / FADE_TICKS);
				float alpha = style.alpha() * fade * fade;
				// The ribbon starts a third of the way up the blade: the hilt cuts nothing.
				Vec3 a = previous.base().lerp(previous.tip(), .33).subtract(camera);
				Vec3 b = sample.base().lerp(sample.tip(), .33).subtract(camera);
				Vec3 c = sample.tip().subtract(camera);
				Vec3 d = previous.tip().subtract(camera);
				MaterialQuads.quad(vertices, pose, a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, d.x, d.y, d.z,
						style.shape(), MaterialQuads.seedTile(index * 13 + 5), style.color(), alpha,
						(double) (index - 1) / count, (double) index / count, false);
			}
			previous = sample;
			index++;
		}
	}
}
