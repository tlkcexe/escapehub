package gr.ihu.ict.escapehub.journal;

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
        name = "exploration_findings",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_exploration_session_source",
                columnNames = {"session_id", "source_id"}
        )
)
public class ExplorationFinding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private MissionSession session;

    @Column(name = "source_id", nullable = false, length = 100)
    private String sourceId;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "collected_at", nullable = false, updatable = false)
    private Instant collectedAt;

    protected ExplorationFinding() {
    }

    public ExplorationFinding(
            MissionSession session,
            String sourceId,
            String title,
            String description
    ) {
        this.session = session;
        this.sourceId = sourceId;
        this.title = title;
        this.description = description;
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

    public String getSourceId() {
        return sourceId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }
}
