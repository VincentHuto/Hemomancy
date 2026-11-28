package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hutoslib.common.lightning.LightningTestConfig;
import com.vincenthuto.hutoslib.common.lightning.LightningTesterSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

@net.neoforged.fml.common.EventBusSubscriber(modid=com.vincenthuto.hemomancy.Hemomancy.MOD_ID)
public final class DuctilisLightningEffects {
	private static final int OUTER_YELLOW = 0xE8FFE84A;
	private static final int INNER_WHITE = 0xFFFFFFFF;
	private static final double GOLDEN_ANGLE = Math.PI * (3.0D - Math.sqrt(5.0D));
	private record Restrike(ServerLevel level, LivingEntity source, Vec3 start, Vec3 end, long at, long seed) {}
	private static final java.util.List<Restrike> RESTRIKES=new java.util.ArrayList<>();
	/** A cue held back a few ticks: a Living Crossbow chain's hops shown one after another. */
	private record Later(ServerLevel level, long at, Runnable cue) {}
	private static final java.util.List<Later> LATER = new java.util.ArrayList<>();

	private DuctilisLightningEffects() {
	}

	public static void conductorStrike(LivingEntity caster, Vec3 endpoint) {
		if (!(caster.level() instanceof ServerLevel level)) return;
		Vec3 start = castOrigin(caster, .18);
		spawn(level, caster, start, endpoint, seed(level, caster, endpoint.hashCode()), 62, 2.1f, 8, 7, .08f, .012f);
	}

	public static void conductorDischarge(LivingEntity source, Vec3 surface, LivingEntity target) {
		if (!(source.level() instanceof ServerLevel level)) return;
		Vec3 end=target.position().add(0,target.getBbHeight()*.55,0);
		spawn(level,source,surface,end,seed(level,source,target.getId()),62,2.1f,8,7,.07f,.01f);
		restrike(level,source,surface,end);
		nervousImpact(target);
	}

	public static void activationPotential(Player player, LivingEntity target, int index) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 start = castOrigin(player, .35);
		Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
		nervousImpact(target);
		long seed = seed(level, player, target.getId() * 31L + index);
		spawn(level, player, start, end, seed, 64.0F, 2.0F, 7, 7, 0.11F, 0.017F);
		if(index<6)restrike(level,player,start,end);

