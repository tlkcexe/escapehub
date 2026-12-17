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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    @Autowired
    private CollectedEvidenceRepository collectedEvidenceRepository;

    private User firstMember;
    private User secondMember;
    private User outsider;
    private MissionSession missionSession;
    private Evidence evidence;
    private Evidence secondEvidence;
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

        secondEvidence = evidenceRepository.saveAndFlush(
                new Evidence(stage, null,
                        "Historical Photograph", "Another important clue")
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

    private int[] performConcurrentAdds(
            Long firstEvidenceId,
            Long secondEvidenceId
    ) throws Exception {
        MockHttpSession firstSession = login(firstMember);
        MockHttpSession secondSession = login(secondMember);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Integer> firstResult = executor.submit(
                    () -> performAddRequest(
                            firstSession, firstEvidenceId, ready, start
                    )
            );
            Future<Integer> secondResult = executor.submit(
                    () -> performAddRequest(
                            secondSession, secondEvidenceId, ready, start
                    )
            );

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both requests should be ready before they are released."
            );
            start.countDown();

            return new int[] {
                    firstResult.get(30, TimeUnit.SECONDS),
                    secondResult.get(30, TimeUnit.SECONDS)
            };
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private int performAddRequest(
            MockHttpSession session,
            Long evidenceId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws Exception {
        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "Timed out waiting for the concurrent request start."
            );
        }

        return mockMvc.perform(
                        post(journalUrl())
                                .session(session)
                                .contentType("application/json")
                                .content(evidenceBody(evidenceId))
                )
                .andReturn()
                .getResponse()
                .getStatus();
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

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentRequestsAddDifferentEvidenceWithoutLosingUpdates()
            throws Exception {
        int[] responseStatuses = performConcurrentAdds(
                evidence.getId(),
                secondEvidence.getId()
        );

        assertEquals(HttpStatus.CREATED.value(), responseStatuses[0]);
        assertEquals(HttpStatus.CREATED.value(), responseStatuses[1]);
        assertEquals(
                2,
                collectedEvidenceRepository.findBySessionId(
                        missionSession.getId()
                ).size()
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentRequestsForSameEvidenceCreateOnlyOneEntry()
            throws Exception {
        int[] responseStatuses = performConcurrentAdds(
                evidence.getId(),
                evidence.getId()
        );

        assertTrue(
                (responseStatuses[0] == HttpStatus.CREATED.value()
                        && responseStatuses[1] == HttpStatus.CONFLICT.value())
                        || (responseStatuses[1] == HttpStatus.CREATED.value()
                        && responseStatuses[0] == HttpStatus.CONFLICT.value()),
                "Exactly one request should succeed and the other should conflict."
        );
        assertEquals(
                1,
                collectedEvidenceRepository.findBySessionId(
                        missionSession.getId()
                ).size()
        );
    }
}
