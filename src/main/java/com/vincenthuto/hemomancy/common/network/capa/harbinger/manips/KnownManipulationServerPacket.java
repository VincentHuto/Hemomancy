package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.block.vein.VeinLocation;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationLoadout;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationUpkeep;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class KnownManipulationServerPacket implements CustomPacketPayload {

	public static final Type<KnownManipulationServerPacket> TYPE = new Type<>(Hemomancy.rloc("known_manipulation_server_packet"));
	public static final StreamCodec<FriendlyByteBuf, KnownManipulationServerPacket> STREAM_CODEC = StreamCodec.of(KnownManipulationServerPacket::encode, KnownManipulationServerPacket::decode);

	
	private List<VeinLocation> veinList = new ArrayList<>();
	private LinkedHashMap<BloodManipulation, ManipLevel> known = new LinkedHashMap<>();

	private BloodManipulation selected;
	private String selectedMemoryKey = "";

	private VeinLocation selectedVein;
	BlockPos lastVeinMineStart;

	private String avatarForm = "";

	private List<String> equippedManipNames = new ArrayList<>();
	private List<ManipulationLoadout> loadouts = new ArrayList<>();
	private Set<String> grandfatheredFamilyForms = new LinkedHashSet<>();
	private Verb activeVerb = Verb.PROJECT;
	private StaffGrip staffGrip = StaffGrip.DEFAULT;
	/** The Staff's active Temper, set at the Staff Cradle; null for plain blood. */
	private EnumBloodTemper movesetTemper = null;
	/** The heavy family chosen at the Staff Cradle for each Temper. */
	private java.util.Map<EnumBloodTemper, String> movesetHeavies = new java.util.EnumMap<>(EnumBloodTemper.class);
	/** The chosen form of each mastery family, baseline to form. */
	private java.util.Map<String, String> familyVariants = new java.util.LinkedHashMap<>();

	public KnownManipulationServerPacket(IKnownManipulations known) {
		KnownManipulationUpkeep.sanitizeKnownManipulations(known);
		this.known = snapshot(known.getKnownManips());
		this.selected = known.getSelectedManip();
		this.selectedMemoryKey = known.getSelectedMemoryRef().storageKey();
		this.veinList = new ArrayList<>(known.getVeinList());
		this.selectedVein = known.getSelectedVein();
		this.avatarForm = known.getActiveAvatarForm();
		this.lastVeinMineStart = known.getLastVeinMineStart();
		this.equippedManipNames = new ArrayList<>(known.getEquippedManipNames());
		this.loadouts = new ArrayList<>(known.getLoadouts());
		this.grandfatheredFamilyForms = new LinkedHashSet<>(known.getGrandfatheredFamilyForms());
		this.activeVerb = known.getActiveVerb();
		this.staffGrip = known.getStaffGrip();
		this.movesetTemper = known.getMovesetTemper();
		this.movesetHeavies.putAll(known.getMovesetHeavies());
		this.familyVariants = new java.util.LinkedHashMap<>(known.getFamilyVariants());
	}

	public KnownManipulationServerPacket(LinkedHashMap<BloodManipulation, ManipLevel> list, BloodManipulation selected,
			List<VeinLocation> veinList, VeinLocation selectedVein, boolean avatarActive, BlockPos lastVeinMineStart,
			List<String> equippedManipNames, List<ManipulationLoadout> loadouts) {
		this(list, selected, veinList, selectedVein, avatarActive ? "summon_avatar" : "", lastVeinMineStart,
				equippedManipNames, loadouts,
				selected != null ? selected.getName() : "");
	}

	public KnownManipulationServerPacket(LinkedHashMap<BloodManipulation, ManipLevel> list, BloodManipulation selected,
			List<VeinLocation> veinList, VeinLocation selectedVein, boolean avatarActive, BlockPos lastVeinMineStart,
			List<String> equippedManipNames, List<ManipulationLoadout> loadouts, String selectedMemoryKey) {
		this(list, selected, veinList, selectedVein, avatarActive ? "summon_avatar" : "", lastVeinMineStart,
				equippedManipNames, loadouts, selectedMemoryKey);
	}

	public KnownManipulationServerPacket(LinkedHashMap<BloodManipulation, ManipLevel> list, BloodManipulation selected,
			List<VeinLocation> veinList, VeinLocation selectedVein, String avatarForm, BlockPos lastVeinMineStart,
			List<String> equippedManipNames, List<ManipulationLoadout> loadouts) {
		this(list, selected, veinList, selectedVein, avatarForm, lastVeinMineStart, equippedManipNames, loadouts,
				selected != null ? selected.getName() : "");
	}

	public KnownManipulationServerPacket(LinkedHashMap<BloodManipulation, ManipLevel> list, BloodManipulation selected,
			List<VeinLocation> veinList, VeinLocation selectedVein, String avatarForm, BlockPos lastVeinMineStart,
			List<String> equippedManipNames, List<ManipulationLoadout> loadouts, String selectedMemoryKey) {

		this.known = snapshot(list);
		this.selected = selected;
		this.veinList = new ArrayList<>(veinList);
		this.selectedVein = selectedVein;
		this.avatarForm = avatarForm != null ? avatarForm : "";
		this.lastVeinMineStart = lastVeinMineStart;
		this.equippedManipNames = equippedManipNames != null ? new ArrayList<>(equippedManipNames) : new ArrayList<>();
		this.loadouts = loadouts != null ? new ArrayList<>(loadouts) : new ArrayList<>();
		this.selectedMemoryKey = selectedMemoryKey != null ? selectedMemoryKey : "";
	}
	
	
    // Capture on the server thread before asynchronous network encoding.
    private static LinkedHashMap<BloodManipulation,ManipLevel> snapshot(LinkedHashMap<BloodManipulation,ManipLevel> source) {
        var snapshot=new LinkedHashMap<BloodManipulation,ManipLevel>();
        source.forEach((manip,level)->{
            if(manip!=null&&level!=null) snapshot.put(manip,new ManipLevel(level.getCurrentLevel(),level.getXp()));
        });
        return snapshot;
    }

	public static KnownManipulationServerPacket decode(final FriendlyByteBuf buf) {
		BloodManipulation sel = BloodManipulation.deserialize(buf.readNbt());
		VeinLocation selvein = VeinLocation.deserializeToLoc(buf.readNbt());
		int count = buf.readInt();
		LinkedHashMap<BloodManipulation, ManipLevel> manips = new LinkedHashMap<>();
		for (int i = 0; i < count; ++i) {
			BloodManipulation currManip = BloodManipulation.deserialize(buf.readNbt());
			ManipLevel currLevel = ManipLevel.deserialize(buf.readNbt());
			if (currManip != null && currLevel != null) manips.put(currManip, currLevel);
		}
		int veincount = buf.readInt();
		List<VeinLocation> veinList = new ArrayList<>();
		for (int i = 0; i < veincount; ++i) {
			veinList.add(VeinLocation.deserializeFromBuf(buf));
		}
		String avatarForm = buf.readUtf();
		BlockPos lastveinstart = buf.readBlockPos();
		int equippedCount = buf.readInt();
		List<String> equippedManipNames = new ArrayList<>();
		for (int i = 0; i < equippedCount; ++i) {
			equippedManipNames.add(buf.readUtf());
		}
		int loadoutCount = buf.readInt();
		List<ManipulationLoadout> loadouts = new ArrayList<>();
		for (int i = 0; i < loadoutCount; ++i) {
			loadouts.add(ManipulationLoadout.readFromBuf(buf, i));
		}
		String selectedMemoryKey = buf.readUtf();
		KnownManipulationServerPacket packet = new KnownManipulationServerPacket(manips, sel, veinList, selvein,
				avatarForm, lastveinstart, equippedManipNames, loadouts, selectedMemoryKey);
		int grandfatheredCount = buf.readInt();
		for (int i = 0; i < grandfatheredCount; i++) packet.grandfatheredFamilyForms.add(buf.readUtf());
		packet.activeVerb = Verb.byId(buf.readUnsignedByte());
		packet.staffGrip = buf.readEnum(StaffGrip.class);
		int temper = buf.readByte();
		packet.movesetTemper = temper < 0 || temper >= EnumBloodTemper.values().length ? null : EnumBloodTemper.values()[temper];
		int heavyCount = buf.readVarInt();
		for (int i = 0; i < heavyCount; i++) {
			int heavyTemper = buf.readUnsignedByte();
			String family = buf.readUtf();
			if (heavyTemper < EnumBloodTemper.values().length) packet.movesetHeavies.put(EnumBloodTemper.values()[heavyTemper], family);
		}
		int variantCount = buf.readVarInt();
		for (int i = 0; i < variantCount; i++) packet.familyVariants.put(buf.readUtf(), buf.readUtf());
		return packet;
	}
	public static void encode(final FriendlyByteBuf buf, final KnownManipulationServerPacket msg) {
		// Both are always written: decode reads them unconditionally.
		buf.writeNbt((msg.selected != null ? msg.selected : BloodManipulation.BLANK).serialize());
		buf.writeNbt((msg.selectedVein != null ? msg.selectedVein : VeinLocation.BLANK).serializeNBT());

		buf.writeInt(msg.known.size());
        for(var entry:msg.known.entrySet()) {
            if(entry.getKey()!=null) {
                buf.writeNbt(entry.getKey().serialize());
                buf.writeNbt(entry.getValue().serialize());
            }
        }
		List<VeinLocation> veins = msg.veinList.stream().filter(java.util.Objects::nonNull).toList();
		buf.writeInt(veins.size());
		for (VeinLocation element : veins) {
			element.serializeToBuf(buf);
		}
		buf.writeUtf(msg.avatarForm);
		buf.writeBlockPos(msg.lastVeinMineStart);
		buf.writeInt(msg.equippedManipNames.size());
		for (String name : msg.equippedManipNames) {
			buf.writeUtf(name);
		}
		buf.writeInt(msg.loadouts.size());
		for (ManipulationLoadout loadout : msg.loadouts) {
			loadout.writeToBuf(buf);
		}
		buf.writeUtf(msg.selectedMemoryKey);
		buf.writeInt(msg.grandfatheredFamilyForms.size());
		for (String id : msg.grandfatheredFamilyForms) buf.writeUtf(id);
		buf.writeByte(msg.activeVerb.ordinal());
		buf.writeEnum(msg.staffGrip);
		buf.writeByte(msg.movesetTemper == null ? -1 : msg.movesetTemper.ordinal());
		buf.writeVarInt(msg.movesetHeavies.size());
		msg.movesetHeavies.forEach((temper, family) -> {
			buf.writeByte(temper.ordinal());
			buf.writeUtf(family);
		});
		buf.writeVarInt(msg.familyVariants.size());
		msg.familyVariants.forEach((baseline, form) -> {
			buf.writeUtf(baseline);
			buf.writeUtf(form);
		});

	}
	public static void handle(final KnownManipulationServerPacket msg, final IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			Player player = ctx.player();
			if (player == null) {
				return;
			}
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			known.setKnownManips(msg.known);
			known.setGrandfatheredFamilyForms(msg.grandfatheredFamilyForms);
			// A saved copy of BLANK is a new object with BLANK's name: keep it BLANK, or the client's sanitize would select
			// the first equipped memory the server never selected (and show its Sculpting on the verb HUD).
			known.setSelectedManip(msg.selected != null && BloodManipulation.BLANK.getName().equals(msg.selected.getName())
					? BloodManipulation.BLANK : msg.selected);
			known.setVeinList(msg.veinList);
			known.setSelectedVein(msg.selectedVein);
			known.setActiveAvatarForm(msg.avatarForm);
			known.setActiveVerb(msg.activeVerb);
			known.setStaffGrip(msg.staffGrip);
			known.setMovesetTemper(msg.movesetTemper);
			for (EnumBloodTemper temper : EnumBloodTemper.values()) {
				known.setMovesetHeavy(temper, msg.movesetHeavies.getOrDefault(temper, ""));
			}
			for (String baseline : java.util.List.copyOf(known.getFamilyVariants().keySet())) known.setFamilyVariant(baseline, "");
			msg.familyVariants.forEach(known::setFamilyVariant);
			known.setLastVeinMineStart(msg.lastVeinMineStart);
			known.setEquippedManipNames(msg.equippedManipNames);
			known.setLoadouts(msg.loadouts);
			known.setSelectedMemoryRef(com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef
					.fromStorageKey(msg.selectedMemoryKey));
			KnownManipulationUpkeep.sanitizeKnownManipulations(known);

	
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
