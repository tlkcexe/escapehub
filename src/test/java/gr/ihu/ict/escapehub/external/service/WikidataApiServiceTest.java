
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
}
