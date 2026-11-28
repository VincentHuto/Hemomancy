package com.vincenthuto.hemomancy.gametest;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * {@code moveset-tuning.json}: every number of {@link MovesetTuning} by its own name (the guard's share, prices, arc and
 * pace, the rush's price, cooldown and push, the latch delay, and whether the rush goes on the press), read back
 * whenever the file changes so the moveset can be tuned while the game runs. A value the file leaves out keeps its
 * default; a file that does not parse changes nothing and says why. Excluded from release jars.
 */
final class MovesetTuningFile {
	private final Path file;
	private long seen = Long.MIN_VALUE;

	MovesetTuningFile(Path gameDirectory) {
		this.file = gameDirectory.resolve("moveset-tuning.json");
	}

	Path path() {
		return file;
	}

	/** What a poll found: new values to use, an error to show, or neither when the file has not changed. */
	record Poll(MovesetTuning tuning, String error) {
		static final Poll UNCHANGED = new Poll(null, null);
	}

	/** Writes the defaults if there is no file yet, then reads the file if it changed since the last poll. */
	Poll poll() {
		try {
			if (!Files.exists(file)) write(MovesetTuning.DEFAULT);
			long modified = Files.getLastModifiedTime(file).toMillis();
			if (modified == seen) return Poll.UNCHANGED;
			seen = modified;
			return new Poll(read(Files.readString(file, StandardCharsets.UTF_8)), null);
		} catch (IOException | RuntimeException | ReflectiveOperationException problem) {
			return new Poll(null, problem.getClass().getSimpleName() + ": " + problem.getMessage());
		}
	}

	private void write(MovesetTuning tuning) throws IOException {
		JsonObject json = new JsonObject();
		try {
			for (RecordComponent part : MovesetTuning.class.getRecordComponents()) {
				Object value = part.getAccessor().invoke(tuning);
				if (value instanceof Boolean flag) json.addProperty(part.getName(), flag);
				else json.addProperty(part.getName(), (Number) value);
			}
		} catch (ReflectiveOperationException impossible) {
			throw new IOException(impossible);
		}
		Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n", StandardCharsets.UTF_8);
	}

	static MovesetTuning read(String text) throws ReflectiveOperationException {
		JsonObject json = JsonParser.parseString(text).getAsJsonObject();
		RecordComponent[] parts = MovesetTuning.class.getRecordComponents();
		Class<?>[] types = new Class<?>[parts.length];
		Object[] values = new Object[parts.length];
		for (int i = 0; i < parts.length; i++) {
			types[i] = parts[i].getType();
			Object fallback = parts[i].getAccessor().invoke(MovesetTuning.DEFAULT);
			JsonElement given = json.get(parts[i].getName());
			if (types[i] == boolean.class) {
				values[i] = given == null ? fallback : given.getAsBoolean();
				continue;
			}
			Number number = given == null ? (Number) fallback : given.getAsNumber();
			if (!Double.isFinite(number.doubleValue())) throw new IllegalArgumentException(parts[i].getName() + " is not a number");
			values[i] = types[i] == int.class ? (Object) number.intValue() : (Object) number.doubleValue();
		}
		return MovesetTuning.class.getDeclaredConstructor(types).newInstance(values);
	}
}
