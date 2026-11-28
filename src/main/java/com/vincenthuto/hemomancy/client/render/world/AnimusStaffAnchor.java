package com.vincenthuto.hemomancy.client.render.world;

import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Where an Animus stage 3 move leaves its caster (blood moveset, stage 3): the head of the Living Staff as it is drawn
 * this frame while the Staff is in use, else the drawn palm, else the shared rules' hand. The slab's feeding stream, the
 * heave's cord and the condensed cloud's thread all run from here, so they meet the first-person palm and the
 * third-person Staff alike.
 */
final class AnimusStaffAnchor {
    private AnimusStaffAnchor() {}

    /** The caster's Staff head, or their palm, in world space. */
    static Vec3 head(Player caster, float partial) {
        Vec3 staff = CellHandStreams.staffHead(caster);
        return staff != null ? staff : CellHandStreams.palm(caster, caster.getMainArm() == HumanoidArm.LEFT, partial);
    }
}
