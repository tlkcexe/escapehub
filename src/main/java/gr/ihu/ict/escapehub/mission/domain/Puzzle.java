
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.HashMap;
import java.util.List;

import java.util.Map;

@Entity
@Table(name = "puzzles")
public class Puzzle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(nullable = false, length = 50)
    private String type;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "configuration",
            columnDefinition = "jsonb")
    private Map<String, Object> configuration;

    protected Puzzle() {
        // Required by JPA
    }

    public Puzzle(Stage stage, String title,
                  String question, String type,
                  Map<String, Object> configuration) {
        this.stage = stage;
        this.title = title;
        this.question = question;
        this.type = type;
        this.configuration = configuration == null
                ? null
                : new HashMap<>(configuration);
    }

    public Long getId() {
        return id;
    }

    public Stage getStage() {
        return stage;
    }

    public String getTitle() {
        return title;
    }

    public String getQuestion() {
        return question;
    }

    public String getType() {
        return type;
    }

    public Map<String, Object> getConfiguration() {
        return configuration == null
                ? null
                : new HashMap<>(configuration);
    }

    public List<String> getSequentialActions() {
        if (!"SEQUENCE".equals(type)) {
            throw new IllegalStateException("Not a sequential puzzle");
        }

        Object value = configuration == null
                ? null
                : configuration.get("actions");

        if (!(value instanceof List<?> actions) || actions.isEmpty()) {
            throw new IllegalStateException("Missing sequential actions");
        }

        for (Object action : actions) {
            if (!(action instanceof String text) || text.isBlank()) {
                throw new IllegalStateException("Invalid sequential action");
            }
        }

        return actions.stream()
                .map(String.class::cast)
                .toList();
    }

    public Map<String, String> getCollaborativeParts() {
        if (!"COLLABORATIVE".equals(type)) {
            throw new IllegalStateException("Not a collaborative puzzle");
        }

        Object value = configuration == null
                ? null
                : configuration.get("parts");

        if (!(value instanceof Map<?, ?> rawParts) || rawParts.size() < 2) {
            throw new IllegalStateException("Collaborative puzzle requires at least two parts");
        }

        Map<String, String> parts = new java.util.LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : rawParts.entrySet()) {
            if (!(entry.getKey() instanceof String key) || key.isBlank()
                    || !(entry.getValue() instanceof String expected) || expected.isBlank()) {
                throw new IllegalStateException("Invalid collaborative puzzle part configuration");
            }
            parts.put(key, expected);
        }

        return Map.copyOf(parts);
    }

    public String getCollaborativeClue() {
        if (configuration == null) {
            return null;
        }
        Object value = configuration.get("clue");
        if (value instanceof String clue && !clue.isBlank()) {
            return clue;
        }
        return null;
    }


    public Long getSnapshotId() {
        if (configuration == null) {
            return null;
        }

        Object value = configuration.get("snapshotId");

        if (value == null) {
            return null;
        }

        if (value instanceof Number number) {
            long id = number.longValue();

            if (id <= 0 || Double.isFinite(number.doubleValue())
                    && number.doubleValue() != id) {
                throw new IllegalStateException(
                        "Invalid snapshot ID in puzzle configuration"
                );
            }

            return id;
        }

        throw new IllegalStateException(
                "Snapshot ID must be a positive number"
        );
    }
    public void setSnapshotId(Long snapshotId) {
        if (snapshotId == null || snapshotId <= 0) {
            throw new IllegalArgumentException(
                    "Snapshot ID must be positive"
            );
        }

        if (configuration == null) {
            configuration = new HashMap<>();
        }

        configuration.put("snapshotId", snapshotId);
    }
}
