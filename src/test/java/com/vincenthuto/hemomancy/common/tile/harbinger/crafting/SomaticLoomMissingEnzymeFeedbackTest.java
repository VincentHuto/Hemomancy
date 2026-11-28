package com.vincenthuto.hemomancy.common.tile.harbinger.crafting;

import com.vincenthuto.hemomancy.support.EnglishText;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SomaticLoomMissingEnzymeFeedbackTest {
	@Test
	void missingEnzymeMessageNamesTheItemAndDeficit() {
		Method formatter = assertDoesNotThrow(() -> SomaticLoomBlockEntity.class.getDeclaredMethod(
				"missingEnzymeMessage", Component.class, int.class, int.class));
		formatter.setAccessible(true);
		Component message = assertDoesNotThrow(() -> (Component) formatter.invoke(
				null, Component.literal("Frigid Enzyme"), 1, 3));

		assertEquals("Missing 2 × Frigid Enzyme (1/3 stored).", EnglishText.render(message));
	}

}
