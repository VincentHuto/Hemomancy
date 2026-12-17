package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity;
import com.vincenthuto.hemomancy.common.network.menagerie.SamplingMountInput;
import net.minecraft.client.Minecraft;
import com.vincenthuto.hemomancy.common.network.PacketHandler;

final class SamplingMountClientInput {
    private static int last = -1;

    private SamplingMountClientInput() {}

    static void tick(Minecraft minecraft) {
        var rider = minecraft.player;
        if (rider == null || !(rider.getVehicle() instanceof SamplingMountEntity mount)
                || mount.getControllingPassenger() != rider) {
            last = -1;
            return;
        }
        int flags = 0;
        if (minecraft.screen == null) {
            var keys = minecraft.options;
            if (keys.keyUp.isDown()) flags |= SamplingMountEntity.FORWARD;
            if (keys.keyDown.isDown()) flags |= SamplingMountEntity.BACK;
            if (keys.keyLeft.isDown()) flags |= SamplingMountEntity.LEFT;
            if (keys.keyRight.isDown()) flags |= SamplingMountEntity.RIGHT;
            if (keys.keyJump.isDown()) flags |= SamplingMountEntity.JUMP;
            if (keys.keySprint.isDown()) flags |= SamplingMountEntity.DIVE;
            if (KeyMappings.mountLatch.isDown()) flags |= SamplingMountEntity.LATCH;
        }
        if (flags != last || rider.tickCount % 6 == 0) {
            PacketHandler.sendToServer(new SamplingMountInput(flags));
            last = flags;
        }
    }
}
