package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MissionSessionRepository
        extends JpaRepository<MissionSession, Long> {

    boolean existsByTeam_IdAndMission_IdAndStatus(
            Long teamId,
            Long missionId,
            String status
    );
}