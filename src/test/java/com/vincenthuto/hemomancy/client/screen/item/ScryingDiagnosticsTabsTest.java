package com.vincenthuto.hemomancy.client.screen.item;

import org.junit.jupiter.api.Test;
import com.vincenthuto.hemomancy.support.EnglishText;

import java.util.List;

public final class ScryingDiagnosticsTabsTest {
	private ScryingDiagnosticsTabsTest() {
	}

	@Test
	void allChecksPass() {
		tabsUseRequestedOrderAndLabels();
		tabDescriptorsMarkOnlyTheActiveTab();
	}

	private static void tabsUseRequestedOrderAndLabels() {
		List<ScryingDiagnosticsTabs.Tab> tabs = ScryingDiagnosticsTabs.tabs();

		assertEquals(4, tabs.size(), "tab count");
		assertEquals(ScryingDiagnosticsTabs.Tab.BLOOD, tabs.get(0), "first tab");
		assertEquals("Blood", EnglishText.render(tabs.get(0).label()), "blood label");
		assertEquals(ScryingDiagnosticsTabs.Tab.MANIPULATIONS, tabs.get(1), "second tab");
		assertEquals("Manipulations", EnglishText.render(tabs.get(1).label()), "manipulations label");
		assertEquals(ScryingDiagnosticsTabs.Tab.TEMPER, tabs.get(2), "third tab");
		assertEquals("Temper", EnglishText.render(tabs.get(2).label()), "temper label");
		assertEquals(ScryingDiagnosticsTabs.Tab.CONSTITUTION, tabs.get(3), "fourth tab");
		assertEquals("Constitution", EnglishText.render(tabs.get(3).label()), "constitution label");
	}

	private static void tabDescriptorsMarkOnlyTheActiveTab() {
		var descs = ScryingDiagnosticsTabs.descriptors(ScryingDiagnosticsTabs.Tab.MANIPULATIONS, EnglishText::render);

		assertEquals(4, descs.size(), "descriptor count");
		assertEquals(false, descs.get(0).active(), "blood inactive");
		assertEquals(true, descs.get(1).active(), "manipulations active");
		assertEquals(false, descs.get(2).active(), "temper inactive");
		assertEquals(false, descs.get(3).active(), "constitution inactive");
		assertEquals("Manipulations", descs.get(1).label(), "active label");
	}

	private static void assertEquals(Object expected, Object actual, String label) {
		if (!expected.equals(actual)) {
			throw new AssertionError(label + ": expected " + expected + " but got " + actual);
		}
	}
}
