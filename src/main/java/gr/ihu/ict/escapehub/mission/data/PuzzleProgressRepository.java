package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuzzleProgressRepository
        extends JpaRepository<PuzzleProgress, Long> {

    Optional<PuzzleProgress> findBySessionIdAndPuzzleId(
            Long sessionId,
            Long puzzleId
    );

    long countBySessionIdAndPuzzleStageIdAndSolvedTrue(
            Long sessionId,
            Long stageId
    );

    List<PuzzleProgress> findBySessionId(Long sessionId);
}