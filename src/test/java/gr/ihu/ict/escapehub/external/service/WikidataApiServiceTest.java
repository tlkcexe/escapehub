
package gr.ihu.ict.escapehub.external.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.external.wikidata.WikidataClient;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import gr.ihu.ict.escapehub.external.domain.DataSnapshot;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WikidataApiServiceTest {

    @Test
    void shouldUsePinnedSnapshotForPuzzle()  {
        WikidataClient wikidataClient = mock(WikidataClient.class);
        ExternalApiExecutor executor = mock(ExternalApiExecutor.class);

        WikidataApiService service = new WikidataApiService(
                wikidataClient,
                executor,
                new ObjectMapper()
        );

        Puzzle puzzle = mock(Puzzle.class);
        when(puzzle.getId()).thenReturn(1L);

        String snapshotJson = """
                {
                  "entities": {
                    "Q47152": {
                      "id": "Q47152"
                    }
                  }
                }
                """;

        when(executor.executeForPuzzle(
                any(),
                eq(puzzle),
                eq("WIKIDATA"),
                eq("getEntity|Q47152")
        )).thenReturn(snapshotJson);

        JsonNode result = service.getEntityForPuzzle(puzzle, "Q47152");

        assertEquals(
                "Q47152",
                result.path("entities")
                        .path("Q47152")
                        .path("id")
                        .asText()
        );

        verify(executor).executeForPuzzle(
                any(),
                eq(puzzle),
                eq("WIKIDATA"),
                eq("getEntity|Q47152")
        );

        verifyNoInteractions(wikidataClient);
    }

    @Test
    void shouldUseSnapshotWhenWikidataApiFails() {
        WikidataClient client = mock(WikidataClient.class);
        DataSnapshotService snapshotService = mock(DataSnapshotService.class);
        DataSnapshot snapshot = mock(DataSnapshot.class);

        when(client.getEntity("Q47152"))
                .thenThrow(new RuntimeException("Simulated API failure"));

        when(snapshot.getPayload())
                .thenReturn("{\"entities\":{\"Q47152\":{\"id\":\"Q47152\"}}}");

        when(snapshotService.getLatestSnapshot(
                1L, "WIKIDATA", "getEntity|Q47152"
        )).thenReturn(snapshot);

        ExternalApiExecutor executor = new ExternalApiExecutor(
                snapshotService,
                new ObjectMapper(),
                ExternalApiMode.LIVE
        );

        WikidataApiService service = new WikidataApiService(
                client,
                executor,
                new ObjectMapper()
        );

        JsonNode result = service.getEntity(1L, "Q47152");

        assertEquals(
                "Q47152",
                result.path("entities")
                        .path("Q47152")
                        .path("id")
                        .asText()
        );

        verify(client, times(3)).getEntity("Q47152");

        verify(snapshotService).getLatestSnapshot(
                1L, "WIKIDATA", "getEntity|Q47152"
        );

        verify(snapshotService, never())
                .saveSnapshot(any(), any(), any(), any());
    }

    @Test
    void shouldFailWhenWikidataAndSnapshotAreUnavailable() {
        WikidataClient client = mock(WikidataClient.class);
        DataSnapshotService snapshotService = mock(DataSnapshotService.class);

        when(client.getEntity("Q47152"))
                .thenThrow(new RuntimeException("Simulated API failure"));

        when(snapshotService.getLatestSnapshot(
                1L, "WIKIDATA", "getEntity|Q47152"
        )).thenThrow(new IllegalStateException("Snapshot not found"));

        ExternalApiExecutor executor = new ExternalApiExecutor(
                snapshotService,
                new ObjectMapper(),
                ExternalApiMode.LIVE
        );

        WikidataApiService service = new WikidataApiService(
                client,
                executor,
                new ObjectMapper()
        );

        assertThrows(
                ExternalApiUnavailableException.class,
                () -> service.getEntity(1L, "Q47152")
        );

        verify(client, times(3)).getEntity("Q47152");

        verify(snapshotService).getLatestSnapshot(
                1L, "WIKIDATA", "getEntity|Q47152"
        );
    }

    @Test
    void shouldNotCallWikidataInSnapshotMode() {
        WikidataClient client = mock(WikidataClient.class);
        DataSnapshotService snapshotService = mock(DataSnapshotService.class);
        DataSnapshot snapshot = mock(DataSnapshot.class);

        when(snapshot.getPayload())
                .thenReturn("{\"entities\":{\"Q47152\":{\"id\":\"Q47152\"}}}");

        when(snapshotService.getLatestSnapshot(
                1L, "WIKIDATA", "getEntity|Q47152"
        )).thenReturn(snapshot);

        ExternalApiExecutor executor = new ExternalApiExecutor(
                snapshotService,
                new ObjectMapper(),
                ExternalApiMode.SNAPSHOT
        );

        WikidataApiService service = new WikidataApiService(
                client,
                executor,
                new ObjectMapper()
        );

        JsonNode result = service.getEntity(1L, "Q47152");

        assertEquals(
                "Q47152",
                result.path("entities")
                        .path("Q47152")
                        .path("id")
                        .asText()
        );

        verifyNoInteractions(client);
    }

}
