package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.PuzzleSubmission;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuzzleSubmissionRepository extends JpaRepository<PuzzleSubmission, Long> {

    List<PuzzleSubmission> findBySessionIdAndPuzzleIdAndCorrectTrueOrderBySubmittedAtAsc(
            Long sessionId,
            Long puzzleId
    );
}