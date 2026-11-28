package com.vincenthuto.hemomancy.gametest;

import java.util.ArrayList;
import java.util.List;

/**
 * One school's scene in the moveset tuning client (blood moveset, stage 3): its own shots, staged and held by
 * {@link MovesetTuningClient} exactly as its own shots are, after them. A school adds a class implementing this and one
 * line in {@link MovesetTuningScenes#ALL}; it never edits the tuning client.
 *
 * <p>Each shot's {@code scene} runs on the server after the arena is cleared and rebuilt for that shot, so a scene builds
 * its own ground (a pond, a wall, a ledge) and its own creatures there, inside the cleared arena (offsets x -18 to 18,
 * y 0 to 12, z -12 to 20 from its floor's centre, through {@link MovesetTuningClient#at}), and records the creatures the
 * client must see before the shot begins ({@link MovesetTuningClient#sceneMobs}). It learns what its shots need there
 * too ({@link MovesetTuningClient#learnAll}); what one scene learns stays known for the scenes after it.
 *
 * <p>{@code -PmovesetOnly=<word>} keeps a scene's shots when the scene's {@link #name} or the shot's own name starts with
 * the word, so {@code -PmovesetOnly=flammeus} runs one school's scene.
 */
public interface MovesetTuningScene {
	/** The scene's word, such as {@code "flammeus"}; its shot names should start with it. */
	String name();

	/** The scene's shots, in the order they are taken. */
	List<MovesetTuningClient.Shot> shots();

	/**
	 * {@code own} (the tuning client's shots) and then every scene's, keeping only those {@code prefixes} name: a shot whose
	 * name starts with one of them, or every shot of a scene whose name does. No prefixes keeps everything.
	 */
	static List<MovesetTuningClient.Shot> select(List<MovesetTuningClient.Shot> own, List<MovesetTuningScene> scenes,
			List<String> prefixes) {
		List<String> words = prefixes.stream().map(String::trim).filter(word -> !word.isEmpty()).toList();
		List<MovesetTuningClient.Shot> kept = new ArrayList<>();
		for (MovesetTuningClient.Shot shot : own) {
			if (words.isEmpty() || startsWithAny(shot.name(), words)) kept.add(shot);
		}
		for (MovesetTuningScene scene : scenes) {
			boolean wholeScene = words.isEmpty() || startsWithAny(scene.name(), words);
			for (MovesetTuningClient.Shot shot : scene.shots()) {
				if (wholeScene || startsWithAny(shot.name(), words)) kept.add(shot);
			}
		}
		return List.copyOf(kept);
	}

	private static boolean startsWithAny(String name, List<String> words) {
		return words.stream().anyMatch(name::startsWith);
	}
}
