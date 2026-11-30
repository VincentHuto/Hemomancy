package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.mission.cicatrix_anchorite.VeinMasonAssignments;
import com.vincenthuto.hemomancy.common.mission.shared.OwedRewards;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The scar lessons the Vein-Mason gives: which pattern each one is, and what it is carved with. The offerings are read
 * from the scar's own recipe (one per layer, the last being its catalyst), so a lesson never hands out another tier's
 * catalyst.
 */
public final class VeinMasonScarLesson {
	private static final Map<EnumBloodTemper, Lesson> TIER_ONE = new EnumMap<>(EnumBloodTemper.class);
	private static final Map<EnumBloodTemper, Lesson> TIER_TWO = new EnumMap<>(EnumBloodTemper.class);
	private static final Map<EnumBloodTemper, Lesson> TIER_THREE = new EnumMap<>(EnumBloodTemper.class);
	private static final Map<ResourceLocation, Lesson> BY_PATTERN = new HashMap<>();

	static {
		put(EnumBloodTemper.ANIMUS, "heart", ItemInit.scar_heart, "marrow", ItemInit.scar_marrow, "phoenix", ItemInit.scar_phoenix);
		put(EnumBloodTemper.FLAMMEUS, "pyre", ItemInit.scar_pyre, "sol", ItemInit.scar_sol, "corona", ItemInit.scar_corona);
		put(EnumBloodTemper.DUCTILIS, "feral", ItemInit.scar_feral, "flux", ItemInit.scar_flux, "chimera", ItemInit.scar_chimera);
		put(EnumBloodTemper.LUX, "halo", ItemInit.scar_halo, "veil", ItemInit.scar_veil, "transcendence", ItemInit.scar_transcendence);
		put(EnumBloodTemper.MORTEM, "blight", ItemInit.scar_blight, "wither", ItemInit.scar_wither, "oblivion", ItemInit.scar_oblivion);
		put(EnumBloodTemper.CONGEATIO, "rime", ItemInit.scar_rime, "glacier", ItemInit.scar_glacier, "descendence", ItemInit.scar_descendence);
		put(EnumBloodTemper.FERRIC, "thorn", ItemInit.scar_thorn, "anvil", ItemInit.scar_anvil, "crucible", ItemInit.scar_crucible);
		put(EnumBloodTemper.TENEBRIS, "shade", ItemInit.scar_shade, "moon", ItemInit.scar_moon, "eye", ItemInit.scar_eye);
	}

	private VeinMasonScarLesson() {
	}

	public static Lesson forPlayer(Player player) {
		return rankedForPlayer(player, 0);
	}

	public static Lesson continuationForPlayer(Player player) {
		return rankedForPlayer(player, 1);
	}

	public static Lesson strongestForPlayer(Player player, int tier) {
		return rankedForPlayer(player, 0, tier);
	}

	/** PT-14: the lesson the Mason gave for {@code slot}, as stored then; before he gives it, the live lesson. */
	public static Lesson issued(ServerPlayer player, Slot slot) {
		return VeinMasonAssignments.issuedLesson(player, slot.key).map(BY_PATTERN::get)
				.orElseGet(() -> slot.live.apply(player));
	}

	/** Picks the lesson for {@code slot} from the player's temper now and stores it as the one given. */
	public static Lesson issue(ServerPlayer player, Slot slot) {
		Lesson lesson = slot.live.apply(player);
		VeinMasonAssignments.recordIssuedLesson(player, slot.key, lesson.patternScarId());
		return lesson;
	}

	public static boolean needsReplacement(Player player, Lesson lesson) {
		boolean known = HemoCapabilityAccess.getScarState(player).knowsCerebralScar(lesson.patternScarId());
		if (known) return false;
		for (ItemStack stack : player.getInventory().items) {
			if (ItemScarPattern.getScarIds(stack).contains(lesson.patternScarId())) return false;
		}
		return true;
	}

	/**
	 * Whether the Mason would replace a lost Mind Spike: the first lesson was given, the player's sky is still whole,
	 * and they neither carry a Spike nor are owed one.
	 */
	public static boolean needsSpike(ServerPlayer player) {
		return HarbingerAdvancementGranter.isVeinMasonFirstLesson(player)
				&& !ChamberOfWillManager.get(player.getServer()).skyCracked(player.getUUID())
				&& !OwedRewards.carriesOrOwed(player, ItemInit.mind_spike.get());
	}

