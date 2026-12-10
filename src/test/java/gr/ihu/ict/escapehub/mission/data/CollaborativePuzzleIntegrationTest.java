package gr.ihu.ict.escapehub.mission.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.engine.StageState;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import jakarta.persistence.EntityManager;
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
class CollaborativePuzzleIntegrationTest {

    private static final String CONTRIBUTIONS_URL =
            "/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/contributions";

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
    private PuzzleRepository puzzleRepository;

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private EntityManager entityManager;

    private MockHttpSession playerOneSession;
    private MockHttpSession playerTwoSession;
    private Long sessionId;
    private Long stageId;
    private Long lockedStageId;
    private Long puzzleId;
    private Long lockedPuzzleId;

    private MockHttpSession registerAndLogin(String username, String email) throws Exception {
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
        playerOneSession = registerAndLogin("collabuser1", "collab1@example.com");
        playerTwoSession = registerAndLogin("collabuser2", "collab2@example.com");

        MvcResult teamResult = mockMvc.perform(post("/api/v1/teams")
                        .session(playerOneSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Collab Team\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode teamNode = objectMapper.readTree(teamResult.getResponse().getContentAsString());
        Long teamId = teamNode.get("id").asLong();
        String inviteCode = teamNode.get("inviteCode").asText();

        mockMvc.perform(post("/api/v1/teams/join")
                        .session(playerTwoSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(status().isOk());

        Team team = teamRepository.findById(teamId).orElseThrow();
        Mission mission = missionRepository.saveAndFlush(
                new Mission("Collab Mission", "Mission with collaborative puzzle")
        );

        Stage availableStage = stageRepository.saveAndFlush(
                new Stage(mission, null, false, "Collab Stage", "Stage description")
        );
        stageId = availableStage.getId();

        Stage lockedStage = stageRepository.saveAndFlush(
                new Stage(mission, null, true, "Locked Final Stage", "Final description")
        );
        lockedStageId = lockedStage.getId();

        Map<String, Object> config = Map.of(
                "parts", Map.of(
                        "PART_A", "1816",
                        "PART_B", "Villa Diodati"
                ),
                "clue", "Οι δύο μαρτυρίες επιβεβαιώθηκαν."
        );

        Puzzle puzzle = puzzleRepository.saveAndFlush(
                new Puzzle(
                        availableStage,
                        "Συνεργατικός Γρίφος",
                        "Υποβάλετε τα δύο στοιχεία από δύο διαφορετικά μέλη.",
                        "COLLABORATIVE",
                        config
                )
        );
        puzzleId = puzzle.getId();

        Puzzle lockedPuzzle = puzzleRepository.saveAndFlush(
                new Puzzle(
                        lockedStage,
                        "Κλειδωμένος Γρίφος",
                        "Κλειδωμένη ερώτηση",
                        "COLLABORATIVE",
                        config
                )
        );
        lockedPuzzleId = lockedPuzzle.getId();

        MissionSession session = missionSessionService.startMission(team, mission);
        sessionId = session.getId();

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void sc06SameUserSubmittingBothPartsIsRejectedAndOnlySecondUserCompletesStage() throws Exception {
        // 1. Ο 1ος χρήστης υποβάλλει το PART_A -> αποθηκεύεται, αλλά ο γρίφος μένει ανοιχτός
        mockMvc.perform(post(CONTRIBUTIONS_URL, sessionId, puzzleId)
                        .session(playerOneSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partKey\":\"PART_A\",\"answer\":\"1816\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.solved").value(false))
                .andExpect(jsonPath("$.pendingParts[0]").value("PART_B"));

        entityManager.flush();
        entityManager.clear();

        // 2. SC-06: Ο ίδιος χρήστης προσπαθεί να υποβάλει και το PART_B -> 409 Conflict
        mockMvc.perform(post(CONTRIBUTIONS_URL, sessionId, puzzleId)
                        .session(playerOneSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partKey\":\"PART_B\",\"answer\":\"Villa Diodati\"}"))
                .andExpect(status().isConflict());

        StageProgress midProgress = stageProgressRepository
                .findBySessionIdAndStageId(sessionId, stageId)
                .orElseThrow();
        assertThat(midProgress.getAccessState()).isEqualTo(StageState.AVAILABLE);

        // 3. Ο 2ος χρήστης υποβάλλει λανθασμένη απάντηση -> ο γρίφος μένει ανοιχτός
        mockMvc.perform(post(CONTRIBUTIONS_URL, sessionId, puzzleId)
                        .session(playerTwoSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partKey\":\"PART_B\",\"answer\":\"Wrong Place\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.solved").value(false));

        // 4. Ο 2ος χρήστης υποβάλλει σωστή απάντηση στο PART_B -> ολοκλήρωση γρίφου & σταδίου
        mockMvc.perform(post(CONTRIBUTIONS_URL, sessionId, puzzleId)
                        .session(playerTwoSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partKey\":\"PART_B\",\"answer\":\"Villa Diodati\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.solved").value(true))
                .andExpect(jsonPath("$.pendingParts").isEmpty())
                .andExpect(jsonPath("$.clue").value("Οι δύο μαρτυρίες επιβεβαιώθηκαν."));

        entityManager.flush();
        entityManager.clear();

        StageProgress finalProgress = stageProgressRepository
                .findBySessionIdAndStageId(sessionId, stageId)
                .orElseThrow();
        assertThat(finalProgress.getAccessState()).isEqualTo(StageState.COMPLETED);
    }

    @Test
    void lockedStageAndUnauthorizedUsersAreRejected() throws Exception {
        mockMvc.perform(post(CONTRIBUTIONS_URL, sessionId, lockedPuzzleId)
                        .session(playerOneSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partKey\":\"PART_A\",\"answer\":\"1816\"}"))
                .andExpect(status().isForbidden());

        MockHttpSession outsider = registerAndLogin("outsidercollab", "outsiderc@example.com");
        mockMvc.perform(get(CONTRIBUTIONS_URL, sessionId, puzzleId)
                        .session(outsider))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(CONTRIBUTIONS_URL, sessionId, puzzleId))
                .andExpect(status().isUnauthorized());
    }
}