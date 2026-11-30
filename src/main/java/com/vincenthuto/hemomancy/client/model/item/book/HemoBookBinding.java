package com.vincenthuto.hemomancy.client.model.item.book;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.EnumMap;
import java.util.Map;

/** Each openable Hemomancy book: its item, its mesh and atlas, and the shut book's extent for framing it. */
public enum HemoBookBinding {
	LIBER_SANGUINUM(ItemInit.liber_sanguinum, AuthoredBookAssets.LIBER_SANGUINUM, "liber_sanguinum"),
	LIBER_IMMACULATUS(ItemInit.liber_immaculatus, AuthoredBookAssets.LIBER_IMMACULATUS, "liber_immaculatus"),
	BOOK_OF_OBSERVANCES(ItemInit.book_of_observances, AuthoredBookAssets.BOOK_OF_OBSERVANCES, "book_of_observances"),
	HARBINGER_ASSIGNMENT_LEDGER(ItemInit.harbinger_assignment_ledger, AuthoredBookAssets.HARBINGER_ASSIGNMENT_LEDGER,
			"harbinger_assignment_ledger"),
	MNEMONIC_FOLIO(ItemInit.mnemonic_folio, AuthoredBookAssets.MNEMONIC_FOLIO, "mnemonic_folio");

	/** Draws the authored geometry at the scale used by the held and station displays. */
	public static final float MODEL_SCALE = 1.0F / 3.0F;

	private final DeferredHolder<Item, Item> item;
	private final AuthoredBookRig.Asset authored;
	public final ResourceLocation texture;
	/** The shut book's extent in model units: min x, y, z, then max x, y, z. */
	private final float[] bounds;
	private final RenderType solid;
	private final RenderType glow;

	HemoBookBinding(DeferredHolder<Item, Item> item, AuthoredBookRig.Asset authored, String name) {
		this.item = item;
		this.authored = authored;
		this.bounds = authored.bounds();
		this.texture = Hemomancy.rloc("textures/entity/book/" + name + ".png");
		this.solid = RenderType.entityCutout(texture);
		this.glow = RenderType.entityTranslucentEmissive(texture);
	}

	public RenderType solid() {
		return solid;
	}

	/** The Dictation Table's pending-dictation glow over the book. */
	public RenderType glow() {
		return glow;
	}

	/** Centre of the shut book along an axis (0 x, 1 y, 2 z), in model units. */
	public float centre(int axis) {
		return (bounds[axis] + bounds[axis + 3]) / 2;
	}

	/** The shut book's largest extent across the cover (width or head to foot), in model units. */
	public float span() {
		return Math.max(bounds[3] - bounds[0], bounds[4] - bounds[1]);
	}

	/** The binding drawn for an item, or null when the item is not one of these books. */
	public static HemoBookBinding of(Item item) {
		for (HemoBookBinding binding : values()) {
			if (binding.item.get() == item) return binding;
		}
		return null;
	}

	public float deskLift() {
		return authored.deskLift() + 0.125F;
	}

	public HemoBookModel bake() {
		return new HemoBookModel(authored.bake().get());
	}

	public static Map<HemoBookBinding, HemoBookModel> bakeAll() {
		Map<HemoBookBinding, HemoBookModel> baked = new EnumMap<>(HemoBookBinding.class);
		for (HemoBookBinding binding : values()) baked.put(binding, binding.bake());
		return baked;
	}
}
