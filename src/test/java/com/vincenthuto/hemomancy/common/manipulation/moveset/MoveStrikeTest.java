package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovePressDeclinedPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovesetMovePacket;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Blood moveset, stage 3: a school movement move that overrides nothing guesses nothing on the client, never yields its
 * hold, keeps no cooldown for the correction, and the press tells the server which of the three guesses the client
 * made; the one correction carries the school move's wait and nothing else.
 */
class MoveStrikeTest {
	private static final MoveStrike BARE = new MoveStrike() {
		@Override
		public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
			return true;
		}

		@Override
		public boolean hold(ServerPlayer player) {
			return false;
		}
	};

	@Test
	void aBareSchoolMoveGuessesNothingAndNeverYields() {
		assertEquals(MoveStrike.Prediction.NONE, BARE.predictPress(null, Vec3.ZERO),
				"a move that does not guess leaves the press to the server");
		assertFalse(BARE.predictHold(null));
		assertFalse(BARE.predictTick(null, 1, true));
		assertFalse(BARE.yields(null));
		assertEquals(0, BARE.readyIn(null));
	}

	@Test
	void aPredictionReadsBackFromItsByteAndAnUnknownByteIsNone() {
		for (MoveStrike.Prediction prediction : MoveStrike.Prediction.values()) {
			assertEquals(prediction, MoveStrike.Prediction.byId(prediction.ordinal()));
		}
		assertEquals(MoveStrike.Prediction.NONE, MoveStrike.Prediction.byId(-1));
		assertEquals(MoveStrike.Prediction.NONE, MoveStrike.Prediction.byId(9));
	}

	@Test
	void thePressCarriesWhatTheClientGuessed() {
		for (MoveStrike.Prediction prediction : MoveStrike.Prediction.values()) {
			MovesetMovePacket packet = MovesetMovePacket.press(new Vec3(0.6D, 0.0D, -0.8D), prediction);
			FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
			try {
				MovesetMovePacket.STREAM_CODEC.encode(buffer, packet);
				assertEquals(packet, MovesetMovePacket.STREAM_CODEC.decode(buffer));
			} finally {
				buffer.release();
			}
		}
		assertEquals(MoveStrike.Prediction.NONE, MovesetMovePacket.latch().prediction());
		assertEquals(MoveStrike.Prediction.NONE, MovesetMovePacket.press(Vec3.ZERO, null).prediction());
	}

	@Test
	void theCorrectionCarriesTheWaitAndNeverLessThanNothing() {
		for (int ticks : new int[] {0, 7, 300}) {
			MovePressDeclinedPacket packet = new MovePressDeclinedPacket(ticks);
			FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
			try {
				MovePressDeclinedPacket.STREAM_CODEC.encode(buffer, packet);
				assertEquals(packet, MovePressDeclinedPacket.STREAM_CODEC.decode(buffer));
			} finally {
				buffer.release();
			}
		}
		assertEquals(0, new MovePressDeclinedPacket(-4).readyInTicks());
	}
}
