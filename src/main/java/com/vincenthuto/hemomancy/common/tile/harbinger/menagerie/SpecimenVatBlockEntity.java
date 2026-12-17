package com.vincenthuto.hemomancy.common.tile.harbinger.menagerie;

import com.vincenthuto.hemomancy.common.block.harbinger.functional.SpecimenVatBlock;
import com.vincenthuto.hemomancy.common.entity.menagerie.MenagerieRules;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.tile.HemoBlockEntity;
import com.vincenthuto.hemomancy.common.tile.SharedTankMember;
import com.vincenthuto.hemomancy.common.util.BlockEntitySync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * One Specimen Vat (core-loop Track 5), on the vat's lower half. Vats standing together join into one square vessel,
 * one to three vats across and one or two high ({@link VatAssembly}); the vessel's lowest corner vat runs it: it keeps
 * the creature ({@link KeptSpecimen}) and the vessel's one living buffer, 800 mL a vat. Every other vat of the vessel
 * answers for that one: its creature, buffer, size and screen are the running vat's.
 */
public class SpecimenVatBlockEntity extends HemoBlockEntity implements SpecimenVessel, SharedTankMember {
	private static final String TAG_RUNNER = "VatRunner";
	private static final String TAG_WIDTH = "VatWidth";
	private static final String TAG_LAYERS = "VatLayers";
	private final KeptSpecimen kept = new KeptSpecimen();
	@Nullable
	private VatGrowth growth;
	private final KeptSpecimen growthDisplay = new KeptSpecimen();
	private boolean suppressNextRelease;
	/** Where the vat running this one's vessel stands, from this one; null when this vat runs its vessel. */
	@Nullable
	private BlockPos runnerOffset;
	/** The vessel's size in vats, kept by the running vat. */
	private int width = 1;
	private int layers = 1;

	public SpecimenVatBlockEntity(BlockPos pos, BlockState state) {
		super(BlockEntityInit.specimen_vat.get(), pos, state);
	}

	// ── The vessel ──

	/** Whether this vat runs its vessel (a lone vat always does). */
	public boolean runsVessel() {
		return runnerOffset == null;
	}

	/** The vat running this one's vessel: this one when it runs it, or when that vat is not there. */
	public SpecimenVatBlockEntity runner() {
		if (runnerOffset == null || level == null) return this;
		BlockPos at = worldPosition.offset(runnerOffset);
		return level.isLoaded(at) && level.getBlockEntity(at) instanceof SpecimenVatBlockEntity vat && vat.runsVessel() ? vat : this;
	}

	/** How many vats the vessel is across. */
	public int width() {
		return runner().width;
	}

	/** How many vats the vessel is high. */
	public int layers() {
		return runner().layers;
	}

	/** How many vats the vessel is made of. */
	public int vats() {
		SpecimenVatBlockEntity runner = runner();
		return runner.width * runner.width * runner.layers;
	}

	/** {@link VatAssembly}: this vat runs a vessel {@code width} across and {@code layers} high. */
	void runAs(int width, int layers) {
		runnerOffset = null;
		this.width = width;
		this.layers = layers;
	}

	/** {@link VatAssembly}: this vat belongs to the vessel run by the vat at {@code runner}. */
	void joinTo(BlockPos runner) {
		runnerOffset = runner.subtract(worldPosition);
		width = 1;
		layers = 1;
		kept.clear();
		growth = null;
	}

	/** The lower halves of every vat in this one's vessel, the running vat first. */
	public List<BlockPos> vatPositions() {
		SpecimenVatBlockEntity runner = runner();
		List<BlockPos> vats = new ArrayList<>();
		for (int layer = 0; layer < runner.layers; layer++) {
			for (int dx = 0; dx < runner.width; dx++) {
				for (int dz = 0; dz < runner.width; dz++) vats.add(runner.worldPosition.offset(dx, layer * 2, dz));
			}
		}
		return vats;
	}

	@Override
	public BlockEntity tankHolder() {
		return runner();
	}

	@Override
	public SpecimenVessel vessel() {
		return runner();
	}

	@Override
	public BlockPos vesselPos() {
		return runner().worldPosition;
	}

	@Override
	public KeptSpecimen kept() {
		SpecimenVatBlockEntity runner = runner();
		return runner == this ? kept : runner.kept();
	}

	@Override
	public double bufferCapacity() {
		return VatVigorRules.VAT_BUFFER * vats();
	}

	@Override
	public boolean fits(Mob mob) {
		return SpecimenVatBlock.fits(mob, width(), layers());
	}

	@Nullable
	@Override
	public Component tooSmallFor(Mob mob) {
		if (fits(mob) || !SpecimenVatBlock.keeps(mob)) return null;
		int[] needed = MenagerieRules.smallestVat(mob.getBbWidth(), mob.getBbHeight(), mob.getMaxHealth());
		if (needed == null) return Component.translatable("message.hemomancy.menagerie.vat_cannot_hold", mob.getDisplayName());
		return Component.translatable("message.hemomancy.menagerie.vat_too_small", mob.getDisplayName(), needed[0], needed[0],
				needed[1]);
	}

	/** The middle of the vessel's floor, where its creature stands and is let go. */
	private Vec3 floorCentre() {
		SpecimenVatBlockEntity runner = runner();
		BlockPos pos = runner.worldPosition;
		return new Vec3(pos.getX() + runner.width * 0.5D, pos.getY(), pos.getZ() + runner.width * 0.5D);
	}

	@Override
	public Vec3 glassCentre() {
		return floorCentre().add(0.0D, SpecimenVatBlock.FLOOR + MenagerieRules.vatClearHeight(layers()) * 0.5D, 0.0D);
	}

	@Override
	public Vec3 lidCentre() {
		return floorCentre().add(0.0D, layers() * 2.0D + 0.05D, 0.0D);
	}

