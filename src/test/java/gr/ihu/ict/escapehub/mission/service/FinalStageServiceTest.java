package gr.ihu.ict.escapehub.mission.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import gr.ihu.ict.escapehub.mission.data.EvidenceRepository;
import gr.ihu.ict.escapehub.mission.data.FinalStageRuleRepository;
import gr.ihu.ict.escapehub.mission.data.FinalStageSubmissionRepository;
import gr.ihu.ict.escapehub.mission.data.MissionSessionRepository;
import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.data.StageRepository;
import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.FinalStageCombinationMode;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRule;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRuleRoute;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Route;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.engine.FinalStageCombinerEngine;
import gr.ihu.ict.escapehub.mission.engine.FinalStageRuleViolationException;
import gr.ihu.ict.escapehub.mission.engine.StageState;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class FinalStageServiceTest {

    @Mock
    private MissionSessionRepository sessionRepository;

    @Mock
    private StageRepository stageRepository;

    @Mock
    private StageProgressRepository stageProgressRepository;

    @Mock
    private EvidenceRepository evidenceRepository;

    @Mock
    private FinalStageRuleRepository ruleRepository;

    @Mock
    private FinalStageSubmissionRepository submissionRepository;

    private FinalStageService finalStageService;

    private Mission mission;
    private MissionSession session;
    private Route route1;
    private Route route2;
    private Stage stage1;
    private Stage stage2;
    private Stage finalStage;
    private FinalStageRule rule;

    @BeforeEach
    void setUp() {
        FinalStageCombinerEngine engine = new FinalStageCombinerEngine();
        finalStageService = new FinalStageService(
                sessionRepository,
                stageRepository,
                stageProgressRepository,
                evidenceRepository,
                ruleRepository,
                submissionRepository,
                engine
        );

        mission = mock(Mission.class);
        lenient().when(mission.getId()).thenReturn(1L);

        session = mock(MissionSession.class);
        when(session.getId()).thenReturn(50L);

        route1 = new Route(mission, "Η επιστολή", "Desc");
        ReflectionTestUtils.setField(route1, "id", 11L);

        route2 = new Route(mission, "Το πορτρέτο", "Desc");
        ReflectionTestUtils.setField(route2, "id", 12L);

        stage1 = new Stage(mission, route1, false, "Stage 1", "Desc");
        ReflectionTestUtils.setField(stage1, "id", 101L);

        stage2 = new Stage(mission, route2, false, "Stage 2", "Desc");
        ReflectionTestUtils.setField(stage2, "id", 102L);

        finalStage = new Stage(mission, null, true, "Final Stage", "Desc");
        ReflectionTestUtils.setField(finalStage, "id", 999L);

        rule = new FinalStageRule(
                finalStage, 2, FinalStageCombinationMode.EXACT_ANSWER, "Mary Shelley", "-", false, true);
        rule.addRequiredRoute(new FinalStageRuleRoute(route1, null, 1));
        rule.addRequiredRoute(new FinalStageRuleRoute(route2, null, 2));
    }

    private StageProgress progressWithState(StageState state) {
        StageProgress sp = mock(StageProgress.class);
        when(sp.getAccessState()).thenReturn(state);
        return sp;
    }

    @Test
    void statusIsLockedWhenSecondRouteIsNotCompleted() {
        when(sessionRepository.findById(50L)).thenReturn(Optional.of(session));
        when(stageRepository.findById(999L)).thenReturn(Optional.of(finalStage));
        when(ruleRepository.findByFinalStageIdAndActiveTrue(999L)).thenReturn(Optional.of(rule));
        when(stageRepository.findAll()).thenReturn(List.of(stage1, stage2, finalStage));

        StageProgress sp1 = progressWithState(StageState.COMPLETED);
        StageProgress sp2 = progressWithState(StageState.AVAILABLE);
        when(stageProgressRepository.findBySessionIdAndStageId(50L, 101L))
                .thenReturn(Optional.of(sp1));
        when(stageProgressRepository.findBySessionIdAndStageId(50L, 102L))
                .thenReturn(Optional.of(sp2));
        when(submissionRepository.existsBySessionIdAndFinalStageIdAndCorrectTrue(50L, 999L))
                .thenReturn(false);

        Map<String, Object> status = finalStageService.getFinalStageStatus(50L, 999L);

        assertEquals(false, status.get("unlocked"));
        assertEquals(1, status.get("completedDistinctRoutes"));
    }

    @Test
    void submitThrowsRuleViolationWhenPrerequisiteRouteIncomplete() {
        when(sessionRepository.findById(50L)).thenReturn(Optional.of(session));
        when(stageRepository.findById(999L)).thenReturn(Optional.of(finalStage));
        when(ruleRepository.findByFinalStageIdAndActiveTrue(999L)).thenReturn(Optional.of(rule));
        when(submissionRepository.existsBySessionIdAndFinalStageIdAndCorrectTrue(50L, 999L))
                .thenReturn(false);
        when(stageRepository.findAll()).thenReturn(List.of(stage1, stage2, finalStage));

        StageProgress sp1 = progressWithState(StageState.COMPLETED);
        StageProgress sp2 = progressWithState(StageState.LOCKED);
        when(stageProgressRepository.findBySessionIdAndStageId(50L, 101L))
                .thenReturn(Optional.of(sp1));
        when(stageProgressRepository.findBySessionIdAndStageId(50L, 102L))
                .thenReturn(Optional.of(sp2));

        assertThrows(FinalStageRuleViolationException.class,
                () -> finalStageService.submitFinalStage(50L, 999L, "player1", List.of(1L, 2L), "Mary Shelley"));
        verify(submissionRepository, never()).saveAndFlush(any());
    }

    @Test
    void submitSucceedsWhenAllRequiredRoutesCompletedAndEvidencesCombined() {
        when(sessionRepository.findById(50L)).thenReturn(Optional.of(session));
        when(stageRepository.findById(999L)).thenReturn(Optional.of(finalStage));
        when(ruleRepository.findByFinalStageIdAndActiveTrue(999L)).thenReturn(Optional.of(rule));
        when(submissionRepository.existsBySessionIdAndFinalStageIdAndCorrectTrue(50L, 999L))
                .thenReturn(false);
        when(stageRepository.findAll()).thenReturn(List.of(stage1, stage2, finalStage));

        StageProgress sp1 = progressWithState(StageState.COMPLETED);
        StageProgress sp2 = progressWithState(StageState.COMPLETED);
        when(stageProgressRepository.findBySessionIdAndStageId(50L, 101L))
                .thenReturn(Optional.of(sp1));
        when(stageProgressRepository.findBySessionIdAndStageId(50L, 102L))
                .thenReturn(Optional.of(sp2));

        Evidence ev1 = new Evidence(stage1, null, "Επιστολή", "Desc");
        ReflectionTestUtils.setField(ev1, "id", 1L);
        Evidence ev2 = new Evidence(stage2, null, "Πορτρέτο", "Desc");
        ReflectionTestUtils.setField(ev2, "id", 2L);

        when(evidenceRepository.findById(1L)).thenReturn(Optional.of(ev1));
        when(evidenceRepository.findById(2L)).thenReturn(Optional.of(ev2));

        Map<String, Object> result = finalStageService.submitFinalStage(
                50L, 999L, "player1", List.of(1L, 2L), "Mary Shelley");

        assertTrue((Boolean) result.get("solved"));
        assertEquals(2, result.get("distinctRoutesCombined"));
        verify(submissionRepository, times(1)).saveAndFlush(any());
        verify(stageProgressRepository, times(1)).save(any(StageProgress.class));
        verify(session, times(1)).complete();
        verify(sessionRepository, times(1)).save(session);
    }

    @Test
    void submitThrowsConflictWhenFinalStageAlreadyCompleted() {
        when(sessionRepository.findById(50L)).thenReturn(Optional.of(session));
        when(stageRepository.findById(999L)).thenReturn(Optional.of(finalStage));
        when(ruleRepository.findByFinalStageIdAndActiveTrue(999L)).thenReturn(Optional.of(rule));
        when(submissionRepository.existsBySessionIdAndFinalStageIdAndCorrectTrue(50L, 999L))
                .thenReturn(true);

        assertThrows(ResponseStatusException.class,
                () -> finalStageService.submitFinalStage(50L, 999L, "player1", List.of(1L, 2L), "Mary Shelley"));
    }
}