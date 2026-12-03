package gr.ihu.ict.escapehub.team.data;

import gr.ihu.ict.escapehub.team.Team;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository
        extends JpaRepository<Team, Long> {
    boolean existsByNameIgnoreCase(String name);

    boolean existsByInviteCode(String inviteCode);

    Optional<Team> findByInviteCodeIgnoreCase(String inviteCode);
}
