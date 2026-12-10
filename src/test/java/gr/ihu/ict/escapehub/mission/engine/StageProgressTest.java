package gr.ihu.ict.escapehub.mission.engine;

import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class StageProgressTest {

    private final StageProgress progress = new StageProgress(
            mock(MissionSession.class),
            mock(Stage.class)
    );

    @Test
    void newStageIsLocked() {
        assertEquals(StageState.LOCKED, progress.getAccessState());
        assertEquals("NOT_STARTED", progress.getStatus());
    }

    @Test
    void lockedStageCannotStart() {
        assertThrows(IllegalStateException.class, progress::start);
    }

    @Test
    void lockedStageCannotComplete() {
        assertThrows(IllegalStateException.class, progress::complete);
    }

    @Test
    void stageCanBeUnlocked() {
        progress.unlock();

        assertEquals(StageState.AVAILABLE, progress.getAccessState());
        assertEquals("NOT_STARTED", progress.getStatus());
    }

    @Test
    void unlockedStageCanStart() {
        progress.unlock();
        progress.start();

        assertEquals(StageState.AVAILABLE, progress.getAccessState());
        assertEquals("IN_PROGRESS", progress.getStatus());
    }

    @Test
    void availableStageCanComplete() {
        progress.unlock();
        progress.start();
        progress.complete();

        assertEquals(StageState.COMPLETED, progress.getAccessState());
        assertEquals("COMPLETED", progress.getStatus());
        assertNotNull(progress.getCompletedAt());
    }

    @Test
    void completedStageCannotBeUnlocked() {
        progress.unlock();
        progress.start();
        progress.complete();

        assertThrows(IllegalStateException.class, progress::unlock);
    }

    @Test
    void invalidTransitionPreservesStageProgress() {
        StageProgress stageProgress = new StageProgress(
                mock(MissionSession.class),
                mock(Stage.class)
        );

        assertThrows(
                IllegalStateException.class,
                stageProgress::complete
        );

        assertEquals(StageState.LOCKED, stageProgress.getAccessState());
        assertEquals("NOT_STARTED", stageProgress.getStatus());
        assertNull(stageProgress.getCompletedAt());
    }

}