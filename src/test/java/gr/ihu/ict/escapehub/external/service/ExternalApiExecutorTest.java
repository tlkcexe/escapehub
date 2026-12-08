
package gr.ihu.ict.escapehub.external.service;

import gr.ihu.ict.escapehub.external.domain.DataSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExternalApiExecutorTest {

    private DataSnapshotService dataSnapshotService;
    private ExternalApiExecutor executor;

    @BeforeEach
    void setUp() {
        dataSnapshotService = mock(DataSnapshotService.class);
        executor = new ExternalApiExecutor(
                dataSnapshotService,
                new com.fasterxml.jackson.databind.ObjectMapper()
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
}
