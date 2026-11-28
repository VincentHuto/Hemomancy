package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.*;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Preview only. The client names the memory it charges (the one selected memory R casts); the server checks
 * it is the selection and cast-ready, and clips its aim. A blank name reads the selection.
 */
public record ManipulationChargeVisualPacket(String manipulation, int heldTicks) implements CustomPacketPayload {
    public static final Type<ManipulationChargeVisualPacket> TYPE = new Type<>(Hemomancy.rloc("manipulation_charge_visual"));
    public static final StreamCodec<FriendlyByteBuf, ManipulationChargeVisualPacket> STREAM_CODEC =
            StreamCodec.of((buf,p) -> { buf.writeUtf(p.manipulation,128); buf.writeVarInt(p.heldTicks); },
                    buf -> new ManipulationChargeVisualPacket(buf.readUtf(128), buf.readVarInt()));

    /** The selection's charge, unnamed. */
    public ManipulationChargeVisualPacket(int heldTicks) {
        this("", heldTicks);
    }

    public static void handle(ManipulationChargeVisualPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (packet.heldTicks>0 && com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis.isParalyzed(player)) return;
            var known=HemoCapabilityAccess.getKnownManipulations(player);
            BloodManipulation selected;
            if (packet.manipulation.isBlank()) {
                if(packet.heldTicks>0 && known.getSelectedMemoryRef().kind()!=MemoryEntryKind.MANIPULATION) return;
                var saved=known.getSelectedManip();
                selected=saved==null?null:ManipulationInit.getByName(saved.getName());
            } else {
                selected=ManipulationInit.getByName(packet.manipulation);
                if(selected!=null && packet.heldTicks>0
                        && (known.getSelectedManip()==null || !selected.getName().equals(known.getSelectedManip().getName()))) return;
            }
            if(selected==null || selected.getType()!=EnumManipulationType.CHARGED) return;
            var form=ManipulationVisuals.chargeForm(selected.getName());
            if(form==null || packet.heldTicks<0 || packet.heldTicks>selected.getRequiredChargeTicks())return;
            if(packet.heldTicks>0 && (!selected.isEquippedCastReady(player, known)
                    || selected.isOnCooldown(player) || !player.isAlive())) return;
            long now=player.level().getGameTime();
            String key="hemomancy:charge_visual_tick";
            if(packet.heldTicks>0 && player.getPersistentData().contains(key)
                    && now-player.getPersistentData().getLong(key)<4)return;
            player.getPersistentData().putLong(key,now);
            float progress=ManipulationCastingRules.chargeFraction(packet.heldTicks,selected.getRequiredChargeTicks());
            var from=player.getEyePosition();
            var to=ManipulationCombatHelper.clipToGeometry(player,from.add(player.getLookAngle().scale(8+16*progress)));
            PacketHandler.sendNear(player.serverLevel(),from.x,from.y,from.z,80,
                    new ManipulationVisualPacket(form,player.getId(),from,to,progress,packet.heldTicks==0?0:10,1));
        });
    }
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
