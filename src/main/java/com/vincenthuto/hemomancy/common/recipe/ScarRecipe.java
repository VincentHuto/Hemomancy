package com.vincenthuto.hemomancy.common.recipe;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarType;
import com.vincenthuto.hemomancy.common.init.RecipeInit;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.stream.Collectors;

public class ScarRecipe extends StationRecipe {
	private ResourceLocation id;
	protected ResourceLocation[] requiredItems = new ResourceLocation[0];
	protected int tier = 1;
	protected ScarType scarType = ScarType.CEREBRAL;
	private final ScarLayers layers;
	private final List<Ingredient> offerings;
	public static final int xBound = 8;
	public static final int yBound = 8;
	protected ItemStack outputItem = null;
	protected int outputQuantity;

	/**
	 * A layered scar: {@code grid} holds 0 or a 1-based layer number, and {@code offerings} holds one ingredient per
	 * layer in layer order. Throws {@link IllegalArgumentException} when the grid is malformed.
	 */
	public ScarRecipe(ResourceLocation resourceLocation, int tier, ScarType scarType, List<Ingredient> offerings,
			byte[][] grid, ItemStack result) {
		this.id = resourceLocation;
		this.tier = tier;
		this.scarType = scarType;
		this.layers = ScarLayers.of(grid);
		this.offerings = List.copyOf(offerings);
		this.outputItem = result;
	}

	public ResourceLocation getId() { return id; }

	public void setId(ResourceLocation id) {
		this.id = id;
	}

	public static final byte[][] blank() {
		byte[][] comp = new byte[yBound][];
		for (int i = 0; i < comp.length; ++i) {
			comp[i] = new byte[xBound];
		}
		return comp;
	}

	public ScarLayers layers() {
		return layers;
	}

	/** The offering burned when the given 1-based layer closes. */
	public Ingredient offering(int layer) {
		return offerings.get(layer - 1);
	}

	public List<Ingredient> offerings() {
		return offerings;
	}

	/** The whole pattern as a 0/1 grid (every layer's cells), for readers that show the scar entire. */
	public byte[][] getPattern() {
		return layers.union();
	}

	public final int getTier() {
		return this.tier;
	}

	@Override
	public boolean matches(RecipeInput pContainer, Level pLevel) {
		return true;
	}

	/** Every layer's offering, in layer order. */
	@Override
	public NonNullList<Ingredient> getIngredients() {
		NonNullList<Ingredient> list = NonNullList.create();
		list.addAll(offerings);
		return list;
	}

	@Override
	public ItemStack assemble(RecipeInput pContainer, HolderLookup.Provider pRegistryAccess) {
		return this.getResultItem(pRegistryAccess).copy();
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider a) {
		return this.outputItem;
	}

	public ItemStack getResultItem() {
		return this.outputItem;
	}

	@Override
	public boolean canCraftInDimensions(int pWidth, int pHeight) {
		return false;
	}

	@Override
	public RecipeType<?> getType() {
		return RecipeInit.chisel_recipe.get();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return RecipeInit.chisel_recipe_serializer.get();
	}

	public static List<ScarRecipe> getAllRecipes(Level world) {
		return world.getRecipeManager().getAllRecipesFor(RecipeInit.chisel_recipe.get())
				.stream().map(holder -> {
					ScarRecipe recipe = holder.value();
					recipe.setId(holder.id());
					return recipe;
				}).collect(Collectors.toList());
	}

	public ScarType getScarType() {
		return scarType;
	}

}
