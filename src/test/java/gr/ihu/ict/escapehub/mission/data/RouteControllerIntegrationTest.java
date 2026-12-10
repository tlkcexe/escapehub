package gr.ihu.ict.escapehub.mission.data;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.Route;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RouteControllerIntegrationTest {

    private static final String ROUTES_URL =
            "/api/v1/sessions/{sessionId}/routes";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private StageProgressRepository stageProgressRepository;

    @Autowired
    private PuzzleRepository puzzleRepository;

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private EntityManager entityManager;

    private MockHttpSession memberSession;
    private Long missionSessionId;
    private Long stageAId;
    private Long stageBId;
    private Long stageCId;

    private MockHttpSession registerAndLogin(
            String username, String email
    ) throws Exception {

        String registerJson = """
                {"username":"%s","email":"%s","password":"Password123!"}
                """.formatted(username, email);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated());

        String loginJson = """
                {"identifier":"%s","password":"Password123!"}
                """.formatted(username);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @BeforeEach
    void setUp() throws Exception {

        memberSession = registerAndLogin(
                "routeplayer", "routeplayer@example.com");

        MvcResult teamResult = mockMvc.perform(post("/api/v1/teams")
                        .session(memberSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Route Test Team\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        Long teamId = objectMapper
                .readTree(teamResult.getResponse().getContentAsString())
                .get("id").asLong();

        Team team = teamRepository.findById(teamId).orElseThrow();

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Route Test Mission", "Test description")
        );

        Route routeA = routeRepository.saveAndFlush(
                new Route(mission, "Letter", "Route A"));

        Route routeB = routeRepository.saveAndFlush(
                new Route(mission, "Portrait", "Route B"));

        Route routeC = routeRepository.saveAndFlush(
                new Route(mission, "Book", "Route C"));

        stageAId = stageRepository.saveAndFlush(
                new Stage(mission, routeA, false,
                        "Stage A", "Description A")
        ).getId();

        stageBId = stageRepository.saveAndFlush(
                new Stage(mission, routeB, false,
                        "Stage B", "Description B")
        ).getId();

        stageCId = stageRepository.saveAndFlush(
                new Stage(mission, routeC, false,
                        "Stage C", "Description C")
        ).getId();

        stageRepository.saveAndFlush(
                new Stage(mission, null, true,
                        "Final Stage", "Final description")
        );

        MissionSession session =
                missionSessionService.startMission(team, mission);

        missionSessionId = session.getId();

        entityManager.flush();
        entityManager.clear();
    }

    private void completeStage(Long stageId) {

        StageProgress progress = stageProgressRepository
                .findBySessionIdAndStageId(
                        missionSessionId, stageId)
                .orElseThrow();

        progress.complete();
        stageProgressRepository.saveAndFlush(progress);

        entityManager.clear();
    }

    private void assertRouteStates(
            String stateA, String stateB, String stateC
    ) throws Exception {

        mockMvc.perform(get(ROUTES_URL, missionSessionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath(
                        "$[?(@.title == 'Letter')].state")
                        .value(org.hamcrest.Matchers.contains(stateA)))
                .andExpect(jsonPath(
                        "$[?(@.title == 'Portrait')].state")
                        .value(org.hamcrest.Matchers.contains(stateB)))
                .andExpect(jsonPath(
                        "$[?(@.title == 'Book')].state")
                        .value(org.hamcrest.Matchers.contains(stateC)));
    }

    private Long createSequentialPuzzle(
            Long stageId, String title) {

        Stage stage = stageRepository
                .findById(stageId)
                .orElseThrow();

        return puzzleRepository.saveAndFlush(
                new Puzzle(
                        stage,
                        title,
                        "Complete the actions in order",
                        "SEQUENCE",
                        Map.of("actions", List.of("key", "door"))
                )
        ).getId();
    }

    private void performPuzzleAction(
            Long puzzleId,
            String action,
            int expectedStep,
            boolean expectedSolved
    ) throws Exception {

        mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/actions",
                        missionSessionId, puzzleId)
                        .session(memberSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"" + action + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStep")
                        .value(expectedStep))
                .andExpect(jsonPath("$.solved")
                        .value(expectedSolved));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void allThreeRoutesAreInitiallyAvailable() throws Exception {

        assertRouteStates(
                "AVAILABLE", "AVAILABLE", "AVAILABLE");
    }

    @Test
    void completingOneRouteDoesNotAffectOthers() throws Exception {

        completeStage(stageBId);

        assertRouteStates(
                "AVAILABLE", "COMPLETED", "AVAILABLE");
    }

    @Test
    void routesCanBeCompletedInOrderBCA() throws Exception {

        completeStage(stageBId);

        assertRouteStates(
                "AVAILABLE", "COMPLETED", "AVAILABLE");

        completeStage(stageCId);

        assertRouteStates(
                "AVAILABLE", "COMPLETED", "COMPLETED");

        completeStage(stageAId);

        assertRouteStates(
                "COMPLETED", "COMPLETED", "COMPLETED");
    }

    @Test
    void routesCanBeCompletedInOrderCAB() throws Exception {

        completeStage(stageCId);

        assertRouteStates(
                "AVAILABLE", "AVAILABLE", "COMPLETED");

        completeStage(stageAId);

        assertRouteStates(
                "COMPLETED", "AVAILABLE", "COMPLETED");

        completeStage(stageBId);

        assertRouteStates(
                "COMPLETED", "COMPLETED", "COMPLETED");
    }

    @Test
    void nonMemberReturnsForbidden() throws Exception {

        MockHttpSession outsiderSession = registerAndLogin(
                "routeoutsider", "routeoutsider@example.com");

        mockMvc.perform(get(ROUTES_URL, missionSessionId)
                        .session(outsiderSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestReturnsUnauthorized()
            throws Exception {

        mockMvc.perform(get(ROUTES_URL, missionSessionId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonexistentSessionReturnsNotFound() throws Exception {

        mockMvc.perform(get(ROUTES_URL, Long.MAX_VALUE)
                        .session(memberSession))
                .andExpect(status().isNotFound());
    }

    @Test
    void solvingPuzzlesCompletesOnlyTheirRoute() throws Exception {

        Long firstPuzzleId = createSequentialPuzzle(
                stageBId, "First Puzzle");

        Long secondPuzzleId = createSequentialPuzzle(
                stageBId, "Second Puzzle");

        assertRouteStates(
                "AVAILABLE", "AVAILABLE", "AVAILABLE");

        performPuzzleAction(firstPuzzleId, "key", 1, false);

        assertRouteStates(
                "AVAILABLE", "AVAILABLE", "AVAILABLE");

        performPuzzleAction(firstPuzzleId, "door", 2, true);

        assertRouteStates(
                "AVAILABLE", "AVAILABLE", "AVAILABLE");

        performPuzzleAction(secondPuzzleId, "key", 1, false);

        performPuzzleAction(secondPuzzleId, "door", 2, true);

        assertRouteStates(
                "AVAILABLE", "COMPLETED", "AVAILABLE");
    }
}