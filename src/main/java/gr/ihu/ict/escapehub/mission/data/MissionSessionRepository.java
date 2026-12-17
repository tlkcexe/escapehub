package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MissionSessionRepository
        extends JpaRepository<MissionSession, Long> {

    boolean existsByTeamIdAndMissionIdAndStatus(
            Long teamId,
            Long missionId,
            String status
    );

    Optional<MissionSession> findByTeamIdAndMissionIdAndStatus(
            Long teamId,
            Long missionId,
            String status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT session FROM MissionSession session WHERE session.id = :sessionId")
    Optional<MissionSession> findByIdForUpdate(
            @Param("sessionId") Long sessionId
    );
}
