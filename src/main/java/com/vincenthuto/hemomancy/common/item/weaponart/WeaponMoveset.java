package com.vincenthuto.hemomancy.common.item.weaponart;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What a weapon does in one of its states: its light chain (left click), its heavy (hold use), its channel (sneak and
 * hold use, a buff) and, only if it has one of its own, a weapon guard (sneak and hold use) and a weapon movement. An
 * empty slot claims no input: the input does what it did before.
 */
public record WeaponMoveset(List<WeaponMove> lights, Optional<HeldMove> heavy, Optional<HeldMove> channel,
		Optional<WeaponMove> guard, Optional<WeaponMove> movement) {
	public Optional<WeaponMove> byId(String id) {
		return Stream.of(lights.stream(), heavy.stream().map(HeldMove::move), channel.stream().map(HeldMove::move),
						guard.stream(), movement.stream())
				.flatMap(s -> s).filter(move -> move.id().equals(id)).findFirst();
	}
}
