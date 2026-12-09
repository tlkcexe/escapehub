package gr.ihu.ict.escapehub.external.snapshot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WikidataSnapshotFixtureTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void snapshotFixtureHasValidMetadata() throws Exception {
        JsonNode metadata = loadJson(
                "/fixtures/wikidata/wikidata-entity-Q47152.metadata.json"
        );

        assertEquals("WIKIDATA", metadata.path("source").asText());
        assertEquals(
                "getEntity|Q47152",
                metadata.path("sourceReference").asText()
        );
        assertEquals(
                "wikidata-entity-Q47152.json",
                metadata.path("fixtureFile").asText()
        );

        String capturedAt = metadata.path("capturedAt").asText();
        assertFalse(capturedAt.isBlank());
        assertNotNull(OffsetDateTime.parse(capturedAt));
    }

    @Test
    void snapshotFixtureContainsExpectedEntity() throws Exception {
        JsonNode snapshot = loadJson(
                "/fixtures/wikidata/wikidata-entity-Q47152.json"
        );

        JsonNode entity = snapshot.path("entities").path("Q47152");

        assertFalse(entity.isMissingNode());
        assertEquals("Q47152", entity.path("id").asText());
        assertTrue(entity.path("labels").isObject());
    }

    private JsonNode loadJson(String resourcePath) throws Exception {
        try (InputStream input = getClass().getResourceAsStream(resourcePath)) {
            assertNotNull(input, "Resource not found: " + resourcePath);
            return objectMapper.readTree(input);
        }
    }
}
