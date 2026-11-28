package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.init.*;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.UseManipKeyPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * R casts the one selected memory (the owner's correction, 2026-11-27): the entry selected on the radial or with the
 * cycle key. Charge, continuous and quick casts are handled here; no other key casts, and the
 * radial is tied to none. Ticked once per client tick by ClientInputEvents.
 */
public final class ManipulationChargeInput {

    private ManipulationChargeInput() {
    }

    private static final KeyState R_KEY = new KeyState();

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            R_KEY.reset();
            return;
        }
        if (com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis.blocksActions(mc.player)) {
            interruptManipulationCharge();
            return;
        }
        var known = HemoCapabilityAccess.getKnownManipulations(mc.player);
        R_KEY.tick(mc, known, KeyMappings.useManip);
    }

    public static void interruptManipulationCharge() {
        R_KEY.interrupt(KeyMappings.useManip);
    }

    /** The held ticks of R's charge. */
    public static int getManipulationChargeTicks() {
        return R_KEY.manipulationChargeTicks;
    }

    public static void manipulationCastAccepted() {
        R_KEY.castAccepted();
    }

    public static String getChargingManipulationName() {
        return R_KEY.chargingName();
    }

    public static float getManipulationChargeProgress() {
        var manipulation = ManipulationInit.getByName(getChargingManipulationName());
        return manipulation == null ? 0.0F
                : com.vincenthuto.hemomancy.common.manipulation.ManipulationCastingRules.chargeFraction(
                        getManipulationChargeTicks(), manipulation.getRequiredChargeTicks());
    }

    /** R's press: the selected memory it casts, held ticks and what was last sent. */
    private static final class KeyState {
        private int manipulationChargeTicks;
        private String lastManipulationName = "";
        private EnumManipulationType lastManipulationType;
        private boolean suppressManipulationUntilRelease;

        private void reset() {
            manipulationChargeTicks = 0;
            lastManipulationName = "";
            lastManipulationType = null;
            suppressManipulationUntilRelease = false;
        }

        private void tick(Minecraft mc, IKnownManipulations known, KeyMapping key) {
            boolean down = key.isDown();
            boolean clicked = key.consumeClick();
            var memory = known == null ? null : known.getSelectedMemoryRef();
            // Nothing selected, an entry put down, or a selection with nothing to cast (a selection-only tool) casts nothing.
            if (memory != null && (memory.id().isEmpty() || !known.isMemoryEquipped(memory) || !ReliquaryPool.castsOnR(memory))) memory = null;
            boolean thelemic = memory != null && memory.kind() == MemoryEntryKind.THELEMIC_MEMORY;
            var selected = memory == null || thelemic ? null : ManipulationInit.getByName(memory.id());
            if (selected == null && !thelemic) {
                stopCastingChargePresentation();
                if (lastManipulationType == EnumManipulationType.CONTINUOUS && manipulationChargeTicks > 0) {
                    PacketHandler.sendToServer(UseManipKeyPacket.stopContinuous());
                }
                manipulationChargeTicks = 0;
                lastManipulationName = "";
                lastManipulationType = null;
                return;
            }
            var type = thelemic ? EnumManipulationType.PASSIVE : selected.getType();
            if (!memory.storageKey().equals(lastManipulationName)) {
                stopCastingChargePresentation();
                if (lastManipulationType == EnumManipulationType.CONTINUOUS && manipulationChargeTicks > 0) {
                    PacketHandler.sendToServer(UseManipKeyPacket.stopContinuous());
                }
                manipulationChargeTicks = 0;
                lastManipulationName = memory.storageKey();
                lastManipulationType = type;
                suppressManipulationUntilRelease = down && !clicked;
            }
            if (suppressManipulationUntilRelease) {
                if (down) return;
                suppressManipulationUntilRelease = false;
            }
            if (type == EnumManipulationType.CHARGED && down
                    && mc.player.hurtTime > 0 && mc.player.hurtTime == mc.player.hurtDuration
                    && manipulationChargeTicks > 0) {
                manipulationChargeTicks = com.vincenthuto.hemomancy.common.capability.player.shared.skill.BodyRefinementSkillRules
                        .retainedChargeTicks(manipulationChargeTicks,
                                SkillPointHelper.getNervesOfSteelLevel(mc.player));
            }
            var input = ManipulationInputRules.tick(type, down, clicked,
                    manipulationChargeTicks, thelemic ? 0 : selected.getRequiredChargeTicks());
            manipulationChargeTicks = input.nextHeldTicks();
            if (type == EnumManipulationType.CHARGED
                    && down && input.action() != ManipulationInputRules.Action.CAST
                    && (manipulationChargeTicks == 1 || manipulationChargeTicks % 4 == 0)) {
                PacketHandler.sendToServer(new com.vincenthuto.hemomancy.common.network.CastingChargePacket(
                        selected.getName(), manipulationChargeTicks));
            }
            if (type == EnumManipulationType.CHARGED
                    && (down || input.action() == ManipulationInputRules.Action.CAST)
                    && com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.chargeForm(selected.getName()) != null
                    && (manipulationChargeTicks % 4 == 0 || input.action() == ManipulationInputRules.Action.CAST)) {
                PacketHandler.sendToServer(new com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.ManipulationChargeVisualPacket(
                        selected.getName(), input.action() == ManipulationInputRules.Action.CAST ? 0 : manipulationChargeTicks));
            }
            switch (input.action()) {
                case NONE -> {
                }
                case START_CONTINUOUS -> PacketHandler.sendToServer(UseManipKeyPacket.startContinuous());
                case STOP_CONTINUOUS -> PacketHandler.sendToServer(UseManipKeyPacket.stopContinuous());
                case CAST -> PacketHandler.sendToServer(UseManipKeyPacket.cast(input.castTicks()));
            }
        }

        private void interrupt(KeyMapping key) {
            stopCastingChargePresentation();
            if (manipulationChargeTicks > 0) {
                if (lastManipulationType == EnumManipulationType.CONTINUOUS) {
                    PacketHandler.sendToServer(UseManipKeyPacket.stopContinuous());
                }
            }
            manipulationChargeTicks = 0;
            suppressManipulationUntilRelease = key.isDown();
            while (key.consumeClick()) { }
        }

        private void stopCastingChargePresentation() {
            if (lastManipulationType == EnumManipulationType.CHARGED && manipulationChargeTicks > 0) {
                PacketHandler.sendToServer(new com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.ManipulationChargeVisualPacket(
                        lastManipulationName, 0));
                PacketHandler.sendToServer(new com.vincenthuto.hemomancy.common.network.CastingChargePacket(lastManipulationName, 0));
            }
        }

        private void castAccepted() {
            var manipulation = ManipulationInit.getByName(lastManipulationName);
            if (lastManipulationType == EnumManipulationType.CHARGED && manipulation != null
                    && manipulationChargeTicks >= manipulation.getRequiredChargeTicks()) {
                manipulationChargeTicks = 0;
            }
        }

        private String chargingName() {
            return lastManipulationType == EnumManipulationType.CHARGED && manipulationChargeTicks > 0
                    ? lastManipulationName : "";
        }
    }
}