	@Override
	public List<BlockPos> beside() {
		List<BlockPos> vats = vatPositions();
		List<BlockPos> around = new ArrayList<>();
		for (BlockPos vat : vats) {
			for (Direction direction : SpecimenBrood.AROUND) {
				BlockPos next = vat.relative(direction);
				if (!vats.contains(next)) around.add(next);
			}
		}
		return around;
	}

	/** Where a creature let out of the vessel stands: the middle of its floor. */
	public BlockPos releasePos() {
		return BlockPos.containing(floorCentre());
	}

	@Override
	public void sendUpdates() {
		BlockEntitySync.markAndSync(runner());
	}

	public boolean occupied() {
		return growing() || kept().occupied();
	}

	public boolean growing() {
		return runner().growth != null;
	}

	public int growthProgress() {
		VatGrowth job = runner().growth;
		return job == null ? 0 : job.progress();
	}

	public double growthFeed() {
		VatGrowth job = runner().growth;
		return job == null ? 0.0 : job.feedPerSecond();
	}

	public KeptSpecimen growthDisplay() {
		return runner().growthDisplay;
	}

	void beginGrowth(VatGrowth job, net.minecraft.server.level.ServerPlayer player) {
		if (buffer().owner() == null) buffer().setOwner(player.getUUID());
		growth = job;
		sendUpdates();
	}

	public void seed(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player,
			net.minecraft.world.item.ItemStack vial, net.minecraft.world.InteractionHand hand) {
		VatGrowth.seed(level, runner(), player, vial, hand);
	}

	public void startParasite(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player,
			net.minecraft.world.item.ItemStack jar) {
		VatGrowth.startParasite(level, runner(), player, jar);
	}

	public void transferJar(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player,
			net.minecraft.world.item.ItemStack jar) {
		if (occupied() || !SpecimenVessels.mayHandle(this, player)) return;
		if (!com.vincenthuto.hemomancy.common.util.ProgressionGates.hasDegree(player, 3)) {
			VatGrowth.refuse(player, "needs_degree");
			return;
		}
		var saved = com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData.getSpecimen(jar);
		var specimen = net.minecraft.world.entity.EntityType.create(saved, level).orElse(null);
		if (specimen == null) return;
		boolean fits;
		try {
			fits = specimen instanceof Mob mob && fits(mob);
		} finally {
			specimen.discard();
		}
		if (!fits) {
			VatGrowth.refuse(player, "seed_fit");
			return;
		}
		if (buffer().owner() == null) buffer().setOwner(player.getUUID());
		kept.loadFromItem(jar, level.getGameTime());
		com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData.clearSpecimen(jar);
		sendUpdates();
	}

	public int nurseryPairs(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
		return occupied() ? 0 : VatGrowth.pairs(level, runner(), player).size();
	}

	public record NurseryParents(BlockPos first, BlockPos second) {}

	public List<NurseryParents> parentChoices(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
		return occupied() ? List.of() : VatGrowth.pairs(level, runner(), player).stream().map(VatGrowth.Pair::positions).toList();
	}

	public void startNursery(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player,
			NurseryParents parents) {
		VatGrowth.brood(level, runner(), player, parents);
	}

	// ── Ticking and lifting ──

	public static void serverTick(Level level, BlockPos pos, BlockState state, SpecimenVatBlockEntity vat) {
		if (!vat.runsVessel()) return;
		if (vat.growth == null) {
			SpecimenVessels.serverTick(level, pos, vat);
		} else if (Math.floorMod(level.getGameTime() + pos.asLong(), VatVigorRules.FEED_INTERVAL) == 0
				&& level instanceof net.minecraft.server.level.ServerLevel server) {
			vat.growthSecond(server);
		}
	}

	public void growthSecond(net.minecraft.server.level.ServerLevel level) {
		if (growth == null) return;
		List<BlockPos> members = vatPositions();
		if (!members.stream().allMatch(level::isLoaded)) return;
		if (!members.stream().allMatch(at -> level.getBlockEntity(at) instanceof SpecimenVatBlockEntity tile
				&& tile.runner() == this) || growth.second(this, level.getGameTime())) growth = null;
		sendUpdates();
	}

	public void suppressNextRelease() {
		suppressNextRelease = true;
	}

	public boolean consumeSuppressNextRelease() {
		boolean suppressed = suppressNextRelease;
		suppressNextRelease = false;
		return suppressed;
	}

	// ── Saving ──

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		kept.load(tag);
		growth = VatGrowth.load(tag.getCompound("VatGrowth"));
		if (growth != null) {
			CompoundTag specimen = growth.specimen();
			if (!growthDisplay.specimen().equals(specimen)) growthDisplay.keep(specimen, 20, 1, 0);
		} else if (growthDisplay.occupied()) {
			growthDisplay.clear();
		}
		suppressNextRelease = false;
		runnerOffset = tag.contains(TAG_RUNNER) ? BlockPos.of(tag.getLong(TAG_RUNNER)) : null;
		width = Math.max(1, Math.min(MenagerieRules.VAT_MAX_WIDTH, tag.contains(TAG_WIDTH) ? tag.getInt(TAG_WIDTH) : 1));
		layers = Math.max(1, Math.min(MenagerieRules.VAT_MAX_LAYERS, tag.contains(TAG_LAYERS) ? tag.getInt(TAG_LAYERS) : 1));
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		kept.save(tag);
		if (growth != null) tag.put("VatGrowth", growth.save());
		if (runnerOffset != null) tag.putLong(TAG_RUNNER, runnerOffset.asLong());
		if (width > 1) tag.putInt(TAG_WIDTH, width);
		if (layers > 1) tag.putInt(TAG_LAYERS, layers);
	}
}
