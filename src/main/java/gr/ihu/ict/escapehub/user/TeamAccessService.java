package gr.ihu.ict.escapehub.user;

import gr.ihu.ict.escapehub.team.TeamMembership;
import gr.ihu.ict.escapehub.team.data.TeamMembershipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeamAccessService {

    private final UserRepository userRepository;
    private final TeamMembershipRepository membershipRepository;

    public TeamAccessService(
            UserRepository userRepository,
            TeamMembershipRepository membershipRepository
    ) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public User requireTeamMember(String username, Long teamId) {
        User user = getUserOrThrow(username);
        boolean isMember = membershipRepository.existsByIdTeamIdAndIdUserId(teamId, user.getId());
        if (!isMember) {
            throw new TeamAccessDeniedException(
                    "Δεν έχετε δικαίωμα πρόσβασης στους πόρους αυτής της ομάδας."
            );
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User requireTeamCreator(String username, Long teamId) {
        User user = getUserOrThrow(username);
        TeamMembership membership = membershipRepository
                .findByIdTeamIdAndIdUserId(teamId, user.getId())
                .orElseThrow(() -> new TeamAccessDeniedException(
                        "Δεν έχετε δικαίωμα πρόσβασης στους πόρους αυτής της ομάδας."
                ));

        if (!TeamRole.CREATOR.name().equals(membership.getRole())) {
            throw new TeamAccessDeniedException(
                    "Μόνο ο δημιουργός της ομάδας έχει δικαίωμα για αυτή την ενέργεια."
            );
        }
        return user;
    }

    private User getUserOrThrow(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new InvalidCredentialsException("Απαιτείται σύνδεση."));
    }
}