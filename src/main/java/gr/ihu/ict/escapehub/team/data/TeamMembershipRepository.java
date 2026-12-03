
package gr.ihu.ict.escapehub.team.data;

import gr.ihu.ict.escapehub.team.TeamMembership;
import gr.ihu.ict.escapehub.team.TeamMembershipId;
import java.util.Optional;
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

    boolean existsByIdTeamIdAndIdUserId(Long teamId, Long userId);

    Optional<TeamMembership> findByIdTeamIdAndIdUserId(Long teamId, Long userId);

    @Query("SELECT m FROM TeamMembership m JOIN FETCH m.user WHERE m.team.id = :teamId ORDER BY m.joinedAt ASC")
    List<TeamMembership> findAllByTeamIdWithUser(@Param("teamId") Long teamId);

    @Query("SELECT m FROM TeamMembership m JOIN FETCH m.team WHERE m.user.id = :userId ORDER BY m.joinedAt ASC")
    List<TeamMembership> findAllByUserIdWithTeam(@Param("userId") Long userId);
}
