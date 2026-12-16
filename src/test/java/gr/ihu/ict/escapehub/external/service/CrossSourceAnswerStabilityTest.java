
package gr.ihu.ict.escapehub.external.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.external.domain.DataSnapshot;
import gr.ihu.ict.escapehub.external.openlibrary.OpenLibraryClient;
import gr.ihu.ict.escapehub.external.wikidata.WikidataResponseMapper;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import gr.ihu.ict.escapehub.external.wikidata.WikidataPerson;
import static org.mockito.ArgumentMatchers.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CrossSourceAnswerStabilityTest {

    private static final String AUTHOR_ID = "OL25342A";
    private static final String SOURCE_REFERENCE =
            "searchAuthors|Mary Shelley|5";

    private DataSnapshotService snapshotService;
    private OpenLibraryClient openLibraryClient;
    private CrossSourceCorrelationService service;
    private Puzzle puzzle;

    @BeforeEach
    void setUp() {
        snapshotService = mock(DataSnapshotService.class);
        openLibraryClient = mock(OpenLibraryClient.class);

        service = new CrossSourceCorrelationService(
                mock(WikidataApiService.class),
                new WikidataResponseMapper(),
                openLibraryClient,
                mock(ExternalApiExecutor.class),
                snapshotService,
                new ObjectMapper()
        );

        puzzle = mock(Puzzle.class);

        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getConfiguration()).thenReturn(
                Map.of(
                        "expectedOpenLibraryAuthorId", AUTHOR_ID,
                        "openLibrarySnapshotId", 10L,
                        "openLibrarySourceReference", SOURCE_REFERENCE
                )
        );
    }

    @Test
    void shouldKeepAnswerStableWhenExternalResponseChanges()
            throws Exception {

        DataSnapshot snapshot = createSnapshot("""
                {
                  "docs": [
                    {"key": "OL25342A", "name": "Mary Shelley"}
                  ]
                }
                """);

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        // First external response contains the correct author.
        JsonNode originalResponse = new ObjectMapper().readTree("""
                {
                  "docs": [
                    {"key": "OL25342A", "name": "Mary Shelley"}
                  ]
                }
                """);

        // Later, the external API returns different data.
        JsonNode changedResponse = new ObjectMapper().readTree("""
                {
                  "docs": [
                    {"key": "OL99999A", "name": "Different Author"}
                  ]
                }
                """);

        assertNotEquals(originalResponse, changedResponse);

        // Validation must use the pinned snapshot,
        // not either live API response.
        boolean firstResult =
                service.validateRelatedAuthorForPuzzle(
                        puzzle, AUTHOR_ID
                );

        boolean secondResult =
                service.validateRelatedAuthorForPuzzle(
                        puzzle, AUTHOR_ID
                );

        assertTrue(firstResult);
        assertTrue(secondResult);

        verify(snapshotService, times(2))
                .getSnapshotById(10L);

        verifyNoInteractions(openLibraryClient);
    }

    @Test
    void shouldRejectIncorrectAnswerDespiteSnapshot() {
        DataSnapshot snapshot = createSnapshot("""
                {
                  "docs": [
                    {"key": "OL25342A", "name": "Mary Shelley"}
                  ]
                }
                """);

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        assertFalse(
                service.validateRelatedAuthorForPuzzle(
                        puzzle, "OL99999A"
                )
        );

        verifyNoInteractions(openLibraryClient);
    }

    @Test
    void shouldRejectSnapshotWithDifferentSourceReference() {
        DataSnapshot snapshot = createSnapshot("""
                {
                  "docs": [
                    {"key": "OL25342A", "name": "Mary Shelley"}
                  ]
                }
                """);

        when(snapshot.getSourceReference())
                .thenReturn("searchAuthors|Different Author|5");

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validateRelatedAuthorForPuzzle(
                        puzzle, AUTHOR_ID
                )
        );
    }

    private DataSnapshot createSnapshot(String payload) {
        DataSnapshot snapshot = mock(DataSnapshot.class);

        when(snapshot.getPuzzleId()).thenReturn(1L);
        when(snapshot.getSource()).thenReturn("OPEN_LIBRARY");
        when(snapshot.getSourceReference())
                .thenReturn(SOURCE_REFERENCE);
        when(snapshot.getPayload()).thenReturn(payload);

        return snapshot;
    }

    @Test
    void shouldKeepAnswerStableAcrossDifferentSearchResponses()
            throws Exception {

        ObjectMapper mapper = new ObjectMapper();

        WikidataApiService wikidataService =
                mock(WikidataApiService.class);

        ExternalApiExecutor executor =
                mock(ExternalApiExecutor.class);

        CrossSourceCorrelationService correlationService =
                new CrossSourceCorrelationService(
                        wikidataService,
                        new WikidataResponseMapper(),
                        openLibraryClient,
                        executor,
                        snapshotService,
                        mapper
                );

        // The pinned snapshot contains the correct answer.
        DataSnapshot snapshot = createSnapshot("""
            {
              "docs": [
                {"key": "OL25342A", "name": "Mary Shelley"}
              ]
            }
            """);

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        // Wikidata identifies Mary Shelley.
        when(wikidataService.getEntityForPuzzle(
                puzzle, "Q47152"
        )).thenReturn(mapper.readTree("""
            {
              "entities": {
                "Q47152": {
                  "id": "Q47152",
                  "labels": {
                    "en": {"value": "Mary Shelley"}
                  }
                }
              }
            }
            """));

        // Simulate two different Open Library search responses.
        when(executor.executeWithFallback(
                any(),
                eq(1L),
                eq("OPEN_LIBRARY"),
                eq(SOURCE_REFERENCE)
        )).thenReturn(
                """
                {
                  "docs": [
                    {"key": "OL25342A", "name": "Mary Shelley"}
                  ]
                }
                """,
                """
                {
                  "docs": [
                    {"key": "OL99999A", "name": "Different Author"}
                  ]
                }
                """
        );

        JsonNode firstResponse =
                correlationService.searchRelatedAuthors(
                        puzzle, "Q47152"
                );

        boolean firstValidation =
                correlationService.validateRelatedAuthorForPuzzle(
                        puzzle, AUTHOR_ID
                );

        JsonNode secondResponse =
                correlationService.searchRelatedAuthors(
                        puzzle, "Q47152"
                );

        boolean secondValidation =
                correlationService.validateRelatedAuthorForPuzzle(
                        puzzle, AUTHOR_ID
                );

        // The search responses are different.
        assertNotEquals(firstResponse, secondResponse);

        // But the correct answer remains valid.
        assertTrue(firstValidation);
        assertTrue(secondValidation);

        // Validation repeatedly reads the pinned snapshot.
        verify(snapshotService, times(2))
                .getSnapshotById(10L);

        // No real external HTTP calls were made.
        verifyNoInteractions(openLibraryClient);
    }

}
