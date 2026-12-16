package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.FinalStageSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinalStageSubmissionRepository extends JpaRepository<FinalStageSubmission, Long> {

    boolean existsBySessionIdAndFinalStageIdAndCorrectTrue(Long sessionId, Long finalStageId);
}
