package gr.ihu.ict.escapehub.user;

import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.TeamMembership;
import java.time.Instant;
import java.util.List;

public record TeamResponse(
        Long id,
        String name,
        String inviteCode,
        TeamRole myRole,
        Instant createdAt,
        List<TeamMemberResponse> members
) {
    public static TeamResponse from(Team team, TeamRole myRole, List<TeamMembership> memberships) {
        List<TeamMemberResponse> memberResponses = memberships.stream()
                .map(TeamMemberResponse::from)
                .toList();
        return new TeamResponse(
                team.getId(),
                team.getName(),
                team.getInviteCode(),
                myRole,
                team.getCreatedAt(),
                memberResponses
        );
    }
    public TeamResponse {
        members = members == null ? List.of() : List.copyOf(members);
    }
}