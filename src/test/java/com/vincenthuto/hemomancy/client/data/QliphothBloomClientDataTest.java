package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.rite.harbinger.QliphothBloomData;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class QliphothBloomClientDataTest {
	@Test
	void clearDropsBloomPositionsFromThePreviousWorld() {
		BlockPos center = new BlockPos(12, 64, -8);
		QliphothBloomClientData.set(java.util.List.of(new QliphothBloomData.BloomEntry(center, 3)));

		QliphothBloomClientData.clear();

		assertTrue(QliphothBloomClientData.getActiveBlooms().isEmpty());
		assertTrue(!QliphothBloomClientData.containsCenter(center));
	}

}
