package gr.ihu.ict.escapehub.mission.data;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import jakarta.persistence.EntityManager;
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
class StageControllerIntegrationTest {

    private static final String STAGE_URL =
            "/api/v1/sessions/{sessionId}/stages/{stageId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private StageProgressRepository stageProgressRepository;

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private EntityManager entityManager;

    private MockHttpSession memberSession;
    private Long missionSessionId;
    private Long availableStageId;
    private Long lockedStageId;
    private Long unrelatedStageId;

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
                "stageplayer", "stageplayer@example.com");

        MvcResult teamResult = mockMvc.perform(post("/api/v1/teams")
                        .session(memberSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Stage Test Team\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        Long teamId = objectMapper
                .readTree(teamResult.getResponse().getContentAsString())
                .get("id").asLong();

        Team team = teamRepository.findById(teamId).orElseThrow();

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Stage Test Mission", "Test description")
        );

        Stage availableStage = stageRepository.saveAndFlush(
                new Stage(
                        mission, null, false,
                        "Available Stage", "Available description"
                )
        );

        Stage lockedStage = stageRepository.saveAndFlush(
                new Stage(
                        mission, null, true,
                        "Secret Final Stage", "Secret description"
                )
        );

        MissionSession session =
                missionSessionService.startMission(team, mission);

        Mission unrelatedMission = missionRepository.saveAndFlush(
                new Mission("Unrelated Mission", "Another mission")
        );

        Stage unrelatedStage = stageRepository.saveAndFlush(
                new Stage(
                        unrelatedMission, null, true,
                        "Unrelated Stage", "Unrelated description"
                )
        );

        missionSessionId = session.getId();
        availableStageId = availableStage.getId();
        lockedStageId = lockedStage.getId();
        unrelatedStageId = unrelatedStage.getId();

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void availableStageReturnsOk() throws Exception {
        mockMvc.perform(get(
                        STAGE_URL, missionSessionId, availableStageId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Available Stage"))
                .andExpect(jsonPath("$.description")
                        .value("Available description"));
    }

    @Test
    void completedStageReturnsOk() throws Exception {

        StageProgress progress = stageProgressRepository
                .findBySessionIdAndStageId(
                        missionSessionId, availableStageId)
                .orElseThrow();

        progress.complete();
        stageProgressRepository.saveAndFlush(progress);

        mockMvc.perform(get(
                        STAGE_URL, missionSessionId, availableStageId)
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Available Stage"));
    }

    @Test
    void lockedStageReturnsForbiddenWithoutStageData() throws Exception {
        mockMvc.perform(get(
                        STAGE_URL, missionSessionId, lockedStageId)
                        .session(memberSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.title").doesNotExist())
                .andExpect(jsonPath("$.description").doesNotExist())
                .andExpect(jsonPath("$.puzzles").doesNotExist())
                .andExpect(jsonPath("$.isFinal").doesNotExist());
    }

    @Test
    void nonMemberReturnsForbidden() throws Exception {

        MockHttpSession outsiderSession = registerAndLogin(
                "outsider", "outsider@example.com");

        mockMvc.perform(get(
                        STAGE_URL, missionSessionId, availableStageId)
                        .session(outsiderSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").doesNotExist())
                .andExpect(jsonPath("$.description").doesNotExist());
    }

    @Test
    void unauthenticatedRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get(
                        STAGE_URL, missionSessionId, availableStageId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unrelatedStageReturnsForbidden() throws Exception {
        mockMvc.perform(get(
                        STAGE_URL, missionSessionId, unrelatedStageId)
                        .session(memberSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").doesNotExist())
                .andExpect(jsonPath("$.description").doesNotExist());
    }
}