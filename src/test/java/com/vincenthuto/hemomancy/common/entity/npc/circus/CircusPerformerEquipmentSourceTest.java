package com.vincenthuto.hemomancy.common.entity.npc.circus;

import com.vincenthuto.hemomancy.common.entity.projectile.BloodNeedleEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.CircusKnifeProjectileEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CircusPerformerEquipmentSourceTest {

	@Test
	void thrownCircusKnivesAreBloodNeedleProjectiles() {
		assertTrue(BloodNeedleEntity.class.isAssignableFrom(CircusKnifeProjectileEntity.class));
	}

}
