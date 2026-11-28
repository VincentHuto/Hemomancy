package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.StaffVerbPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * The Living Staff in the open grip (blood moveset, stage 1): the two verbs on two buttons, with no toggle. The use
 * button holds Projection; the attack button holds Absorption. Each press tells the server its verb first
 * ({@link StaffVerbPacket}), then the Staff's own use runs as it always has, so the chain behind it (rites, Saints and
 * Wills, then a Sculpting, then the plain verb) is unchanged.
 *
 * <p>The attack button never mines or strikes here: vanilla's attack and block breaking are cancelled, and the press
 * starts the same item use the use button would. Vanilla lets go of a use once the use button is up; while a use begun
 * here is running, {@code MixinOpenGripUse} reads the held attack button as the use button, so letting go of the
 * attack button is what ends it. A held attack button whose use ended starts it again at vanilla's held-use pace.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class OpenGripInput {
	/** Vanilla's wait between two uses of a held use button ({@code Minecraft.rightClickDelay}). */
	private static final int HELD_RESTART_TICKS = 4;

	/** A use begun from the attack button is running, so the attack button keeps it. */
	private static boolean absorbHold;
	/** This press of the attack button has begun a use already; later starts wait on {@link #restartDelay}. */
	private static boolean pressBegan;
	private static int restartDelay;

	private OpenGripInput() {
	}

	/**
	 * Both buttons, in the open grip. The attack is always the grip's: cancelled with no swing, and a fresh press
	 * starts Absorption. A use from the main hand sends Projection ahead of the Staff's use, which goes on as usual.
	 */
	@SubscribeEvent
	public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !Moveset.openGrip(player)) return;
		if (event.isAttack()) {
			event.setSwingHand(false);
			event.setCanceled(true);
			if (mc.screen == null && !pressBegan) beginAbsorb(mc, player);
			return;
		}
		if (event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND && !player.isUsingItem()) {
			sendVerb(player, Verb.PROJECT);
		}
	}

	/**
	 * Once a client tick, from {@code ClientInputEvents.handleCommonClientTickInput}: forgets a use that ended, and
	 * keeps a held attack button holding Absorption, as vanilla keeps a held use button using.
	 */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (restartDelay > 0) restartDelay--;
		if (player == null) {
			absorbHold = false;
			pressBegan = false;
			return;
		}
		if (!player.isUsingItem()) absorbHold = false;
		boolean attackDown = mc.screen == null && mc.options.keyAttack.isDown() && mc.mouseHandler.isMouseGrabbed();
		if (!attackDown) {
			pressBegan = false;
			return;
		}
		if (Moveset.openGrip(player) && !player.isUsingItem() && !mc.options.keyUse.isDown() && restartDelay == 0) {
			beginAbsorb(mc, player);
		}
	}

	/**
	 * Whether vanilla's "is the use button down" check, made while the player uses an item, should read true: a use
	 * begun from the attack button is running in the open grip and the attack button is still down. Read only by
	 * {@code MixinOpenGripUse}.
	 */
	public static boolean holdsUse(Minecraft mc) {
		LocalPlayer player = mc.player;
		return absorbHold && player != null && player.isUsingItem() && mc.options.keyAttack.isDown()
				&& Moveset.openGrip(player);
	}

	/** The attack button's Absorption: the verb goes to the server, then the Staff's use starts as a use press would. */
	private static void beginAbsorb(Minecraft mc, LocalPlayer player) {
		pressBegan = true;
		restartDelay = HELD_RESTART_TICKS;
		if (mc.gameMode == null || player.isUsingItem() || player.isHandsBusy()) return;
		sendVerb(player, Verb.ABSORB);
		mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
		absorbHold = player.isUsingItem();
	}

	/** Tells the server the verb, and sets it here at once so the use predicted on this side channels the same one. */
	private static void sendVerb(LocalPlayer player, Verb verb) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known != null) known.setActiveVerb(verb);
		PacketHandler.sendToServer(new StaffVerbPacket(verb));
	}
}
