package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.mission.data.PuzzleRepository;
import gr.ihu.ict.escapehub.mission.data.PuzzleProgressRepository;
import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.engine.StageState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StageCompletionServiceTest {

    @Mock
    private PuzzleRepository puzzleRepository;

    @Mock
    private PuzzleProgressRepository puzzleProgressRepository;

    @Mock
    private StageProgressRepository stageProgressRepository;

    @InjectMocks
    private StageCompletionService service;

    @Test
    void stageCompletesWhenAllPuzzlesAreSolved() {

        StageProgress progress = mock(StageProgress.class);

        when(stageProgressRepository
                .findBySessionIdAndStageId(1L, 10L))
                .thenReturn(Optional.of(progress));

        when(progress.getAccessState())
                .thenReturn(StageState.AVAILABLE);

        when(puzzleRepository.findByStageId(10L))
                .thenReturn(List.of(
                        mock(Puzzle.class),
                        mock(Puzzle.class)
                ));

        when(puzzleProgressRepository
                .countBySessionIdAndPuzzleStageIdAndSolvedTrue(
                        1L, 10L))
                .thenReturn(2L);

        service.updateStageProgress(1L, 10L);

        verify(progress).start();
        verify(progress).complete();
        verify(stageProgressRepository).save(progress);
    }

    @Test
    void stageDoesNotCompleteWhenOnlyOnePuzzleIsSolved() {

        StageProgress progress = mock(StageProgress.class);

        when(stageProgressRepository
                .findBySessionIdAndStageId(1L, 10L))
                .thenReturn(Optional.of(progress));

        when(progress.getAccessState())
                .thenReturn(StageState.AVAILABLE);

        when(puzzleRepository.findByStageId(10L))
                .thenReturn(List.of(
                        mock(Puzzle.class),
                        mock(Puzzle.class)
                ));

        when(puzzleProgressRepository
                .countBySessionIdAndPuzzleStageIdAndSolvedTrue(
                        1L, 10L))
                .thenReturn(1L);

        service.updateStageProgress(1L, 10L);

        verify(progress).start();
        verify(progress, never()).complete();
        verify(stageProgressRepository).save(progress);
    }

    @Test
    void lockedStageCannotBeCompleted() {

        StageProgress progress = mock(StageProgress.class);

        when(stageProgressRepository
                .findBySessionIdAndStageId(1L, 10L))
                .thenReturn(Optional.of(progress));

        when(progress.getAccessState())
                .thenReturn(StageState.LOCKED);

        service.updateStageProgress(1L, 10L);

        verify(progress, never()).start();
        verify(progress, never()).complete();

        verifyNoInteractions(
                puzzleRepository,
                puzzleProgressRepository
        );

        verify(stageProgressRepository, never()).save(progress);
    }

    @Test
    void completedStageIsNotModified() {

        StageProgress progress = mock(StageProgress.class);

        when(stageProgressRepository
                .findBySessionIdAndStageId(1L, 10L))
                .thenReturn(Optional.of(progress));

        when(progress.getAccessState())
                .thenReturn(StageState.COMPLETED);

        service.updateStageProgress(1L, 10L);

        verify(progress, never()).start();
        verify(progress, never()).complete();

        verifyNoInteractions(
                puzzleRepository,
                puzzleProgressRepository
        );

        verify(stageProgressRepository, never()).save(progress);
    }

    @Test
    void stageWithoutPuzzlesDoesNotCompleteAutomatically() {

        StageProgress progress = mock(StageProgress.class);

        when(stageProgressRepository
                .findBySessionIdAndStageId(1L, 10L))
                .thenReturn(Optional.of(progress));

        when(progress.getAccessState())
                .thenReturn(StageState.AVAILABLE);

        when(puzzleRepository.findByStageId(10L))
                .thenReturn(List.of());

        service.updateStageProgress(1L, 10L);

        verify(progress, never()).start();
        verify(progress, never()).complete();
        verifyNoInteractions(puzzleProgressRepository);
        verify(stageProgressRepository, never()).save(progress);
    }
}