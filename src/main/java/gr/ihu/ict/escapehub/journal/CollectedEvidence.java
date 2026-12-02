
package gr.ihu.ict.escapehub.journal;

import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "collected_evidence",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_collected_evidence_session_evidence",
                columnNames = {"session_id", "evidence_id"}
        )
)
public class CollectedEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private MissionSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evidence_id", nullable = false)
    private Evidence evidence;

    @Column(
            name = "collected_at",
            nullable = false,
            updatable = false
    )
    private Instant collectedAt;

    protected CollectedEvidence() {
        // Required by JPA
    }


    public CollectedEvidence(MissionSession session, Evidence evidence) {
        this.session = session;
        this.evidence = evidence;
    }


    @PrePersist
    void onCreate() {
        if (collectedAt == null) {
            collectedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public MissionSession getSession() {
        return session;
    }

    public Evidence getEvidence() {
        return evidence;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }
}
