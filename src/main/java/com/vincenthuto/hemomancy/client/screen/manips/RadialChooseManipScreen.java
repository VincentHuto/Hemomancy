package com.vincenthuto.hemomancy.client.screen.manips;

import com.google.common.collect.Lists;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.ActiveRiteClientData;
import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.client.screen.radial.*;
import com.vincenthuto.hemomancy.common.armor.ability.ArmorSetAbility;
import com.vincenthuto.hemomancy.common.armor.ability.ArmorSetAbilityRegistry;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.IHarbingerEquipmentItemHandler;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.*;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemory;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryPrimingRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumBloodFlow;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.item.harbinger.armor.CleatsFitting;
import com.vincenthuto.hemomancy.common.item.harbinger.bloodline.VasculariumCharmItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.CellHandFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.BloodGourdItem;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.BloodVerbChoicePacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.ActivateArmorSetAbilityC2SPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.ToggleCleatsPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.UpdateCurrentManipPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.UpdateCurrentMemoryPacket;
import com.vincenthuto.hemomancy.common.util.HemoText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * The radial (the owner's correction, 2026-11-27): one list of what the Mnemonic Reliquary equipped, Noetic and Thelemic
 * memories alike. Clicking one selects it, and R casts the selected one; a click on the centre clears the selection.
 * Nothing on it is bound to a key, and nothing on it sets the Staff's moveset, which only the Staff Cradle sets. The
 * inner band keeps the two verbs, the Living Staff, the armour set's ability and the Cleats: the verbs and the Living
 * Staff also move the Staff through its grips and conjure or let go of the cell hands ({@code VerbSelection}), since the
 * verb key is gone (2026-11-28). A weapon form is never on it: G flicks the Cradle Temper's form. Each of those slices'
 * tooltips says what picking it does with what is in hand now ({@link InnerRingHint}).
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public class RadialChooseManipScreen extends Screen {
	private static final int RECHARGING_ABILITY_SLICE_TINT = 0xBFA00000;
	private static final int UNAVAILABLE_ABILITY_SLICE_TINT = 0x7F3F1010;

	@SubscribeEvent
	public static void overlayEvent(RenderGuiLayerEvent.Pre event) {
		if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR))
			return;

		Minecraft mc = Minecraft.getInstance();
		if (mc.screen instanceof RadialChooseManipScreen) {
			event.setCanceled(true);
		}
	}

	private ItemStack vascCharmEquipped;
	private BloodGourdItem gourdEquipped;
	private IHarbingerEquipmentItemHandler inv;

	private Minecraft mc;
	private boolean needsRecheckStacks = true;
	private final List<RadialMenuItem> cachedMenuItems = Lists.newArrayList();
	private final List<RadialMenuItem> cachedMechanicalItems = Lists.newArrayList();

	private final GenericRadialMenu menu;
	private double releasedX;
	private double releasedY;

	public RadialChooseManipScreen(IHarbingerEquipmentItemHandler invIn) {
		super(Component.translatable("screen.hemomancy.radial_choose_manip.radial_menu"));
		inv = invIn;
		this.mc = Minecraft.getInstance();

		this.vascCharmEquipped = inv.getStackInSlot(HarbingerEquipmentMenu.CHARM_SLOT_INDEX);
		if (inv.getStackInSlot(HarbingerEquipmentMenu.GOURD_SLOT_INDEX).getItem() instanceof BloodGourdItem gourd) {
			this.gourdEquipped = gourd;
		}
		menu = new GenericRadialMenu(Minecraft.getInstance(), new IRadialMenuHost() {
			@Override
			public void renderTooltip(GuiGraphics graphics, ItemStack stack, int mouseX, int mouseY) {
				graphics.renderTooltip(font, stack, mouseX, mouseY);
			}

			@Override
			public Screen getScreen() {
				return RadialChooseManipScreen.this;
			}

			@Override
			public Font getFontRenderer() {
				return font;
			}
		}) {
			@Override
			public void onClickOutside() {
				close();
			}
		};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean mouseReleased(double p_mouseReleased_1_, double p_mouseReleased_3_, int p_mouseReleased_5_) {
		releasedX = p_mouseReleased_1_;
		releasedY = p_mouseReleased_3_;
		processClick(true);
		return super.mouseReleased(p_mouseReleased_1_, p_mouseReleased_3_, p_mouseReleased_5_);
	}

	protected void processClick(boolean triggeredByMouse) {
		// A click on the centre clears the selection: R then casts nothing, and the open grip's target decides. Only a
		// click: letting go of the menu key with the cursor still centred keeps the selection.
		if (triggeredByMouse && menu.isReady() && menu.getHoveredItem() == null && overCentre(releasedX, releasedY)) {
			PacketHandler.sendToServer(new UpdateCurrentManipPacket(UpdateCurrentManipPacket.PLAIN_BLOOD));
			menu.close();
			return;
		}
		menu.clickItem();
	}

	private boolean overCentre(double mouseX, double mouseY) {
		double dx = mouseX - width / 2.0D;
		double dy = mouseY - height / 2.0D;
		return dx * dx + dy * dy < menu.centerRadius * menu.centerRadius;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
		super.render(graphics, mouseX, mouseY, partialTicks);
		if (this.needsRecheckStacks) {
			this.cachedMenuItems.clear();
			this.cachedMechanicalItems.clear();
			if (mc.player == null) {
				this.menu.setCentralText(Component.empty());
				return;
			}

			IKnownManipulations manips = HemoCapabilityAccess.getKnownManipulations(mc.player)
					;

			// Only show what the Mnemonic Reliquary equips: the radial selects the one memory R casts (2026-11-27).
			List<BloodManipulation> allManips = manips.getManipList();
			List<String> equippedNames = manips.getEquippedManipNames();
			MemorySlotRef selectedMemory = manips.getSelectedMemoryRef();
			String selectedManipName = selectedMemory.kind() == MemoryEntryKind.MANIPULATION
					? selectedMemory.id() : "";

			// The two verbs sit on the inner wheel. Picking one is the plain verb: it sets the verb and puts the memory down.
			addVerb(allManips, ManipulationEquipHelper.BLOOD_ABSORPTION, Verb.ABSORB, manips.getActiveVerb());
			addVerb(allManips, ManipulationEquipHelper.BLOOD_PROJECTION, Verb.PROJECT, manips.getActiveVerb());
			addMechanicalManipulation(allManips, equippedNames, ManipulationEquipHelper.CONJURE_STAFF, selectedManipName);
			addArmorSetAbility();
			addCleatsToggle();

			// One list, whatever is in hand: every equipped entry, the selected one marked, the Noetic memories in the wheel's
			// order and then each vascular section's Thelemic memory. The centre clears the selection.
			for (ManipulationWheelOrder.Entry entry : ManipulationWheelOrder.resolve(allManips, equippedNames)) {
				// A weapon form is G's, never the radial's, even on an old save that still lists one.
				if (LivingStaffWeaponFormRules.isStaffWeaponFormManip(entry.manipulation().getName())) continue;
				this.cachedMenuItems.add(createManipulationItem(entry.manipulation(), entry.knownIndex(), selectedManipName));
			}
			var memoryState = HemoCapabilityAccess.thelemicMemory(mc.player);
			EnumSet<EnumVeinSections> shownSections = EnumSet.noneOf(EnumVeinSections.class);
			for (String key : equippedNames) {
				MemorySlotRef ref = MemorySlotRef.fromStorageKey(key);
				ref.thelemicMemory().filter(memoryState::knows).filter(memory -> shownSections.add(memory.section()))
						.ifPresent(memory -> this.cachedMenuItems.add(createThelemicMemoryItem(memory, ref, selectedMemory)));
			}
			this.menu.clear();
			this.menu.addAllInner(this.cachedMechanicalItems);
			this.menu.addAll(this.cachedMenuItems);
			this.needsRecheckStacks = false;
		}
		if (this.cachedMenuItems.stream().noneMatch(RadialMenuItem::isVisible)
				&& this.cachedMechanicalItems.stream().noneMatch(RadialMenuItem::isVisible)) {
			this.menu.setCentralText(Component.translatable("screen.hemomancy.radial_choose_manip.no_memorized_memories"));
		} else {
			// With nothing hovered the centre reads what R casts now, and its cooldown; over the centre, that a click
			// clears it. A worn gourd adds the two volumes under it.
			MutableComponent textComponents = overCentre(mouseX, mouseY) && menu.getHoveredItem() == null
					? Component.translatable("screen.hemomancy.radial_choose_manip.centre_clears")
					: selectionText();
			if (gourdEquipped != null && inv != null) {
				IBloodVolume bloodVolume = HemoCapabilityAccess.getBloodVolume(inv.getStackInSlot(HarbingerEquipmentMenu.GOURD_SLOT_INDEX))
						.orElseThrow(NullPointerException::new);
				IBloodVolume volCap = HemoCapabilityAccess.getBloodVolume(mc.player)
						;
				textComponents.append(Component.literal("\n"));
				textComponents.append(HemoText.translatable("screen.hemomancy.radial_choose_manip.self_ml",
						BloodGourdItem.formatBloodAmount(volCap.getBloodVolume())));
				textComponents.append(HemoText.translatable("screen.hemomancy.radial_choose_manip.gourd_ml",
						BloodGourdItem.formatBloodAmount(bloodVolume.getBloodVolume())));
			}
			this.menu.setCentralText(textComponents);
		}
		this.menu.draw(graphics, partialTicks, mouseX, mouseY);
	}

	/**
	 * What R casts now: the selected memory, named after R's key, with its cooldown while it cools; or that nothing is
	 * selected. A selection the Reliquary has since taken off reads as nothing.
	 */
	private MutableComponent selectionText() {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(mc.player);
		MemorySlotRef ref = known.getSelectedMemoryRef();
		Component key = KeyMappings.useManip.getTranslatedKeyMessage();
		if (ref == null || ref.id().isEmpty() || !known.isMemoryEquipped(ref)) {
			return Component.translatable("screen.hemomancy.radial_choose_manip.nothing_selected");
		}
		if (ref.kind() == MemoryEntryKind.MANIPULATION) {
			BloodManipulation selected = ManipulationInit.getByName(ref.id());
			if (selected == null) return Component.translatable("screen.hemomancy.radial_choose_manip.nothing_selected");
			MutableComponent text = Component.translatable("screen.hemomancy.radial_choose_manip.casts_selected", key,
					selected.getDisplayName());
			long now = mc.level != null ? mc.level.getGameTime() : 0L;
			long remaining = ClientManipulationCooldowns.remainingTicks(selected.getName(), now);
			if (remaining > 0) {
				long seconds = Math.max(1L, (remaining + 19L) / 20L);
				text.append(HemoText.translatable("screen.hemomancy.radial_choose_manip.s_cooldown", seconds).withStyle(ChatFormatting.RED));
			}
			return text;
		}
		return ref.thelemicMemory()
				.map(memory -> Component.translatable("screen.hemomancy.radial_choose_manip.casts_selected", key,
						Component.translatable("thelemic_memory.hemomancy." + memory.id())))
				.orElseGet(() -> Component.translatable("screen.hemomancy.radial_choose_manip.nothing_selected"));
	}

	@Override
	public void tick() {
		super.tick();
		menu.tick();
		if (menu.isClosed()) {
			Minecraft.getInstance().setScreen(null);
		}
		if (!menu.isReady()) {
			return;
		}
		if (!(vascCharmEquipped.getItem() instanceof VasculariumCharmItem)) {
			Minecraft.getInstance().setScreen(null);
		}
		if (!KeyMappings.isKeyDown(KeyMappings.openVascCharmMenu)) {
			this.processClick(false);
		}
	}

	private void addMechanicalManipulation(List<BloodManipulation> allManips, List<String> equippedNames,
			String manipName, String selectedManipName) {
		if (!equippedNames.contains(manipName)) return;
		for (int i = 0; i < allManips.size(); i++) {
			BloodManipulation manipulation = allManips.get(i);
			if (manipulation != null && manipName.equals(manipulation.getName())) {
				this.cachedMechanicalItems.add(createManipulationItem(manipulation, i, selectedManipName));
				return;
			}
		}
	}

	private void addVerb(List<BloodManipulation> allManips, String manipName, Verb verb, Verb activeVerb) {
		for (BloodManipulation manipulation : allManips) {
			if (manipulation == null || !manipName.equals(manipulation.getName())) continue;
			// The verbs show the hand items they conjure, not memory icons.
			ItemStack hand = new ItemStack(verb == Verb.ABSORB ? ItemInit.blood_absorption.get() : ItemInit.blood_projection.get());
			ItemStackRadialMenuItem item = new ItemStackRadialMenuItem(this.menu, -1, hand,
					manipulation.getDisplayName(), () -> verbTooltip(manipulation, verb)) {
				@Override
				public boolean onClick() {
					PacketHandler.sendToServer(new BloodVerbChoicePacket(verb));
					RadialChooseManipScreen.this.menu.close();
					return true;
				}
			};
			if (verb == activeVerb) item.setVeinyBorder(true);
			item.setVisible(true);
			this.cachedMechanicalItems.add(item);
			return;
		}
	}

	/** A verb's tooltip: its name, then what picking it does with what is in hand now. */
	private List<Component> verbTooltip(BloodManipulation manipulation, Verb verb) {
		return List.of(manipulation.getDisplayName(), Component.translatable(InnerRingHint.verbKey(innerHand(verb)),
				Component.translatable(verb.langKey())).withStyle(ChatFormatting.GRAY));
	}

	/**
	 * The Living Staff's tooltip: its name, what picking it does now, and that G flicks the Cradle Temper's form (as
	 * bound); with the Staff planted in a rite only the name, which already says so.
	 */
	private List<Component> staffTooltip(Component name, boolean planted) {
		if (planted) return List.of(name);
		return List.of(name,
				Component.translatable(InnerRingHint.staffKey(innerHand(null))).withStyle(ChatFormatting.GRAY),
				Component.translatable("screen.hemomancy.radial_choose_manip.inner.staff.flick",
						KeyMappings.movesetFlick.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_GRAY));
	}

	/** What is in the main hand, as the inner ring reads it; {@code verb} names whose cell hand counts as the same. */
	private InnerRingHint.Hand innerHand(Verb verb) {
		ItemStack held = mc.player.getMainHandItem();
		boolean cellHand = CellHandFormHelper.isCellHandForm(held);
		return InnerRingHint.hand(Moveset.formOut(mc.player), Moveset.focused(mc.player),
				Moveset.grip(mc.player) == StaffGrip.OPEN, cellHand,
				cellHand && verb != null && held.is(CellHandFormHelper.itemFor(verb)), held.isEmpty());
	}

	private void addArmorSetAbility() {
		ArmorSetAbilityRegistry.getActiveAbility(mc.player).ifPresent(ability -> {
			ItemStackRadialMenuItem item = new ItemStackRadialMenuItem(this.menu, -1,
					ability.getDisplayIcon(mc.player), ability.displayName(), () -> armorAbilityTooltip(ability)) {
				@Override
				public boolean onClick() {
					PacketHandler.sendToServer(new ActivateArmorSetAbilityC2SPacket(ability.id()));
					RadialChooseManipScreen.this.menu.close();
					return true;
				}

				@Override
				public int getBackgroundColor(int fallbackColor) {
					return isArmorAbilityRecharging(ability) ? RECHARGING_ABILITY_SLICE_TINT
							: super.getBackgroundColor(fallbackColor);
				}
			};
			if (!ability.canActivate(mc.player)) {
				item.setBackgroundColor(UNAVAILABLE_ABILITY_SLICE_TINT);
			}
			item.setVisible(true);
			this.cachedMechanicalItems.add(item);
		});
	}

	/** While the worn boots carry Hematic Cleats, one inner slice turns them on or off (CN-10). */
	private void addCleatsToggle() {
		ItemStack boots = mc.player.getItemBySlot(EquipmentSlot.FEET);
		if (!CleatsFitting.isFitted(boots)) return;
		boolean on = CleatsFitting.isOn(boots);
		Component name = Component.translatable("screen.hemomancy.radial_choose_manip.cleats");
		List<Component> tooltip = List.of(name, Component.translatable(on
				? "screen.hemomancy.radial_choose_manip.cleats.on" : "screen.hemomancy.radial_choose_manip.cleats.off")
				.withStyle(ChatFormatting.GRAY));
		ItemStackRadialMenuItem item = new ItemStackRadialMenuItem(this.menu, -1,
				new ItemStack(ItemInit.hematic_cleats.get()), name, tooltip) {
			@Override
			public boolean onClick() {
				PacketHandler.sendToServer(ToggleCleatsPacket.INSTANCE);
				RadialChooseManipScreen.this.menu.close();
				return true;
			}
		};
		if (on) item.setVeinyBorder(true);
		else item.setBackgroundColor(UNAVAILABLE_ABILITY_SLICE_TINT);
		item.setVisible(true);
		this.cachedMechanicalItems.add(item);
	}

	private List<Component> armorAbilityTooltip(ArmorSetAbility ability) {
		List<Component> tooltip = new ArrayList<>(ability.tooltip());
		long cooldownUntil = ArmorSetAbilityRegistry.getClientCooldownUntil(mc.player, ability);
		long now = mc.level != null ? mc.level.getGameTime() : 0L;
		if (cooldownUntil > now) {
			long remainingSeconds = Math.max(1L, (cooldownUntil - now + 19L) / 20L);
			tooltip.add(Component.translatable("ability.hemomancy.armor_set.recharging", remainingSeconds)
					.withStyle(ChatFormatting.RED));
		}
		return tooltip;
	}

	private boolean isArmorAbilityRecharging(ArmorSetAbility ability) {
		long cooldownUntil = ArmorSetAbilityRegistry.getClientCooldownUntil(mc.player, ability);
		long now = mc.level != null ? mc.level.getGameTime() : 0L;
		return cooldownUntil > now;
	}

	/** One memory's slice: picking it makes it the one selected memory, which R casts. */
	private BlitRadialMenuItem createManipulationItem(BloodManipulation manipulation, int slot, String selectedManipName) {
		boolean staffUnavailable = mc.player != null
				&& ActiveRiteClientData.isStaffPlanted(mc.player.getUUID())
				&& "conjure_staff".equals(manipulation.getName());
		BlitRadialMenuItem item = new BlitRadialMenuItem(this.menu, slot,
				ManipulationIconResolver.overlay(manipulation.getName()),
				ManipulationIconResolver.base(manipulation.getName()),
				0, 0, 16, 16, 16, 16,
				manipulation.getDisplayName()
						.append(staffUnavailable
								? Component.translatable("screen.hemomancy.radial_choose_manip.staff_planted_in_active_rite")
								: Component.empty())) {
			@Override
			public boolean onClick() {
				if (staffUnavailable) return false;
				RadialChooseManipScreen.this.menu.selectVeinyBorder(this);
				PacketHandler.sendToServer(new UpdateCurrentManipPacket(slot));
				RadialChooseManipScreen.this.menu.close();
				return true;
			}

			@Override
			public int getBackgroundColor(int fallbackColor) {
				long now = mc.level != null ? mc.level.getGameTime() : 0L;
				return ClientManipulationCooldowns.remainingTicks(manipulation.getName(), now) > 0
						? RECHARGING_ABILITY_SLICE_TINT : super.getBackgroundColor(fallbackColor);
			}

			@Override
			public void drawTooltips(DrawingContext context) {
				// The Living Staff's slice says what picking it does to the grip now (2026-11-28).
				if (!ManipulationEquipHelper.CONJURE_STAFF.equals(manipulation.getName()) || this.getText() == null) {
					super.drawTooltips(context);
					return;
				}
				context.graphics.renderTooltip(context.font, staffTooltip(this.getText(), staffUnavailable), Optional.empty(),
						(int) context.x, (int) context.y);
			}

			@Override
			public MutableComponent getCentralText() {
				long now = mc.level != null ? mc.level.getGameTime() : 0L;
				long remaining = ClientManipulationCooldowns.remainingTicks(manipulation.getName(), now);
				MutableComponent label = manipulation.getDisplayName();
				if (remaining <= 0) return label;
				long seconds = Math.max(1L, (remaining + 19L) / 20L);
				return label.append(HemoText.translatable("screen.hemomancy.radial_choose_manip.s_cooldown", seconds).withStyle(ChatFormatting.RED));
			}
		};
		if (staffUnavailable) item.setBackgroundColor(UNAVAILABLE_ABILITY_SLICE_TINT);
		if (manipulation.getName().equals(selectedManipName)) {
			item.setVeinyBorder(true);
		}
		item.setVisible(true);
		return item;
	}

	/** A vascular section's Thelemic memory: its reserve, flow and strain; picking it selects it for R. */
	private ThelemicMemoryRadialMenuItem createThelemicMemoryItem(ThelemicMemory memory, MemorySlotRef ref,
			MemorySlotRef selected) {
		var state = HemoCapabilityAccess.thelemicMemory(mc.player);
		java.util.function.Supplier<EnumBloodFlow> flow = () -> HemoCapabilityAccess.getVascularSystem(mc.player).getBloodFlowBySection(memory.section());
		java.util.function.Supplier<ThelemicMemoryRadialPresentation.State> presentation = () -> {
			long now = mc.level != null ? mc.level.getGameTime() : 0L;
			return ThelemicMemoryRadialPresentation.resolve(state.reserveTicks(memory), state.isEnabled(memory),
					state.isOverexertionArmed(memory, now), flow.get(), now);
		};
		long seconds = (state.reserveTicks(memory) + 19L) / 20L;
		EnumBloodFlow currentFlow = flow.get();
		String reserve = String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
		Component status = Component.translatable(currentFlow == EnumBloodFlow.DEAD
				? "screen.hemomancy.radial_choose_manip.blocked_dead_vascular_section"
				: state.reserveTicks(memory) <= 0 ? "screen.hemomancy.radial_choose_manip.blocked_reserve_empty"
				: state.isEnabled(memory) ? "screen.hemomancy.radial_choose_manip.active"
				: "screen.hemomancy.radial_choose_manip.prepared_activate_to_use");
		List<Component> tooltip = List.of(
				Component.translatable("screen.hemomancy.radial_choose_manip.vascular_section", BloodManipulation.sectionName(memory.section())).withStyle(ChatFormatting.RED),
				Component.translatable("thelemic_memory.hemomancy." + memory.id()),
				Component.translatable("screen.hemomancy.radial_choose_manip.thelemic_memory"),
				HemoText.translatable("screen.hemomancy.radial_choose_manip.reserve_blood_strain",
						reserve,
						trimNumber(memory.bloodCost()),
						trimNumber(memory.vascularStrain())),
				status);
		ThelemicMemoryRadialMenuItem item = new ThelemicMemoryRadialMenuItem(this.menu,
				Hemomancy.rloc("textures/item/vascular_status_gauge.png"), tooltip, presentation,
				() -> state.reserveTicks(memory) / (double) ThelemicMemoryPrimingRules.TICKS_PER_DOSE,
				memory.section().name().substring(0, 1), () -> {
					PacketHandler.sendToServer(new UpdateCurrentMemoryPacket(ref.storageKey()));
					RadialChooseManipScreen.this.menu.close();
				});
		if (ref.equals(selected)) item.setCentralText(Component.translatable(
				"thelemic_memory.hemomancy." + memory.id()).append(Component.translatable("screen.hemomancy.radial_choose_manip.selected")));
		item.setVisible(true);
		return item;
	}

	private static String trimNumber(double value) {
		return value == Math.rint(value) ? Integer.toString((int) value)
				: String.format(java.util.Locale.ROOT, "%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
	}
}
