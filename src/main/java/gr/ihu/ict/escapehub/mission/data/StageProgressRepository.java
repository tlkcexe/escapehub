package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StageProgressRepository
        extends JpaRepository<StageProgress, Long> {

    Optional<StageProgress> findBySessionIdAndStageId(
            Long sessionId, Long stageId);

    List<StageProgress> findBySessionIdAndStageRouteId(
            Long sessionId, Long routeId);

    List<StageProgress> findBySessionId(Long sessionId);
}