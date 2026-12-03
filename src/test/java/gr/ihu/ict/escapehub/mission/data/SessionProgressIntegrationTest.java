package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.journal.CollectedEvidence;
import gr.ihu.ict.escapehub.journal.CollectedEvidenceRepository;
import gr.ihu.ict.escapehub.mission.domain.*;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SessionProgressIntegrationTest {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private MissionRepository missionRepository;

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
    private EntityManager entityManager;

    @Test
    void shouldPersistSessionProgressAndEvidence() {

        Team team = teamRepository.saveAndFlush(
                new Team("Team A", "INVITE-A-001")
        );

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Villa Diodati", "Mystery mission")
        );

        Stage stage = stageRepository.saveAndFlush(
                new Stage(
                        mission,
                        null,
                        true,
                        "Final Stage",
                        "The final mystery"
                )
        );

        Puzzle puzzle = puzzleRepository.saveAndFlush(
                new Puzzle(
                        stage,
                        "Final Puzzle",
                        "What year was Frankenstein published?",
                        "TEXT",
                        Map.of("acceptedAnswer", "1818")
                )
        );

        Evidence evidence = evidenceRepository.saveAndFlush(
                new Evidence(
                        stage,
                        puzzle,
                        "Final Evidence",
                        "An important clue"
                )
        );

        MissionSession session = sessionRepository.saveAndFlush(
                new MissionSession(team, mission)
        );

        StageProgress stageProgress =
                new StageProgress(session, stage);
        stageProgress.unlock();
        stageProgress.start();
        stageProgress.complete();

        stageProgressRepository.saveAndFlush(stageProgress);

        PuzzleProgress puzzleProgress =
                new PuzzleProgress(session, puzzle);
        puzzleProgress.markSolved();

        puzzleProgressRepository.saveAndFlush(puzzleProgress);

        CollectedEvidence collected =
                collectedEvidenceRepository.saveAndFlush(
                        new CollectedEvidence(session, evidence)
                );

        Long sessionId = session.getId();
        Long stageProgressId = stageProgress.getId();
        Long puzzleProgressId = puzzleProgress.getId();
        Long collectedId = collected.getId();

        entityManager.flush();
        entityManager.clear();

        MissionSession retrievedSession =
                sessionRepository.findById(sessionId).orElseThrow();

        StageProgress retrievedStageProgress =
                stageProgressRepository.findById(stageProgressId)
                        .orElseThrow();

        PuzzleProgress retrievedPuzzleProgress =
                puzzleProgressRepository.findById(puzzleProgressId)
                        .orElseThrow();

        CollectedEvidence retrievedCollected =
                collectedEvidenceRepository.findById(collectedId)
                        .orElseThrow();

        assertThat(retrievedSession.getStatus())
                .isEqualTo("IN_PROGRESS");

        assertThat(retrievedStageProgress.getStatus())
                .isEqualTo("COMPLETED");

        assertThat(retrievedPuzzleProgress.isSolved())
                .isTrue();

        assertThat(retrievedCollected.getEvidence().getTitle())
                .isEqualTo("Final Evidence");

        assertThat(
                collectedEvidenceRepository.findBySessionId(sessionId)
        ).hasSize(1);
    }
}
