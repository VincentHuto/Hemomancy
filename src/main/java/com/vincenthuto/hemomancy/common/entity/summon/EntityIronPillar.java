package com.vincenthuto.hemomancy.common.entity.summon;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationStatusRules;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodestoneCollapseRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class EntityIronPillar extends FerricConstructEntity {
	private static final double MAGNETIC_RADIUS = 8.0D;
	private static final double MAGNETIC_PIN_RADIUS = 1.3D;
	/** When the pillar expires, everything it pulled within this radius is crushed against it. */
	public static final double CRUSH_RADIUS = 3.0D;
	public static final float CRUSH_DAMAGE = 4.0F;
	public static final float CRUSH_LODESTONE_BONUS = 2.0F;
	public float deathTicks = 1;
	private boolean magnetic;
	private int lifeTicks = 120;
	private final java.util.Set<java.util.UUID> pulled = new java.util.HashSet<>();
	/** Bodies pinned by their needles (blood moveset, stage 3): entity id to the game tick the pin ends. */
	private final java.util.Map<Integer, Long> pinned = new java.util.HashMap<>();

	public EntityIronPillar(EntityType<? extends EntityIronPillar> type, Level worldIn) {
		super(type, worldIn);

	}

	public EntityIronPillar(EntityType<? extends EntityIronPillar> type, Level worldIn, LivingEntity creator) {
		super(type, worldIn);
		setCreator(creator);
	}

	@Override
	protected void doPush(Entity entityIn) {
		if (isPlayerConstruct()) return;
		super.doPush(entityIn);
		if (magnetic && entityIn instanceof LivingEntity target && isMagneticTarget(target)) {
			pullTowardPillar(target, this.position().add(0.0D, this.getBbHeight() * 0.45D, 0.0D));
			return;
		}
		if (!(entityIn instanceof EntityIronPillar)) {
			if (getCreator() != null) {
				if (entityIn != creator) {
					entityIn.setDeltaMovement(0, 0.5f, 0);
				}
			} else {
				entityIn.setDeltaMovement(0, 0.5f, 0);
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (isPlayerConstruct()) {
			if (!level().isClientSide && isAlive()) tickMagnetism();
			return;
		}
		this.setYBodyRot(0);
		if (magnetic && !this.level().isClientSide) {
            if(tickCount % 20 == 1) com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.attached(this,
                    com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form.MAGNET,
                    MAGNETIC_RADIUS,Math.min(25,lifeTicks-tickCount),1);
			tickMagnetism();
		}

		// Particle MobEffects
		float f = (this.random.nextFloat() - 0.5F) * 2.0F;
		float f1 = -1;
		float f2 = (this.random.nextFloat() - 0.5F) * 2.0F;
		float f3 = (this.random.nextFloat() - 0.5F) * 1.5F;
		if (this.tickCount < 2) {
			FerricConstructEffects.erupt(level(), random, this.getX() + f, this.getY() + 2.0D + f1, this.getZ() + f2);
		}
		if (this.tickCount > 2 && this.tickCount < lifeTicks) {
			for (int i = 0; i < 2; i++) {
				FerricConstructEffects.seep(level(), this.getX() + f * 0.5, this.getY(), this.getZ() + f2 * 0.5);
				FerricConstructEffects.flake(level(), this.getX() + f, this.getY() + i + f3, this.getZ() + f2);
			}
		}
		if (!level().isClientSide && this.tickCount == lifeTicks) {
			FerricConstructEffects.expire(level(), random, this.getX() + f, this.getY() + 2.0D + f1, this.getZ() + f2);
			this.setHealth(0);

			playConstructExpirationSound();

		}
	}

	public void setMagnetic(int durationTicks) {
		this.magnetic = true;
		this.lifeTicks = Math.max(20, durationTicks);
	}

	public boolean isMagnetic() {
		return magnetic || isPlayerConstruct();
	}

	private void tickMagnetism() {
		Vec3 anchor = this.position().add(0.0D, this.getBbHeight() * 0.45D, 0.0D);
		this.level().getEntitiesOfClass(LivingEntity.class, new AABB(this.blockPosition()).inflate(MAGNETIC_RADIUS),
						target -> isMagneticTarget(target)
								&& target.position().distanceTo(anchor) <= MAGNETIC_RADIUS)
				.forEach(target -> pullTowardPillar(target, anchor));
	}

	private boolean isMagneticTarget(LivingEntity target) {
		if (target instanceof IBloodConstruct) return false;
		if (getCreator() instanceof net.minecraft.world.entity.player.Player player
                && !com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.canHarm(player, target)) return false;
        return ManipulationStatusRules.canMagnetize(target instanceof Monster || target.hasEffect(com.vincenthuto.hemomancy.common.init.EffectInit.lodestone),
				getCreator() != null && (target.isAlliedTo(getCreator()) || getCreator().isAlliedTo(target)),
				target == getCreator());
	}

	/** The game tick {@code body}'s needle pin against this pillar ends, or -1 when it is not pinned; for tests. */
	public long pinnedUntil(LivingEntity body) {
		Long until = pinned.get(body.getId());
		return until == null ? -1L : until;
	}

	public boolean attracts(LivingEntity target, java.util.UUID owner) {
        return isAlive() && isMagnetic() && getCreator() != null && getCreator().getUUID().equals(owner)
                && distanceToSqr(target) <= MAGNETIC_RADIUS * MAGNETIC_RADIUS && isMagneticTarget(target);
    }

    private void pullTowardPillar(LivingEntity target, Vec3 anchor) {
		Vec3 toAnchor = anchor.subtract(target.position());
		double distance = toAnchor.length();
		if (distance <= 0.001D) {
			return;
		}
		if (!level().isClientSide) pulled.add(target.getUUID());
		// A body pinned by its needles is held where it is, its motion cut, until the pin ends.
		Long pinnedUntil = pinned.get(target.getId());
		if (pinnedUntil != null && level().getGameTime() < pinnedUntil) {
			target.setDeltaMovement(target.getDeltaMovement().scale(com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedleRules.PIN_MOTION));
			target.hurtMarked = true;
			return;
		}
		int needles = com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles.count(target);
		// Bare 1, on Lodestone 1.5, and 0.15 more for each needle lodged in the body.
		double strength = (distance <= MAGNETIC_PIN_RADIUS ? 0.08D : 0.22D)
				* com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedleRules.pillarMultiplier(
						target.hasEffect(com.vincenthuto.hemomancy.common.init.EffectInit.lodestone), needles);
        strength *= 1 - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        Vec3 pull = toAnchor.normalize().scale(strength);
		target.setDeltaMovement(target.getDeltaMovement().add(pull).multiply(0.72D, 0.92D, 0.72D));
		target.hurtMarked = true;
		// Drawn in, a needled body is pinned against the iron ten ticks a needle, its needles spent. "Drawn in" is read
		// across the ground from the pillar's axis: the anchor stands 1.26 above the pillar's foot, so a body standing
		// on the same floor is never within the pin radius of it, however close it is drawn.
		double across = Math.hypot(target.getX() - getX(), target.getZ() - getZ());
		if (!level().isClientSide && needles > 0
				&& across <= com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedleRules.PIN_RADIUS) {
			pinned.put(target.getId(), level().getGameTime()
					+ com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedleRules.pinTicks(needles));
			com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles.spendAll(target);
		}
	}

	/** Player-cast magnetism ends by slamming everything it drew in against the iron: a direct Ferric hit. */
	@Override
	protected void onExpire(ServerLevel level, LivingEntity owner) {
		if (!(owner instanceof Player player) || pulled.isEmpty()) return;
		var magnetism = ManipulationInit.sanguine_magnetism.get();
		SchoolHitContext cast = SchoolDamage.projectileContext(this);
		if (cast == null) cast = SchoolDamage.context(magnetism, player);
		float mastery = (float) SkillPointHelper.getCrimsonMasteryMultiplier(player);
		Vec3 anchor = this.position().add(0.0D, this.getBbHeight() * 0.45D, 0.0D);
		boolean crushed = false;
		for (java.util.UUID id : pulled) {
			if (!(level.getEntity(id) instanceof LivingEntity target) || !target.isAlive()
					|| target.distanceToSqr(this) > CRUSH_RADIUS * CRUSH_RADIUS
					|| !ManipulationCombatHelper.canHarm(player, target)) continue;
			float damage = (CRUSH_DAMAGE + (SchoolStates.has(target, SchoolState.LODESTONE) ? CRUSH_LODESTONE_BONUS : 0))
					* mastery;
			ManipulationParticles.hurt(magnetism, target,
					SchoolDamage.attributed(damageSources().indirectMagic(this, player), cast.newAttack(), player), damage);
			crushed = true;
		}
		pulled.clear();
		if (crushed) {
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.LODESTONE_COLLAPSE, anchor, anchor, CRUSH_RADIUS,
					LodestoneCollapseRules.VISUAL_TICKS, 1 + level.random.nextInt(97));
			level.playSound(null, blockPosition(), SoundInit.MANIPULATION_LODESTONE_COLLAPSE_CRUSH.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
		}
	}

	@Override
	protected void tickDeath() {
		// Particle MobEffects
		float g = (this.random.nextFloat() - 0.5F) * 2.0F;
		float g1 = -1;
		float g2 = (this.random.nextFloat() - 0.5F) * 2.0F;
		deathTicks -= 0.05;
		if (this.deathTicks <= 0.1) {
			if (level().isClientSide) {
				playConstructDissolutionSound();
				FerricConstructEffects.dissolve(level(), random, this.getX() + g, this.getY() + 2.0D + g1, this.getZ() + g2);
			}
		}
		if (this.deathTicks <= 0.1 && !this.level().isClientSide) {
			this.remove(RemovalReason.KILLED);
		}

	}
}
