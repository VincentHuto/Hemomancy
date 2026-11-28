package com.vincenthuto.hemomancy.gametest.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.vincenthuto.hemomancy.gametest.GameTestIsolation;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Test-only: the GameTest server bakes its worlds from the flat preset over an empty level-stem registry, so no
 * datapack dimension exists. This hands the bake the datapack stems named in {@link GameTestIsolation#DIMENSIONS}
 * (the Chamber of Will by default), so they load beside the preset's Overworld, Nether and End.
 */
@Mixin(value = GameTestServer.class, remap = false)
public class GameTestDimensionsMixin {
	@ModifyArg(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;"
			+ "bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;"))
	private static Registry<LevelStem> hemomancy$datapackStems(Registry<LevelStem> empty,
			@Local(argsOnly = true) WorldLoader.DataLoadContext context) {
		return GameTestIsolation.datapackStems(context.datapackDimensions().registryOrThrow(Registries.LEVEL_STEM));
	}
}
