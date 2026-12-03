package gr.ihu.ict.escapehub.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeamMembershipRepository extends JpaRepository<TeamMembership, TeamMembershipId> {

    boolean existsByIdUserIdAndIdTeamId(Long userId, Long teamId);

    Optional<TeamMembership> findByIdUserIdAndIdTeamId(Long userId, Long teamId);

    @Query("SELECT tm FROM TeamMembership tm JOIN FETCH tm.team WHERE tm.user.id = :userId ORDER BY tm.joinedAt DESC")
    List<TeamMembership> findAllByUserIdWithTeam(@Param("userId") Long userId);

    @Query("SELECT tm FROM TeamMembership tm JOIN FETCH tm.user WHERE tm.team.id = :teamId ORDER BY tm.joinedAt ASC")
    List<TeamMembership> findAllByTeamIdWithUser(@Param("teamId") Long teamId);
}
