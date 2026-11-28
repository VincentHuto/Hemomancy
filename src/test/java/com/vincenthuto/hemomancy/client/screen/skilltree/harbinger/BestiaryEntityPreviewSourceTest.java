package com.vincenthuto.hemomancy.client.screen.skilltree.harbinger;

import org.junit.jupiter.api.Test;

public final class BestiaryEntityPreviewSourceTest {
	private BestiaryEntityPreviewSourceTest() {
	}

	@Test
	void allChecksPass() throws Exception {

		BestiaryTabState state = new BestiaryTabState();
		state.previewPanX = 20.0F;
		state.previewPanY = -12.0F;
		state.previewZoom = 1.75F;
		state.previewRotationAngle = 1.0F;
		state.previewPitchAngle = 0.5F;
		state.previewDragging = true;
		state.previewDragMode = BestiaryTabState.PreviewDragMode.ROTATE;
		state.resetPreviewView();

		assertEquals("pan x resets", 0.0F, state.previewPanX);
		assertEquals("pan y resets", 0.0F, state.previewPanY);
		assertEquals("zoom resets", 1.0F, state.previewZoom);
		assertEquals("rotation resets", 0.0F, state.previewRotationAngle);
		assertEquals("pitch resets", 0.0F, state.previewPitchAngle);
		assertTrue("dragging resets", !state.previewDragging);
		assertTrue("drag mode resets", state.previewDragMode == BestiaryTabState.PreviewDragMode.NONE);

		assertTrue("new state should not have a selected preview",
				!BestiaryTabView.hasPreviewForSelected(state));
		assertTrue("null context cannot be over a preview",
				!BestiaryTabView.isOverPreview(null, state, 0.0D, 0.0D));

		state.previewDragMode = BestiaryTabState.PreviewDragMode.ROTATE;
		BestiaryTabController.applyPreviewRotation(state, 14.0D, -9.0D);
		assertEquals("rotation changes with horizontal movement", 0.28F, state.previewRotationAngle);
		assertEquals("pitch changes with vertical movement", 0.18F, state.previewPitchAngle);
		assertEquals("pan x stays fixed during rotation", 0.0F, state.previewPanX);
		assertEquals("pan y stays fixed during rotation", 0.0F, state.previewPanY);
		assertTrue("preview controls should only offer no-op and rotate modes",
				BestiaryTabState.PreviewDragMode.values().length == 2);
		assertEquals("hint stays full size when it fits", 1.0F, BestiaryTabView.previewHintScale(80, 90));
		assertEquals("hint shrinks when it would overflow", 0.75F, BestiaryTabView.previewHintScale(120, 90));
	}

	private static void assertTrue(String label, boolean condition) {
		if (!condition) {
			throw new AssertionError(label);
		}
	}

	private static void assertEquals(String label, float expected, float actual) {
		if (Math.abs(expected - actual) > 0.0001F) {
			throw new AssertionError(label + ": expected " + expected + " but got " + actual);
		}
	}
}
