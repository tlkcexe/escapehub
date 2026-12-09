package gr.ihu.ict.escapehub.journal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExplorationFindingRepository
        extends JpaRepository<ExplorationFinding, Long> {

    List<ExplorationFinding>
    findBySessionIdOrderByCollectedAtAsc(Long sessionId);

    boolean existsBySessionIdAndSourceId(
            Long sessionId,
            String sourceId
    );
}
