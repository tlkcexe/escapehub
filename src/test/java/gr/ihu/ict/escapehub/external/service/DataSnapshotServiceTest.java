package gr.ihu.ict.escapehub.external.service;

import gr.ihu.ict.escapehub.external.data.DataSnapshotRepository;
import gr.ihu.ict.escapehub.external.domain.DataSnapshot;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataSnapshotServiceTest {

    private DataSnapshotRepository repository;
    private DataSnapshotService service;

    @BeforeEach
    void setUp() {
        repository = mock(DataSnapshotRepository.class);
        service = new DataSnapshotService(repository);
    }

    @Test
    void shouldReturnSnapshotWithRequestedId() {
        DataSnapshot originalSnapshot = mock(DataSnapshot.class);

        when(originalSnapshot.getPayload())
                .thenReturn("{\"answer\":\"1816\"}");

        when(repository.findById(1L))
                .thenReturn(Optional.of(originalSnapshot));

        DataSnapshot result = service.getSnapshotById(1L);

        assertEquals(
                "{\"answer\":\"1816\"}",
                result.getPayload()
        );

        verify(repository).findById(1L);
    }

    @Test
    void shouldFailWhenSnapshotIdDoesNotExist() {
        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.getSnapshotById(999L)
        );
    }
}
