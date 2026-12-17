package gr.ihu.ict.escapehub.mission.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.FinalStageCombinationMode;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRule;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRuleRoute;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.Route;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.engine.StageState;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import jakarta.persistence.EntityManager;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "escapehub.external-api.mode=SNAPSHOT")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExplorationOrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private MissionSessionRepository sessionRepository;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private StageProgressRepository stageProgressRepository;

    @Autowired
    private PuzzleRepository puzzleRepository;

    @Autowired
    private EvidenceRepository evidenceRepository;

    @Autowired
    private FinalStageRuleRepository ruleRepository;

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private EntityManager entityManager;

    private MockHttpSession playerSession;
    private Long sessionId;
    private Long finalStageId;

    private RouteFixture routeA;
    private RouteFixture routeB;
    private RouteFixture routeC;

    private record RouteFixture(
            Long routeId,
            Long stageId,
            Long puzzleId,
            Long evidenceId,
            String answer,
            boolean external
    ) {
    }

    @BeforeEach
    void setUp() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"explorationplayer",
                                  "email":"exploration@example.com",
                                  "password":"Password123!"
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "identifier":"explorationplayer",
                                          "password":"Password123!"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andReturn();

        playerSession = (MockHttpSession)
                loginResult.getRequest().getSession(false);

        MvcResult teamResult = mockMvc.perform(
                        post("/api/v1/teams")
                                .session(playerSession)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"name":"Exploration Order Team"}
                                        """))
                .andExpect(status().isCreated())
                .andReturn();

        Long teamId = objectMapper.readTree(
                teamResult.getResponse().getContentAsString()
        ).get("id").asLong();

        Team team = teamRepository.findById(teamId).orElseThrow();

        Mission mission = missionRepository.saveAndFlush(
                new Mission(
                        "SC-02 Villa Diodati Test",
                        "Mission for exploration order integration tests"
                )
        );

        routeA = createRoute(
                mission,
                "Letter",
                "Villa Diodati",
                false
        );

        routeB = createRoute(
                mission,
                "Portrait",
                "Mary Shelley",
                true
        );

        routeC = createRoute(
                mission,
                "Book",
                "1818",
                false
        );

        Stage finalStage = stageRepository.saveAndFlush(
                new Stage(
                        mission,
                        null,
                        true,
                        "Final Stage",
                        "Combine evidence from all three routes"
                )
        );

        finalStageId = finalStage.getId();

        FinalStageRule rule = new FinalStageRule(
                finalStage,
                3,
                FinalStageCombinationMode.EXACT_ANSWER,
                "Mary Shelley",
                "-",
                false,
                true
        );

        rule.addRequiredRoute(new FinalStageRuleRoute(
                routeRepository.findById(routeA.routeId()).orElseThrow(),
                null,
                1
        ));

        rule.addRequiredRoute(new FinalStageRuleRoute(
                routeRepository.findById(routeB.routeId()).orElseThrow(),
                null,
                2
        ));

        rule.addRequiredRoute(new FinalStageRuleRoute(
                routeRepository.findById(routeC.routeId()).orElseThrow(),
                null,
                3
        ));

        ruleRepository.saveAndFlush(rule);

        MissionSession session =
                missionSessionService.startMission(team, mission);

        sessionId = session.getId();

        reloadPersistenceContext();
    }

    private RouteFixture createRoute(
            Mission mission,
            String title,
            String answer,
            boolean external
    ) {

        Route route = routeRepository.saveAndFlush(
                new Route(mission, title, "Route " + title)
        );

        Stage stage = stageRepository.saveAndFlush(
                new Stage(
                        mission,
                        route,
                        false,
                        title + " Stage",
                        "Explore " + title
                )
        );

        Puzzle puzzle;

        if (external) {

            puzzle = puzzleRepository.saveAndFlush(
                    new Puzzle(
                            stage,
                            title + " Puzzle",
                            "Identify the historical person",
                            "EXTERNAL_DATA",
                            Map.of(
                                    "entityId", "Q47152",
                                    "clue", "Author of Frankenstein"
                            )
                    )
            );

            String snapshot = """
                    {
                      "entities": {
                        "Q47152": {
                          "labels": {
                            "en": {
                              "language": "en",
                              "value": "Mary Shelley"
                            }
                          }
                        }
                      }
                    }
                    """;

            Number snapshotId = (Number) entityManager
                    .createNativeQuery("""
                            INSERT INTO data_snapshot
                            (puzzle_id, source, source_reference, payload)
                            VALUES (
                                :puzzleId,
                                'WIKIDATA',
                                'getEntity|Q47152',
                                CAST(:payload AS jsonb)
                            )
                            RETURNING id
                            """)
                    .setParameter("puzzleId", puzzle.getId())
                    .setParameter("payload", snapshot)
                    .getSingleResult();

            entityManager.createNativeQuery("""
                            UPDATE puzzles
                            SET configuration = configuration ||
                                jsonb_build_object(
                                    'snapshotId',
                                    CAST(:snapshotId AS bigint)
                                )
                            WHERE id = :puzzleId
                            """)
                    .setParameter("snapshotId", snapshotId.longValue())
                    .setParameter("puzzleId", puzzle.getId())
                    .executeUpdate();

        } else {

            puzzle = puzzleRepository.saveAndFlush(
                    new Puzzle(
                            stage,
                            title + " Puzzle",
                            "Complete the required actions",
                            "SEQUENCE",
                            Map.of(
                                    "actions",
                                    List.of("inspect", answer)
                            )
                    )
            );
        }

        Evidence evidence = evidenceRepository.saveAndFlush(
                new Evidence(
                        stage,
                        null,
                        title + " Evidence",
                        answer
                )
        );

        return new RouteFixture(
                route.getId(),
                stage.getId(),
                puzzle.getId(),
                evidence.getId(),
                answer,
                external
        );
    }

    @Test
    void sc02MissionCompletesInOrderBCA() throws Exception {
        completeMissionInOrder(List.of(routeB, routeC, routeA));
    }

    @Test
    void sc02MissionCompletesInOrderCAB() throws Exception {
        completeMissionInOrder(List.of(routeC, routeA, routeB));
    }

    private void completeMissionInOrder(
            List<RouteFixture> order
    ) throws Exception {

        Set<Long> completedRoutes = new HashSet<>();

        assertRouteStates(completedRoutes);
        assertFinalStatus(false, false, 0);

        for (RouteFixture route : order) {

            solveRoute(route);
            collectEvidence(route);

            completedRoutes.add(route.routeId());

            assertRouteStates(completedRoutes);

            assertFinalStatus(
                    completedRoutes.size() == 3,
                    false,
                    completedRoutes.size()
            );
        }

        String submission = objectMapper.writeValueAsString(
                Map.of(
                        "evidenceIds",
                        order.stream()
                                .map(RouteFixture::evidenceId)
                                .toList(),
                        "answer",
                        "Mary Shelley"
                )
        );

        mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/final-stage/{finalStageId}/submit",
                        sessionId,
                        finalStageId)
                        .session(playerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submission))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solved").value(true))
                .andExpect(jsonPath("$.distinctRoutesCombined").value(3));

        reloadPersistenceContext();

        assertFinalStatus(true, true, 3);

        MissionSession completedSession =
                sessionRepository.findById(sessionId).orElseThrow();

        assertThat(completedSession.getStatus())
                .isEqualTo("COMPLETED");

        assertThat(completedSession.getCompletedAt())
                .isNotNull();

        assertThat(stageProgressRepository
                .findBySessionIdAndStageId(sessionId, finalStageId)
                .orElseThrow()
                .getAccessState())
                .isEqualTo(StageState.COMPLETED);

        assertRouteStates(completedRoutes);
    }

    private void solveRoute(RouteFixture route) throws Exception {

        if (route.external()) {

            mockMvc.perform(post(
                            "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/answer",
                            sessionId,
                            route.puzzleId())
                            .session(playerSession)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    Map.of("answer", route.answer())
                            )))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.correct").value(true))
                    .andExpect(jsonPath("$.solved").value(true));

        } else {

            performAction(route.puzzleId(), "inspect", 1, false);
            performAction(route.puzzleId(), route.answer(), 2, true);
        }

        reloadPersistenceContext();

        assertThat(stageProgressRepository
                .findBySessionIdAndStageId(sessionId, route.stageId())
                .orElseThrow()
                .getAccessState())
                .isEqualTo(StageState.COMPLETED);
    }

    private void performAction(
            Long puzzleId,
            String action,
            int expectedStep,
            boolean solved
    ) throws Exception {

        mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/actions",
                        sessionId,
                        puzzleId)
                        .session(playerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("action", action)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStep").value(expectedStep))
                .andExpect(jsonPath("$.solved").value(solved));

        reloadPersistenceContext();
    }

    private void collectEvidence(RouteFixture route) throws Exception {

        mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/journal",
                        sessionId)
                        .session(playerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("evidenceId", route.evidenceId())
                        )))
                .andExpect(status().isCreated());

        reloadPersistenceContext();
    }

    private void assertRouteStates(
            Set<Long> completedRoutes
    ) throws Exception {

        MvcResult result = mockMvc.perform(get(
                        "/api/v1/sessions/{sessionId}/routes",
                        sessionId)
                        .session(playerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andReturn();

        JsonNode routes = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        Set<Long> actualRouteIds = new HashSet<>();

        for (JsonNode route : routes) {

            Long routeId = route.get("id").asLong();

            actualRouteIds.add(routeId);

            String expectedState = completedRoutes.contains(routeId)
                    ? "COMPLETED"
                    : "AVAILABLE";

            assertThat(route.get("state").asText())
                    .isEqualTo(expectedState);
        }

        assertThat(actualRouteIds).containsExactlyInAnyOrder(
                routeA.routeId(),
                routeB.routeId(),
                routeC.routeId()
        );
    }

    private void assertFinalStatus(
            boolean unlocked,
            boolean completed,
            int completedRoutes
    ) throws Exception {

        mockMvc.perform(get(
                        "/api/v1/sessions/{sessionId}/final-stage/{finalStageId}/status",
                        sessionId,
                        finalStageId)
                        .session(playerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlocked").value(unlocked))
                .andExpect(jsonPath("$.completed").value(completed))
                .andExpect(jsonPath("$.completedDistinctRoutes")
                        .value(completedRoutes))
                .andExpect(jsonPath("$.requiredDistinctRoutes").value(3));
    }

    private void reloadPersistenceContext() {
        entityManager.flush();
        entityManager.clear();
    }
}