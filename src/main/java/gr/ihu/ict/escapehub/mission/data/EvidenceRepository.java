package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvidenceRepository
        extends JpaRepository<Evidence, Long> {
}
