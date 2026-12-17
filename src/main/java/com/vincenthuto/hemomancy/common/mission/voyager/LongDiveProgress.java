package com.vincenthuto.hemomancy.common.mission.voyager;

/**
 * The Long Dive as the ledger shows it: offered (a Voyager would give it now, or it was taken), taken, the song recorded,
 * heard aboard, and done (the charm earned).
 */
public record LongDiveProgress(boolean offered, boolean accepted, boolean recorded, boolean heard, boolean complete) {
}
