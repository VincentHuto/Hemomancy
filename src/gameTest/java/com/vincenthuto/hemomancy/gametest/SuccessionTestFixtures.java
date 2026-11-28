package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.Bloodline;
import com.vincenthuto.hemomancy.common.event.worldevent.FoundingFaneSavedData;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.ProfessionalHarbingerEntity;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessionProfessions;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessionResidents;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessionSavedData;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessionWorkplaces;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessorRecord;

import java.util.UUID;

/** Explicit test assist. Production successors must be born through a rite. */
public final class SuccessionTestFixtures {
    private SuccessionTestFixtures() {}

    public static SuccessorRecord resident(ServerPlayer player, ProfessionalHarbingerEntity npc, BlockPos workplace) {
        return resident(player.serverLevel(), SuccessionResidents.line(player), player.getUUID(), player.getName().getString(),
                npc, workplace);
    }

    /**
     * A rite helper as NQ-10-5 A allows one (2026-11-25: only successors hold rite stations): {@code npc} becomes a
     * successor of {@code line} working at {@code workplace} inside the line leader's Fane. Lays its profession's
     * workplace block there, and consecrates a Fane heart at the workplace when the leader has none, so the successor
     * stays a helper through its residency ticks (an invalid workplace displaces it). Fails when the workplace lies
     * outside an existing Fane.
     */
    public static SuccessorRecord riteHelper(ServerLevel level, Bloodline line, ProfessionalHarbingerEntity npc,
            BlockPos workplace) {
        String profession = SuccessionProfessions.profession(npc);
        level.setBlock(workplace, workplaceBlock(profession).defaultBlockState(), Block.UPDATE_ALL);
        var fanes = FoundingFaneSavedData.get(level);
        UUID owner = line.getLeaderUUID();
        if (!fanes.hasFane(owner)) fanes.consecrateHeart(owner, workplace);
        if (!SuccessionWorkplaces.valid(level, owner, profession, workplace)) {
            throw new IllegalStateException("Rite helper workplace " + workplace.toShortString() + " is not a valid "
                    + profession + " workplace inside the line's Fane");
        }
        return resident(level, line, owner, "Fixture Officiant", npc, workplace);
    }

    private static SuccessorRecord resident(ServerLevel level, Bloodline line, UUID officiant, String officiantName,
            ProfessionalHarbingerEntity npc, BlockPos workplace) {
        var tag = new CompoundTag();
        tag.putUUID("Id", npc.getUUID()); tag.putUUID("Bloodline", line.getBloodlineUUID());
        tag.putUUID("Donor", UUID.randomUUID()); tag.putUUID("Officiant", officiant); tag.putUUID("FaneOwner", line.getLeaderUUID());
        tag.putString("Profession", SuccessionProfessions.profession(npc)); tag.putString("Name", "Fixture " + SuccessionProfessions.profession(npc));
        tag.putString("DonorName", "Fixture Teacher"); tag.putString("OfficiantName", officiantName);
        tag.putString("Dimension", level.dimension().location().toString()); tag.putLong("Seed", npc.getUUID().getLeastSignificantBits());
        tag.putLong("Workplace", workplace.asLong());
        var record = new SuccessorRecord(tag); var data = SuccessionSavedData.get(level);
        data.ledger.birth(record.id); data.ledger.claim(record.id, record.place()); data.residents.put(record.id, record); data.setDirty();
        npc.initializeSuccessor(record); SuccessionResidents.join(level, record); return record;
    }

    private static Block workplaceBlock(String profession) {
        return switch (profession) {
            case "alchemist" -> BlockInit.vial_centrifuge.get();
            case "mnemonist" -> BlockInit.mnemonic_reliquary.get();
            case "artificer" -> BlockInit.hematic_armature.get();
            case "cicatrix_anchorite" -> BlockInit.mason_effigy.get();
            case "vicar" -> BlockInit.cardinal_focus.get();
            default -> throw new IllegalArgumentException("No succession workplace for profession '" + profession + "'");
        };
    }
}
