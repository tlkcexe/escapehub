
package gr.ihu.ict.escapehub.team.data;

import gr.ihu.ict.escapehub.team.TeamMembership;
import gr.ihu.ict.escapehub.team.TeamMembershipId;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TeamMembershipRepository
        extends JpaRepository<TeamMembership, TeamMembershipId> {

    @Query("SELECT m FROM TeamMembership m WHERE m.team.id = :teamId")
    List<TeamMembership> findByTeamId(@Param("teamId") Long teamId);

    @Query("SELECT m FROM TeamMembership m WHERE m.user.id = :userId")
    List<TeamMembership> findByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
            FROM TeamMembership m
            WHERE m.team.id = :teamId
              AND m.user.id = :userId
            """)
    boolean existsMembership(
            @Param("teamId") Long teamId,
            @Param("userId") Long userId
    );
}
