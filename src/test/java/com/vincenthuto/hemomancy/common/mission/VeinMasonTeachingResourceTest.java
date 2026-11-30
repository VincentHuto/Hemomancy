package com.vincenthuto.hemomancy.common.mission;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeinMasonTeachingResourceTest {
    @Test
    void teacherLedgerAndAdvancementTeachOfferingAbsorptionInsteadOfSneakUse() throws IOException {
        JsonObject lang = read("assets/hemomancy/lang/en_us.json");
        for (String key : new String[]{
                "hemomancy.anchorite.loadout_reminder.line2",
                "hemomancy.anchorite.inquiry.brazier.line2",
                "hemomancy.mnemonist.item_inquiry.scar_pattern.loadout",
                "screen.hemomancy.harbinger_assignment_ledger.vein_mason.commit_loadout"}) {
            String text = lang.get(key).getAsString().toLowerCase(Locale.ROOT);
            assertTrue(text.contains("blood absorption"), key + " must name the burn control");
            assertFalse(text.contains("sneak-use"), key + " must not teach the retired shortcut");
        }
        String lesson = lang.get("hemomancy.anchorite.carve_reminder.line2").getAsString();
        assertTrue(lesson.contains("Mind Spike") && lesson.contains("Blood Projection") && lesson.contains("50 mL"));
        assertFalse(lesson.toLowerCase(Locale.ROOT).contains("sneak-use"));
        String cut = lang.get("hemomancy.anchorite.carve_reminder.line3").getAsString();
        assertTrue(cut.contains("Vivianite Scalpel") && cut.contains("25 mL") && cut.contains("5 mL"));
        assertTrue(lang.get("hemomancy.anchorite.loadout_reminder.line2").getAsString().contains("50 mL"));
        assertTrue(lang.get("hemomancy.anchorite.inquiry.brazier.line2").getAsString().contains("retrieve"));
        // the first scar is learned by its carve, not burned at a Brazier
        assertTrue(lang.get("advancements.hemomancy.vein_mason_first_scar_learned.desc").getAsString()
                .contains("Chamber of Will"));
        for (String key : new String[]{
                "screen.hemomancy.harbinger_assignment_ledger.vein_mason.carve_scar",
                "screen.hemomancy.harbinger_assignment_ledger.vein_mason.reward",
                "hemomancy.alchemist.adept.scar_station_lore", "hemomancy.alchemist.adept.chisel_lore",
                "hemomancy.hermit.adept.hint", "hemomancy.hermit.adept.scar_crafting",
                "hemomancy.mnemonist.item_inquiry.scar_pattern.template"}) {
            String text = lang.get(key).getAsString();
            assertFalse(text.contains("Scarring Station") || text.contains("blank scar") || text.contains("knapper"),
                    key + " must not teach the retired station");
        }
    }

    @Test
    void effigyLessonNamesMotifIngredientsAndCostBeforeTheFinalCommit() throws IOException {
        JsonObject lang = read("assets/hemomancy/lang/en_us.json");
        String text = lang.get("hemomancy.anchorite.effigy_instruction.line2").getAsString();
        String eligibility = lang.get("hemomancy.anchorite.effigy_instruction.line1").getAsString();
        assertTrue(eligibility.contains("must know all its scars") && eligibility.contains("have room"));
        for (String required : new String[]{"Paper", "Charcoal", "Sanguine Formation", "500 mL", "prepared",
                "Selection stays fixed", "stop and resume", "returns its paper, not spent blood"}) {
            assertTrue(text.contains(required), "Effigy lesson must explain " + required);
        }
    }

    @Test
    void liberPreservesTheWholeCerebralScarCycleAndSeparatesFungalImplantation() throws IOException {
        JsonObject page = read("data/hemomancy/books/libersanguinium/the_hematic_order/pages/scar_practice.json");
        String text = page.get("text").getAsString();
        for (String required : new String[]{"Degree 4", "Vicar", "Masons Respite", "Vein-Mason",
                "Blood Projection", "Blood Absorption", "500 mL", "50 mL",
                "Runic Motif Paper", "Charcoal", "Sanguine Formation", "Fungal Implantation Pylon",
                "Selection stays fixed", "retains the partial charge", "returns its paper, not spent blood",
                "must know every selected scar", "have room for the loadout", "ordinary use",
                "Sneaking retrieves", "D4 Main assignment", "not worn items"}) {
            assertTrue(text.contains(required), "Scar page must explain " + required);
        }
        for (String retired : new String[]{"station", "Station", "blank", "purple", "100 mL", "knapper"}) {
            assertFalse(text.contains(retired), "Scar page must not teach the retired station step: " + retired);
        }
    }

    @Test
    void liberTeachesTheSpikeTheOfferingsAndTheCut() throws IOException {
        String practice = read("data/hemomancy/books/libersanguinium/the_hematic_order/pages/scar_practice.json")
                .get("text").getAsString();
        for (String required : new String[]{"Somnolent Seat", "Chamber of Will", "Mind Spike", "Arbor", "sky cracks",
                "each layer's offering", "Iron Braziers", "Nothing burns until its layer closes",
                "Vivianite Scalpel", "off hand", "main hand", "crack", "hold use until the cut opens",
                "25 mL", "5 mL", "Finished layers stay cut", "teaches the scar", "Deep Inscription"}) {
            assertTrue(practice.contains(required), "Scar page must teach " + required);
        }
        assertTrue(practice.indexOf("Mind Spike") < practice.indexOf("offering")
                        && practice.indexOf("offering") < practice.indexOf("Vivianite Scalpel")
                        && practice.indexOf("Vivianite Scalpel") < practice.indexOf("Effigy"),
                "Scar page must teach the Spike, then the offerings, then the cut, before the Effigy");

        String carving = read("data/hemomancy/books/libersanguinium/the_hematic_order/pages/scar_carving.json")
                .get("text").getAsString();
        for (String required : new String[]{"Chamber of Will", "Mind Spike", "Arbor", "Braziers",
                "Vivianite Scalpel", "crack", "25 mL", "5 mL", "Deep Inscription"}) {
            assertTrue(carving.contains(required), "Carving page must teach " + required);
        }
        assertFalse(carving.contains("Station") || carving.contains("blank"), "Carving page names a retired step");
    }

    private static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(Path.of("src/main/resources").resolve(path))).getAsJsonObject();
    }
}
