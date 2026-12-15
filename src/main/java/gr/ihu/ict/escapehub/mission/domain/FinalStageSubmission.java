package gr.ihu.ict.escapehub.mission.domain;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "final_stage_submissions")
public class FinalStageSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private MissionSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "final_stage_id", nullable = false)
    private Stage finalStage;

    @Column(name = "submitted_by_username", nullable = false, length = 255)
    private String submittedByUsername;

    @Column(name = "selected_evidence_ids", nullable = false, columnDefinition = "TEXT")
    private String selectedEvidenceIds;

    @Column(name = "answer", nullable = false, columnDefinition = "TEXT")
    private String answer;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    protected FinalStageSubmission() {
        // Required by JPA
    }

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public FinalStageSubmission(
            MissionSession session,
            Stage finalStage,
            String submittedByUsername,
            String selectedEvidenceIds,
            String answer,
            boolean correct,
            Instant submittedAt) {
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.finalStage = Objects.requireNonNull(finalStage, "finalStage must not be null");
        this.submittedByUsername = Objects.requireNonNull(submittedByUsername, "submittedByUsername must not be null");
        this.selectedEvidenceIds = Objects.requireNonNull(selectedEvidenceIds, "selectedEvidenceIds must not be null");
        this.answer = Objects.requireNonNull(answer, "answer must not be null");
        this.correct = correct;
        this.submittedAt = submittedAt != null ? submittedAt : Instant.now();
    }

    public Long getId() {
        return id;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public MissionSession getSession() {
        return session;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public Stage getFinalStage() {
        return finalStage;
    }

    public String getSubmittedByUsername() {
        return submittedByUsername;
    }

    public String getSelectedEvidenceIds() {
        return selectedEvidenceIds;
    }

    public String getAnswer() {
        return answer;
    }

    public boolean isCorrect() {
        return correct;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
