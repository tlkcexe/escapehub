package gr.ihu.ict.escapehub.team.data;

import gr.ihu.ict.escapehub.team.Team;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository
        extends JpaRepository<Team, Long> {
}
