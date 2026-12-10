
package gr.ihu.ict.escapehub.external.service;

import gr.ihu.ict.escapehub.external.domain.DataSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicInteger;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.concurrent.Callable;

class ExternalApiExecutorTest {

    private DataSnapshotService dataSnapshotService;
    private ExternalApiExecutor executor;

    @BeforeEach
    void setUp() {
        dataSnapshotService = mock(DataSnapshotService.class);
        executor = new ExternalApiExecutor(
                dataSnapshotService,
                new com.fasterxml.jackson.databind.ObjectMapper(),
                ExternalApiMode.LIVE
        );
    }


    @Test
    void shouldReturnApiResponseWhenFirstAttemptSucceeds() {
        String response = executor.executeWithFallback(
                () -> "{\"result\":\"success\"}",
                1L,
                "WIKIDATA",
                "Q123"
        );

        assertEquals("{\"result\":\"success\"}", response);

        verify(dataSnapshotService, times(1))
                .saveSnapshot(1L, "WIKIDATA", "Q123", response);
    }

    @Test
    void shouldRetryWhenApiCallFails() {
        AtomicInteger attempts = new AtomicInteger();

        String response = executor.executeWithFallback(
                () -> {
                    if (attempts.incrementAndGet() < 3) {
                        throw new RuntimeException("API unavailable");
                    }
                    return "{\"result\":\"success\"}";
                },
                1L,
                "WIKIDATA",
                "Q123"
        );

        assertEquals("{\"result\":\"success\"}", response);
        assertEquals(3, attempts.get());

        verify(dataSnapshotService, times(1))
                .saveSnapshot(1L, "WIKIDATA", "Q123", response);
    }

    @Test
    void shouldReturnSnapshotAfterAllRetriesFail() {
        DataSnapshot snapshot = mock(DataSnapshot.class);
        when(snapshot.getPayload()).thenReturn("{\"result\":\"snapshot\"}");

        when(dataSnapshotService.getLatestSnapshot(1L, "WIKIDATA", "Q123"))
                .thenReturn(snapshot);

        String response = executor.executeWithFallback(
                () -> {
                    throw new RuntimeException("API unavailable");
                },
                1L,
                "WIKIDATA",
                "Q123"
        );

        assertEquals("{\"result\":\"snapshot\"}", response);

        verify(dataSnapshotService, times(1))
                .getLatestSnapshot(1L, "WIKIDATA", "Q123");

        verify(dataSnapshotService, never())
                .saveSnapshot(any(), any(), any(), any());
    }

    @Test
    void shouldThrowExceptionWhenApiAndSnapshotFail() {
        when(dataSnapshotService.getLatestSnapshot(1L, "WIKIDATA", "Q123"))
                .thenThrow(new IllegalStateException("Snapshot not found"));

        assertThrows(
                ExternalApiUnavailableException.class,
                () -> executor.executeWithFallback(
                        () -> {
                            throw new RuntimeException("API unavailable");
                        },
                        1L,
                        "WIKIDATA",
                        "Q123"
                )
        );
    }

    @Test
    void shouldReturnSnapshotWhenApiReturnsInvalidJson() {
        DataSnapshot snapshot = mock(DataSnapshot.class);
        when(snapshot.getPayload()).thenReturn("{\"result\":\"snapshot\"}");

        when(dataSnapshotService.getLatestSnapshot(1L, "WIKIDATA", "Q123"))
                .thenReturn(snapshot);

        AtomicInteger attempts = new AtomicInteger();

        String response = executor.executeWithFallback(
                () -> {
                    attempts.incrementAndGet();
                    return "This is not valid JSON";
                },
                1L,
                "WIKIDATA",
                "Q123"
        );

        assertEquals("{\"result\":\"snapshot\"}", response);
        assertEquals(3, attempts.get());

        verify(dataSnapshotService, times(1))
                .getLatestSnapshot(1L, "WIKIDATA", "Q123");
    }

    @Test
    void shouldUseSnapshotWithoutCallingExternalApi() {
        String savedResponse = "{\"result\":\"saved\"}";

        DataSnapshot snapshot = mock(DataSnapshot.class);

        when(snapshot.getPayload()).thenReturn(savedResponse);

        when(dataSnapshotService.getLatestSnapshot(
                1L, "WIKIDATA", "Q123"
        )).thenReturn(snapshot);

        ExternalApiExecutor snapshotExecutor = new ExternalApiExecutor(
                dataSnapshotService,
                new ObjectMapper(),
                ExternalApiMode.SNAPSHOT
        );

        AtomicInteger apiCalls = new AtomicInteger(0);

        String result = snapshotExecutor.executeWithFallback(
                () -> {
                    apiCalls.incrementAndGet();
                    return "{\"result\":\"live\"}";
                },
                1L,
                "WIKIDATA",
                "Q123"
        );

        assertEquals(savedResponse, result);
        assertEquals(0, apiCalls.get());

        verify(dataSnapshotService, never())
                .saveSnapshot(any(), any(), any(), any());

        verify(dataSnapshotService, times(1))
                .getLatestSnapshot(1L, "WIKIDATA", "Q123");

    }

