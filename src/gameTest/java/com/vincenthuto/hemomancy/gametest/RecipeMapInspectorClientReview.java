package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.screen.skilltree.harbinger.HarbingerProgressScreen;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.RecipeMapEntry;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.RecipeMapKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * With hemomancy.recipeMapInspectorReview, opens the Harbinger progress screen on Rites &amp; Crafts at D8 and
 * selects a rite, a floor, a sigil and a craft in turn, at GUI scales 3 and 2, capturing the expanded inspector
 * each time as {@code inspector-<scale>-<scene>.png}. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class RecipeMapInspectorClientReview {
	private static final int WARM_UP_TICKS = 60;
	private static final int SCENE_TICKS = 12;

	private record Scene(String name, RecipeMapEntry.Kind kind, String path) {}

	private static final List<Scene> SCENES = List.of(
			new Scene("rite_exsanguination", RecipeMapEntry.Kind.RITE, "exsanguination"),
			new Scene("rite_athanor", RecipeMapEntry.Kind.RITE, "sanguine_athanor"),
			new Scene("rite_archon", RecipeMapEntry.Kind.RITE, "archon_rite"),
			new Scene("rite_first_condensation", RecipeMapEntry.Kind.RITE, "first_condensation"),
			new Scene("floor_threshold_lesser", RecipeMapEntry.Kind.FLOOR, "threshold_lesser"),
			new Scene("sigil_lattice", RecipeMapEntry.Kind.SIGIL, "hematic_lattice"),
			new Scene("craft_vial_centrifuge", RecipeMapEntry.Kind.CRAFTING, "vial_centrifuge"));
	private static final int[] SCALES = {3, 2};

	private static int ticks;
	private static int step = -1;
	private static int stepTicks;
	private static boolean pending;
	private static String pendingName;
	private static int shots;

	private RecipeMapInspectorClientReview() {}

	private static boolean on() { return Boolean.getBoolean("hemomancy.recipeMapInspectorReview"); }

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!on()) return;
		var mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
		mc.options.pauseOnLostFocus = false;
		int tick = ticks++;
		if (tick == 0) {
			var server = mc.getSingleplayerServer();
			var uuid = mc.player.getUUID();
			server.execute(() -> {
				var player = server.getPlayerList().getPlayer(uuid);
				var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
				for (String cmd : new String[]{"time set 6000", "gamerule doDaylightCycle false", "weather clear",
						"gamerule doMobSpawning false", "hemo degree set 8"})
					server.getCommands().performPrefixedCommand(source, cmd);
				player.setGameMode(GameType.CREATIVE);
			});
		}
		if (tick < WARM_UP_TICKS || pending) return;
		if (step >= 0 && ++stepTicks < SCENE_TICKS) return;
		step++;
		stepTicks = 0;
		if (step >= SCENES.size() * SCALES.length) {
			Hemomancy.LOGGER.info("RECIPE_MAP_INSPECTOR_REVIEW captured {}", shots);
			mc.stop();
			return;
		}
		int scale = SCALES[step / SCENES.size()];
		Scene scene = SCENES.get(step % SCENES.size());
		try {
			if (mc.options.guiScale().get() != scale) {
				// Rescale first and open the screen on a later step, so the resize cannot re-init it.
				if (mc.screen != null) mc.setScreen(null);
				mc.options.guiScale().set(scale);
				mc.resizeDisplay();
				step--;
				return;
			}
			HarbingerProgressScreen screen = new HarbingerProgressScreen();
			mc.setScreen(screen);
			Class<?> tabType = Class.forName(HarbingerProgressScreen.class.getName() + "$Tab");
			Object rites = tabType.getEnumConstants()[2];
			Method switchTab = HarbingerProgressScreen.class.getDeclaredMethod("switchTab", tabType);
			switchTab.setAccessible(true);
			switchTab.invoke(screen, rites);
			Method controllerOf = HarbingerProgressScreen.class.getDeclaredMethod("activeController", tabType);
			controllerOf.setAccessible(true);
			Object controller = controllerOf.invoke(screen, rites);
			ResourceLocation id = resolve(controller, scene);
			if (id == null) {
				Hemomancy.LOGGER.warn("RECIPE_MAP_INSPECTOR_REVIEW {} not found", scene.name());
				return;
			}
			RecipeMapKey key = new RecipeMapKey(scene.kind(), id);
			Object canvas = field(controller, "mapCanvas");
			// Set the selection directly: select() refuses entries the review player has not discovered.
			setField(canvas, "selected", key);
			setField(canvas, "inspectorExpanded", true);
			mc.getToasts().clear();
			Method apply = controller.getClass().getDeclaredMethod("applyMapSelection", RecipeMapKey.class);
			apply.setAccessible(true);
			apply.invoke(controller, key);
			pending = true;
			pendingName = "inspector-" + scale + "-" + scene.name() + ".png";
		} catch (ReflectiveOperationException e) {
			Hemomancy.LOGGER.error("RECIPE_MAP_INSPECTOR_REVIEW {} failed", scene.name(), e);
		}
	}

	private static int framesSincePending;

	@SubscribeEvent
	public static void frame(RenderFrameEvent.Post event) {
		if (!on() || !pending) return;
		if (++framesSincePending < 4) return;
		framesSincePending = 0;
		var mc = Minecraft.getInstance();
		mc.getToasts().clear();
		Screenshot.grab(mc.gameDirectory, pendingName, mc.getMainRenderTarget(), message -> {});
		Hemomancy.LOGGER.info("RECIPE_MAP_INSPECTOR_REVIEW captured {}", pendingName);
		shots++;
		pending = false;
	}

	@SuppressWarnings("unchecked")
	private static ResourceLocation resolve(Object controller, Scene scene) throws ReflectiveOperationException {
		return switch (scene.kind()) {
			case RITE -> find(((Map<ResourceLocation, ?>) field(controller, "mapRites")).keySet(), scene.path());
			case CRAFTING -> find(((Map<ResourceLocation, ?>) field(controller, "mapCrafts")).keySet(), scene.path());
			default -> Hemomancy.rloc(scene.path());
		};
	}

	private static ResourceLocation find(Iterable<ResourceLocation> ids, String path) {
		for (ResourceLocation id : ids) {
			if (id.getPath().equals(path) || id.getPath().endsWith("/" + path)) return id;
		}
		return null;
	}

	private static void setField(Object owner, String name, Object value) throws ReflectiveOperationException {
		Field field = owner.getClass().getDeclaredField(name);
		field.setAccessible(true);
		field.set(owner, value);
	}

	private static Object field(Object owner, String name) throws ReflectiveOperationException {
		Field field = owner.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(owner);
	}
}
