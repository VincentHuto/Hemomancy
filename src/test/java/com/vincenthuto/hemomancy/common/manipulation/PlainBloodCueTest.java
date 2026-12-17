package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteRules;
import com.vincenthuto.hemomancy.common.manipulation.impact.CastImpactRules;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.LashRules;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandForm;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncTendonAnchor;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The manipulation looks pass, plain blood (2026-12-07): the plain kit draws plain blood with no Temper or another
 * Temper set at the Staff Cradle and Animus with Animus set; the server says which on each cue, and every client reads
 * it from the cue alone.
 */
class PlainBloodCueTest {
	@Test
	void plainWithNoTemperOrAnotherTemperAndAnimusUnderAnimus() {
		assertTrue(PlainBlood.drawsPlain((EnumBloodTemper) null), "no Temper set draws plain blood");
		assertTrue(PlainBlood.drawsPlain(EnumBloodTemper.FLAMMEUS), "Flammeus set draws plain blood");
		for (EnumBloodTemper temper : EnumBloodTemper.values())
			assertEquals(temper != EnumBloodTemper.ANIMUS, PlainBlood.drawsPlain(temper), temper.name());
	}

	@Test
	void theKitIsTheOwnersSix() {
		for (String id : new String[] {"blood_lash", "tendon_line", "venous_cling", "blood_rush", "living_land", "hematic_riposte"})
			assertTrue(PlainBlood.inKit(id), id);
		for (String id : new String[] {"blood_shot", "hematic_tide", "searing_lash", "crimson_tithe", ""})
			assertFalse(PlainBlood.inKit(id), id);
	}

	@Test
	void aStrandCueWithThePlainCodeDecodesToPlainAnimus() {
		for (boolean plain : new boolean[] {false, true})
			for (LashRules.Phase phase : LashRules.Phase.values()) {
				int count = StrandCue.encode(StrandForm.LASH, EnumBloodTemper.ANIMUS, null, true, 0.42D, 2, true, phase, plain);
				assertTrue(count > 0, "a cue count stays positive");
				StrandCue.Decoded decoded = StrandCue.decode(count);
				assertEquals(plain, decoded.plain());
				assertEquals(EnumBloodTemper.ANIMUS, decoded.primary(), "plain blood is the plain kit's, whose school is Animus");
				assertEquals(StrandForm.LASH, decoded.form());
				assertTrue(decoded.leftArm());
				assertEquals(0.42D, decoded.param(), 0.005D);
				assertEquals(2, decoded.skill());
				assertTrue(decoded.twin());
				assertEquals(phase, decoded.phase());
			}
		assertFalse(StrandCue.decode(StrandCue.encode(StrandForm.LASH, EnumBloodTemper.FLAMMEUS, null, false, 0.0D)).plain(),
				"a school's lash is never plain");
		for (StrandCue.Accent accent : StrandCue.Accent.values())
			for (boolean plain : new boolean[] {false, true}) {
				StrandCue.DecodedAccent decoded = StrandCue.decodeAccent(StrandCue.encodeAccent(accent, EnumBloodTemper.ANIMUS, null, plain));
				assertEquals(plain, decoded.plain(), accent.name());
				assertEquals(accent, decoded.accent());
				assertEquals(EnumBloodTemper.ANIMUS, decoded.primary());
			}
	}

	@Test
	void theRushImpactLivingLandAndRiposteCuesRoundTripThePlainBit() {
		int impact = CastImpactRules.encode(EnumBloodTemper.ANIMUS, EnumBloodTemper.DUCTILIS, CastImpactRules.Delivery.MELEE, 2);
		int[][] cues = {
				{Form.RUSH.ordinal(), 1},
				{Form.ANIMUS_IMPACT.ordinal(), 1},
				{Form.ANIMUS_CONJURE.ordinal(), 1},
				{Form.RIPOSTE.ordinal(), HematicRiposteRules.encodeSeed(1, 2)},
				{Form.RIPOSTE_STRIKE.ordinal(), 2},
				{Form.CAST_IMPACT.ordinal(), impact},
				{Form.BLOOD_SPLASH.ordinal(), 6},
				{Form.PLAIN_LOOK_1.ordinal(), 7}};
		for (int[] cue : cues) {
			Form form = Form.values()[cue[0]];
			assertTrue(PlainBlood.carries(form), form + " carries the plain bit");
			for (boolean plain : new boolean[] {false, true}) {
				int count = PlainBlood.mark(cue[1], plain);
				var sent = new ManipulationVisualPacket(form, 41, new Vec3(1, 2, 3), new Vec3(4, 5, 6), 0.8F, 12, count);
				var received = roundTrip(sent);
				assertEquals(plain, PlainBlood.marked(received), form + " plain " + plain);
				var stripped = PlainBlood.unmarked(received);
				assertEquals(cue[1], stripped.count(), form + ": the look reads the count it always read");
				assertEquals(sent.form(), stripped.form());
				assertEquals(sent.ticks(), stripped.ticks());
			}
		}
		var decoded = CastImpactRules.decode(PlainBlood.unmarked(roundTrip(new ManipulationVisualPacket(Form.CAST_IMPACT, -1,
				Vec3.ZERO, new Vec3(0, 0, 1), 1.0F, CastImpactRules.LIFE, PlainBlood.mark(impact, true)))).count());
		assertEquals(CastImpactRules.decode(impact), decoded, "the impact's own fields are untouched by the bit");
	}

	@Test
	void aFormOutsideThePlainKitNeverReadsTheBit() {
		var cue = new ManipulationVisualPacket(Form.UMBRA_SLASH, -1, Vec3.ZERO, Vec3.ZERO, 1.0F, 10, PlainBlood.BIT | 90);
		assertFalse(PlainBlood.carries(Form.UMBRA_SLASH));
		assertFalse(PlainBlood.marked(cue));
		assertEquals(cue, PlainBlood.unmarked(cue));
		assertFalse(PlainBlood.carries(Form.STRAND), "a strand says plain in its own school code");
	}

	@Test
	void theTendonLineSaysPlainOnItsAnchor() {
		for (boolean plain : new boolean[] {false, true}) {
			var sent = new PacketSyncTendonAnchor(9, true, new BlockPos(3, 64, -2), Direction.NORTH, plain);
			var buf = new FriendlyByteBuf(Unpooled.buffer());
			try {
				PacketSyncTendonAnchor.STREAM_CODEC.encode(buf, sent);
				assertEquals(sent, PacketSyncTendonAnchor.STREAM_CODEC.decode(buf));
			} finally {
				buf.release();
			}
		}
	}

	private static ManipulationVisualPacket roundTrip(ManipulationVisualPacket packet) {
		var buf = new FriendlyByteBuf(Unpooled.buffer());
		try {
			ManipulationVisualPacket.STREAM_CODEC.encode(buf, packet);
			return ManipulationVisualPacket.STREAM_CODEC.decode(buf);
		} finally {
			buf.release();
		}
	}
}
