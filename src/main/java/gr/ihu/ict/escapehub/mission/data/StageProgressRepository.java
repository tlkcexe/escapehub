package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StageProgressRepository
        extends JpaRepository<StageProgress, Long> {

    Optional<StageProgress> findBySessionIdAndStageId(
            Long sessionId, Long stageId);

    List<StageProgress> findBySessionIdAndStageRouteId(
            Long sessionId, Long routeId);
}