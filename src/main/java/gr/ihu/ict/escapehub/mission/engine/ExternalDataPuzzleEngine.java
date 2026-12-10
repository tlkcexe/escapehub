package gr.ihu.ict.escapehub.mission.engine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import gr.ihu.ict.escapehub.external.service.ExternalApiExecutor;
import gr.ihu.ict.escapehub.external.service.ExternalApiUnavailableException;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import org.springframework.stereotype.Component;

@Component
public class ExternalDataPuzzleEngine {

    private final ExternalApiExecutor externalApiExecutor;
    private final ObjectMapper objectMapper;

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public ExternalDataPuzzleEngine(
            ExternalApiExecutor externalApiExecutor,
            ObjectMapper objectMapper
    ) {
        this.externalApiExecutor = externalApiExecutor;
        this.objectMapper = objectMapper;
    }

    public boolean validateAnswer(
            Puzzle puzzle,
            String entityId,
            String answer
    ) {
        if (answer == null || answer.isBlank()) {
            return false;
        }

        if (entityId == null || entityId.isBlank()) {
            throw new IllegalArgumentException(
                    "Wikidata entity ID is required"
            );
        }

        String payload = externalApiExecutor.executeForValidation(
                puzzle,
                "WIKIDATA",
                "getEntity|" + entityId
        );

        try {
            JsonNode root = objectMapper.readTree(payload);

            JsonNode entity = root.path("entities")
                    .path(entityId);

            String expectedAnswer = entity
                    .path("labels")
                    .path("en")
                    .path("value")
                    .asText("");

            if (expectedAnswer.isBlank()) {
                throw new IllegalStateException(
                        "Snapshot does not contain a valid answer"
                );
            }

            return expectedAnswer.trim()
                    .equalsIgnoreCase(answer.trim());

        } catch (JsonProcessingException exception) {
            throw new ExternalApiUnavailableException(
                    "Unable to read puzzle snapshot",
                    exception
            );
        }
    }
}
