package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuzzleProgressRepository
        extends JpaRepository<PuzzleProgress, Long> {
}
