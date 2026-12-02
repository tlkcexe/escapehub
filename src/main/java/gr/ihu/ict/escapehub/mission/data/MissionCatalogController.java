package gr.ihu.ict.escapehub.mission.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import java.io.InputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/missions")
public class MissionCatalogController {
    private final ObjectMapper objectMapper = new ObjectMapper();
    // Προσθέτουμε εδώ τα αρχεία JSON των διαθέσιμων αποστολών.
    private static final List<String> MISSION_FILES = List.of(
            "villa-diodati.json"
    );

    @GetMapping
    public List<Map<String, Object>> getMissions() {
        List<Map<String, Object>> missions = new ArrayList<>();

        try {
            for (String fileName : MISSION_FILES) {
                ClassPathResource resource =
                        new ClassPathResource("missions/" + fileName);

                try (InputStream input = resource.getInputStream()) {
                    JsonNode mission = objectMapper.readTree(input);

                    List<String> sources = new ArrayList<>();

                    for (JsonNode source : mission.path("sources")) {
                        sources.add(source.path("name").asText());
                    }


                missions.add(Map.of(
                        "id", mission.path("id").asText(),
                        "title", mission.path("title").asText(),
                        "description", mission.path("description").asText(),
                        "routeCount", mission.path("routes").size(),
                        "sources", sources
                ));
                }
            }

            return missions;

        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Δεν ήταν δυνατή η φόρτωση των αποστολών.",
                    exception
            );
        }
    }
}
