package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.Stage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StageRepository
        extends JpaRepository<Stage, Long> {

    List<Stage> findByMissionId(Long missionId);

    List<Stage> findByRouteId(Long routeId);
}