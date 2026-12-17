package com.vincenthuto.hemomancy.common.item.weaponart;

import java.util.ArrayList;
import java.util.List;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtSessions.Session;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.weaponart.WeaponArtCuePacket;
import com.vincenthuto.hemomancy.common.util.AttributeModifiers;
import com.vincenthuto.hemomancy.config.HemoConfigValues;
import com.vincenthuto.hemomancy.config.HemoServerConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Plays weapon-art moves on the server. A light press starts or queues the next link of the chain; a hold begun with use
 * is the heavy (released) or, when begun sneaking, the channel (fires at its full hold). Each move runs tick by tick from
 * the server tick: on its strike ticks it gathers the bodies inside its shape that the wielder may harm and strikes each
 * once ({@link WeaponArtStrikes}). A move ends at once, striking nothing more, when the weapon leaves the hand it began
 * in, the wielder dies or leaves the level. Every start is cued to the wielder and their trackers.
 */
public final class WeaponArtService {
	/** The walking-pace modifier a move's wind-up holds; the client reads it to keep the view still. */
	public static final ResourceLocation SLOW = Hemomancy.rloc("weapon_art_slow");
	/** How far around the wielder bodies are gathered before the shape decides. */
	private static final double GATHER = 8.0;

	private WeaponArtService() {
	}

	/** Whether a move is playing for this player on the server. */
	public static boolean busy(Player player) {
		Session session = WeaponArtSessions.peek(player.getUUID());
		return session != null && session.move != null;
	}

	/** The id of the move playing, or null. */
	public static String playing(Player player) {
		Session session = WeaponArtSessions.peek(player.getUUID());
		return session == null || session.move == null ? null : session.move.id();
	}

	/** The link of the light chain playing, or -1. */
	public static int link(Player player) {
		Session session = WeaponArtSessions.peek(player.getUUID());
		return session == null || session.move == null || !session.light ? -1 : session.link;
	}

