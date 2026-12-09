package gr.ihu.ict.escapehub.journal;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExplorationFindingRepository
        extends JpaRepository<ExplorationFinding, Long> {

    List<ExplorationFinding>
    findBySession_IdOrderByCollectedAtAsc(Long sessionId);

    boolean existsBySession_IdAndSourceId(
            Long sessionId,
            String sourceId
    );
}