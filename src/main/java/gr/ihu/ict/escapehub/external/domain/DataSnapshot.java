
package gr.ihu.ict.escapehub.external.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "data_snapshot")
public class DataSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "puzzle_id", nullable = false)
    private Long puzzleId;

    @Column(nullable = false, length = 100)
    private String source;

    @Column(name = "source_reference", nullable = false)
    private String sourceReference;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(name = "captured_at", nullable = false)
    private OffsetDateTime capturedAt;

    protected DataSnapshot() {
    }

    public DataSnapshot(Long puzzleId, String source,
                        String sourceReference, String payload) {
        this.puzzleId = puzzleId;
        this.source = source;
        this.sourceReference = sourceReference;
        this.payload = payload;
        this.capturedAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getPuzzleId() {
        return puzzleId;
    }

    public String getSource() {
        return source;
    }

    public String getSourceReference() {
        return sourceReference;
    }

    public String getPayload() {
        return payload;
    }

    public OffsetDateTime getCapturedAt() {
        return capturedAt;
    }
}