	public static void press(ServerPlayer player) {
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art) || art.claimsPress(player, stack)) return;
		Session session = WeaponArtSessions.of(player);
		long now = player.level().getGameTime();
		if (now < session.switchingUntil) return;
		if (session.move != null) {
			if (session.light) session.queued = true;
			return;
		}
		List<WeaponMove> lights = art.moveset(stack).lights();
		if (lights.isEmpty()) return;
		int link = session.lastLink < 0 || session.lastLight == null ? 0
				: WeaponArtRules.nextLink(session.lastLink, (int) (now - session.lastEnd), session.lastLight, lights.size());
		if (link >= lights.size()) link = 0;
		start(session, stack, art, lights.get(link), link, true, 1);
	}

	/** Use went down with a weapon-art item: the heavy's hold, or the channel's when begun sneaking. */
	public static void beginHold(ServerPlayer player, boolean channel) {
		Session session = WeaponArtSessions.of(player);
		session.holding = true;
		session.channel = channel;
		session.channelFired = false;
	}

	/**
	 * Each tick of a hold: the channel fires once its full hold is reached, and so does the heavy, at full charge, so the
	 * player need not guess when to let go (the owner's note of 2026-11-30).
	 */
	public static void holdTick(ServerPlayer player, int heldTicks) {
		Session session = WeaponArtSessions.of(player);
		ItemStack stack = player.getMainHandItem();
		if (!session.holding || session.channelFired || session.move != null
				|| !(stack.getItem() instanceof WeaponArtItem art)) return;
		if (!session.channel) {
			art.moveset(stack).heavy().ifPresent(held -> {
				if (heldTicks < held.fullHold() || player.level().getGameTime() < session.switchingUntil) return;
				session.holding = false;
				start(session, stack, art, held.move(), -1, false, 1);
				player.stopUsingItem();
			});
			return;
		}
		art.moveset(stack).channel().ifPresent(held -> {
			if (heldTicks < held.fullHold()) return;
			session.channelFired = true;
			art.channelled(player, stack);
			start(session, stack, art, held.move(), -1, false, 1);
			player.stopUsingItem();
		});
	}

	/** Use came up after {@code heldTicks}: the heavy lands with its charge; a channel released early does nothing. */
	public static void releaseHold(ServerPlayer player, int heldTicks) {
		Session session = WeaponArtSessions.of(player);
		boolean wasChannel = session.channel;
		boolean wasHolding = session.holding;
		session.holding = false;
		session.channel = false;
		ItemStack stack = player.getMainHandItem();
		if (!wasHolding || wasChannel || session.move != null || !(stack.getItem() instanceof WeaponArtItem art)) return;
		if (player.level().getGameTime() < session.switchingUntil) return;
		art.moveset(stack).heavy().ifPresent(held -> {
			float charge = WeaponArtRules.chargeScale(heldTicks, held);
			if (charge > 0) start(session, stack, art, held.move(), -1, false, charge);
		});
	}

	/** The flick key: the weapon changes state; nothing new starts until its change has played. */
	public static void toggle(ServerPlayer player) {
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art) || !art.togglesOnFlick(stack)) return;
		Session session = WeaponArtSessions.of(player);
		long now = player.level().getGameTime();
		if (session.move != null || now < session.switchingUntil) return;
		art.toggleState(player, stack);
		stack.set(com.vincenthuto.hemomancy.common.init.DataComponentInit.WEAPON_STATE_CHANGED.get(), now);
		session.switchingUntil = now + art.stateTransitionTicks(stack);
		session.lastLink = -1;
		TwoHandLock.releaseOffHand(player);
	}

	/** Whether a change of state is still playing. */
	public static boolean switching(Player player) {
		Session session = WeaponArtSessions.peek(player.getUUID());
		return session != null && player.level().getGameTime() < session.switchingUntil;
	}

	/** Starts a change-of-state lockout for a weapon whose state changes another way (the Axe's use). */
	public static void stateChanged(ServerPlayer player, ItemStack stack, int ticks) {
		Session session = WeaponArtSessions.of(player);
		stack.set(com.vincenthuto.hemomancy.common.init.DataComponentInit.WEAPON_STATE_CHANGED.get(),
				player.level().getGameTime());
		if (session.move != null) end(session, true);
		session.switchingUntil = player.level().getGameTime() + ticks;
		session.lastLink = -1;
		TwoHandLock.releaseOffHand(player);
	}

	private static void start(Session session, ItemStack stack, WeaponArtItem art, WeaponMove move, int link,
			boolean light, float charge) {
		ServerPlayer player = session.player;
		session.move = move;
		session.item = stack.getItem();
		session.slot = player.getInventory().selected;
		session.level = player.level();
		session.link = link;
		session.light = light;
		session.charge = charge;
		session.start = player.level().getGameTime();
		session.startYaw = player.getYRot();
		session.hit.clear();
		session.landed = false;
		session.queued = false;
		setSlow(session, move.slow() > 0 && move.windup() > 0, move.slow());
		art.moveStarted(player, stack, move);
		PacketHandler.sendToPlayerAndTrackers(player,
				new WeaponArtCuePacket(player.getId(), move.id(), session.start, link, charge));
	}

	public static void tickAll() {
		for (Session session : WeaponArtSessions.all()) tick(session);
	}

	private static void tick(Session session) {
		if (session.move == null) return;
		ServerPlayer player = session.player;
		ItemStack stack = player.getMainHandItem();
		if (!player.isAlive() || player.isRemoved() || stack.getItem() != session.item
				|| player.getInventory().selected != session.slot
				|| player.level() != session.level || !(stack.getItem() instanceof WeaponArtItem art)) {
			end(session, true);
			return;
		}
		WeaponMove move = session.move;
		int t = (int) (player.level().getGameTime() - session.start);
		if (t == move.windup()) setSlow(session, false, 0);
		if (move.striking(t)) {
			if (t == move.windup()) art.strikeOpened(player, stack, move);
			if (move.lunge() > 0 && HemoConfigValues.get(HemoServerConfig.WEAPON_ART_LUNGE, false)) {
				push(player, session.startYaw, move.lunge());
			}
			strike(session, art, stack, move);
			if (session.move == null) return;
		}
		if (t + 1 >= move.total()) finish(session);
	}

	private static void strike(Session session, WeaponArtItem art, ItemStack stack, WeaponMove move) {
		ServerPlayer player = session.player;
		float yaw = move.followsLook() ? player.getYRot() : session.startYaw;
		Vec3 feet = player.position();
		List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class,
				player.getBoundingBox().inflate(GATHER), body -> body != player && body.isAlive());
		Vec3 eye = player.getEyePosition();
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity body : near) {
			// A hit can break the weapon or hand back the Staff; the sweep stops with it.
			if (player.getMainHandItem().getItem() != session.item || player.getInventory().selected != session.slot) {
				end(session, true);
				break;
			}
			if (session.hit.contains(body.getId()) || !ManipulationCombatHelper.canHarm(player, body)) continue;
			Vec3 middle = body.position();
			if (!WeaponArtShapes.contains(move.shape(), middle.x - feet.x, middle.z - feet.z, middle.y - feet.y, yaw,
					body.getBbWidth() / 2.0, 0)) continue;
			if (!seen(player, eye, body)) continue;
			// A body the hit cannot hurt (a shield, invulnerability) is passed over for the move's once-a-move extras.
			session.hit.add(body.getId());
			if (WeaponArtStrikes.strike(player, body, move, session.charge, art.strikeBonus(player, stack, body), !session.landed)) {
				session.landed = true;
				struck.add(body);
			}
		}
		// Told after the loop, so an item that removes itself (the harpoon's whale sin) never pulls the hand out mid-sweep.
		for (LivingEntity body : struck) art.struck(player, stack, body);
	}

	/** Whether a blade could reach {@code body}: nothing solid between the wielder's eye and its middle or its eyes. */
	private static boolean seen(ServerPlayer player, Vec3 eye, LivingEntity body) {
		for (Vec3 point : new Vec3[]{body.getBoundingBox().getCenter(), body.getEyePosition()}) {
			if (player.level().clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
					.getType() == HitResult.Type.MISS) return true;
		}
		return false;
	}

	private static void push(ServerPlayer player, float yaw, double speed) {
		float radians = yaw * Mth.DEG_TO_RAD;
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(-Mth.sin(radians) * speed, motion.y, Mth.cos(radians) * speed);
		player.hurtMarked = true;
	}

	private static void finish(Session session) {
		boolean queued = session.queued;
		WeaponMove finished = session.move;
		long now = session.player.level().getGameTime();
		if (session.light) {
			session.lastLink = session.link;
			session.lastLight = finished;
			session.lastEnd = now;
		}
		end(session, false);
		if (queued && finished != null) press(session.player);
	}

	private static void end(Session session, boolean cut) {
		session.move = null;
		session.queued = false;
		setSlow(session, false, 0);
		if (cut) {
			session.lastLink = -1;
			PacketHandler.sendToPlayerAndTrackers(session.player,
					new WeaponArtCuePacket(session.player.getId(), "", session.player.level().getGameTime(), -1, 0));
		}
	}

	private static void setSlow(Session session, boolean present, float share) {
		if (!present && !session.slowed) return;
		session.slowed = present;
		AttributeModifiers.sync(session.player.getAttribute(Attributes.MOVEMENT_SPEED), SLOW, -share,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, present);
	}

	/** Lifts whatever a session left on its player (on logout). */
	static void release(Session session) {
		if (session.player != null) setSlow(session, false, 0);
	}
}