		if (index < 6) {
			RandomSource random = level.random;
			Vec3 forkEnd = end.add(randomSigned(random, 0.28D), random.nextDouble() * 0.25D - 0.05D,
					randomSigned(random, 0.28D));
			spawn(level, player, end, forkEnd, seed ^ 0x5DEECE66DL, 48.0F, 1.6F, 5, 4, 0.06F, 0.01F);
		}
	}

	public static void synapticJolt(LivingEntity caster, LivingEntity target) {
		if (!(caster.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 start = castOrigin(caster, .18);
		Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.62D, 0.0D);
		nervousImpact(target);
		link(caster,target,10);
		long seed = seed(level, caster, target.getId() * 17L);
		spawn(level, caster, start, end, seed, 72.0F, 2.4F, 6, 8, 0.09F, 0.014F);
		restrike(level,caster,start,end);
		spawn(level, caster, end, end.add(randomSigned(level.random, 0.35D), 0.18D,
				randomSigned(level.random, 0.35D)), seed ^ 0xBADC0FFEE0DDF00DL, 56.0F, 2.0F, 4, 5, 0.05F, 0.012F);
	}

	public static void conductiveMark(LivingEntity caster, LivingEntity target) {
		if (!(caster.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
		double rotation = level.getGameTime() * 0.19D + target.getId();
		for (int i = 0; i < 5; i++) {
			double angle = rotation + i * Math.PI * 2.0D / 5.0D;
			Vec3 start = center.add(Math.cos(angle) * 0.52D, -0.25D + (i % 2) * 0.24D, Math.sin(angle) * 0.52D);
			Vec3 end = center.add(Math.cos(angle + 0.95D) * 0.52D, 0.25D - (i % 2) * 0.24D,
					Math.sin(angle + 0.95D) * 0.52D);
			spawn(level, caster, start, end, seed(level, caster, target.getId() * 53L + i), 44.0F, 1.6F, 5, 5,
					0.055F, 0.011F);
		}
	}

	public static void conductiveArc(LivingEntity source, LivingEntity target, int index) {
		if (!(source.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 start = source instanceof Player ? castOrigin(source, .3) : source.position().add(0.0D, source.getBbHeight() * 0.58D, 0.0D);
		Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
		link(source,target,10);
		spawn(level, source, start, end, seed(level, source, target.getId() * 97L + index), 62.0F, 2.1F, 6, 7,
				0.085F, 0.014F);
		restrike(level,source,start,end);
	}

	/**
	 * The plain arc of a Living Crossbow chain hop, shown {@code delay} ticks from now so the chain is seen to run body to
	 * body (presentation only; the hop has already struck).
	 */
	public static void conductiveArc(LivingEntity source, LivingEntity target, int index, int delay) {
		if (!(source.level() instanceof ServerLevel level)) return;
		if (delay <= 0) {
			conductiveArc(source, target, index);
			return;
		}
		Vec3 start = source.position().add(0.0D, source.getBbHeight() * 0.58D, 0.0D);
		Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
		link(source, target, 10 + delay);
		long seed = seed(level, source, target.getId() * 97L + index);
		later(level, delay, () -> {
			spawn(level, source, start, end, seed, 62.0F, 2.1F, 6, 7, 0.085F, 0.014F);
			restrike(level, source, start, end);
		});
	}

	/**
	 * A hop the Living Crossbow's chain buys by spending a Disrupted body (the form's finisher), shown {@code delay} ticks
	 * from now so the chain is seen to travel body to body: a twin-stranded bolt, thicker and longer-lived than the plain
	 * arc, struck again three ticks on, with a fork off the struck body and its nerves lit. Positions are taken now, so a
	 * body the hop killed still shows the bolt that killed it. {@code caster} seeds the bolts.
	 */
	public static void conductedArc(LivingEntity caster, LivingEntity source, LivingEntity target, int index, int delay) {
		if (!(source.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 start = source.position().add(0.0D, source.getBbHeight() * 0.58D, 0.0D);
		Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
		link(source, target, 16 + delay);
		long seed = seed(level, caster, target.getId() * 131L + index);
		Vec3 fork = end.add(randomSigned(level.random, 0.7D), 0.55D, randomSigned(level.random, 0.7D));
		Vec3 ground = new Vec3(end.x + randomSigned(level.random, 0.5D), target.getY(), end.z + randomSigned(level.random, 0.5D));
		later(level, delay, () -> {
			spawn(level, caster, start, end, seed, 70.0F, 2.6F, 16, 8, 0.22F, 0.1F);
			spawn(level, caster, start, end, seed ^ 0x2545F4914F6CDD1DL, 64.0F, 2.4F, 14, 7, 0.32F, 0.055F);
			restrike(level, caster, start, end);
			spawn(level, caster, end, fork, seed ^ 0x5DEECE66DL, 56.0F, 2.0F, 10, 5, 0.1F, 0.026F);
			// The spent charge earthing: a short bolt from the chest into the ground at the body's feet.
			spawn(level, caster, end, ground, seed ^ 0x9E3779B97F4A7C15L, 56.0F, 2.0F, 10, 5, 0.12F, 0.03F);
		});
	}

	/**
	 * A Disrupted body discharging the chain's charge (the Living Crossbow's finisher): a bolt struck down onto it from
	 * above and a star of bolts thrown out of its chest, as Hemolymphal Pulse throws them from the caster, the more the
	 * more levels it spent. Server side, at {@code chest} over {@code feet}; {@code caster} seeds the bolts.
	 */
	public static void discharge(ServerLevel level, LivingEntity caster, Vec3 chest, Vec3 feet, int levels) {
		long seed = seed(level, caster, (long) chest.hashCode() * 7919L);
		Vec3 sky = chest.add(randomSigned(level.random, 0.4D), 5.5D, randomSigned(level.random, 0.4D));
		spawn(level, caster, sky, feet, seed, 80.0F, 3.0F, 12, 8, 0.22F, 0.08F);
		restrike(level, caster, sky, feet);
		int count = 6 + 2 * Math.min(4, Math.max(1, levels));
		double rotation = level.random.nextDouble() * Math.PI * 2.0D;
		for (int i = 0; i < count; i++) {
			Vec3 direction = sphericalDirection(i, count, rotation);
			Vec3 out = new Vec3(direction.x, Math.abs(direction.y) * 0.6D, direction.z).normalize();
			double distance = 1.6D + level.random.nextDouble() * 1.1D;
			spawn(level, caster, chest.add(out.scale(0.3D)), chest.add(out.scale(distance)), seed + i * 31L, 40.0F, 2.0F, 10,
					5, 0.12F, 0.035F);
		}
	}

	/** {@code cue} played on the server tick {@code delay} ticks from now (presentation only). */
	public static void later(ServerLevel level, int delay, Runnable cue) {
		if (delay <= 0) {
			cue.run();
			return;
		}
		if (LATER.size() < 64) LATER.add(new Later(level, level.getGameTime() + delay, cue));
	}

	public static void hemolymphalPulse(Player player) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.58D, 0.0D);
		com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.burst(level,
				com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form.NERVE_PULSE,
				player.position(),player.position(),24,32);
		double rotation = level.getGameTime() * 0.13D + player.getId();
		int count = 12;
		for (int i = 0; i < count; i++) {
			Vec3 direction = sphericalDirection(i, count, rotation);
			double distance = 1.35D + level.random.nextDouble() * 0.95D;
			Vec3 start = center.add(direction.scale(0.24D));
			Vec3 end = center.add(direction.scale(distance));
			spawn(level, player, start, end, seed(level, player, i), 40.0F, 1.8F, 8, 5, 0.09F, 0.012F);
		}
	}

	public static void sanguineWard(Player player) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.56D, 0.0D);
		double rotation = level.getGameTime() * 0.21D + player.getYRot() * Math.PI / 180.0D;
		for (int i = 0; i < 6; i++) {
			double angle = rotation + i * Math.PI / 3.0D;
			double nextAngle = angle + Math.PI * 0.38D;
			Vec3 start = center.add(Math.cos(angle) * 0.72D, -0.25D + (i % 2) * 0.5D, Math.sin(angle) * 0.72D);
			Vec3 end = center.add(Math.cos(nextAngle) * 0.72D, 0.25D - (i % 2) * 0.5D,
					Math.sin(nextAngle) * 0.72D);
			spawn(level, player, start, end, seed(level, player, 80L + i), 36.0F, 1.4F, 8, 5, 0.08F, 0.012F);
		}
	}

	public static void crimsonHarvest(Player player, BlockPos target, int index) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}

		Vec3 start = player.position().add(0.0D, 0.95D, 0.0D);
		Vec3 end = Vec3.atCenterOf(target).add(0.0D, 0.08D + level.random.nextDouble() * 0.22D, 0.0D);
		spawn(level, player, start, end, seed(level, player, target.asLong() + index), 48.0F, 1.8F, 6, 5, 0.08F,
				0.025F);
	}

	private static Vec3 sphericalDirection(int index, int count, double rotation) {
		double y = 1.0D - (index + 0.5D) * 2.0D / count;
		double horizontalRadius = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
		double theta = index * GOLDEN_ANGLE + rotation;
		return new Vec3(Math.cos(theta) * horizontalRadius, y, Math.sin(theta) * horizontalRadius);
	}

	public static void livingCircuit(LivingEntity source, LivingEntity target) {
		link(source,target,25);
	}

	public static void sensoryResponse(LivingEntity target) {
		com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.attached(target,
				com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form.NERVE_HIT, .4, 18, 1);
	}

	private static void link(LivingEntity source, LivingEntity target, int ticks) {
        com.vincenthuto.hemomancy.common.manipulation.FerricDuctilisStatusVisuals.link(source,target,ticks);
    }

	private static void nervousImpact(LivingEntity target) {
		if (target.level() instanceof ServerLevel level)
			com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.burst(level,
					com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form.NERVE_HIT,
					target.position().add(0,target.getBbHeight()*.6,0),target.position(),.5,12);
	}

	private static void restrike(ServerLevel level,LivingEntity source,Vec3 start,Vec3 end) {
		if(RESTRIKES.size()<32)RESTRIKES.add(new Restrike(level,source,start,end,level.getGameTime()+3,seed(level,source,end.hashCode())));
	}
	@net.neoforged.bus.api.SubscribeEvent public static void tickRestrikes(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
		var iterator=RESTRIKES.iterator();
		while(iterator.hasNext()) {
			var strike=iterator.next();
			if(strike.level.getGameTime()<strike.at)continue;
			iterator.remove();
			if(strike.source.isAlive() && strike.source.level()==strike.level)
				spawn(strike.level,strike.source,strike.start,strike.end,strike.seed,72,3,3,6,.055f,.009f);
		}
		if (LATER.isEmpty()) return;
		java.util.List<Later> due = new java.util.ArrayList<>();
		LATER.removeIf(later -> {
			if (later.level.getGameTime() < later.at) return false;
			due.add(later);
			return true;
		});
		for (Later later : due) later.cue.run();
	}
	/** Called by {@code TransientServerStateEvents} when a server starts and stops. */
	public static void clearSessionState() {RESTRIKES.clear(); LATER.clear();}

	private static Vec3 castOrigin(LivingEntity source,double down) {
		// Keep a player's luminous core in front of the first-person near plane.
		return source.getEyePosition().subtract(0,down,0).add(source instanceof Player ? source.getLookAngle().scale(.4) : Vec3.ZERO);
	}

	private static void spawn(ServerLevel level, Player player, Vec3 start, Vec3 end, long seed, float ticksPerMeter,
			float speed, int maxAge, int fract, float maxOffset, float size) {
		LightningTesterSpawner.spawn(level, serverPlayer(player), start, end,
				config(start.distanceTo(end), seed, ticksPerMeter, speed, maxAge, fract, maxOffset, size));
	}

	private static void spawn(ServerLevel level, LivingEntity caster, Vec3 start, Vec3 end, long seed,
			float ticksPerMeter, float speed, int maxAge, int fract, float maxOffset, float size) {
		LightningTesterSpawner.spawn(level, caster instanceof ServerPlayer serverPlayer ? serverPlayer : null, start, end,
				config(start.distanceTo(end), seed, ticksPerMeter, speed, maxAge, fract, maxOffset, size));
	}

	private static LightningTestConfig config(double range, long seed, float ticksPerMeter, float speed, int maxAge,
			int fract, float maxOffset, float size) {
		return new LightningTestConfig(LightningTestConfig.Backend.BOLT, OUTER_YELLOW, OUTER_YELLOW, INNER_WHITE,
				(float) Math.max(8.0D, range + 4.0D), 0.0F, 0.0F, 0.0F, ticksPerMeter, speed, maxAge, fract,
				maxOffset, size, true, seed, false, 20);
	}

	@Nullable
	private static ServerPlayer serverPlayer(Player player) {
		return player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
	}

	private static long seed(ServerLevel level, Player player, long salt) {
		return level.random.nextLong() ^ player.getUUID().getLeastSignificantBits() ^ (level.getGameTime() << 16)
				^ salt;
	}

	private static long seed(ServerLevel level, LivingEntity caster, long salt) {
		return level.random.nextLong() ^ caster.getUUID().getLeastSignificantBits() ^ (level.getGameTime() << 16)
				^ salt;
	}

	private static double randomSigned(RandomSource random, double amount) {
		return (random.nextDouble() * 2.0D - 1.0D) * amount;
	}
}
