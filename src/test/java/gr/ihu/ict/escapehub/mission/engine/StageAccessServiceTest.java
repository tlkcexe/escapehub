package gr.ihu.ict.escapehub.mission.engine;

import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StageAccessServiceTest {

    private final StageProgressRepository repository =
            mock(StageProgressRepository.class);

    private final StageAccessService service =
            new StageAccessService(repository);

    @Test
    void lockedStageIsRejected() {
        assertThrows(StageLockedException.class,
                () -> service.validateAccess(StageState.LOCKED));
    }

    @Test
    void availableStageIsAccessible() {
        assertDoesNotThrow(
                () -> service.validateAccess(StageState.AVAILABLE));
    }

    @Test
    void completedStageIsAccessible() {
        assertDoesNotThrow(
                () -> service.validateAccess(StageState.COMPLETED));
    }

    @Test
    void nullStateIsRejected() {
        assertThrows(StageLockedException.class,
                () -> service.validateAccess(null));
    }

    @Test
    void missingStageProgressIsRejected() {
        when(repository.findBySessionIdAndStageId(1L, 2L))
                .thenReturn(Optional.empty());

        assertThrows(StageLockedException.class,
                () -> service.validateAccess(1L, 2L));
    }

    @Test
    void storedLockedStageIsRejected() {
        StageProgress progress = mock(StageProgress.class);

        when(progress.getAccessState())
                .thenReturn(StageState.LOCKED);

        when(repository.findBySessionIdAndStageId(1L, 2L))
                .thenReturn(Optional.of(progress));

        assertThrows(StageLockedException.class,
                () -> service.validateAccess(1L, 2L));
    }

    @Test
    void storedAvailableStageIsAccessible() {
        StageProgress progress = mock(StageProgress.class);

        when(progress.getAccessState())
                .thenReturn(StageState.AVAILABLE);

        when(repository.findBySessionIdAndStageId(1L, 2L))
                .thenReturn(Optional.of(progress));

        assertDoesNotThrow(
                () -> service.validateAccess(1L, 2L));
    }

    @Test
    void storedCompletedStageIsAccessible() {
        StageProgress progress = mock(StageProgress.class);

        when(progress.getAccessState())
                .thenReturn(StageState.COMPLETED);

        when(repository.findBySessionIdAndStageId(1L, 2L))
                .thenReturn(Optional.of(progress));

        assertDoesNotThrow(
                () -> service.validateAccess(1L, 2L));
    }
}