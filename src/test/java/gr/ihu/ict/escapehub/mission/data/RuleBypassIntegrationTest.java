package gr.ihu.ict.escapehub.mission.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class RuleBypassIntegrationTest {

    private static final String SECRET_TITLE =
            "SECRET_FINAL_STAGE_TITLE";

    private static final String SECRET_DESCRIPTION =
            "SECRET_FINAL_STAGE_DESCRIPTION";

    private static final String SECRET_QUESTION =
            "SECRET_PUZZLE_QUESTION";

    private static final String SECRET_CLUE =
            "SECRET_PUZZLE_CLUE";

    private static final String SECRET_ANSWER =
            "SECRET_FINAL_ANSWER";

    private static final String SECRET_ACTION =
            "SECRET_SEQUENCE_ACTION";

    private static final String SECRET_PART =
            "SECRET_COLLABORATIVE_PART";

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
    private PuzzleProgressRepository puzzleProgressRepository;

    @Autowired
    private EvidenceRepository evidenceRepository;

    @Autowired
    private FinalStageRuleRepository ruleRepository;

    @Autowired
    private FinalStageSubmissionRepository submissionRepository;

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private EntityManager entityManager;

    private MockHttpSession playerSession;

    private Long sessionId;
    private Long availableStageId;
    private Long lockedStageId;
    private Long externalPuzzleId;
    private Long sequentialPuzzleId;
    private Long collaborativePuzzleId;
    private Long evidenceId;

    @BeforeEach
    void setUp() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"bypassplayer",
                                  "email":"bypass@example.com",
                                  "password":"Password123!"
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "identifier":"bypassplayer",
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
                                        {"name":"Rule Bypass Team"}
                                        """))
                .andExpect(status().isCreated())
                .andReturn();

        Long teamId = objectMapper.readTree(
                teamResult.getResponse().getContentAsString()
        ).get("id").asLong();

        Team team = teamRepository.findById(teamId).orElseThrow();

        Mission mission = missionRepository.saveAndFlush(
                new Mission(
                        "SC-04 Rule Bypass Mission",
                        "Mission for backend access control tests"
                )
        );

        Route route = routeRepository.saveAndFlush(
                new Route(
                        mission,
                        "Required Route",
                        "Must be completed before the final stage"
                )
        );

        Stage availableStage = stageRepository.saveAndFlush(
                new Stage(
                        mission,
                        route,
                        false,
                        "Available Stage",
                        "Accessible stage"
                )
        );

        availableStageId = availableStage.getId();

        Stage lockedStage = stageRepository.saveAndFlush(
                new Stage(
                        mission,
                        null,
                        true,
                        SECRET_TITLE,
                        SECRET_DESCRIPTION
                )
        );

        lockedStageId = lockedStage.getId();

        externalPuzzleId = puzzleRepository.saveAndFlush(
                new Puzzle(
                        lockedStage,
                        "SECRET_EXTERNAL_PUZZLE",
                        SECRET_QUESTION,
                        "EXTERNAL_DATA",
                        Map.of(
                                "entityId", "Q47152",
                                "clue", SECRET_CLUE
                        )
                )
        ).getId();

        sequentialPuzzleId = puzzleRepository.saveAndFlush(
                new Puzzle(
                        lockedStage,
                        "SECRET_SEQUENTIAL_PUZZLE",
                        SECRET_QUESTION,
                        "SEQUENCE",
                        Map.of(
                                "actions",
                                List.of(SECRET_ACTION)
                        )
                )
        ).getId();

        collaborativePuzzleId = puzzleRepository.saveAndFlush(
                new Puzzle(
                        lockedStage,
                        "SECRET_COLLABORATIVE_PUZZLE",
                        SECRET_QUESTION,
                        "COLLABORATIVE",
                        Map.of(
                                "parts", Map.of(
                                        "PART_A", SECRET_PART,
                                        "PART_B", "SECRET_SECOND_PART"
                                ),
                                "clue", SECRET_CLUE
                        )
                )
        ).getId();

        evidenceId = evidenceRepository.saveAndFlush(
                new Evidence(
                        availableStage,
                        null,
                        "Required Evidence",
                        "Evidence from the required route"
                )
        ).getId();

        Route secondRoute = routeRepository.saveAndFlush(
                new Route(mission, "Second Route", "Second prerequisite")
        );

        stageRepository.saveAndFlush(
                new Stage(mission, secondRoute, false,
                        "Second Stage", "Second accessible stage")
        );

        FinalStageRule rule = new FinalStageRule(
                lockedStage,
                2,
                FinalStageCombinationMode.EXACT_ANSWER,
                SECRET_ANSWER,
                "-",
                false,
                true
        );

        rule.addRequiredRoute(
                new FinalStageRuleRoute(route, null, 1)
        );

        rule.addRequiredRoute(
                new FinalStageRuleRoute(secondRoute, null, 2)
        );

        ruleRepository.saveAndFlush(rule);

        MissionSession session =
                missionSessionService.startMission(team, mission);

        sessionId = session.getId();

        entityManager.flush();
        entityManager.clear();

        // Confirm that the user has a valid session and stage access.
        mockMvc.perform(get(
                        "/api/v1/sessions/{sessionId}/stages/{stageId}",
                        sessionId,
                        availableStageId)
                        .session(playerSession))
                .andExpect(status().isOk());

        assertProgressUnchanged();
    }

    @Test
    void sc04DirectRequestToLockedStageIsRejectedWithoutDataLeak()
            throws Exception {

        MvcResult result = mockMvc.perform(get(
                        "/api/v1/sessions/{sessionId}/stages/{stageId}",
                        sessionId,
                        lockedStageId)
                        .session(playerSession))
                .andExpect(status().isForbidden())
                .andReturn();

        assertNoDataLeak(result);
        assertProgressUnchanged();
    }

    @Test
    void sc04DirectExternalAnswerToLockedStageIsRejected()
            throws Exception {

        MvcResult result = mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/answer",
                        sessionId,
                        externalPuzzleId)
                        .session(playerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answer":"Mary Shelley"}
                                """))
                .andExpect(status().isForbidden())
                .andReturn();

        assertNoDataLeak(result);
        assertProgressUnchanged();
    }

    @Test
    void sc04DirectSequentialActionToLockedStageIsRejected()
            throws Exception {

        MvcResult result = mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/actions",
                        sessionId,
                        sequentialPuzzleId)
                        .session(playerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("action", SECRET_ACTION)
                        )))
                .andExpect(status().isForbidden())
                .andReturn();

        assertNoDataLeak(result);
        assertProgressUnchanged();
    }

    @Test
    void sc04DirectCollaborativeContributionIsRejected()
            throws Exception {

        MvcResult result = mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/contributions",
                        sessionId,
                        collaborativePuzzleId)
                        .session(playerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "partKey", "PART_A",
                                        "answer", SECRET_PART
                                )
                        )))
                .andExpect(status().isForbidden())
                .andReturn();

        assertNoDataLeak(result);
        assertProgressUnchanged();
    }

    @Test
    void sc04DirectCollaborativeStatusRequestIsRejected()
            throws Exception {

        MvcResult result = mockMvc.perform(get(
                        "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/contributions",
                        sessionId,
                        collaborativePuzzleId)
                        .session(playerSession))
                .andExpect(status().isForbidden())
                .andReturn();

        assertNoDataLeak(result);
        assertProgressUnchanged();
    }

    @Test
    void sc04PrematureFinalSubmissionIsRejectedEvenWithCorrectAnswer()
            throws Exception {

        MvcResult result = mockMvc.perform(post(
                        "/api/v1/sessions/{sessionId}/final-stage/{finalStageId}/submit",
                        sessionId,
                        lockedStageId)
                        .session(playerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "evidenceIds", List.of(evidenceId),
                                        "answer", SECRET_ANSWER
                                )
                        )))
                .andReturn();

        assertThat(result.getResponse().getStatus())
                .isIn(403, 409);

        assertNoDataLeak(result);
        assertProgressUnchanged();
    }

    private void assertNoDataLeak(MvcResult result)
            throws Exception {

        String body = result.getResponse().getContentAsString();

        assertThat(body).doesNotContain(
                SECRET_TITLE,
                SECRET_DESCRIPTION,
                SECRET_QUESTION,
                SECRET_CLUE,
                SECRET_ANSWER,
                SECRET_ACTION,
                SECRET_PART,
                "SECRET_SECOND_PART",
                "SECRET_EXTERNAL_PUZZLE",
                "SECRET_SEQUENTIAL_PUZZLE",
                "SECRET_COLLABORATIVE_PUZZLE",
                "Q47152",
                "\"configuration\"",
                "\"question\"",
                "\"expectedAnswer\"",
                "\"clue\"",
                "\"description\"",
                "\"solved\"",
                "\"currentStep\""
        );
    }

    private void assertProgressUnchanged() {

        entityManager.flush();
        entityManager.clear();

        assertThat(stageProgressRepository
                .findBySessionIdAndStageId(
                        sessionId, lockedStageId)
                .orElseThrow()
                .getAccessState())
                .isEqualTo(StageState.LOCKED);

        assertThat(stageProgressRepository
                .findBySessionIdAndStageId(
                        sessionId, availableStageId)
                .orElseThrow()
                .getAccessState())
                .isEqualTo(StageState.AVAILABLE);

        assertThat(puzzleProgressRepository
                .findBySessionIdAndPuzzleId(
                        sessionId, externalPuzzleId))
                .isEmpty();

        assertThat(puzzleProgressRepository
                .findBySessionIdAndPuzzleId(
                        sessionId, sequentialPuzzleId))
                .isEmpty();

        assertThat(puzzleProgressRepository
                .findBySessionIdAndPuzzleId(
                        sessionId, collaborativePuzzleId))
                .isEmpty();

        assertThat(submissionRepository
                .existsBySessionIdAndFinalStageIdAndCorrectTrue(
                        sessionId, lockedStageId))
                .isFalse();

        MissionSession session =
                sessionRepository.findById(sessionId).orElseThrow();

        assertThat(session.getStatus())
                .isEqualTo("IN_PROGRESS");

        assertThat(session.getCompletedAt())
                .isNull();
    }
}
