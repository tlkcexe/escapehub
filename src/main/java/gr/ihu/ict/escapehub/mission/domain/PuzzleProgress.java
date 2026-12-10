package gr.ihu.ict.escapehub.mission.domain;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import gr.ihu.ict.escapehub.mission.engine.SequentialPuzzleEngine;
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
import java.util.List;

@Entity
@Table(
        name = "puzzle_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_puzzle_progress_session_puzzle",
                columnNames = {"session_id", "puzzle_id"}
        )
)
public class PuzzleProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private MissionSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "puzzle_id", nullable = false)
    private Puzzle puzzle;

    @Column(nullable = false)
    private boolean solved = false;

    @Column(name = "solved_at")
    private Instant solvedAt;

    @Column(name = "current_step", nullable = false)
    private int currentStep = 0;

    protected PuzzleProgress() {
        // Required by JPA
    }

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public PuzzleProgress(MissionSession session, Puzzle puzzle) {
        this.session = session;
        this.puzzle = puzzle;
    }

    public void markSolved() {
        if (solved) {
            return;
        }

        solved = true;
        solvedAt = Instant.now();
    }

    public void applySequentialAction(
            List<String> correctOrder,
            String action
    ) {
        if (solved) {
            return;
        }

        SequentialPuzzleEngine engine = new SequentialPuzzleEngine();

        currentStep = engine.applyAction(
                correctOrder,
                currentStep,
                action
        );

        if (engine.isCompleted(correctOrder, currentStep)) {
            markSolved();
        }
    }

    public void applySequentialAction(String action) {
        if (puzzle == null) {
            throw new IllegalStateException("Puzzle not set");
        }

        applySequentialAction(
                puzzle.getSequentialActions(),
                action
        );
    }

    public int getCurrentStep() {
        return currentStep;
    }

    public Long getId() {
        return id;
    }

    public MissionSession getSession() {
        return session;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public Puzzle getPuzzle() {
        return puzzle;
    }

    public boolean isSolved() {
        return solved;
    }

    public Instant getSolvedAt() {
        return solvedAt;
    }
}