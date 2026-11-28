package com.vincenthuto.hemomancy.common.event;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;

class SanguineCondenserProjectionSourceTest {

    @Test
    void bareBlocksNoLongerCondenseFormations() throws IOException {
        assertFalse(Files.exists(Path.of("src/main/resources/data/hemomancy/tags/block/sanguine_formation_projectors.json")));
    }
}
