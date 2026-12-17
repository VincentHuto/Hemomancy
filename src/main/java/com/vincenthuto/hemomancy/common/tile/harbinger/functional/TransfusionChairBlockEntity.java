package com.vincenthuto.hemomancy.common.tile.harbinger.functional;

import com.vincenthuto.hemomancy.common.block.harbinger.functional.TransfusionChairBlock;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionService;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.HemomancyDiscoverySource;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberKnowledgeHelper;
import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.EngorgedTickItem;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionDonor;
import com.vincenthuto.hemomancy.common.menu.tile.functional.TransfusionChairMenu;
import com.vincenthuto.hemomancy.common.tile.HemoBlockEntity;
import com.vincenthuto.hemomancy.common.util.BlockEntitySync;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Transfusion Chair's state and every operation on it: the donor hung from the Drip Stand's hook (a filled Vellum
 * Transfusion Sac or Engorged Tick), the Titration Cannula on the arm board, and who sits. The two stacks are saved and
 * always sent to clients, which draw them; the sitter and the drip are session state and are not saved. Sitting opens
 * the chair's screen, whose button starts the drip; the drip runs here, a pulse every
 * {@link TransfusionRules#PULSE_TICKS} of the chair's own ticks, and ends when the sitter stands, the day's allowance
 * or the donor's fresh blood is used, or the bag or cannula is gone.
 */
public final class TransfusionChairBlockEntity extends HemoBlockEntity {
	private static final String TAG_DONOR = "Donor";
	private static final String TAG_CANNULA = "Cannula";
	private static final String TAG_SYNCED = "Synced";

	private ItemStack donor = ItemStack.EMPTY;
	private ItemStack cannula = ItemStack.EMPTY;
	@Nullable
	private UUID sitter;
	/** The sitter themself while they sit; a respawn or a relog is a new player, and both stand them up first. */
	@Nullable
	private ServerPlayer sitterPlayer;
	private boolean dripping;
	/** Ticks since the line opened, counted by the chair itself (not game time). */
	private int dripTicks;

	public TransfusionChairBlockEntity(BlockPos pos, BlockState state) {
		super(BlockEntityInit.transfusion_chair.get(), pos, state);
	}

	/** What hangs from the stand's hook; empty when nothing does. */
	public ItemStack donor() {
		return donor;
	}

	/** The cannula on the arm board; empty when none lies there. */
	public ItemStack cannula() {
		return cannula;
	}

	@Nullable
	public UUID sitter() {
		return sitter;
	}

	/** Whether a line is open from the stand to the sitter. */
	public boolean dripping() {
		return dripping;
	}

	// ── Operations ──

	/** Hangs one filled donor from {@code held} on the hook. Refused while dripping, when the hook is full, or for an empty bag. */
	public boolean hang(ServerPlayer player, ItemStack held) {
		if (!(held.getItem() instanceof TransfusionDonor bag)) return false;
		if (dripping) return refuse(player, "message.hemomancy.transfusion_chair.busy");
		if (!donor.isEmpty()) return refuse(player, "message.hemomancy.transfusion_chair.hook_full");
		if (bag.kind(held) == null) return refuse(player, "message.hemomancy.transfusion_chair.empty_donor");
		donor = held.consumeAndReturn(1, player);
		say(player, Component.translatable("message.hemomancy.transfusion_chair.hung", donor.getHoverName()));
		changed();
		return true;
	}

	/** Lays one Titration Cannula from {@code held} on the arm board. Refused while dripping or when one already lies there. */
	public boolean fit(ServerPlayer player, ItemStack held) {
		if (!held.is(ItemInit.titration_cannula.get())) return false;
		if (dripping) return refuse(player, "message.hemomancy.transfusion_chair.busy");
		if (!cannula.isEmpty()) return refuse(player, "message.hemomancy.transfusion_chair.cannula_there");
		cannula = held.consumeAndReturn(1, player);
		say(player, Component.translatable("message.hemomancy.transfusion_chair.fitted"));
		changed();
		return true;
	}

	/** Hands back what hangs from the hook, or once the hook is bare the cannula. Refused while dripping. */
	public boolean take(ServerPlayer player) {
		if (dripping) return refuse(player, "message.hemomancy.transfusion_chair.busy");
		ItemStack taken;
		if (!donor.isEmpty()) {
			taken = donor;
			donor = ItemStack.EMPTY;
		} else if (!cannula.isEmpty()) {
			taken = cannula;
			cannula = ItemStack.EMPTY;
		} else {
			return false;
		}
		say(player, Component.translatable("message.hemomancy.transfusion_chair.taken", taken.getHoverName()));
		if (!player.getInventory().add(taken)) player.drop(taken, false);
		changed();
		return true;
	}

	/** Seats {@code player} on the chair's seat entity. A second sitter is refused while the first still sits. */
	public boolean sit(ServerPlayer player) {
		if (level == null) return false;
		if (player.getVehicle() instanceof TransfusionSeatEntity seated && seated.isForChair(worldPosition)) {
			sitter = player.getUUID();
			sitterPlayer = player;
			openScreen(player);
			return true;
		}
		TransfusionSeatEntity seat = seat();
		if (seat != null && !seat.getPassengers().isEmpty()) {
			return refuse(player, "message.hemomancy.transfusion_chair.occupied");
		}
		Vec3 at = TransfusionChairBlock.seatPosition(worldPosition);
		if (seat == null) {
			seat = new TransfusionSeatEntity(level, worldPosition, at.x, at.y, at.z);
			level.addFreshEntity(seat);
		} else {
			seat.setPos(at.x, at.y, at.z);
		}
		if (!player.startRiding(seat, true)) return false;
		sitter = player.getUUID();
		sitterPlayer = player;
		openScreen(player);
		return true;
	}

	private void openScreen(ServerPlayer player) {
		// Sitting opens the Transfusion page before the third Degree's floor does (Task 8).
		LiberKnowledgeHelper.unlockEntry(player, LiberEntryDefinitions.TRANSFUSION, HemomancyDiscoverySource.PRACTICE);
		player.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new TransfusionChairMenu(id, inventory, this, (ServerPlayer) viewer),
				Component.translatable("container.hemomancy.transfusion_chair")), worldPosition);
	}

	/**
	 * Opens the line for the sitter: the chair's checks in order ({@link TransfusionService#check}), then the drip. The
	 * answer is NONE once the line is open, or the first reason it would not open. Null, and nothing done, when
	 * {@code player} is not this chair's sitter or a line already runs.
	 */
	@Nullable
	public TransfusionRules.Refusal start(ServerPlayer player) {
		if (level == null || dripping || !player.getUUID().equals(sitter)) return null;
		long now = level.getGameTime();
		ResourceLocation kind = donor.getItem() instanceof TransfusionDonor bag ? bag.kind(donor) : null;
		double freshMl = kind == null ? 0.0D : ((TransfusionDonor) donor.getItem()).freshMl(donor, now);
		TransfusionRules.Refusal refusal = TransfusionService.check(player, !cannula.isEmpty(), kind, freshMl);
		if (refusal != TransfusionRules.Refusal.NONE) return refusal;
		if (!TransfusionService.open(player, worldPosition, kind)) return null;
		sitterPlayer = player;
		dripping = true;
		dripTicks = 0;
		TransfusionSeatEntity seat = seat();
		if (seat != null) seat.setDrip(true, color(kind));
		play(SoundInit.BLOCK_TRANSFUSION_CHAIR_LINE_OPEN.get(), 0.8F, 1.0F);
		return TransfusionRules.Refusal.NONE;
	}

	/**
	 * Ends the line: the sitter's drip closes (what moved stays, and Assimilating is laid if anything did) and the seat
	 * stops drawing it. Safe to call twice and when no line runs.
	 */
	public void stop() {
		if (!dripping) return;
		dripping = false;
		dripTicks = 0;
		play(SoundInit.BLOCK_TRANSFUSION_CHAIR_LINE_CLOSE.get(), 0.7F, 1.0F);
		ServerPlayer player = sitterPlayer;
		if (player != null && TransfusionService.close(player)) {
			say(player, Component.translatable("message.hemomancy.transfusion.ended"));
		}
		TransfusionSeatEntity seat = seat();
		if (seat != null) seat.setDrip(false, 0);
	}

	/** The seat lost its rider (they stood, died, left or were moved): the line ends and nobody sits. */
	public void vacate() {
		stop();
		sitter = null;
		sitterPlayer = null;
	}

	/** One tick of an open line: every pulse moves a share of the allowance and drains what it used from the donor. */
	private void drip(Level level) {
		ServerPlayer player = sitterPlayer;
		if (player == null || !player.isAlive() || !(player.getVehicle() instanceof TransfusionSeatEntity seat)
				|| !seat.isForChair(worldPosition)) {
			stop();
			return;
		}
		if (++dripTicks % TransfusionRules.PULSE_TICKS != 0) return;
		if (cannula.isEmpty() || !(donor.getItem() instanceof TransfusionDonor bag) || bag.kind(donor) == null) {
			stop();
			return;
		}
		long now = level.getGameTime();
		double used = TransfusionService.pulse(player, bag.freshMl(donor, now));
		if (used <= 0.0D) {
			stop();
			return;
		}
		bag.drain(donor, used, now);
		play(SoundInit.BLOCK_TRANSFUSION_CHAIR_DRIP.get(), 0.45F, 0.9F + level.random.nextFloat() * 0.2F);
		HarbingerAdvancementGranter.grantIfNotDone(player, HarbingerAdvancementGranter.ADV_TRANSFUSED);
		changed();
		// The pulse that used the day's allowance or the last fresh blood ends the line at once.
		if (TransfusionService.budgetShare(player) <= 0.0F || bag.kind(donor) == null || bag.freshMl(donor, now) <= 0.0D) {
			stop();
		}
	}

	/** The donor's colour for the line: its Tempers' colours mixed, or plain blood's for a kind with none. */
	private static int color(ResourceLocation kind) {
		boolean[] schools = TransfusionService.donorSchools(kind, false);
		List<ParticleColor> colors = new ArrayList<>();
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			if (schools[school.ordinal()]) colors.add(school.getColor());
		}
		ParticleColor mixed = colors.isEmpty() ? ParticleColor.BLOOD : ParticleColor.averageFromList(colors);
		return mixed.getColor() & 0xFFFFFF;
	}

	/** Drops the hung donor and the cannula where the chair stands, as a broken chair does. */
	public void dropContents() {
		if (level == null) return;
		double x = worldPosition.getX() + 0.5D, y = worldPosition.getY() + 0.5D, z = worldPosition.getZ() + 0.5D;
		if (!donor.isEmpty()) Containers.dropItemStack(level, x, y, z, donor);
		if (!cannula.isEmpty()) Containers.dropItemStack(level, x, y, z, cannula);
		donor = ItemStack.EMPTY;
		cannula = ItemStack.EMPTY;
		setChanged();
	}

	/** On the server each tick: an open line drips, and a tick that has starved on the hook becomes its husk. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, TransfusionChairBlockEntity chair) {
		if (chair.dripping) chair.drip(level);
		if (chair.donor.getItem() instanceof EngorgedTickItem && EngorgedTickItem.starved(chair.donor, level.getGameTime())) {
			chair.stop();
			chair.donor = new ItemStack(ItemInit.chitinous_husk.get());
			chair.changed();
		}
	}

	/** A chair unloaded or removed mid-drip ends the line, so no drip outlives its chair. */
	@Override
	public void setRemoved() {
		if (level != null && !level.isClientSide) stop();
		super.setRemoved();
	}

	@Nullable
	private TransfusionSeatEntity seat() {
		if (level == null) return null;
		for (TransfusionSeatEntity seat : level.getEntitiesOfClass(TransfusionSeatEntity.class, new AABB(worldPosition).inflate(1.0D))) {
			if (seat.isForChair(worldPosition) && seat.isAlive()) return seat;
		}
		return null;
	}

	private void changed() {
		BlockEntitySync.markAndSync(this);
	}

	/** Plays {@code sound} at the stand's drip chamber, where the line leaves the bag. */
	private void play(SoundEvent sound, float volume, float pitch) {
		if (level == null || level.isClientSide) return;
		BlockState state = getBlockState();
		BlockPos at = state.hasProperty(TransfusionChairBlock.FACING)
				? TransfusionChairBlock.standPos(worldPosition, state.getValue(TransfusionChairBlock.FACING)) : worldPosition;
		level.playSound(null, at, sound, SoundSource.BLOCKS, volume, pitch);
	}

	private static boolean refuse(ServerPlayer player, String key) {
		say(player, Component.translatable(key));
		return false;
	}

	private static void say(ServerPlayer player, Component text) {
		player.displayClientMessage(text.copy().withStyle(ChatFormatting.GRAY), true);
	}

	// ── Saving and sync ──

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
		super.saveAdditional(tag, provider);
		if (!donor.isEmpty()) tag.put(TAG_DONOR, donor.save(provider));
		if (!cannula.isEmpty()) tag.put(TAG_CANNULA, cannula.save(provider));
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
		super.loadAdditional(tag, provider);
		donor = tag.contains(TAG_DONOR, Tag.TAG_COMPOUND) ? ItemStack.parseOptional(provider, tag.getCompound(TAG_DONOR)) : ItemStack.EMPTY;
		cannula = tag.contains(TAG_CANNULA, Tag.TAG_COMPOUND) ? ItemStack.parseOptional(provider, tag.getCompound(TAG_CANNULA)) : ItemStack.EMPTY;
	}

	/** Always the whole state, so a client clears a bag or cannula that has been taken down. */
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
		CompoundTag tag = super.getUpdateTag(provider);
		saveAdditional(tag, provider);
		tag.putBoolean(TAG_SYNCED, true);
		return tag;
	}
}
