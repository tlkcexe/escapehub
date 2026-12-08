package gr.ihu.ict.escapehub.mission.domain;

import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PuzzleSnapshotTest {

    @Test
    void shouldReturnConfiguredSnapshotId() {
        Puzzle puzzle = new Puzzle(
                null,
                "Test Puzzle",
                "What is the answer?",
                "EXACT",
                Map.of("snapshotId", 10L)
        );

        assertEquals(10L, puzzle.getSnapshotId());
    }

    @Test
    void shouldReturnNullWhenSnapshotIsNotConfigured() {
        Puzzle puzzle = new Puzzle(
                null,
                "Test Puzzle",
                "What is the answer?",
                "EXACT",
                Map.of("expectedAnswer", "1816")
        );

        assertNull(puzzle.getSnapshotId());
    }

    @Test
    void shouldRejectInvalidSnapshotId() {
        Puzzle puzzle = new Puzzle(
                null,
                "Test Puzzle",
                "What is the answer?",
                "EXACT",
                Map.of("snapshotId", -5)
        );

        assertThrows(
                IllegalStateException.class,
                puzzle::getSnapshotId
        );
    }
}
