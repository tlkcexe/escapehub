package gr.ihu.ict.escapehub.user;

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
                membership.getRole(),
                membership.getJoinedAt()
        );
    }
}