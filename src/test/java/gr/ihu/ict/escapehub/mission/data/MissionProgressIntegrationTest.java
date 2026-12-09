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
class MissionProgressIntegrationTest {

    private static final String ACTIVE_URL =
            "/api/v1/teams/{teamId}/missions/{missionId}/active";

    private static final String PROGRESS_URL =
            "/api/v1/sessions/{sessionId}/progress";

    private static final String ACTION_URL =
            "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/actions";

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
    private PuzzleRepository puzzleRepository;

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private EntityManager entityManager;

    private MockHttpSession memberSession;
    private Long teamId;
    private Long missionId;
    private Long missionSessionId;
    private Long puzzleId;
    private Long lockedStageId;

    private void register(
            String username, String email
    ) throws Exception {

        String body = """
                {"username":"%s","email":"%s","password":"Password123!"}
                """.formatted(username, email);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private MockHttpSession login(String username)
            throws Exception {

        String body = """
                {"identifier":"%s","password":"Password123!"}
                """.formatted(username);

        MvcResult result = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk())
                .andReturn();

        return (MockHttpSession)
                result.getRequest().getSession(false);
    }

    @BeforeEach
    void setUp() throws Exception {

        register("progressplayer", "progressplayer@example.com");

        memberSession = login("progressplayer");

        MvcResult teamResult = mockMvc.perform(
                        post("/api/v1/teams")
                                .session(memberSession)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"Progress Team\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        teamId = objectMapper
                .readTree(teamResult.getResponse().getContentAsString())
                .get("id").asLong();

        Team team = teamRepository.findById(teamId).orElseThrow();

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Progress Mission", "Test mission")
        );

        missionId = mission.getId();

        Route route = routeRepository.saveAndFlush(
                new Route(mission, "Letter", "Test route")
        );

        Stage stage = stageRepository.saveAndFlush(
                new Stage(mission, route, false,
                        "Available Stage", "Test stage")
        );

        lockedStageId = stageRepository.saveAndFlush(
                new Stage(mission, null, true,
                        "Secret Stage", "Secret description")
        ).getId();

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

        puzzleId = puzzle.getId();

        MissionSession session =
                missionSessionService.startMission(team, mission);

        missionSessionId = session.getId();

        entityManager.flush();
        entityManager.clear();
    }

    private void performAction(
            String action,
            int expectedStep,
            boolean expectedSolved
    ) throws Exception {

        mockMvc.perform(post(
                        ACTION_URL, missionSessionId, puzzleId)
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
    void activeMissionReturnsExistingSession() throws Exception {

        mockMvc.perform(get(ACTIVE_URL, teamId, missionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId")
                        .value(missionSessionId))
                .andExpect(jsonPath("$.status")
                        .value("IN_PROGRESS"));
    }

    @Test
    void progressIsSavedAfterEveryAction() throws Exception {

        performAction("key", 1, false);

        mockMvc.perform(get(PROGRESS_URL, missionSessionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puzzles[0].currentStep")
                        .value(1))
                .andExpect(jsonPath("$.puzzles[0].solved")
                        .value(false));

        performAction("lever", 2, false);

        mockMvc.perform(get(PROGRESS_URL, missionSessionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puzzles[0].currentStep")
                        .value(2));

        performAction("door", 3, true);

        mockMvc.perform(get(PROGRESS_URL, missionSessionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puzzles[0].solved")
                        .value(true))
                .andExpect(jsonPath("$.stages[0].state")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.routes[0].state")
                        .value("COMPLETED"));
    }

    @Test
    void progressCanResumeAfterNewLogin() throws Exception {

        performAction("key", 1, false);
        performAction("lever", 2, false);

        memberSession.invalidate();

        entityManager.flush();
        entityManager.clear();

        memberSession = login("progressplayer");

        mockMvc.perform(get(ACTIVE_URL, teamId, missionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId")
                        .value(missionSessionId));

        mockMvc.perform(get(PROGRESS_URL, missionSessionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puzzles[0].currentStep")
                        .value(2))
                .andExpect(jsonPath("$.puzzles[0].solved")
                        .value(false));

        performAction("door", 3, true);

        mockMvc.perform(get(PROGRESS_URL, missionSessionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routes[0].state")
                        .value("COMPLETED"));
    }

    @Test
    void lockedStageDataIsNotExposed() throws Exception {

        mockMvc.perform(get(PROGRESS_URL, missionSessionId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stages.length()")
                        .value(1))
                .andExpect(jsonPath(
                        "$.stages[?(@.stageId == "
                                + lockedStageId + ")]")
                        .isEmpty());
    }

    @Test
    void nonMemberCannotRetrieveProgress() throws Exception {

        register("progressoutsider", "progressoutsider@example.com");

        MockHttpSession outsiderSession =
                login("progressoutsider");

        mockMvc.perform(get(PROGRESS_URL, missionSessionId)
                        .session(outsiderSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ACTIVE_URL, teamId, missionId)
                        .session(outsiderSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotRetrieveProgress()
            throws Exception {

        mockMvc.perform(get(PROGRESS_URL, missionSessionId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(ACTIVE_URL, teamId, missionId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonexistentSessionReturnsNotFound() throws Exception {

        mockMvc.perform(get(PROGRESS_URL, Long.MAX_VALUE)
                        .session(memberSession))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonexistentActiveMissionReturnsNotFound()
            throws Exception {

        mockMvc.perform(get(ACTIVE_URL, teamId, Long.MAX_VALUE)
                        .session(memberSession))
                .andExpect(status().isNotFound());
    }
}