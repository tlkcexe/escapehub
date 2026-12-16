package gr.ihu.ict.escapehub.mission.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CollaborativePuzzleEngineTest {

    private final CollaborativePuzzleEngine engine = new CollaborativePuzzleEngine();

    private final Map<String, String> parts = Map.of(
            "PART_A", "1816",
            "PART_B", "Villa Diodati"
    );

    @Test
    void validFirstContributionReturnsTrueAndLeavesPuzzleIncomplete() {
        boolean correct = engine.evaluateContribution(
                parts, Map.of(), 10L, "PART_A", " 1816 "
        );

        assertTrue(correct);
        assertFalse(engine.isCompleted(parts, Map.of("PART_A", 10L)));
        assertEquals(List.of("PART_B"), engine.getPendingParts(parts, Map.of("PART_A", 10L)));
    }

    @Test
    void wrongAnswerReturnsFalse() {
        boolean correct = engine.evaluateContribution(
                parts, Map.of(), 10L, "PART_A", "1999"
        );

        assertFalse(correct);
    }

    @Test
    void blankAnswerReturnsFalse() {
        boolean correct = engine.evaluateContribution(
                parts, Map.of(), 10L, "PART_A", "   "
        );

        assertFalse(correct);
    }

    @Test
    void sameUserCannotSubmitSecondPart() {
        Map<String, Long> existing = Map.of("PART_A", 10L);

        assertThrows(
                CollaborativeRuleException.class,
                () -> engine.evaluateContribution(parts, existing, 10L, "PART_B", "Villa Diodati")
        );
    }

    @Test
    void alreadySubmittedPartCannotBeSubmittedAgain() {
        Map<String, Long> existing = Map.of("PART_A", 10L);

        assertThrows(
                CollaborativeRuleException.class,
                () -> engine.evaluateContribution(parts, existing, 20L, "PART_A", "1816")
        );
    }

    @Test
    void twoDistinctUsersCompletePuzzle() {
        Map<String, Long> completed = Map.of(
                "PART_A", 10L,
                "PART_B", 20L
        );

        assertTrue(engine.isCompleted(parts, completed));
        assertTrue(engine.getPendingParts(parts, completed).isEmpty());
    }

    @Test
    void sameUserInBothMapEntriesDoesNotCompletePuzzle() {
        Map<String, Long> invalidSameUser = Map.of(
                "PART_A", 10L,
                "PART_B", 10L
        );

        assertFalse(engine.isCompleted(parts, invalidSameUser));
    }

    @Test
    void invalidPartOrConfigurationThrowsIllegalArgument() {
        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluateContribution(Map.of("ONLY_ONE", "a"), Map.of(), 10L, "ONLY_ONE", "a")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluateContribution(parts, Map.of(), 10L, "UNKNOWN", "1816")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluateContribution(parts, Map.of(), null, "PART_A", "1816")
        );
    }

    @Test
    void invalidConfigurationDoesNotCompletePuzzle() {
        assertFalse(engine.isCompleted(null, Map.of()));
        assertFalse(engine.isCompleted(
                Map.of("PART_A", "1816"), Map.of()));
        assertFalse(engine.isCompleted(parts, null));
    }

    @Test
    void getPendingPartsRejectsInvalidConfiguration() {
        assertThrows(
                IllegalArgumentException.class,
                () -> engine.getPendingParts(
                        Map.of("ONLY_ONE", "a"), Map.of())
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.getPendingParts(null, Map.of())
        );
    }

}