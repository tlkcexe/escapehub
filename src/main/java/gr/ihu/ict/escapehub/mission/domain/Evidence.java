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

@Entity
@Table(name = "evidence")
public class Evidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "puzzle_id")
    private Puzzle puzzle;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    protected Evidence() {
        // Required by JPA
    }

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public Evidence(Stage stage, Puzzle puzzle,
                    String title, String description) {
        this.stage = stage;
        this.puzzle = puzzle;
        this.title = title;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public Stage getStage() {
        return stage;
    }

    @SuppressFBWarnings("EI_EXPOSE_REP")
    public Puzzle getPuzzle() {
        return puzzle;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}