package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.PlainBlood;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteEvents;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * The manipulation looks pass, plain blood (2026-12-07): with a real player, the plain kit's cues say plain blood with
 * no Temper set at the Staff Cradle and Animus once the Cradle sets Animus, and an onlooker near them reads the same from
 * the bytes it was sent. The caster and the onlooker are listed in the level so cues reach them; the case has its own
 * batch and reads only the caster's cues.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class PlainBloodCueGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "plain_blood_cues";
	private static final double BLOOD = 4_000.0D;

	private PlainBloodCueGameTests() {
	}

	/** The lash accents and the Riposte cues about {@code caster}, as {@code viewer}'s client decodes them off the wire. */
	private static List<ManipulationVisualPacket> received(CapturedPlayer viewer, ServerPlayer caster, Vec3 at) {
		return viewer.sent(ManipulationVisualPacket.class).stream()
				.filter(cue -> cue.form() == Form.STRAND_ACCENT && cue.from().distanceTo(at) < 8.0D
						|| cue.form() == Form.RIPOSTE && cue.entityId() == caster.getId() && cue.ticks() > 0)
				.map(PlainBloodCueGameTests::wire).toList();
	}

	private static ManipulationVisualPacket wire(ManipulationVisualPacket packet) {
		var buf = new FriendlyByteBuf(Unpooled.buffer());
		try {
			ManipulationVisualPacket.STREAM_CODEC.encode(buf, packet);
			return ManipulationVisualPacket.STREAM_CODEC.decode(buf);
		} finally {
			buf.release();
		}
	}

	/** Whether every lash accent and Riposte cue in {@code cues} reads {@code plain}, and both kinds are there. */
	private static void readsAs(GameTestHelper helper, List<ManipulationVisualPacket> cues, boolean plain, String who) {
		boolean lash = false, riposte = false;
		for (var cue : cues) {
			if (cue.form() == Form.STRAND_ACCENT) {
				var accent = StrandCue.decodeAccent(cue.count());
				helper.assertTrue(accent.plain() == plain, who + " read the lash's " + accent.accent() + " as plain " + accent.plain());
				helper.assertTrue(accent.primary() == EnumBloodTemper.ANIMUS, who + " read the lash's school as " + accent.primary());
				lash = true;
			} else {
				helper.assertTrue(PlainBlood.marked(cue) == plain, who + " read the Riposte as plain " + PlainBlood.marked(cue));
				riposte = true;
			}
		}
		helper.assertTrue(lash, who + " got no lash cue: " + cues);
		helper.assertTrue(riposte, who + " got no Riposte cue: " + cues);
	}

	/** No Temper at the Cradle the plain kit's cues say plain blood; with Animus set the same cues say Animus. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void thePlainKitSaysPlainUntilTheCradleSetsAnimus(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer caster = CapturedPlayer.create(helper).joinLevel();
		CapturedPlayer onlooker = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = caster.player;
		prepare(player, BLOOD, null, "blood_lash", "hematic_riposte");
		holdStaff(player);
		Vec3 stand = feet(helper, 6.5D, 7.5D);
		player.moveTo(stand.x, stand.y, stand.z, -90.0F, 0.0F);
		Vec3 watch = feet(helper, 12.5D, 7.5D);
		onlooker.player.moveTo(watch.x, watch.y, watch.z, 90.0F, 0.0F);
		CradleMoveset.chooseTemper(player, null);
		helper.assertTrue(PlainBlood.drawsPlain(player), "no Temper set does not draw plain blood");
		caster.payloads.clear();
		onlooker.payloads.clear();
		helper.assertTrue(StrandService.tap(player), "plain blood's tap was refused");
		HematicRiposteEvents.arm(player, 1, 2);
		readsAs(helper, received(caster, player, stand), true, "the caster");
		readsAs(helper, received(onlooker, player, stand), true, "the onlooker");

		CradleMoveset.chooseTemper(player, EnumBloodTemper.ANIMUS);
		helper.assertTrue(!PlainBlood.drawsPlain(player), "Animus set still draws plain blood");
		caster.payloads.clear();
		onlooker.payloads.clear();
		// The tap waits out its own cooldown before it strikes again.
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(StrandService.tap(player), "the second tap is still cooling"))
				.thenExecute(() -> {
					HematicRiposteEvents.arm(player, -1, 0);
					readsAs(helper, received(caster, player, stand), false, "the caster");
					readsAs(helper, received(onlooker, player, stand), false, "the onlooker");
					caster.close();
					onlooker.close();
				})
				.thenSucceed();
	}
}
