package com.vincenthuto.hemomancy.client.data;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class ScarCarveClientDataTest {
	private static final ResourceLocation SCAR = ResourceLocation.fromNamespaceAndPath("hemomancy", "scar_blight");

	@AfterEach
	void clearState() {
		ScarCarveClientData.clear();
	}

	private static void open() {
		ScarCarveClientData.set(true, SCAR, 1, 0, 0b1011L, 0L, 180.0F, -30.0F);
		assertTrue(ScarCarveClientData.isActive());
	}

	@Test
	void closingPacketClearsTheView() {
		open();
		ScarCarveClientData.set(false, SCAR, 1, 0, 0L, 0L, 0.0F, 0.0F);

		assertFalse(ScarCarveClientData.isActive());
		assertNull(ScarCarveClientData.scarId());
		assertEquals(0L, ScarCarveClientData.opened());
	}

	@Test
	void closeKeepsConfirmedLayersForTheReturnFlight() {
		open();
		ScarCarveClientData.set(false, SCAR, 0, 2, 0L, 0L, 0.0F, 0.0F);
		assertFalse(ScarCarveClientData.isActive());
		assertEquals(new ScarCarveClientData.KeptScar(SCAR, 2), ScarCarveClientData.closed());
		assertEquals(0L, ScarCarveClientData.opened());

		open();
		assertNull(ScarCarveClientData.closed());
	}

	@Test
	void withdrawalDoesNotQueueAnOffering() {
		open();
		ScarCarveClientData.set(false, SCAR, 0, 1, 0L, 0L, 0.0F, 0.0F);
		assertNull(ScarCarveClientData.pollOffering());
	}

	@Test
	void playerCloneClearsTheView() {
		open();
		ScarCarveClientData.playerCloned();

		assertFalse(ScarCarveClientData.isActive());
	}

	@Test
	void levelUnloadClearsTheView() {
		open();
		ScarCarveClientData.levelUnloaded();

		assertFalse(ScarCarveClientData.isActive());
	}

	@Test
	void anOpenStateKeepsTheOpeningLookAndLayers() {
		ScarCarveClientData.set(true, SCAR, 2, 1, 0b100L, 0b1L << 40, 175.5F, -28.0F);

		assertEquals(SCAR, ScarCarveClientData.scarId());
		assertEquals(2, ScarCarveClientData.layer());
		assertEquals(1, ScarCarveClientData.carvedLayers());
		assertEquals(0b100L, ScarCarveClientData.opened());
		assertEquals(1L << 40, ScarCarveClientData.strays());
		assertEquals(175.5F, ScarCarveClientData.yaw0());
		assertEquals(-28.0F, ScarCarveClientData.pitch0());
	}

	@Test
	void aNewCutAndANewStrayAreTimedFromTheirArrival() {
		open();
		ScarCarveClientData.tick();
		ScarCarveClientData.tick();
		ScarCarveClientData.set(true, SCAR, 1, 0, 0b1111L, 1L << 20, 180.0F, -30.0F);
		ScarCarveClientData.tick();

		assertEquals(1L, ScarCarveClientData.cutAge(2), "cell 2 was cut on the last state");
		assertEquals(3L, ScarCarveClientData.cutAge(0), "cell 0 was cut when the carve opened");
		assertEquals(1L, ScarCarveClientData.strayAge(20));
		assertTrue(ScarCarveClientData.strayAge(21) > 1000L, "a cell that never strayed is long past its flash");
	}

	@Test
	void aKeptLayerMarksTheClose() {
		open();
		ScarCarveClientData.tick();
		assertTrue(ScarCarveClientData.layerClosedAge() > 1000L);
		ScarCarveClientData.set(true, SCAR, 2, 1, 0L, 0L, 180.0F, -30.0F);

		assertEquals(0L, ScarCarveClientData.layerClosedAge());
	}
}
