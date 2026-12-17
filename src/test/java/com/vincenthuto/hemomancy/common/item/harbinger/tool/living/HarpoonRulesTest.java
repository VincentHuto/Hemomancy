package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonRules.Lodge;
import org.junit.jupiter.api.Test;

class HarpoonRulesTest {
	@Test
	void landIsAThirdOfWater() {
		assertEquals(48, HarpoonRules.range(true));
		assertEquals(16, HarpoonRules.range(false));
		assertEquals(0.9, HarpoonRules.dragSpeed(true));
		assertEquals(0.3, HarpoonRules.dragSpeed(false));
	}

	@Test
	void theChainCostsFiveMillilitresABlock() {
		assertEquals(240, HarpoonRules.chainPrice(48));
		assertEquals(0, HarpoonRules.chainPrice(0));
	}

	@Test
	void aBlockPullsThePlayerAMovableBodyWaitsAndAHeavyOnePullsThePlayer() {
		assertEquals(Lodge.PLAYER_TO_BLOCK, HarpoonRules.lodge(true, false));
		assertEquals(Lodge.AWAIT_PULL, HarpoonRules.lodge(false, true));
		assertEquals(Lodge.PLAYER_TO_BODY, HarpoonRules.lodge(false, false));
	}
}
