
package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.Route;
import gr.ihu.ict.escapehub.mission.domain.Stage;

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
class MissionRelationsIntegrationTest {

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
    private EntityManager entityManager;

    @Test
    void shouldPersistAndRetrieveMissionRelations() {

        Mission mission = missionRepository.saveAndFlush(
                new Mission(
                        "Villa Diodati",
                        "Αποστολή μυστηρίου"
                )
        );

        Route route = routeRepository.saveAndFlush(
                new Route(
                        mission,
                        "Η επιστολή",
                        "Διαδρομή διερεύνησης"
                )
        );

        Stage stage = stageRepository.saveAndFlush(
                new Stage(
                        mission,
                        route,
                        false,
                        "Η μυστηριώδης επιστολή",
                        "Πρώτο στάδιο"
                )
        );

        Puzzle puzzle = puzzleRepository.saveAndFlush(
                new Puzzle(
                        stage,
                        "Η συνάντηση",
                        "Ποιο έτος έγινε η συνάντηση;",
                        "TEXT",
                        Map.of("acceptedAnswer", "1816")
                )
        );

        Evidence evidence = evidenceRepository.saveAndFlush(
                new Evidence(
                        stage,
                        puzzle,
                        "Η ιστορική επιστολή",
                        "Ένα σημαντικό στοιχείο"
                )
        );

        Long evidenceId = evidence.getId();

        entityManager.flush();
        entityManager.clear();

        Evidence retrieved = evidenceRepository
                .findById(evidenceId)
                .orElseThrow();

        assertThat(retrieved.getTitle())
                .isEqualTo("Η ιστορική επιστολή");

        assertThat(retrieved.getPuzzle().getTitle())
                .isEqualTo("Η συνάντηση");

        assertThat(retrieved.getStage().getTitle())
                .isEqualTo("Η μυστηριώδης επιστολή");

        assertThat(retrieved.getStage().getRoute().getTitle())
                .isEqualTo("Η επιστολή");

        assertThat(retrieved.getStage()
                .getMission().getTitle())
                .isEqualTo("Villa Diodati");

        assertThat(retrieved.getPuzzle()
                .getConfiguration())
                .containsEntry("acceptedAnswer", "1816");
    }
}
