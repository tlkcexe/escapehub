package gr.ihu.ict.escapehub.external.service;

import gr.ihu.ict.escapehub.external.domain.DataSnapshot;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.external.openlibrary.OpenLibraryClient;
import gr.ihu.ict.escapehub.external.wikidata.WikidataResponseMapper;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import org.junit.jupiter.api.Test;

import java.util.Map;


import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CrossSourceCorrelationServiceTest {

    @Test
    void shouldCorrelateWikidataPersonWithOpenLibrarySnapshot()
            throws Exception {

        WikidataApiService wikidataService =
                mock(WikidataApiService.class);

        OpenLibraryClient openLibraryClient =
                mock(OpenLibraryClient.class);

        ExternalApiExecutor executor =
                mock(ExternalApiExecutor.class);

        DataSnapshotService snapshotService =
                mock(DataSnapshotService.class);

        ObjectMapper mapper = new ObjectMapper();

        CrossSourceCorrelationService service =
                new CrossSourceCorrelationService(
                        wikidataService,
                        new WikidataResponseMapper(),
                        openLibraryClient,
                        executor,
                        snapshotService,
                        mapper
                );

        Puzzle puzzle = mock(Puzzle.class);
        when(puzzle.getId()).thenReturn(1L);

        String wikidataJson = """
                {
                  "entities": {
                    "Q47152": {
                      "id": "Q47152",
                      "labels": {
                        "en": {
                          "value": "Mary Shelley"
                        }
                      }
                    }
                  }
                }
                """;

        String openLibrarySnapshot = """
                {
                  "docs": [
                    {
                      "key": "OL25342A",
                      "name": "Mary Shelley"
                    }
                  ]
                }
                """;

        when(wikidataService.getEntityForPuzzle(
                puzzle, "Q47152"
        )).thenReturn(mapper.readTree(wikidataJson));

        when(executor.executeWithFallback(
                any(), eq(1L),
                eq("OPEN_LIBRARY"),
                eq("searchAuthors|Mary Shelley|5")
        )).thenReturn(openLibrarySnapshot);

        JsonNode result =
                service.searchRelatedAuthors(puzzle, "Q47152");

        assertEquals(
                "Mary Shelley",
                result.path("docs").get(0)
                        .path("name").asText()
        );

        verify(executor).executeWithFallback(
                any(), eq(1L),
                eq("OPEN_LIBRARY"),
                eq("searchAuthors|Mary Shelley|5")
        );

        verifyNoInteractions(openLibraryClient);
    }

    @Test
    void shouldAcceptCorrectAuthorFromSnapshot() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        CrossSourceCorrelationService service =
                new CrossSourceCorrelationService(
                        mock(WikidataApiService.class),
                        new WikidataResponseMapper(),
                        mock(OpenLibraryClient.class),
                        mock(ExternalApiExecutor.class),
                        mock(DataSnapshotService.class),
                        mapper
                );

        Puzzle puzzle = mock(Puzzle.class);

        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getConfiguration()).thenReturn(
                Map.of(
                        "expectedOpenLibraryAuthorId", "OL25342A",
                        "openLibrarySnapshotId", 10L,
                        "openLibrarySourceReference",
                        "searchAuthors|Mary Shelley|5"
                )
        );

        JsonNode snapshot = mapper.readTree("""
                {
                  "docs": [
                    {
                      "key": "OL25342A",
                      "name": "Mary Shelley"
                    },
                    {
                      "key": "OL12345A",
                      "name": "Another Author"
                    }
                  ]
                }
                """);

        boolean result = service.validateRelatedAuthor(
                puzzle,
                snapshot,
                "OL25342A"
        );

        assertTrue(result);
    }

    @Test
    void shouldRejectIncorrectAuthorFromSnapshot() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        CrossSourceCorrelationService service =
                new CrossSourceCorrelationService(
                        mock(WikidataApiService.class),
                        new WikidataResponseMapper(),
                        mock(OpenLibraryClient.class),
                        mock(ExternalApiExecutor.class),
                        mock(DataSnapshotService.class),
                        mapper
                );

        Puzzle puzzle = mock(Puzzle.class);

        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getConfiguration()).thenReturn(
                Map.of(
                        "expectedOpenLibraryAuthorId", "OL25342A"
                )
        );

        JsonNode snapshot = mapper.readTree("""
                {
                  "docs": [
                    {
                      "key": "OL25342A",
                      "name": "Mary Shelley"
                    },
                    {
                      "key": "OL12345A",
                      "name": "Another Author"
                    }
                  ]
                }
                """);

        boolean result = service.validateRelatedAuthor(
                puzzle,
                snapshot,
                "OL12345A"
        );

        assertFalse(result);
    }

    @Test
    void shouldValidateAuthorUsingStoredSnapshot() {
        ObjectMapper mapper = new ObjectMapper();
        DataSnapshotService snapshotService =
                mock(DataSnapshotService.class);

        CrossSourceCorrelationService service =
                new CrossSourceCorrelationService(
                        mock(WikidataApiService.class),
                        new WikidataResponseMapper(),
                        mock(OpenLibraryClient.class),
                        mock(ExternalApiExecutor.class),
                        snapshotService,
                        mapper
                );

        Puzzle puzzle = mock(Puzzle.class);
        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getConfiguration()).thenReturn(
                Map.of(
                        "expectedOpenLibraryAuthorId", "OL25342A",
                        "openLibrarySnapshotId", 10L,
                        "openLibrarySourceReference",
                        "searchAuthors|Mary Shelley|5"
                )
        );

        DataSnapshot snapshot = mock(DataSnapshot.class);
        when(snapshot.getPuzzleId()).thenReturn(1L);
        when(snapshot.getSource()).thenReturn("OPEN_LIBRARY");
        when(snapshot.getSourceReference())
                .thenReturn("searchAuthors|Mary Shelley|5");
        when(snapshot.getPayload()).thenReturn("""
            {
              "docs": [
                {"key": "OL25342A", "name": "Mary Shelley"}
              ]
            }
            """);

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        boolean result = service.validateRelatedAuthorFromSnapshot(
                puzzle, 10L, "OL25342A"
        );

        assertTrue(result);
        verify(snapshotService).getSnapshotById(10L);
    }

    @Test
    void shouldRejectSnapshotBelongingToAnotherPuzzle() {
        ObjectMapper mapper = new ObjectMapper();
        DataSnapshotService snapshotService =
                mock(DataSnapshotService.class);

        CrossSourceCorrelationService service =
                new CrossSourceCorrelationService(
                        mock(WikidataApiService.class),
                        new WikidataResponseMapper(),
                        mock(OpenLibraryClient.class),
                        mock(ExternalApiExecutor.class),
                        snapshotService,
                        mapper
                );

        Puzzle puzzle = mock(Puzzle.class);
        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getConfiguration()).thenReturn(
                Map.of(
                        "openLibrarySourceReference",
                        "searchAuthors|Mary Shelley|5"
                )
        );

        DataSnapshot snapshot = mock(DataSnapshot.class);
        when(snapshot.getPuzzleId()).thenReturn(2L);
        when(snapshot.getSource()).thenReturn("OPEN_LIBRARY");

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validateRelatedAuthorFromSnapshot(
                        puzzle, 10L, "OL25342A"
                )
        );
    }


    @Test
    void shouldRejectSnapshotWithWrongSourceReference() {
        ObjectMapper mapper = new ObjectMapper();
        DataSnapshotService snapshotService =
                mock(DataSnapshotService.class);

        CrossSourceCorrelationService service =
                new CrossSourceCorrelationService(
                        mock(WikidataApiService.class),
                        new WikidataResponseMapper(),
                        mock(OpenLibraryClient.class),
                        mock(ExternalApiExecutor.class),
                        snapshotService,
                        mapper
                );

        Puzzle puzzle = mock(Puzzle.class);

        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getConfiguration()).thenReturn(
                Map.of(
                        "openLibrarySourceReference",
                        "searchAuthors|Mary Shelley|5"
                )
        );

        DataSnapshot snapshot = mock(DataSnapshot.class);

        when(snapshot.getPuzzleId()).thenReturn(1L);
        when(snapshot.getSource()).thenReturn("OPEN_LIBRARY");
        when(snapshot.getSourceReference())
                .thenReturn("searchAuthors|Another Author|5");

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validateRelatedAuthorFromSnapshot(
                        puzzle, 10L, "OL25342A"
                )
        );
    }

    @Test
    void shouldUseSnapshotIdFromPuzzleConfiguration() {
        ObjectMapper mapper = new ObjectMapper();
        DataSnapshotService snapshotService =
                mock(DataSnapshotService.class);

        CrossSourceCorrelationService service =
                new CrossSourceCorrelationService(
                        mock(WikidataApiService.class),
                        new WikidataResponseMapper(),
                        mock(OpenLibraryClient.class),
                        mock(ExternalApiExecutor.class),
                        snapshotService,
                        mapper
                );

        Puzzle puzzle = mock(Puzzle.class);

        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getConfiguration()).thenReturn(
                Map.of(
                        "expectedOpenLibraryAuthorId", "OL25342A",
                        "openLibrarySnapshotId", 10L,
                        "openLibrarySourceReference",
                        "searchAuthors|Mary Shelley|5"
                )
        );

        DataSnapshot snapshot = mock(DataSnapshot.class);
        when(snapshot.getPuzzleId()).thenReturn(1L);
        when(snapshot.getSource()).thenReturn("OPEN_LIBRARY");
        when(snapshot.getSourceReference())
                .thenReturn("searchAuthors|Mary Shelley|5");
        when(snapshot.getPayload()).thenReturn("""
            {
              "docs": [
                {"key": "OL25342A", "name": "Mary Shelley"}
              ]
            }
            """);

        when(snapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        boolean result = service.validateRelatedAuthorForPuzzle(
                puzzle, "OL25342A"
        );

        assertTrue(result);
        verify(snapshotService).getSnapshotById(10L);
    }

}
