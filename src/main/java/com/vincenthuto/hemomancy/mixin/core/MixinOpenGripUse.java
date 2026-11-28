package com.vincenthuto.hemomancy.mixin.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vincenthuto.hemomancy.client.event.OpenGripInput;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps an open-grip Absorption held on the attack button (blood moveset, stage 1). While the player uses an item,
 * vanilla lets go once the use button is up; for a use {@link OpenGripInput} began from the attack button, the held
 * attack button counts as the use button. Every other key read in the method is left as it was. Wrapped, not
 * redirected, so another mod's wrapper of the same read still runs.
 */
@Mixin(Minecraft.class)
public abstract class MixinOpenGripUse {
	@WrapOperation(method = "handleKeybinds",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"), remap = false)
	private boolean hemomancy$attackHoldsOpenGripUse(KeyMapping key, Operation<Boolean> original) {
		if (original.call(key)) return true;
		Minecraft minecraft = (Minecraft) (Object) this;
		return key == minecraft.options.keyUse && OpenGripInput.holdsUse(minecraft);
	}
}
