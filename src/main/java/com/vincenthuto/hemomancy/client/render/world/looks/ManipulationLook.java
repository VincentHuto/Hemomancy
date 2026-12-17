package com.vincenthuto.hemomancy.client.render.world.looks;

/**
 * One manipulation's look: what a cue of the forms its school registers it on draws, in the solid pass (iron) and the
 * translucent pass, over the cue's life. Registered by form from the school's {@code <School>Looks} registrar only.
 */
public interface ManipulationLook {
	/** Draws the cue at {@code ctx}'s pose stack, already moved to the cue's anchor; called once a pass. */
	void draw(LookContext ctx);

	/** Whether the look also draws in the solid pass ({@code ctx.solids()}); else it is called in the translucent pass only. */
	default boolean solidPass() {
		return false;
	}

	/** Whether the cue rides its caster's pose, so the renderer keeps the body's yaw and scale for {@code ctx.frame()}. */
	default boolean anchored() {
		return false;
	}
}
