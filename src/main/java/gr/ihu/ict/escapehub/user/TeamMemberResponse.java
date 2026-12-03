package gr.ihu.ict.escapehub.user;


import gr.ihu.ict.escapehub.team.TeamMembership;
import java.time.Instant;

public record TeamMemberResponse(
        Long userId,
        String username,
        TeamRole role,
        Instant joinedAt
) {
    public static TeamMemberResponse from(TeamMembership membership) {
        return new TeamMemberResponse(
                membership.getUser().getId(),
                membership.getUser().getUsername(),
                TeamRole.valueOf(membership.getRole()),
                membership.getJoinedAt()
        );
    }
}