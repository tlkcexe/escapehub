package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.Route;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RouteRepository
        extends JpaRepository<Route, Long> {

    List<Route> findByMissionId(Long missionId);
}