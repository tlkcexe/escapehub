package gr.ihu.ict.escapehub.external.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.external.openlibrary.OpenLibraryClient;
import gr.ihu.ict.escapehub.external.wikidata.WikidataPerson;
import gr.ihu.ict.escapehub.external.wikidata.WikidataResponseMapper;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;

@Service
public class CrossSourceCorrelationService {

    private static final String OPEN_LIBRARY = "OPEN_LIBRARY";
    private static final int SEARCH_LIMIT = 5;

    private final WikidataApiService wikidataApiService;
    private final WikidataResponseMapper wikidataMapper;
    private final OpenLibraryClient openLibraryClient;
    private final ExternalApiExecutor externalApiExecutor;
    private final DataSnapshotService dataSnapshotService;
    private final ObjectMapper objectMapper;

    public CrossSourceCorrelationService(
            WikidataApiService wikidataApiService,
            WikidataResponseMapper wikidataMapper,
            OpenLibraryClient openLibraryClient,
            ExternalApiExecutor externalApiExecutor,
            DataSnapshotService dataSnapshotService,
            ObjectMapper objectMapper
    ) {
        this.wikidataApiService = wikidataApiService;
        this.wikidataMapper = wikidataMapper;
        this.openLibraryClient = openLibraryClient;
        this.externalApiExecutor = externalApiExecutor;
        this.dataSnapshotService = dataSnapshotService;
        this.objectMapper = objectMapper.copy();
    }

    public JsonNode searchRelatedAuthors(
            Puzzle puzzle,
            String wikidataEntityId
    ) {
        validatePuzzle(puzzle);

        JsonNode wikidataResponse =
                wikidataApiService.getEntityForPuzzle(
                        puzzle, wikidataEntityId
                );

        WikidataPerson person = wikidataMapper
                .mapPerson(wikidataResponse, wikidataEntityId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Wikidata person not found: " + wikidataEntityId
                ));

        String personName = person.name();

        if (personName == null || personName.isBlank()) {
            throw new IllegalStateException(
                    "Wikidata person has no English name"
            );
        }

        String sourceReference =
                "searchAuthors|" + personName + "|" + SEARCH_LIMIT;

        String response = externalApiExecutor.executeWithFallback(
                () -> objectMapper.writeValueAsString(
                        openLibraryClient.searchAuthors(
                                personName, SEARCH_LIMIT
                        )
                ),
                puzzle.getId(),
                OPEN_LIBRARY,
                sourceReference
        );

        try {
            return objectMapper.readTree(response);
        } catch (JsonProcessingException ex) {
            throw new ExternalApiUnavailableException(
                    "Unable to read Open Library response", ex
            );
        }
    }

    public boolean validateRelatedAuthor(
            Puzzle puzzle,
            JsonNode openLibraryResponse,
            String submittedAuthorId
    ) {
        validatePuzzle(puzzle);

        if (submittedAuthorId == null || submittedAuthorId.isBlank()) {
            return false;
        }

        Map<String, Object> configuration = puzzle.getConfiguration();

        if (configuration == null) {
            throw new IllegalStateException(
                    "Missing puzzle configuration"
            );
        }

        Object expectedValue =
                configuration.get("expectedOpenLibraryAuthorId");

        if (!(expectedValue instanceof String expectedAuthorId)
                || expectedAuthorId.isBlank()) {
            throw new IllegalStateException(
                    "Missing expected Open Library author ID"
            );
        }

        if (openLibraryResponse == null
                || !openLibraryResponse.path("docs").isArray()) {
            return false;
        }

        boolean authorExistsInSnapshot = false;

        for (JsonNode author : openLibraryResponse.path("docs")) {
            String authorId = author.path("key").asText("");

            if (expectedAuthorId.equals(authorId)) {
                authorExistsInSnapshot = true;
                break;
            }
        }

        return authorExistsInSnapshot
                && expectedAuthorId.equals(submittedAuthorId);
    }

    public boolean validateRelatedAuthorFromSnapshot(
            Puzzle puzzle,
            Long openLibrarySnapshotId,
            String submittedAuthorId
    ) {
        validatePuzzle(puzzle);

        if (openLibrarySnapshotId == null
                || openLibrarySnapshotId <= 0) {
            throw new IllegalArgumentException(
                    "Valid Open Library snapshot ID is required"
            );
        }

        var snapshot = dataSnapshotService
                .getSnapshotById(openLibrarySnapshotId);

        Map<String, Object> configuration = puzzle.getConfiguration();

        if (configuration == null) {
            throw new IllegalStateException(
                    "Missing puzzle configuration"
            );
        }

        Object referenceValue =
                configuration.get("openLibrarySourceReference");

        if (!(referenceValue instanceof String expectedReference)
                || expectedReference.isBlank()) {
            throw new IllegalStateException(
                    "Missing Open Library source reference"
            );
        }

        if (!Objects.equals(puzzle.getId(), snapshot.getPuzzleId())
                || !OPEN_LIBRARY.equals(snapshot.getSource())
                || !expectedReference.equals(snapshot.getSourceReference())) {
            throw new IllegalArgumentException(
                    "Snapshot does not match the puzzle, source or reference"
            );
        }

        try {
            JsonNode snapshotResponse =
                    objectMapper.readTree(snapshot.getPayload());

            return validateRelatedAuthor(
                    puzzle,
                    snapshotResponse,
                    submittedAuthorId
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Invalid Open Library snapshot JSON", ex
            );
        }
    }


    public boolean validateRelatedAuthorForPuzzle(
            Puzzle puzzle,
            String submittedAuthorId
    ) {
        validatePuzzle(puzzle);

        Map<String, Object> configuration = puzzle.getConfiguration();

        if (configuration == null) {
            throw new IllegalStateException(
                    "Missing puzzle configuration"
            );
        }

        Object snapshotValue =
                configuration.get("openLibrarySnapshotId");

        if (!(snapshotValue instanceof Number number)) {
            throw new IllegalStateException(
                    "Missing Open Library snapshot ID"
            );
        }

        double numericValue = number.doubleValue();
        long snapshotId = number.longValue();

        if (snapshotId <= 0
                || !Double.isFinite(numericValue)
                || numericValue != snapshotId) {
            throw new IllegalStateException(
                    "Invalid Open Library snapshot ID"
            );
        }

        return validateRelatedAuthorFromSnapshot(
                puzzle,
                snapshotId,
                submittedAuthorId
        );
    }


    private void validatePuzzle(Puzzle puzzle) {
        if (puzzle == null || puzzle.getId() == null) {
            throw new IllegalArgumentException(
                    "A persisted puzzle is required"
            );
        }
    }
}
