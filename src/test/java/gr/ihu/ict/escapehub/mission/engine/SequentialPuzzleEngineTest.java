package gr.ihu.ict.escapehub.mission.engine;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SequentialPuzzleEngineTest {

    private final SequentialPuzzleEngine engine =
            new SequentialPuzzleEngine();

    private final List<String> correctOrder =
            List.of("key", "lever", "door");

    @Test
    void correctActionAdvancesPuzzle() {
        int step = engine.applyAction(correctOrder, 0, "key");

        assertEquals(1, step);
    }

    @Test
    void wrongActionResetsPuzzle() {
        int step = engine.applyAction(correctOrder, 0, "key");

        step = engine.applyAction(correctOrder, step, "door");

        assertEquals(0, step);
    }

    @Test
    void correctSequenceCompletesPuzzle() {
        int step = 0;

        step = engine.applyAction(correctOrder, step, "key");
        step = engine.applyAction(correctOrder, step, "lever");
        step = engine.applyAction(correctOrder, step, "door");

        assertTrue(engine.isCompleted(correctOrder, step));
    }

    @Test
    void incompleteSequenceDoesNotCompletePuzzle() {
        int step = engine.applyAction(correctOrder, 0, "key");

        assertFalse(engine.isCompleted(correctOrder, step));
    }

    @Test
    void invalidSequenceIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> engine.applyAction(List.of(), 0, "key"));
    }

    @Test
    void actionAfterCompletionKeepsPuzzleCompleted() {
        int completedStep = correctOrder.size();

        int result = engine.applyAction(
                correctOrder, completedStep, "key");

        assertEquals(completedStep, result);
        assertTrue(engine.isCompleted(correctOrder, result));
    }

}