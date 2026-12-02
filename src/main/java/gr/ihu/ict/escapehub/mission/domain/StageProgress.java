
package gr.ihu.ict.escapehub.mission.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "stage_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_stage_progress_session_stage",
                columnNames = {"session_id", "stage_id"}
        )
)
public class StageProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private MissionSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    @Column(nullable = false, length = 30)
    private String status = "NOT_STARTED";

    @Column(name = "completed_at")
    private Instant completedAt;

    protected StageProgress() {
        // Required by JPA
    }


    public StageProgress(MissionSession session, Stage stage) {
        this.session = session;
        this.stage = stage;
    }


    public void start() {
        if ("NOT_STARTED".equals(status)) {
            status = "IN_PROGRESS";
        }
    }

    public void complete() {
        if ("COMPLETED".equals(status)) {
            return;
        }

        status = "COMPLETED";
        completedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public MissionSession getSession() {
        return session;
    }

    public Stage getStage() {
        return stage;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
