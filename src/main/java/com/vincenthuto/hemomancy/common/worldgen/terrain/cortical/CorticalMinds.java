package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import java.util.ArrayList;
import java.util.List;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.BiomeInit;

import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import com.vincenthuto.hemomancy.common.worldgen.structure.vagrantmind.VagrantMindPiece;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * Where the Cortical Drift's Vagrant Minds stand: the structure set's random-spread placement candidates whose centre
 * biome is the Drift. The archipelago feature builds its orbits around them and the Cortical Storm anchors on them, so
 * both read this one copy. It samples the biome source only and never loads a chunk.
 */
public final class CorticalMinds {
	private static final ResourceKey<StructureSet> VAGRANT_MIND_SET = ResourceKey
			.create(Registries.STRUCTURE_SET, Hemomancy.rloc("vagrant_mind"));

	/** The height a Mind's centre is taken at before its start chunk has been read. */
	public static final int FALLBACK_HEIGHT = 118;
	private static final ResourceKey<Structure> VAGRANT_MIND = ResourceKey.create(Registries.STRUCTURE,
			Hemomancy.rloc("vagrant_mind"));

	/** A Mind's centre column. */
	public record Mind(int x, int z) {
	}

	private CorticalMinds() {
	}

	/**
	 * Drift Mind placement candidates within {@code reach} of (x, z) on each axis. Uses the world seed exactly as
	 * random-spread structure placement does.
	 */
	public static List<Mind> near(ServerLevel level, int x, int z, int reach) {
		List<Mind> result = new ArrayList<>();
		var set = level.registryAccess().registry(Registries.STRUCTURE_SET)
				.flatMap(registry -> registry.getOptional(VAGRANT_MIND_SET));
		if (set.isEmpty() || !(set.get().placement() instanceof RandomSpreadStructurePlacement placement)) {
			return result;
		}
		BiomeSource biomes = level.getChunkSource().getGenerator().getBiomeSource();
		Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
		int spacing = placement.spacing();
		int minChunkX = Math.floorDiv(x - reach, 16);
		int maxChunkX = Math.floorDiv(x + reach, 16);
		int minChunkZ = Math.floorDiv(z - reach, 16);
		int maxChunkZ = Math.floorDiv(z + reach, 16);
		long worldSeed = level.getSeed();
		for (int gx = Math.floorDiv(minChunkX, spacing); gx <= Math.floorDiv(maxChunkX, spacing); gx++) {
			for (int gz = Math.floorDiv(minChunkZ, spacing); gz <= Math.floorDiv(maxChunkZ, spacing); gz++) {
				ChunkPos candidate = placement.getPotentialStructureChunk(worldSeed, gx * spacing, gz * spacing);
				int mindX = candidate.getMiddleBlockX();
				int mindZ = candidate.getMiddleBlockZ();
				if (Math.abs(mindX - x) <= reach && Math.abs(mindZ - z) <= reach && isDrift(biomes, sampler, mindX, mindZ)) {
					result.add(new Mind(mindX, mindZ));
				}
			}
		}
		return result;
	}

	/** The nearest of {@code candidates} within {@code reach} of (x, z) horizontally, or null. */
	public static Mind nearest(List<Mind> candidates, double x, double z, int reach) {
		Mind best = null;
		double bestDistance = Double.MAX_VALUE;
		double reachSqr = (double) reach * reach;
		for (Mind mind : candidates) {
			double dx = mind.x() - x;
			double dz = mind.z() - z;
			double distance = dx * dx + dz * dz;
			if (distance <= reachSqr && distance < bestDistance) {
				bestDistance = distance;
				best = mind;
			}
		}
		return best;
	}

	/**
	 * A Mind's centre height: the generated Mind's own origin when its start chunk is loaded, read without loading
	 * anything; otherwise {@link #FALLBACK_HEIGHT}, the middle of the structure's start height (Y 96 to 140). The sync
	 * sends again when the real height becomes readable, so a storm planned on the fallback is replanned once.
	 */
	public static int height(ServerLevel level, Mind mind) {
		var chunk = level.getChunkSource().getChunkNow(mind.x() >> 4, mind.z() >> 4);
		var structure = level.registryAccess().registry(Registries.STRUCTURE)
				.flatMap(registry -> registry.getOptional(VAGRANT_MIND));
		if (chunk != null && structure.isPresent()) {
			var start = chunk.getStartForStructure(structure.get());
			if (start != null && start.isValid()) {
				for (var piece : start.getPieces()) {
					if (piece instanceof VagrantMindPiece mindPiece) {
						return mindPiece.origin().getY();
					}
				}
			}
		}
		return FALLBACK_HEIGHT;
	}

	private static boolean isDrift(BiomeSource biomes, Climate.Sampler sampler, int x, int z) {
		return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z), sampler)
				.is(BiomeInit.CORTICAL_DRIFT);
	}
}
