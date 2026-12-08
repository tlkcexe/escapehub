
package gr.ihu.ict.escapehub.external.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.external.wikidata.WikidataClient;
import org.springframework.stereotype.Service;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;

import java.util.concurrent.Callable;

@Service
public class WikidataApiService {

    private static final String SOURCE = "WIKIDATA";

    private final WikidataClient wikidataClient;
    private final ExternalApiExecutor externalApiExecutor;
    private final ObjectMapper objectMapper;

    public WikidataApiService(
            WikidataClient wikidataClient,
            ExternalApiExecutor externalApiExecutor,
            ObjectMapper objectMapper
    ) {
        this.wikidataClient = wikidataClient;
        this.externalApiExecutor = externalApiExecutor;
        this.objectMapper = objectMapper.copy();
    }

    public JsonNode searchEntities(
            Long puzzleId,
            String query,
            String language
    ) {
        String sourceReference =
                "searchEntities|" + language + "|" + query;

        return execute(
                () -> wikidataClient.searchEntities(query, language),
                puzzleId,
                sourceReference
        );
    }

    public JsonNode getEntity(
            Long puzzleId,
            String entityId
    ) {
        String sourceReference = "getEntity|" + entityId;

        return execute(
                () -> wikidataClient.getEntity(entityId),
                puzzleId,
                sourceReference
        );
    }

    public JsonNode getClaims(
            Long puzzleId,
            String entityId,
            String propertyId
    ) {
        String sourceReference =
                "getClaims|" + entityId + "|" + propertyId;

        return execute(
                () -> wikidataClient.getClaims(entityId, propertyId),
                puzzleId,
                sourceReference
        );
    }

    private JsonNode execute(
            Callable<JsonNode> apiCall,
            Long puzzleId,
            String sourceReference
    ) {
        String response = externalApiExecutor.executeWithFallback(
                () -> objectMapper.writeValueAsString(apiCall.call()),
                puzzleId,
                SOURCE,
                sourceReference
        );

        try {
            return objectMapper.readTree(response);
        } catch (JsonProcessingException exception) {
            throw new ExternalApiUnavailableException(
                    "Unable to read Wikidata response",
                    exception
            );
        }
    }

    public JsonNode getEntityForPuzzle(
            Puzzle puzzle,
            String entityId
    ) {
        if (puzzle == null || puzzle.getId() == null) {
            throw new IllegalArgumentException(
                    "A persisted puzzle is required"
            );
        }

        String sourceReference = "getEntity|" + entityId;

        String response = externalApiExecutor.executeForPuzzle(
                () -> objectMapper.writeValueAsString(
                        wikidataClient.getEntity(entityId)
                ),
                puzzle,
                SOURCE,
                sourceReference
        );

        try {
            return objectMapper.readTree(response);
        } catch (JsonProcessingException exception) {
            throw new ExternalApiUnavailableException(
                    "Unable to read Wikidata snapshot response",
                    exception
            );
        }
    }
}
