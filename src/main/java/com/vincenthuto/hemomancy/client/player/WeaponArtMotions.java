package com.vincenthuto.hemomancy.client.player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.world.item.Item;

/** The look of each weapon-art move on the client, by the move's id. Each weapon registers its own at client setup. */
public final class WeaponArtMotions {
	private static final Map<String, WeaponMotion> MOTIONS = new HashMap<>();
	private static final Map<Item, Carry> CARRIES = new HashMap<>();
	/** Moves struck by the off hand of a pair worn on both hands. */
	private static final Set<String> OFF_HAND = new HashSet<>();

	/**
	 * How a weapon rests when both hands hold it: the arms in third person (raw model angles, right-handed), and the
	 * first-person hand's offset (blocks) and turn (radians: yaw, pitch, roll), mirrored for the left hand.
	 */
	public record Carry(UnstainedWeaponPlayerPose.ArmPose arms, float x, float y, float z, float yaw, float pitch,
			float roll) { }

	private WeaponArtMotions() {
	}

	public static void register(String moveId, WeaponMotion motion) {
		if (MOTIONS.putIfAbsent(moveId, motion) != null) {
			throw new IllegalStateException("Weapon-art motion registered twice: " + moveId);
		}
	}

	@Nullable
	public static WeaponMotion get(String moveId) {
		return MOTIONS.get(moveId);
	}

	/**
	 * Marks a move as struck by the off hand of a pair worn on both hands: its motion is authored with the free arm's
	 * curves for the striking arm (the weapon arm resting), and in first person the off-hand copy plays it, mirrored,
	 * while the main hand rests. The server strikes it like any other move.
	 */
	public static void registerOffHand(String moveId) {
		if (!OFF_HAND.add(moveId)) throw new IllegalStateException("Weapon-art off-hand move marked twice: " + moveId);
	}

	/** Whether {@code moveId} is struck by the off hand ({@link #registerOffHand}). */
	public static boolean offHand(String moveId) {
		return OFF_HAND.contains(moveId);
	}

	public static void registerCarry(Item item, Carry carry) {
		if (CARRIES.putIfAbsent(item, carry) != null) {
			throw new IllegalStateException("Weapon-art carry registered twice: " + item);
		}
	}

	@Nullable
	public static Carry carry(Item item) {
		return CARRIES.get(item);
	}
}
