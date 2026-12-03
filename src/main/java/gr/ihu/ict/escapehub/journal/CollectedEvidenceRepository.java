package gr.ihu.ict.escapehub.journal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CollectedEvidenceRepository
        extends JpaRepository<CollectedEvidence, Long> {

    List<CollectedEvidence> findBySessionId(Long sessionId);
}
