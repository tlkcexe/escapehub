package gr.ihu.ict.escapehub.journal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CollectedEvidenceRepository
        extends JpaRepository<CollectedEvidence, Long> {

    List<CollectedEvidence> findBySessionId(Long sessionId);

    @Query("""
            SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END
            FROM CollectedEvidence c
            WHERE c.session.id = :sessionId
              AND c.evidence.id = :evidenceId
            """)
    boolean existsBySessionAndEvidence(
            @Param("sessionId") Long sessionId,
            @Param("evidenceId") Long evidenceId
    );
}
