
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

    protected PuzzleProgress() {
        // Required by JPA
    }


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

    public Long getId() {
        return id;
    }

    public MissionSession getSession() {
        return session;
    }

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
