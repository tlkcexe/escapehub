package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.engine.StageAccessService;
import gr.ihu.ict.escapehub.mission.service.StageCompletionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.user.TeamAccessService;
import gr.ihu.ict.escapehub.user.TeamAccessDeniedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SequentialPuzzleControllerTest {

    @Mock
    private MissionSessionRepository sessionRepository;

    @Mock
    private PuzzleRepository puzzleRepository;

    @Mock
    private PuzzleProgressRepository progressRepository;

    @Mock
    private TeamAccessService teamAccessService;

    @Mock
    private StageAccessService stageAccessService;

    @Mock
    private StageCompletionService stageCompletionService;

    @InjectMocks
    private SequentialPuzzleController controller;

    @Test
    void validActionUpdatesPuzzleProgress() {
        MissionSession session = mock(MissionSession.class);
        Mission mission = mock(Mission.class);
        Team team = mock(Team.class);
        Puzzle puzzle = mock(Puzzle.class);
        Stage stage = mock(Stage.class);
        PuzzleProgress progress = mock(PuzzleProgress.class);

        when(sessionRepository.findById(10L))
                .thenReturn(Optional.of(session));
        when(session.getTeam()).thenReturn(team);
        when(team.getId()).thenReturn(20L);
        when(session.getMission()).thenReturn(mission);
        when(mission.getId()).thenReturn(40L);

        when(puzzleRepository.findById(30L))
                .thenReturn(Optional.of(puzzle));
        when(puzzle.getStage()).thenReturn(stage);
        when(stage.getMission()).thenReturn(mission);
        when(stage.getId()).thenReturn(50L);
        when(puzzle.getType()).thenReturn("SEQUENCE");

        when(progressRepository.findBySessionIdAndPuzzleId(10L, 30L))
                .thenReturn(Optional.of(progress));
        when(progressRepository.save(progress)).thenReturn(progress);
        when(progress.getCurrentStep()).thenReturn(1);
        when(progress.isSolved()).thenReturn(false);

        Map<String, Object> result = controller.applyAction(
                10L,
                30L,
                new SequentialPuzzleActionRequest("key"),
                () -> "player"
        );

        assertEquals(30L, result.get("puzzleId"));
        assertEquals(1, result.get("currentStep"));
        assertEquals(false, result.get("solved"));

        verify(teamAccessService).requireTeamMember("player", 20L);
        verify(stageAccessService).validateAccess(10L, 50L);
        verify(progress).applySequentialAction("key");
        verify(progressRepository).save(progress);
        verify(stageCompletionService).updateStageProgress(10L, 50L);
    }

    @Test
    void missingSessionReturnsNotFound() {
        when(sessionRepository.findById(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.applyAction(
                        10L,
                        30L,
                        new SequentialPuzzleActionRequest("key"),
                        () -> "player"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(
                progressRepository,
                stageCompletionService
        );
    }

    @Test
    void nonMemberCannotApplyAction() {
        MissionSession session = mock(MissionSession.class);
        Team team = mock(Team.class);

        when(sessionRepository.findById(10L))
                .thenReturn(Optional.of(session));
        when(session.getTeam()).thenReturn(team);
        when(team.getId()).thenReturn(20L);

        when(teamAccessService.requireTeamMember("outsider", 20L))
                .thenThrow(new TeamAccessDeniedException(
                        "Δεν έχετε πρόσβαση σε αυτή την ομάδα."
                ));

        assertThrows(
                TeamAccessDeniedException.class,
                () -> controller.applyAction(
                        10L,
                        30L,
                        new SequentialPuzzleActionRequest("key"),
                        () -> "outsider"
                )
        );

        verifyNoInteractions(
                puzzleRepository,
                progressRepository,
                stageCompletionService
        );
    }
}