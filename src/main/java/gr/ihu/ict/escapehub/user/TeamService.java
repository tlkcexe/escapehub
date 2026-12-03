package gr.ihu.ict.escapehub.user;

import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.TeamMembership;
import gr.ihu.ict.escapehub.team.data.TeamMembershipRepository;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeamService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int INVITE_CODE_LENGTH = 8;

    private final TeamRepository teamRepository;
    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public TeamService(
            TeamRepository teamRepository,
            TeamMembershipRepository membershipRepository,
            UserRepository userRepository
    ) {
        this.teamRepository = teamRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TeamResponse createTeam(String username, CreateTeamRequest request) {
        User creator = getUserOrThrow(username);
        String normalizedName = request.name().trim();

        if (teamRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateTeamException("Υπάρχει ήδη ομάδα με αυτό το όνομα.");
        }

        String inviteCode = generateUniqueInviteCode();
        Team savedTeam = teamRepository.save(new Team(normalizedName, inviteCode));

        TeamMembership creatorMembership = new TeamMembership(savedTeam, creator, TeamRole.CREATOR.name());
        membershipRepository.save(creatorMembership);

        return TeamResponse.from(savedTeam, TeamRole.CREATOR, List.of(creatorMembership));
    }

    @Transactional
    public TeamResponse joinTeam(String username, JoinTeamRequest request) {
        User user = getUserOrThrow(username);
        String normalizedCode = request.inviteCode().trim().toUpperCase(Locale.ROOT);

        Team team = teamRepository.findByInviteCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new InvalidInviteCodeException("Ο κωδικός πρόσκλησης δεν είναι έγκυρος."));

        if (membershipRepository.existsByIdTeamIdAndIdUserId(team.getId(), user.getId())) {
            throw new DuplicateTeamException("Είστε ήδη μέλος αυτής της ομάδας.");
        }

        TeamMembership membership = new TeamMembership(team, user, TeamRole.MEMBER.name());
        membershipRepository.save(membership);

        List<TeamMembership> allMembers = membershipRepository.findAllByTeamIdWithUser(team.getId());
        return TeamResponse.from(team, TeamRole.MEMBER, allMembers);
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> getMyTeams(String username) {
        User user = getUserOrThrow(username);
        List<TeamMembership> myMemberships = membershipRepository.findAllByUserIdWithTeam(user.getId());

        return myMemberships.stream()
                .map(tm -> {
                    Team team = tm.getTeam();
                    List<TeamMembership> members = membershipRepository.findAllByTeamIdWithUser(team.getId());
                    return TeamResponse.from(team, TeamRole.valueOf(tm.getRole()), members);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public TeamResponse getTeamDetails(String username, Long teamId) {
        User user = getUserOrThrow(username);
        TeamMembership myMembership = membershipRepository.findByIdTeamIdAndIdUserId(teamId, user.getId())
                .orElseThrow(() -> new TeamAccessDeniedException("Δεν έχετε πρόσβαση σε αυτή την ομάδα."));

        Team team = myMembership.getTeam();
        List<TeamMembership> members = membershipRepository.findAllByTeamIdWithUser(team.getId());
        return TeamResponse.from(team, TeamRole.valueOf(myMembership.getRole()), members);
    }

    private User getUserOrThrow(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new InvalidCredentialsException("Ο χρήστης δεν βρέθηκε."));
    }

    private String generateUniqueInviteCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(INVITE_CODE_LENGTH);
            for (int i = 0; i < INVITE_CODE_LENGTH; i++) {
                int index = secureRandom.nextInt(CODE_ALPHABET.length());
                sb.append(CODE_ALPHABET.charAt(index));
            }
            String candidate = sb.toString();
            if (!teamRepository.existsByInviteCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Αδυναμία παραγωγής μοναδικού κωδικού πρόσκλησης.");
    }
}