	private static Lesson rankedForPlayer(Player player, int rank) {
		return rankedForPlayer(player, rank, 1);
	}

	private static Lesson rankedForPlayer(Player player, int rank, int tier) {
		EnumBloodTemper best = EnumBloodTemper.ANIMUS;
		EnumBloodTemper second = EnumBloodTemper.FLAMMEUS;
		float bestValue = Float.NEGATIVE_INFINITY;
		float secondValue = Float.NEGATIVE_INFINITY;
		for (EnumBloodTemper candidate : EnumBloodTemper.values()) {
			float value = HemoCapabilityAccess.getBloodTemperament(player).getAlignmentByTemper(candidate);
			if (value > bestValue) {
				second = best;
				secondValue = bestValue;
				best = candidate;
				bestValue = value;
			} else if (candidate != best && value > secondValue) {
				second = candidate;
				secondValue = value;
			}
		}
		Map<EnumBloodTemper, Lesson> lessons = tier >= 3 ? TIER_THREE : tier == 2 ? TIER_TWO : TIER_ONE;
		return lessons.get(rank <= 0 ? best : second);
	}

	private static void put(EnumBloodTemper temper, String one, DeferredHolder<Item, Item> oneItem,
			String two, DeferredHolder<Item, Item> twoItem, String three, DeferredHolder<Item, Item> threeItem) {
		TIER_ONE.put(temper, new Lesson(Hemomancy.rloc("scar_" + one), oneItem));
		TIER_TWO.put(temper, new Lesson(Hemomancy.rloc("scar_" + two), twoItem));
		TIER_THREE.put(temper, new Lesson(Hemomancy.rloc("scar_" + three), threeItem));
		for (Lesson lesson : List.of(TIER_ONE.get(temper), TIER_TWO.get(temper), TIER_THREE.get(temper))) {
			BY_PATTERN.put(lesson.patternScarId(), lesson);
		}
	}

	/** One of each ingredient's first item, or empty when the ingredient matches nothing. */
	private static ItemStack first(Ingredient ingredient) {
		ItemStack[] items = ingredient.getItems();
		return items.length == 0 ? ItemStack.EMPTY : items[0].copyWithCount(1);
	}

	/** The four lessons the Mason gives: the first, the continuation, and the D5 and D6 rewards. */
	public enum Slot {
		FIRST("first", VeinMasonScarLesson::forPlayer),
		CONTINUATION("continuation", VeinMasonScarLesson::continuationForPlayer),
		D5("d5", player -> strongestForPlayer(player, 2)),
		D6("d6", player -> strongestForPlayer(player, 3));

		private final String key;
		private final Function<Player, Lesson> live;

		Slot(String key, Function<Player, Lesson> live) {
			this.key = key;
			this.live = live;
		}
	}

	/** A lesson's scar: its pattern's id and the scar's icon item (not obtainable; the carve is the learning). */
	public record Lesson(ResourceLocation patternScarId, DeferredHolder<Item, Item> scar) {
		public ItemStack patternStack() {
			return ItemScarPattern.createTemplatePattern(patternScarId);
		}

		/** One stack per layer of the lesson's scar, in layer order, read from its recipe; empty without one. */
		public List<ItemStack> offerings(Level level) {
			ScarRecipe recipe = ItemScarPattern.getRecipeForScarId(patternScarId, level);
			List<ItemStack> stacks = new ArrayList<>();
			if (recipe == null) return stacks;
			for (int layer = 1; layer <= recipe.layers().count(); layer++) {
				ItemStack stack = first(recipe.offering(layer));
				if (!stack.isEmpty()) stacks.add(stack);
			}
			return stacks;
		}

		/** The last layer's offering, the scar's catalyst; empty when the recipe is missing. */
		public ItemStack catalyst(Level level) {
			ScarRecipe recipe = ItemScarPattern.getRecipeForScarId(patternScarId, level);
			if (recipe == null || recipe.layers().count() == 0) return ItemStack.EMPTY;
			return first(recipe.offering(recipe.layers().count()));
		}
	}
}
