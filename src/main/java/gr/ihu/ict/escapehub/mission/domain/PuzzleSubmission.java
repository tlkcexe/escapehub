package gr.ihu.ict.escapehub.mission.domain;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import gr.ihu.ict.escapehub.user.User;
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
import java.time.Instant;

@Entity
@Table(name = "puzzle_submissions")
public class PuzzleSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private MissionSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "puzzle_id", nullable = false)
    private Puzzle puzzle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "step_key", nullable = false, length = 100)
    private String stepKey;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    protected PuzzleSubmission() {
        // Required by JPA
    }

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public PuzzleSubmission(
            MissionSession session,
            Puzzle puzzle,
            User user,
            String stepKey,
            String answer,
            boolean correct
    ) {
        this.session = session;
        this.puzzle = puzzle;
        this.user = user;
        this.stepKey = stepKey;
        this.answer = answer;
        this.correct = correct;
    }

    @PrePersist
    void onCreate() {
        if (submittedAt == null) {
            submittedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public MissionSession getSession() {
        return session;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public Puzzle getPuzzle() {
        return puzzle;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public User getUser() {
        return user;
    }

    public String getStepKey() {
        return stepKey;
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