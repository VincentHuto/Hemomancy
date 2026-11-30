package com.vincenthuto.hemomancy.client.sound;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodAbsorptionItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodProjectionItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.engram.EngramTracing;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * The loop under a held verb channel (Sound S3/S4, 2026-11-29): the Projection cell hand's stream, the Absorption cell
 * hand's draw, or the Living Staff's channel in the open grip. It stops the tick the hold ends, with no tail.
 */
public final class VerbChannelSound extends AbstractTickableSoundInstance {
	/** What a player's held item channels, by the loop it sounds. */
	public enum Kind {
		STREAM, DRAW, STAFF;

		SoundEvent event() {
			return switch (this) {
				case STREAM -> SoundInit.MANIPULATION_BLOOD_PROJECTION_STREAM.get();
				case DRAW -> SoundInit.MANIPULATION_BLOOD_ABSORPTION_DRAW.get();
				case STAFF -> SoundInit.ITEM_LIVING_STAFF_CHANNEL_LOOP.get();
			};
		}
	}

	private final Player caster;
	private final Kind kind;

	public VerbChannelSound(Player caster, Kind kind) {
		super(kind.event(), SoundSource.PLAYERS, RandomSource.create());
		this.caster = caster;
		this.kind = kind;
		this.looping = true;
		this.delay = 0;
		this.volume = 0.8F;
		this.pitch = pitchFor(caster, kind);
		updatePosition();
	}

	/**
	 * The loop {@code player}'s hold sounds now, or null. The Staff in the weapon grip runs its moveset, not a channel,
	 * and a Staff threading an engram opens none.
	 */
	@Nullable
	public static Kind kindOf(Player player) {
		if (!player.isAlive() || player.isRemoved() || !player.isUsingItem()) return null;
		ItemStack used = player.getUseItem();
		if (used.getItem() instanceof BloodProjectionItem) return Kind.STREAM;
		if (used.getItem() instanceof BloodAbsorptionItem) return Kind.DRAW;
		if (used.getItem() instanceof LivingStaffItem && !EngramTracing.isTracing(player)
				&& !(Moveset.weaponGrip(player) && used == player.getMainHandItem())) return Kind.STAFF;
		return null;
	}

	/** The Staff draws in a little lower than it pours out. */
	private static float pitchFor(Player player, Kind kind) {
		return kind == Kind.STAFF && VerbChannel.activeVerb(player) == Verb.ABSORB ? 0.92F : 1.0F;
	}

	public Kind kind() {
		return kind;
	}

	@Override
	public void tick() {
		if (kindOf(caster) != kind) {
			stop();
			return;
		}
		pitch = pitchFor(caster, kind);
		updatePosition();
	}

	public void forceStop() {
		stop();
	}

	private void updatePosition() {
		x = caster.getX();
		y = caster.getEyeY() - 0.4D;
		z = caster.getZ();
	}
}
