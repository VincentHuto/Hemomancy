package com.vincenthuto.hemomancy.common.item.harbinger;

import com.google.gson.JsonParser;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import static org.junit.jupiter.api.Assertions.*;

class BloodProfileMigrationTest {
    @Test void shipsExactlyTheApprovedRestrictions() throws Exception {
        var expected = new TreeSet<String>();
        JsonParser.parseString(Files.readString(Path.of("src/test/resources/blood_profiles/restricted_entities.json")))
                .getAsJsonArray().forEach(v -> expected.add(v.getAsString()));
        var actual = new TreeSet<String>();
        var root = Path.of("src/main/resources/data");
        try (var files = Files.walk(root)) {
            for (var path : files.filter(p -> p.toString().replace('\\', '/').contains("/blood_profiles/") && p.toString().endsWith(".json")).toList()) {
                var definition = EntityBloodProfile.parse(JsonParser.parseString(Files.readString(path)).getAsJsonObject());
                if (definition.requiresLivingSyringe()) {
                    var relative = root.relativize(path);
                    actual.add(relative.getName(0) + ":" + path.getFileName().toString().replace(".json", ""));
                }
            }
        }
        assertEquals(expected, actual);
    }

    /** Every creature bleeds (the owner's ruling of 2026-12-06): the eight once-bloodless kinds spill, with these Tempers. */
    @Test void formerlyBloodlessKindsSpillWithTheOwnersTempers() throws Exception {
        var expected = new java.util.LinkedHashMap<String, java.util.List<EnumBloodTemper>>();
        expected.put("skeleton", java.util.List.of(EnumBloodTemper.MORTEM, EnumBloodTemper.ANIMUS));
        expected.put("wither_skeleton", java.util.List.of(EnumBloodTemper.MORTEM, EnumBloodTemper.TENEBRIS));
        expected.put("blaze", java.util.List.of(EnumBloodTemper.FLAMMEUS));
        expected.put("enderman", java.util.List.of(EnumBloodTemper.TENEBRIS));
        expected.put("shulker", java.util.List.of(EnumBloodTemper.TENEBRIS, EnumBloodTemper.FERRIC));
        expected.put("wither", java.util.List.of(EnumBloodTemper.MORTEM, EnumBloodTemper.TENEBRIS));
        expected.put("iron_golem", java.util.List.of(EnumBloodTemper.FERRIC));
        expected.put("snow_golem", java.util.List.of(EnumBloodTemper.CONGEATIO));
        for (var entry : expected.entrySet()) {
            var path = Path.of("src/main/resources/data/minecraft/blood_profiles", entry.getKey() + ".json");
            var profile = EntityBloodProfile.parse(JsonParser.parseString(Files.readString(path)).getAsJsonObject());
            assertTrue(profile.spills(), entry.getKey());
            assertEquals(new TreeSet<>(entry.getValue()), new TreeSet<>(profile.tempers()), entry.getKey());
        }
    }

    @Test void preservesEveryShippedMembership() throws Exception {
        var baseline = JsonParser.parseString(Files.readString(Path.of(
                "src/test/resources/blood_profiles/legacy_memberships.json"))).getAsJsonObject();
        for (var entity : baseline.entrySet()) {
            var id = entity.getKey().split(":", 2);
            var path = Path.of("src/main/resources/data", id[0], "blood_profiles", id[1] + ".json");
            assertTrue(Files.exists(path), "Missing profile for " + entity.getKey());
            var actual = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            for (String field : new String[]{"tempers", "properties"}) {
                var expectedValues = new TreeSet<String>();
                entity.getValue().getAsJsonObject().getAsJsonArray(field).forEach(v -> expectedValues.add(v.getAsString()));
                var actualValues = new TreeSet<String>();
                actual.getAsJsonArray(field).forEach(v -> actualValues.add(v.getAsString()));
                assertEquals(expectedValues, actualValues, entity.getKey() + " " + field);
            }
        }
    }
}
