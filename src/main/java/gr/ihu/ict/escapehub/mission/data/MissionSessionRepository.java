package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MissionSessionRepository
        extends JpaRepository<MissionSession, Long> {

    boolean existsByTeamIdAndMissionIdAndStatus(
            Long teamId,
            Long missionId,
            String status
    );
    java.util.Optional<MissionSession>
    findByTeamIdAndMissionIdAndStatus(
            Long teamId,
            Long missionId,
            String status
    );
}