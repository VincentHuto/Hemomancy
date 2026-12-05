package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.client.player.ClingClientMotion;
import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingState;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovePart;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovesetMovePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * The movement key on the owner's client (blood moveset, stage 1), ticked from {@code ClientInputEvents}. The key going
 * down rushes (or, while clinging, leaps off along the look), still held {@link MovesetTuning#latchDelayTicks} later
 * it latches, and coming up lets a latch go. With {@link MovesetTuning#rushOnPress} false only a short tap rushes, on
 * its release, and a longer hold only latches. The key is Left Control by default, shared with vanilla's sprint: both
 * mappings see every press and hold, so it is read as any other key.
 *
 * <p>The rush and the leap are predicted here when this client's own copy says the server will pay them (the memory is
 * known, the cooldown has run out, the blood is there), so the body moves on the press; the server pays and limits
 * them and sends the motion only when its result differs. The latch and the haul are the server's alone.
 *
 * <p>A school's movement move (stage 3) is asked first on the press ({@link MoveStrike#predictPress}): it moves the body
 * as its own move, hands the press to the plain rush's guess, or guesses nothing; at the latch it may begin a held
 * motion ({@link MoveStrike#predictHold}). A guess it began is carried each tick ({@link MoveStrike#predictTick}) until
 * it ends, the key's answer changes, or the server refuses or ends it ({@link #declined}). The press tells the server
 * which of the three the client did, and the latch whether it began a school hold's motion.
 */
public final class MovesetMoveInput {
	private static boolean wasDown;
	private static boolean armedAtPress;
	private static boolean latched;
	private static boolean leapt;
	private static int heldTicks;
	/** This player's tick count when the next rush may be predicted; reset when the player entity changes. */
	private static int rushReadyAt;
	private static LocalPlayer lastPlayer;
	/** The school move whose motion this client is guessing now, and the ticks since its press or latch. */
	private static MoveStrike guessing;
	private static int guessTicks;

	private MovesetMoveInput() {
	}

	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null) {
			clear();
			return;
		}
		if (player != lastPlayer) {
			clear();
			lastPlayer = player;
		}
		boolean down = minecraft.screen == null && KeyMappings.movesetMove.isDown();
		// A guess already running moves on first, so a press this tick starts its own from the press.
		guessTick(player, down);
		// A tap shorter than a tick (Control is a quick key) is gone by the next poll; its click is still counted.
		boolean clicked = false;
		while (KeyMappings.movesetMove.consumeClick()) clicked = true;
		if (!down && !wasDown && clicked && minecraft.screen == null) {
			keyDown(player);
			keyUp(player);
		} else if (down && !wasDown) keyDown(player);
		else if (down) held(player);
		else if (wasDown) keyUp(player);
		wasDown = down;
	}

	/** Forgets the key's state, as on leaving a world. */
	public static void clear() {
		wasDown = false;
		armedAtPress = false;
		latched = false;
		leapt = false;
		heldTicks = 0;
		rushReadyAt = 0;
		lastPlayer = null;
		guessing = null;
		guessTicks = 0;
	}

	/**
	 * The server refused a press or latch this client guessed as its school's move, or ended the move this client was
	 * carrying ({@code MovePressDeclinedPacket}): the guess stops and the school move restamps its own cooldown mirror.
	 */
	public static void declined(int readyInTicks) {
		LocalPlayer player = Minecraft.getInstance().player;
		MoveStrike stopped = guessing;
		guessing = null;
		guessTicks = 0;
		if (player == null) return;
		MoveStrike school = stopped != null ? stopped : Moveset.move(player).orElse(null);
		if (school != null) school.declined(player, readyInTicks);
	}

	private static void keyDown(LocalPlayer player) {
		if (MoveService.armed(player)) com.vincenthuto.hemomancy.client.player.CrasisGlance.cancel();
		heldTicks = 0;
		latched = false;
		leapt = false;
		armedAtPress = MoveService.armed(player) && player.isAlive() && !player.isSpectator();
		if (!armedAtPress) return;
		ClingState cling = HemoCapabilityAccess.getCling(player);
		if (cling.isClinging()) {
			leapt = true;
			leap(player, cling);
		} else if (MovesetTuning.get().rushOnPress()) {
			rush(player);
		}
	}

	private static void held(LocalPlayer player) {
		if (!armedAtPress) return;
		heldTicks++;
		if (!latched && heldTicks >= MovesetTuning.get().latchDelayTicks()) {
			latched = true;
			// A school move may take the hold: its held motion is guessed from here, as the server asks it to, and the
			// latch says so, so a hold the server does not give the school is corrected.
			MoveStrike.Prediction prediction = MoveStrike.Prediction.NONE;
			if (guessing == null && !HemoCapabilityAccess.getCling(player).isClinging()) {
				Optional<MoveStrike> school = Moveset.move(player).filter(move -> move.predictHold(player));
				if (school.isPresent()) {
					guess(school.get());
					prediction = MoveStrike.Prediction.SCHOOL;
				}
			}
			PacketHandler.sendToServer(MovesetMovePacket.latch(prediction));
		}
	}

	private static void keyUp(LocalPlayer player) {
		if (!armedAtPress) return;
		MovesetTuning tuning = MovesetTuning.get();
		if (!leapt && MoveRules.rushesOnRelease(tuning.rushOnPress(), heldTicks, tuning.latchDelayTicks())) rush(player);
		if (latched) PacketHandler.sendToServer(MovesetMovePacket.release());
		armedAtPress = false;
		latched = false;
	}

	private static void rush(LocalPlayer player) {
		MovesetTuning tuning = MovesetTuning.get();
		Vec3 direction = ClingRules.intent(player.input.forwardImpulse, player.input.leftImpulse, player.getYRot());
		Optional<MoveStrike> school = Moveset.move(player);
		if (school.isPresent()) {
			// A school's movement answers the press first (stage 3): it moves the body as its own move, leaves the press
			// to the plain rush's guess, or guesses nothing and waits for the server.
			MoveStrike.Prediction prediction = school.get().predictPress(player, direction);
			if (prediction == MoveStrike.Prediction.SCHOOL) {
				guess(school.get());
				PacketHandler.sendToServer(MovesetMovePacket.press(direction, prediction));
				return;
			}
			if (prediction == MoveStrike.Prediction.NONE) {
				PacketHandler.sendToServer(MovesetMovePacket.press(direction, MoveStrike.Prediction.NONE));
				return;
			}
		}
		boolean predicted = predictable(player, tuning);
		if (predicted) {
			Vec3 rush = MoveRules.rushVelocity(direction, player.getLookAngle(), tuning.rushImpulse());
			player.setDeltaMovement(rush.x, Math.max(rush.y, player.getDeltaMovement().y), rush.z);
			rushReadyAt = player.tickCount + tuning.rushCooldownTicks();
		}
		PacketHandler.sendToServer(MovesetMovePacket.press(direction,
				predicted ? MoveStrike.Prediction.PLAIN : MoveStrike.Prediction.NONE));
	}

	private static void leap(LocalPlayer player, ClingState cling) {
		MovesetTuning tuning = MovesetTuning.get();
		boolean predicted = predictable(player, tuning);
		if (predicted) {
			ClingClientMotion.leap(player, MoveRules.leapVelocity(player.getLookAngle(),
					Vec3.atLowerCornerOf(cling.face().getNormal()), tuning.rushImpulse()));
			rushReadyAt = player.tickCount + tuning.rushCooldownTicks();
		}
		PacketHandler.sendToServer(MovesetMovePacket.press(Vec3.ZERO,
				predicted ? MoveStrike.Prediction.PLAIN : MoveStrike.Prediction.NONE));
	}

	/** Starts carrying {@code school}'s guessed motion from the next tick. */
	private static void guess(MoveStrike school) {
		guessing = school;
		guessTicks = 0;
	}

	/** One tick of a running guess; it ends when the move says so or stops answering the key. */
	private static void guessTick(LocalPlayer player, boolean down) {
		if (guessing == null) return;
		if (!player.isAlive() || Moveset.move(player).filter(now -> now == guessing).isEmpty()
				|| !guessing.predictTick(player, ++guessTicks, down)) {
			guessing = null;
			guessTicks = 0;
		}
	}

	/** Whether this client's own copy says the server will pay a rush now. */
	private static boolean predictable(LocalPlayer player, MovesetTuning tuning) {
		Optional<BloodManipulation> owner = Moveset.moveOwner(MovePart.RUSH);
		if (owner.isEmpty() || !Moveset.knows(player, owner.get()) || player.tickCount < rushReadyAt) return false;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		return volume.isActive() && volume.getBloodVolume() >= tuning.rushMl();
	}
}
