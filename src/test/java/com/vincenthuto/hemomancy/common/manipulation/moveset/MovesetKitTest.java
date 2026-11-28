package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovesetKitTest {
	/** A Sculpting that does nothing, for building kits. */
	private static final class Stub implements VerbSculpting {
		@Override
		public Set<VerbTargetKind> wants() {
			return Set.of();
		}

		@Override
		public boolean claims(Player player, VerbTarget target) {
			return false;
		}

		@Override
		public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		}

		@Override
		public double bloodPerPulse() {
			return 0.0D;
		}
	}

	@Test
	void heldReturnsOnlyRegisteredSlots() {
		Stub heavy = new Stub();
		MovesetKit kit = MovesetKit.of().heavy("owner", () -> heavy).build();
		assertTrue(kit.held(MovesetSlot.HEAVY).isPresent());
		assertSame(heavy, kit.held(MovesetSlot.HEAVY).orElseThrow().sculpting());
		assertEquals("owner", kit.held(MovesetSlot.HEAVY).orElseThrow().ownerId());
		assertTrue(kit.held(MovesetSlot.GUARD).isEmpty());
		assertTrue(kit.light().isEmpty());
		assertTrue(kit.fills(MovesetSlot.HEAVY));
		assertFalse(kit.fills(MovesetSlot.GUARD));
		assertFalse(kit.fills(MovesetSlot.LIGHT));
	}

	@Test
	void aFamilyMayNameItsFormsAsOwners() {
		MovesetKit kit = MovesetKit.of().heavy("spike_form", Stub::new).guard("wall_form", Stub::new).build();
		assertEquals("spike_form", kit.held(MovesetSlot.HEAVY).orElseThrow().ownerId());
		assertEquals("wall_form", kit.held(MovesetSlot.GUARD).orElseThrow().ownerId());
		assertTrue(kit.held(MovesetSlot.LIGHT).isEmpty(), "the light strike is never a held move");
		assertTrue(kit.held(MovesetSlot.MOVE).isEmpty(), "the movement key is never a held move");
		assertTrue(kit.move().isEmpty());
		assertFalse(kit.fills(MovesetSlot.MOVE));
	}

	/** Stage 3: a kit may carry a movement move, asked before plain blood's rush and latch. */
	@Test
	void aKitMayCarryAMovementMove() {
		MoveStrike step = new MoveStrike() {
			@Override
			public boolean press(ServerPlayer player, net.minecraft.world.phys.Vec3 direction, boolean predicted) {
				return true;
			}

			@Override
			public boolean hold(ServerPlayer player) {
				return false;
			}
		};
		MovesetKit kit = MovesetKit.of().move(() -> step).build();
		assertSame(step, kit.move().orElseThrow());
		assertTrue(kit.fills(MovesetSlot.MOVE));
		assertTrue(kit.held(MovesetSlot.MOVE).isEmpty(), "a movement move is not a held Sculpting");
		assertFalse(kit.fills(MovesetSlot.HEAVY));
	}
}
