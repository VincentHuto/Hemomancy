package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodNeedleEntity;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.OptionalDouble;

/**
 * The needle flick, Ferric's school light (blood moveset, stage 3), on Blood Needle's kit: a left click in the weapon
 * grip forges one needle at the Staff's head and snaps it along the look. It is weak and travels; its worth is the needle
 * it leaves lodged in the body ({@link LodgedNeedles}), the handle the guard, the movement and both heavies act on.
 *
 * <p>Paid through {@code ownerId} as one pulse ({@link PulsePrice}). A click while it cools is taken and does nothing, so
 * a mashed click never falls through to the plain whip tap; so is a click it cannot pay for, which says so.
 */
public record NeedleFlickStrike(String ownerId) implements LightStrike {
	@Override
	public boolean wants(Player player) {
		return !player.isUsingItem();
	}

	@Override
	public boolean strike(ServerPlayer player) {
		if (!wants(player)) return false;
		BloodManipulation owner = ManipulationInit.getByName(ownerId);
		if (owner == null || !(player.level() instanceof ServerLevel level)) return false;
		if (!FerricCooldowns.ready(player, FerricCooldowns.FLICK)) return true;
		OptionalDouble work = PulsePrice.pay(player, owner, NeedleFlickRules.PRICE, 1);
		if (work.isEmpty()) return true;
		FerricCooldowns.start(player, FerricCooldowns.FLICK, NeedleFlickRules.COOLDOWN_TICKS);
		flick(player, level, owner, work.getAsDouble());
		return true;
	}

	/** One forged needle off the Staff's head along the look; a dry pulse lands softer by its work share. */
	static BloodNeedleEntity flick(ServerPlayer player, ServerLevel level, BloodManipulation owner, double work) {
		Vec3 look = player.getLookAngle();
		BloodNeedleEntity needle = BloodNeedleEntity.fromManipulation(level, player, player.getMainHandItem());
		needle.setPos(head(player));
		needle.setBaseDamage(NeedleFlickRules.baseDamage(SkillPointHelper.getCrimsonMasteryMultiplier(player)));
		needle.setForged(true);
		needle.setDamageTemper(owner.getTend());
		needle.setSecondaryDamageTemper(owner.getSecondaryTend());
		needle.shoot(look.x, look.y, look.z, NeedleFlickRules.SPEED, NeedleFlickRules.INACCURACY);
		LodgedNeedles.tag(needle, LodgedNeedles.volley(player, false));
		try (var cast = SchoolDamage.cast(owner, player, 1.0F, (float) work)) {
			level.addFreshEntity(needle);
		}
		// A replay, so a flick the tick the last one's cue ends forges from the start rather than refreshing a fraying one.
		ManipulationVisuals.replay(player, ManipulationVisuals.Form.NEEDLE_FLICK, 0.0D, NeedleFlickRules.FRAY_END, 0);
		ManipulationCastSounds.play(level, player.blockPosition(), SoundSource.PLAYERS, owner.getName(), NeedleFlickRules.SOUND_PITCH);
		return needle;
	}

	/** Where the needle leaves the Staff's head: before the eye, a little down and to the main hand's side. */
	static Vec3 head(Player player) {
		Vec3 look = player.getLookAngle();
		Vec3 side = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
		side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
		if (player.getMainArm() == HumanoidArm.LEFT) side = side.scale(-1.0D);
		return player.getEyePosition().add(look.scale(NeedleFlickRules.HEAD_FORWARD))
				.add(side.scale(NeedleFlickRules.HEAD_SIDE)).add(0.0D, -NeedleFlickRules.HEAD_DOWN, 0.0D);
	}
}
