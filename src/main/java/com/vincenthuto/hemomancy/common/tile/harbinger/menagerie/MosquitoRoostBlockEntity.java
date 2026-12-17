package com.vincenthuto.hemomancy.common.tile.harbinger.menagerie;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodSampleData;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodVialItem;
import com.vincenthuto.hemomancy.common.menu.tile.functional.MosquitoRoostMenu;
import com.vincenthuto.hemomancy.common.mission.alchemist.BloodResearch;
import com.vincenthuto.hemomancy.common.tile.ProjectedBloodSink;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.UUID;

public final class MosquitoRoostBlockEntity extends BlockEntity implements MenuProvider, ProjectedBloodSink {
    public static final int BROOD = 0, SCENT = 1, VIAL = 2, RETURN = 3;
    private static final int DAY = 24_000;
    private static final double TRIP_COST = 50;
    private static final double MAX_FEED = 200;
    private static final TagKey<EntityType<?>> SPECIES = TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc("mosquito_expedition"));
    private static final TagKey<EntityType<?>> RARE = TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc("mosquito_rare"));
    private static final TagKey<EntityType<?>> DANGEROUS = TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc("mosquito_dangerous"));

    private record Habitat(ResourceLocation kind, BlockPos site, int days) {}

    private final SimpleContainer inventory = new SimpleContainer(4);
    private UUID owner;
    private double feed;
    private boolean established;
    private ItemStack vialInFlight = ItemStack.EMPTY;
    private ResourceLocation target;
    private int outcome;
    private long returnsAt;
    private int remaining;
    private Direction direction = Direction.NORTH;

    public MosquitoRoostBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityInit.mosquito_roost.get(), pos, state);
        inventory.addListener(container -> setChanged());
    }

    public boolean mayUse(Player player) {
        return ProgressionGates.hasDegree(player, 3) && com.vincenthuto.hemomancy.common.tile.BloodDrawRights.isKeeperOrKin(player, owner);
    }

    public SimpleContainer inventory() {
        return inventory;
    }

    public static boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case BROOD -> stack.is(ItemInit.mosquito_brood.get()) || stack.is(com.vincenthuto.hemomancy.common.init.BlockInit.specimen_jar.get().asItem())
                    && com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData.parasite(stack)
                    == com.vincenthuto.hemomancy.common.entity.menagerie.WildParasite.MOSQUITO;
            case SCENT -> stack.getItem() instanceof BloodVialItem && BloodSampleData.isFilled(stack);
            case VIAL -> stack.getItem() instanceof BloodVialItem && !BloodSampleData.isFilled(stack);
            default -> false;
        };
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.hemomancy.mosquito_roost");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory bag, Player player) {
        if (mayUse(player) && owner == null) {
            owner = player.getUUID();
            setChanged();
        }
        return new MosquitoRoostMenu(id, bag, this);
    }

    public int status(int slot) {
        return switch (slot) {
            case 0 -> (int) feed;
            case 1 -> remaining;
            case 2 -> returnsAt > 0 ? 1 : outcome;
            case 3 -> target == null ? -1 : BuiltInRegistries.ENTITY_TYPE.getId(
                    BuiltInRegistries.ENTITY_TYPE.getOptional(target).orElse(EntityType.PLAYER));
            case 4 -> direction.get3DDataValue();
            case 5 -> established ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    public double takeProjectedBlood(Player player, BlockPos hitPos, double rate, boolean staff) {
        if (!mayUse(player)) return 0;
        double moved = BloodAccounting.payUpkeep(player, Math.min(rate, MAX_FEED - feed), PROJECTION, 1, false).paid();
        if (moved > 0) {
            if (owner == null) owner = player.getUUID();
            feed += moved;
            setChanged();
        }
        return moved;
    }

    public void dispatch(ServerPlayer player, boolean track) {
        if (!(level instanceof ServerLevel server) || !mayUse(player) || returnsAt != 0) return;
        if (!inventory.getItem(RETURN).isEmpty()) { tell(player, "tray"); return; }
        boolean founding = !established;
        if (founding && !accepts(BROOD, inventory.getItem(BROOD))) { tell(player, "brood"); return; }
        if (feed < TRIP_COST * (founding ? 2 : 1)) { tell(player, "feed"); return; }
        if (!track && !accepts(VIAL, inventory.getItem(VIAL))) { tell(player, "vial"); return; }
        ItemStack scent = inventory.getItem(SCENT);
        ResourceLocation requested = BloodSampleData.sourceId(scent);
        if (!scent.isEmpty() && (requested == null || !BloodResearch.knows(player, requested))) {
            tell(player, "unread");
            return;
        }
        Habitat habitat = chooseHabitat(server, requested);
        if (habitat == null) { tell(player, "habitat"); return; }

        if (founding) {
            ItemStack starter = inventory.removeItem(BROOD, 1);
            if (starter.is(com.vincenthuto.hemomancy.common.init.BlockInit.specimen_jar.get().asItem())) {
                com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData.setParasite(starter, null);
                if (!player.addItem(starter)) player.drop(starter, false);
            }
            established = true;
        }
        feed -= TRIP_COST * (founding ? 2 : 1);
        if (!track) vialInFlight = inventory.removeItem(VIAL, 1);
        target = habitat.kind();
        direction = Direction.getNearest(habitat.site().getX() - worldPosition.getX(), 0,
                habitat.site().getZ() - worldPosition.getZ());
        int roll = server.random.nextInt(4);
        outcome = track || habitat.days() == 3 && roll > 0 ? 3 : habitat.days() == 2 && roll == 0 ? 4 : 2;
        returnsAt = server.getGameTime() + DAY * habitat.days();
        remaining = DAY * habitat.days() / 20;
        swarm(server, false);
        setChanged();
    }

    private Habitat chooseHabitat(ServerLevel level, ResourceLocation requested) {
        var habitats = new ArrayList<Habitat>();
        for (var holder : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(SPECIES)) {
            EntityType<?> type = holder.value();
            ResourceLocation kind = EntityType.getKey(type);
            if (requested != null && !requested.equals(kind)) continue;
            TagKey<Biome> range = TagKey.create(Registries.BIOME,
                    Hemomancy.rloc("mosquito_habitat/" + kind.getNamespace() + "/" + kind.getPath()));
            Habitat nearest = null;
            for (int dx = -64; dx <= 64; dx += 16) {
                for (int dz = -64; dz <= 64; dz += 16) {
                    if (dx * dx + dz * dz > 4096) continue;
                    BlockPos site = worldPosition.offset(dx, 0, dz);
                    if (level.hasChunkAt(site) && level.getBiome(site).is(range)
                            && (nearest == null || site.distSqr(worldPosition) < nearest.site().distSqr(worldPosition))) {
                        nearest = new Habitat(kind, site, type.is(DANGEROUS) ? 3 : type.is(RARE) ? 2 : 1);
                    }
                }
            }
            if (nearest != null) habitats.add(nearest);
        }
        return habitats.isEmpty() ? null : habitats.get(level.random.nextInt(habitats.size()));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MosquitoRoostBlockEntity roost) {
        if (roost.returnsAt == 0 || level.getGameTime() % 20 != 0) return;
        roost.remaining = (int) Math.max(0, (roost.returnsAt - level.getGameTime() + 19) / 20);
        if (roost.remaining > 0) {
            if (level instanceof ServerLevel server && level.getGameTime() % 100 == 0) {
                roost.swarm(server, false);
            }
            return;
        }
        if (level instanceof ServerLevel server) roost.swarm(server, true);
        ItemStack result = roost.vialInFlight;
        if (roost.outcome == 2 && roost.target != null && !result.isEmpty()) {
            CompoundTag data = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            data.putString(BloodVialItem.TAG_ENTITY_TYPE, roost.target.toString());
            data.putBoolean(BloodVialItem.TAG_STATE, true);
            data.putString(BloodSampleData.TAG_DONOR, "expedition:" + roost.target);
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
        if (!result.isEmpty()) roost.inventory.setItem(RETURN, result);
        roost.vialInFlight = ItemStack.EMPTY;
        roost.returnsAt = 0;
        roost.setChanged();
    }

    private void swarm(ServerLevel server, boolean arriving) {
        int stepX = direction.getStepX(), stepZ = direction.getStepZ();
        for (int i = 0; i < 9; i++) {
            double spreadX = server.random.nextDouble() * 0.5 - 0.25;
            double spreadZ = server.random.nextDouble() * 0.5 - 0.25;
            double start = arriving ? 2.25 : 0.4;
            double velocity = arriving ? -0.10 : 0.075;
            server.sendParticles(com.vincenthuto.hemomancy.common.init.ParticleInit.roost_mosquito.get(),
                    worldPosition.getX() + 0.5 + start * stepX + spreadX,
                    worldPosition.getY() + 0.7 + server.random.nextDouble() * 0.3,
                    worldPosition.getZ() + 0.5 + start * stepZ + spreadZ,
                    0, velocity * stepX + spreadX * 0.06, 0.01, velocity * stepZ + spreadZ * 0.06, 1);
        }
    }

    public void dropInventory(Level level) {
        net.minecraft.world.Containers.dropContents(level, worldPosition, inventory);
        if (!vialInFlight.isEmpty()) net.minecraft.world.level.block.Block.popResource(level, worldPosition, vialInFlight);
        vialInFlight = ItemStack.EMPTY;
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.hemomancy.mosquito_roost." + key), true);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var saved = net.minecraft.core.NonNullList.withSize(4, ItemStack.EMPTY);
        for (int i = 0; i < saved.size(); i++) saved.set(i, inventory.getItem(i));
        net.minecraft.world.ContainerHelper.saveAllItems(tag, saved, registries);
        if (owner != null) tag.putUUID("Owner", owner);
        if (target != null) tag.putString("Target", target.toString());
        if (!vialInFlight.isEmpty()) tag.put("Escrow", vialInFlight.save(registries));
        tag.putDouble("Feed", feed);
        tag.putBoolean("Established", established);
        tag.putInt("Outcome", outcome);
        tag.putLong("ReturnAt", returnsAt);
        tag.putInt("Direction", direction.get3DDataValue());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var saved = net.minecraft.core.NonNullList.withSize(4, ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(tag, saved, registries);
        for (int i = 0; i < saved.size(); i++) inventory.setItem(i, saved.get(i));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        target = ResourceLocation.tryParse(tag.getString("Target"));
        vialInFlight = ItemStack.parseOptional(registries, tag.getCompound("Escrow"));
        feed = Math.clamp(tag.getDouble("Feed"), 0, MAX_FEED);
        established = tag.getBoolean("Established");
        outcome = tag.getInt("Outcome");
        returnsAt = tag.getLong("ReturnAt");
        direction = Direction.from3DDataValue(tag.getInt("Direction"));
    }
}