    @Test
    void shouldFailWhenSnapshotIsMissingWithoutCallingApi() {
        when(dataSnapshotService.getLatestSnapshot(
                1L, "WIKIDATA", "Q999"
        )).thenThrow(new IllegalStateException("No snapshot found"));

        ExternalApiExecutor snapshotExecutor = new ExternalApiExecutor(
                dataSnapshotService,
                new ObjectMapper(),
                ExternalApiMode.SNAPSHOT
        );

        AtomicInteger apiCalls = new AtomicInteger(0);

        assertThrows(IllegalStateException.class, () ->
                snapshotExecutor.executeWithFallback(
                        () -> {
                            apiCalls.incrementAndGet();
                            return "{\"result\":\"live\"}";
                        },
                        1L,
                        "WIKIDATA",
                        "Q999"
                )
        );

        assertEquals(0, apiCalls.get());

        verify(dataSnapshotService, never())
                .saveSnapshot(any(), any(), any(), any());
    }

    @Test
    void shouldReturnPinnedSnapshotEvenWhenNewerExists() {
        DataSnapshot originalSnapshot = mock(DataSnapshot.class);

        when(originalSnapshot.getPuzzleId()).thenReturn(1L);
        when(originalSnapshot.getSource()).thenReturn("WIKIDATA");
        when(originalSnapshot.getSourceReference())
                .thenReturn("getEntity|Q47152");
        when(originalSnapshot.getPayload())
                .thenReturn("{\"answer\":\"1816\"}");

        when(dataSnapshotService.getSnapshotById(10L))
                .thenReturn(originalSnapshot);

        ExternalApiExecutor snapshotExecutor = new ExternalApiExecutor(
                dataSnapshotService,
                new ObjectMapper(),
                ExternalApiMode.SNAPSHOT
        );

        String result = snapshotExecutor.executeWithPinnedSnapshot(
                10L,
                1L,
                "WIKIDATA",
                "getEntity|Q47152"
        );

        assertEquals("{\"answer\":\"1816\"}", result);

        verify(dataSnapshotService).getSnapshotById(10L);
        verify(dataSnapshotService, never())
                .getLatestSnapshot(any(), any(), any());
    }

    @Test
    void shouldRejectPinnedSnapshotFromDifferentPuzzle() {
        DataSnapshot snapshot = mock(DataSnapshot.class);

        when(snapshot.getPuzzleId()).thenReturn(99L);

        when(dataSnapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        ExternalApiExecutor snapshotExecutor = new ExternalApiExecutor(
                dataSnapshotService,
                new ObjectMapper(),
                ExternalApiMode.SNAPSHOT
        );

        assertThrows(IllegalArgumentException.class, () ->
                snapshotExecutor.executeWithPinnedSnapshot(
                        10L,
                        1L,
                        "WIKIDATA",
                        "getEntity|Q47152"
                )
        );
    }

    @Test
    void shouldUsePinnedSnapshotForValidation() {
        DataSnapshot snapshot = mock(DataSnapshot.class);
        Puzzle puzzle = mock(Puzzle.class);

        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getSnapshotId()).thenReturn(10L);

        when(snapshot.getPuzzleId()).thenReturn(1L);
        when(snapshot.getSource()).thenReturn("WIKIDATA");
        when(snapshot.getSourceReference())
                .thenReturn("getEntity|Q47152");
        when(snapshot.getPayload())
                .thenReturn("{\"answer\":\"1816\"}");

        when(dataSnapshotService.getSnapshotById(10L))
                .thenReturn(snapshot);

        ExternalApiExecutor snapshotExecutor = new ExternalApiExecutor(
                dataSnapshotService,
                new ObjectMapper(),
                ExternalApiMode.SNAPSHOT
        );

        String result = snapshotExecutor.executeForValidation(
                puzzle,
                "WIKIDATA",
                "getEntity|Q47152"
        );

        assertEquals("{\"answer\":\"1816\"}", result);
        verify(dataSnapshotService).getSnapshotById(10L);
        verify(dataSnapshotService, never())
                .getLatestSnapshot(any(), any(), any());
    }


    @Test
    void shouldRejectValidationWithoutPinnedSnapshot() {
        Puzzle puzzle = mock(Puzzle.class);

        when(puzzle.getId()).thenReturn(1L);
        when(puzzle.getSnapshotId()).thenReturn(null);

        ExternalApiExecutor snapshotExecutor = new ExternalApiExecutor(
                dataSnapshotService,
                new ObjectMapper(),
                ExternalApiMode.SNAPSHOT
        );

        assertThrows(IllegalStateException.class, () ->
                snapshotExecutor.executeForValidation(
                        puzzle,
                        "WIKIDATA",
                        "getEntity|Q47152"
                )
        );

        verifyNoInteractions(dataSnapshotService);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldRecoverAfterInvalidApiResponse() throws Exception {
        Callable<String> apiCall = mock(Callable.class);

        when(apiCall.call()).thenReturn(
                "invalid JSON",
                "{\"result\":\"recovered\"}"
        );

        String response = executor.executeWithFallback(
                apiCall,
                1L,
                "WIKIDATA",
                "Q123"
        );

        assertEquals("{\"result\":\"recovered\"}", response);

        verify(apiCall, times(2)).call();

        verify(dataSnapshotService).saveSnapshot(
                1L,
                "WIKIDATA",
                "Q123",
                response
        );

        verify(dataSnapshotService, never())
                .getLatestSnapshot(any(), any(), any());
    }

}
