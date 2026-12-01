package com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff;

public interface ILivingStaffProgress {
	boolean hasLivingStaffBond();

	void setLivingStaffBond(boolean value);

	boolean unlockLivingStaffBond();

	double getBloodHandled();

	void setBloodHandled(double value);

	void addBloodHandled(double amount);

	boolean isVesperMemoryAwakened();

	void setVesperMemoryAwakened(boolean value);

	boolean awakenVesperMemory();

	/**
	 * The fitting the Staff wore when it was last dispelled, kept here until the next conjure puts it back on (a
	 * dispelled Staff is gone, and its {@code staff_fitting} component with it); null when there is none.
	 */
	net.minecraft.world.item.Item getDispelledFitting();

	void setDispelledFitting(net.minecraft.world.item.Item fitting);
}
