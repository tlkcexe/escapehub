package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuzzleRepository
        extends JpaRepository<Puzzle, Long> {

    List<Puzzle> findByStageId(Long stageId);
}