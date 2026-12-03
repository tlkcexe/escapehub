package gr.ihu.ict.escapehub.team.data;

import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.TeamMembership;
import gr.ihu.ict.escapehub.team.TeamMembershipId;
import gr.ihu.ict.escapehub.user.User;
import gr.ihu.ict.escapehub.user.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TeamMembershipIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMembershipRepository membershipRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndRetrieveTeamMembership() {

        // 1. Create a user
        User user = userRepository.saveAndFlush(
                new User(
                        "test_member",
                        "test_member@example.com",
                        "test-password-hash"
                )
        );

        // 2. Create a team
        Team team = teamRepository.saveAndFlush(
                new Team(
                        "Test Team",
                        "TEST-INVITE-001"
                )
        );

        // 3. Add user to the team
        TeamMembership membership =
                new TeamMembership(
                        team,
                        user,
                        "MEMBER"
                );

        membershipRepository.saveAndFlush(membership);

        // 4. Build composite primary key
        TeamMembershipId membershipId =
                new TeamMembershipId(
                        team.getId(),
                        user.getId()
                );

        // 5. Clear persistence context
        entityManager.flush();
        entityManager.clear();

        // 6. Retrieve membership from database
        TeamMembership retrieved =
                membershipRepository.findById(membershipId)
                        .orElseThrow();

        // 7. Verify data
        assertThat(retrieved.getRole())
                .isEqualTo("MEMBER");

        assertThat(retrieved.getTeam().getId())
                .isEqualTo(team.getId());

        assertThat(retrieved.getUser().getId())
                .isEqualTo(user.getId());

        assertThat(retrieved.getJoinedAt())
                .isNotNull();

        assertThat(
                membershipRepository.findByTeamId(team.getId())
        ).hasSize(1);

        assertThat(
                membershipRepository.findByUserId(user.getId())
        ).hasSize(1);
    }
}
