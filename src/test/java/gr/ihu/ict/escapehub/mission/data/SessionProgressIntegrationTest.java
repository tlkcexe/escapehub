package gr.ihu.ict.escapehub.mission.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.journal.CollectedEvidence;
import gr.ihu.ict.escapehub.journal.CollectedEvidenceRepository;
import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.TeamMembership;
import gr.ihu.ict.escapehub.team.data.TeamMembershipRepository;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import gr.ihu.ict.escapehub.user.LoginRequest;
import gr.ihu.ict.escapehub.user.RegisterRequest;
import gr.ihu.ict.escapehub.user.User;
import gr.ihu.ict.escapehub.user.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.Map;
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

@AutoConfigureMockMvc
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SessionProgressIntegrationTest {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMembershipRepository teamMembershipRepository;

    @Autowired
    private UserRepository userRepository;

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

    @Autowired
    private MissionSessionService missionSessionService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    @Test
    void shouldStartMissionAndRecordStartTime() {
        Team team = teamRepository.saveAndFlush(
                new Team("Team Start", "INVITE-START-001")
        );

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Starting Mission", "Test mission")
        );

        MissionSession session =
                missionSessionService.startMission(team, mission);

        assertThat(session.getId()).isNotNull();
        assertThat(session.getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(session.getStartedAt()).isNotNull();
    }

    @Test
    void shouldNotAllowSecondActiveSessionForSameTeamAndMission() {
        Team team = teamRepository.saveAndFlush(
                new Team("Team Duplicate", "INVITE-DUPLICATE-001")
        );

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Duplicate Mission", "Test mission")
        );

        missionSessionService.startMission(team, mission);

        assertThatThrownBy(() ->
                missionSessionService.startMission(team, mission)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldStartMissionThroughEndpoint() throws Exception {
        Team team = teamRepository.saveAndFlush(
                new Team("Team Endpoint", "INVITE-ENDPOINT-001")
        );

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Endpoint Mission", "Test mission")
        );

        RegisterRequest register = new RegisterRequest(
                "endpointuser",
                "endpoint@example.com",
                "strongPass1"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        User endpointUser = userRepository.findByUsernameIgnoreCase("endpointuser").orElseThrow();
        teamMembershipRepository.saveAndFlush(
                new TeamMembership(team, endpointUser, "CREATOR")
        );

        LoginRequest login = new LoginRequest("endpointuser", "strongPass1");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(post(
                        "/api/v1/teams/{teamId}/missions/{missionId}/start",
                        team.getId(),
                        mission.getId()
                ).session(session))
                .andExpect(status().isCreated());
    }
}