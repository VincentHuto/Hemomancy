package com.vincenthuto.hemomancy.common.item.harbinger;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class PlayerFacingAmountFormattingTest {
	@Test
	void widenedFloatCostsDoNotLeakIntoTooltips() throws Exception {
		Method trimCost = ThelemicMemoryTinctureItem.class.getDeclaredMethod("trimCost", double.class);
		trimCost.setAccessible(true);

		assertEquals("0.3", trimCost.invoke(null, 0.30000001192092896D));
		assertEquals("12", trimCost.invoke(null, 12D));
	}

}
