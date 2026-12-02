package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StageProgressRepository
        extends JpaRepository<StageProgress, Long> {
}
