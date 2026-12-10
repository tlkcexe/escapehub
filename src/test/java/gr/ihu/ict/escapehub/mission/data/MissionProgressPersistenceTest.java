package gr.ihu.ict.escapehub.mission.data;

import static org.assertj.core.api.Assertions.assertThat;

import gr.ihu.ict.escapehub.journal.CollectedEvidence;
import gr.ihu.ict.escapehub.journal.CollectedEvidenceRepository;
import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import gr.ihu.ict.escapehub.mission.domain.Route;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.service.MissionProgressService;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.mission.service.StageCompletionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class MissionProgressPersistenceTest {

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private PuzzleRepository puzzleRepository;

    @Autowired
    private EvidenceRepository evidenceRepository;

    @Autowired
    private MissionSessionRepository sessionRepository;

    @Autowired
    private StageProgressRepository stageProgressRepository;

    @Autowired
    private PuzzleProgressRepository puzzleProgressRepository;

    @Autowired
    private CollectedEvidenceRepository collectedEvidenceRepository;

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private MissionProgressService missionProgressService;

    @Autowired
    private StageCompletionService stageCompletionService;

    @Test
    void progressSurvivesCommittedTransactions() {

        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        Map<String, Long> ids = transactionTemplate.execute(status -> {

            Team team = teamRepository.saveAndFlush(
                    new Team("Persistence Team " + suffix, suffix)
            );

            Mission mission = missionRepository.saveAndFlush(
                    new Mission("Persistence Mission " + suffix,
                            "Persistence test")
            );

            Route route = routeRepository.saveAndFlush(
                    new Route(mission, "Letter", "Test route")
            );

            Stage stage = stageRepository.saveAndFlush(
                    new Stage(mission, route, false,
                            "Test Stage", "Test description")
            );

            Puzzle puzzle = puzzleRepository.saveAndFlush(
                    new Puzzle(
                            stage,
                            "Sequence Puzzle",
                            "Perform actions in order",
                            "SEQUENCE",
                            Map.of("actions",
                                    List.of("key", "lever", "door"))
                    )
            );

            Evidence evidence = evidenceRepository.saveAndFlush(
                    new Evidence(stage, puzzle,
                            "Test Evidence", "Test clue")
            );

            MissionSession session =
                    missionSessionService.startMission(team, mission);

            return Map.of(
                    "teamId", team.getId(),
                    "missionId", mission.getId(),
                    "routeId", route.getId(),
                    "stageId", stage.getId(),
                    "puzzleId", puzzle.getId(),
                    "evidenceId", evidence.getId(),
                    "sessionId", session.getId()
            );
        });

        assertThat(ids).isNotNull();

        Long sessionId = ids.get("sessionId");
        Long puzzleId = ids.get("puzzleId");

        try {

            transactionTemplate.executeWithoutResult(status -> {

                MissionSession session = sessionRepository
                        .findById(sessionId).orElseThrow();

                Puzzle puzzle = puzzleRepository
                        .findById(puzzleId).orElseThrow();

                PuzzleProgress progress =
                        new PuzzleProgress(session, puzzle);

                progress.applySequentialAction("key");
                progress.applySequentialAction("lever");

                puzzleProgressRepository.saveAndFlush(progress);

                stageCompletionService.updateStageProgress(
                        sessionId, ids.get("stageId"));
            });

            transactionTemplate.executeWithoutResult(status -> {

                MissionSession session = missionSessionService
                        .getActiveSession(
                                ids.get("teamId"),
                                ids.get("missionId"))
                        .orElseThrow();

                assertThat(session.getId()).isEqualTo(sessionId);

                PuzzleProgress progress = puzzleProgressRepository
                        .findBySessionIdAndPuzzleId(sessionId, puzzleId)
                        .orElseThrow();

                assertThat(progress.getCurrentStep()).isEqualTo(2);
                assertThat(progress.isSolved()).isFalse();

                Map<String, Object> response =
                        missionProgressService.getProgress(session);

                assertThat(response.get("puzzles"))
                        .isEqualTo(List.of(Map.of(
                                "puzzleId", puzzleId,
                                "stageId", ids.get("stageId"),
                                "solved", false,
                                "currentStep", 2
                        )));

                progress.applySequentialAction("door");

                puzzleProgressRepository.saveAndFlush(progress);

                stageCompletionService.updateStageProgress(
                        sessionId, ids.get("stageId"));

                Evidence evidence = evidenceRepository
                        .findById(ids.get("evidenceId"))
                        .orElseThrow();

                collectedEvidenceRepository.saveAndFlush(
                        new CollectedEvidence(session, evidence)
                );
            });

            transactionTemplate.executeWithoutResult(status -> {

                MissionSession session = sessionRepository
                        .findById(sessionId).orElseThrow();

                PuzzleProgress progress = puzzleProgressRepository
                        .findBySessionIdAndPuzzleId(sessionId, puzzleId)
                        .orElseThrow();

                assertThat(progress.isSolved()).isTrue();
                assertThat(progress.getCurrentStep()).isEqualTo(3);

                assertThat(stageProgressRepository
                        .findBySessionIdAndStageId(
                                sessionId, ids.get("stageId"))
                        .orElseThrow().getAccessState().name())
                        .isEqualTo("COMPLETED");

                assertThat(collectedEvidenceRepository
                        .findBySessionId(sessionId))
                        .hasSize(1);

                Map<String, Object> response =
                        missionProgressService.getProgress(session);

                assertThat(response.get("routes"))
                        .isEqualTo(List.of(Map.of(
                                "routeId", ids.get("routeId"),
                                "state", "COMPLETED"
                        )));

                CollectedEvidence collected =
                        collectedEvidenceRepository
                                .findBySessionId(sessionId).getFirst();

                assertThat(response.get("collectedEvidence"))
                        .isEqualTo(List.of(Map.of(
                                "evidenceId", ids.get("evidenceId"),
                                "collectedAt", collected.getCollectedAt()
                        )));
            });

        } finally {

            transactionTemplate.executeWithoutResult(status -> {

                collectedEvidenceRepository.deleteAll(
                        collectedEvidenceRepository
                                .findBySessionId(sessionId));
                collectedEvidenceRepository.flush();

                puzzleProgressRepository.deleteAll(
                        puzzleProgressRepository
                                .findBySessionId(sessionId));
                puzzleProgressRepository.flush();

                stageProgressRepository.deleteAll(
                        stageProgressRepository
                                .findBySessionId(sessionId));
                stageProgressRepository.flush();

                sessionRepository.deleteById(sessionId);
                sessionRepository.flush();

                evidenceRepository.deleteById(ids.get("evidenceId"));
                evidenceRepository.flush();

                puzzleRepository.deleteById(puzzleId);
                puzzleRepository.flush();

                stageRepository.deleteById(ids.get("stageId"));
                stageRepository.flush();

                routeRepository.deleteById(ids.get("routeId"));
                routeRepository.flush();

                missionRepository.deleteById(ids.get("missionId"));
                missionRepository.flush();

                teamRepository.deleteById(ids.get("teamId"));
                teamRepository.flush();
            });
        }
    }
}
