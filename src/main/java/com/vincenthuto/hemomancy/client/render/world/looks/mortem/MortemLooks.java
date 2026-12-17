package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Mortem's manipulation looks (rot, mold and fruiting fungus), registered by form. A look for a manipulation that
 * shares another's cue today is held on one of the school's reserved forms and draws that cue's old look until its
 * sender moves.
 */
public final class MortemLooks {
	private MortemLooks() {}

	public static void register() {
		SchoolLooks.register(Form.WOUND, new HemorrhageLook());
		SchoolLooks.register(Form.REAPING_CUT, new ReapingCutLook());
		SchoolLooks.register(Form.MORTEM_BURST, new ExsanguinateLook());
		SchoolLooks.register(Form.HUNGER_WRENCH, new ExsanguinateWrenchLook());
		var insatiableHungerLook = new InsatiableHungerLook();
		SchoolLooks.register(Form.HUNGER, insatiableHungerLook);
		SchoolLooks.register(Form.HUNGER_COLLAPSE, insatiableHungerLook);
		var hungerDrawLook = new HungerDrawLook();
		SchoolLooks.register(Form.HUNGER_DRAW, hungerDrawLook);
		SchoolLooks.register(Form.HUNGER_BITE, hungerDrawLook);
		var graveDebtLook = new GraveDebtLook();
		SchoolLooks.register(Form.GRAVE, graveDebtLook);
		SchoolLooks.register(Form.GRAVE_REFUND, graveDebtLook);
		var blackheartedLook = new BlackheartedLook();
		SchoolLooks.register(Form.BLACK_HEART, blackheartedLook);
		SchoolLooks.register(Form.BLACKHEART_RUPTURE, blackheartedLook);
		var funeralBellLook = new FuneralBellLook();
		SchoolLooks.register(Form.BELL, funeralBellLook);
		SchoolLooks.register(Form.BELL_CHARGE, funeralBellLook);
		var carrionCommunionLook = new CarrionCommunionLook();
		SchoolLooks.register(Form.COMMUNION, carrionCommunionLook);
		SchoolLooks.register(Form.MORTEM_CONJURE, carrionCommunionLook);
		var fruitingContagionLook = new FruitingContagionLook();
		SchoolLooks.register(Form.CONTAGION, fruitingContagionLook);
		SchoolLooks.register(Form.ROT_INFECTION, fruitingContagionLook);
		var deadPledgeLook = new DeadPledgeLook();
		SchoolLooks.register(Form.PLEDGE, deadPledgeLook);
		SchoolLooks.register(Form.PLEDGE_OWED, deadPledgeLook);
		var gravewalkLook = new GravewalkLook();
		SchoolLooks.register(Form.GRAVEWALK, gravewalkLook);
		SchoolLooks.register(Form.GRAVE_RISE, gravewalkLook);
		var bloomOfRotLook = new BloomOfRotLook();
		SchoolLooks.register(Form.BLOOM_FIELD, bloomOfRotLook);
		SchoolLooks.register(Form.BLOOM_IGNITION, bloomOfRotLook);
		SchoolLooks.register(Form.BLOOM_COLONY, bloomOfRotLook);
		SchoolLooks.register(Form.DRAIN, new LivingSickleLook());
	}
}
