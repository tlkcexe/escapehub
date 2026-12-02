
package gr.ihu.ict.escapehub.mission.data;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissionLoaderTest {

    @Test
    void loadsVillaDiodatiMission() throws IOException {
        MissionLoader loader = new MissionLoader();

        JsonNode mission = loader.loadMission("villa-diodati.json");

        assertEquals("villa-diodati", mission.path("id").asText());
        assertEquals(3, mission.path("routes").size());
        assertTrue(mission.path("finalStage").isObject());
    }

    @Test
    void rejectsMissingMissionFile() {
        MissionLoader loader = new MissionLoader();

        IOException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        IOException.class,
                        () -> loader.loadMission("missing-mission.json")
                );

        assertTrue(exception.getMessage().contains("Mission file not found"));
    }

    @Test
    void rejectsMissionWithEmptyStages() {
        MissionLoader loader = new MissionLoader();

        IOException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        IOException.class,
                        () -> loader.loadMission("invalid-mission.json")
                );

        assertTrue(exception.getMessage().contains("Invalid route structure"));
    }

    @Test
    void rejectsUnknownRequiredRoute() {
        MissionLoader loader = new MissionLoader();

        IOException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        IOException.class,
                        () -> loader.loadMission("invalid-required-route.json")
                );

        assertTrue(exception.getMessage()
                .contains("Required route not found: unknown-route"));
    }

}
