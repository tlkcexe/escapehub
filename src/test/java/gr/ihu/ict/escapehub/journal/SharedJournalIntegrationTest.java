package gr.ihu.ict.escapehub.journal;

import gr.ihu.ict.escapehub.mission.data.EvidenceRepository;
import gr.ihu.ict.escapehub.mission.data.MissionRepository;
import gr.ihu.ict.escapehub.mission.data.MissionSessionRepository;
import gr.ihu.ict.escapehub.mission.data.StageRepository;
import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.TeamMembership;
import gr.ihu.ict.escapehub.team.data.TeamMembershipRepository;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import gr.ihu.ict.escapehub.user.User;
import gr.ihu.ict.escapehub.user.UserRepository;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SharedJournalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMembershipRepository membershipRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private MissionSessionRepository sessionRepository;

    @Autowired
    private StageRepository stageRepository;

    @Autowired
    private EvidenceRepository evidenceRepository;

    private User firstMember;
    private User secondMember;
    private User outsider;
    private MissionSession missionSession;
    private Evidence evidence;
    private Evidence otherMissionEvidence;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String passwordHash = passwordEncoder.encode("TestPassword123!");

        firstMember = userRepository.saveAndFlush(
                new User("member1_" + suffix,
                        "member1_" + suffix + "@test.local",
                        passwordHash)
        );

        secondMember = userRepository.saveAndFlush(
                new User("member2_" + suffix,
                        "member2_" + suffix + "@test.local",
                        passwordHash)
        );

        outsider = userRepository.saveAndFlush(
                new User("outsider_" + suffix,
                        "outsider_" + suffix + "@test.local",
                        passwordHash)
        );

        Team team = teamRepository.saveAndFlush(
                new Team("Test Team " + suffix, "CODE_" + suffix)
        );

        membershipRepository.saveAndFlush(
                new TeamMembership(team, firstMember, "MEMBER")
        );

        membershipRepository.saveAndFlush(
                new TeamMembership(team, secondMember, "MEMBER")
        );

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Villa Diodati", "Test mission")
        );

        missionSession = sessionRepository.saveAndFlush(
                new MissionSession(team, mission)
        );

        Stage stage = stageRepository.saveAndFlush(
                new Stage(mission, null, false,
                        "First Stage", "Test stage")
        );

        evidence = evidenceRepository.saveAndFlush(
                new Evidence(stage, null,
                        "Historical Letter", "Important clue")
        );

        Mission otherMission = missionRepository.saveAndFlush(
                new Mission("Other Mission", "Different mission")
        );

        Stage otherStage = stageRepository.saveAndFlush(
                new Stage(otherMission, null, false,
                        "Other Stage", "Different stage")
        );

        otherMissionEvidence = evidenceRepository.saveAndFlush(
                new Evidence(otherStage, null,
                        "Other Evidence", "Different clue")
        );
    }

    private MockHttpSession login(User user) throws Exception {
        return (MockHttpSession) mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType("application/json")
                                .content("""
                                {
                                  "identifier": "%s",
                                  "password": "TestPassword123!"
                                }
                                """.formatted(user.getUsername()))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession(false);
    }

    private String journalUrl() {
        return "/api/v1/sessions/"
                + missionSession.getId()
                + "/journal";
    }

    private String evidenceBody(Long evidenceId) {
        return """
                {"evidenceId": %d}
                """.formatted(evidenceId);
    }

    @Test
    void unauthenticatedUserCannotReadJournal() throws Exception {
        mockMvc.perform(get(journalUrl()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void memberCanAddEvidence() throws Exception {
        MockHttpSession memberSession = login(firstMember);

        mockMvc.perform(
                        post(journalUrl())
                                .session(memberSession)
                                .contentType("application/json")
                                .content(evidenceBody(evidence.getId()))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Historical Letter"))
                .andExpect(jsonPath("$.evidenceId")
                        .value(evidence.getId()));
    }

    @Test
    void secondMemberCanReadSharedEvidence() throws Exception {
        MockHttpSession firstSession = login(firstMember);

        mockMvc.perform(
                        post(journalUrl())
                                .session(firstSession)
                                .contentType("application/json")
                                .content(evidenceBody(evidence.getId()))
                )
                .andExpect(status().isCreated());

        MockHttpSession secondSession = login(secondMember);

        mockMvc.perform(
                        get(journalUrl()).session(secondSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title")
                        .value("Historical Letter"));
    }

    @Test
    void outsiderCannotReadJournal() throws Exception {
        MockHttpSession outsiderSession = login(outsider);

        mockMvc.perform(
                        get(journalUrl()).session(outsiderSession)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void outsiderCannotAddEvidence() throws Exception {
        MockHttpSession outsiderSession = login(outsider);

        mockMvc.perform(
                        post(journalUrl())
                                .session(outsiderSession)
                                .contentType("application/json")
                                .content(evidenceBody(evidence.getId()))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateEvidenceReturnsConflict() throws Exception {
        MockHttpSession memberSession = login(firstMember);

        mockMvc.perform(
                        post(journalUrl())
                                .session(memberSession)
                                .contentType("application/json")
                                .content(evidenceBody(evidence.getId()))
                )
                .andExpect(status().isCreated());

        mockMvc.perform(
                        post(journalUrl())
                                .session(memberSession)
                                .contentType("application/json")
                                .content(evidenceBody(evidence.getId()))
                )
                .andExpect(status().isConflict());
    }

    @Test
    void evidenceFromDifferentMissionIsRejected() throws Exception {
        MockHttpSession memberSession = login(firstMember);

        mockMvc.perform(
                        post(journalUrl())
                                .session(memberSession)
                                .contentType("application/json")
                                .content(evidenceBody(otherMissionEvidence.getId()))
                )
                .andExpect(status().isBadRequest());
    }
}
