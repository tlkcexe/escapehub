package gr.ihu.ict.escapehub.mission.domain;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PuzzleProgressSequentialTest {

    private final List<String> correctOrder =
            List.of("key", "lever", "door");

    @Test
    void wrongActionResetsOnlyCurrentPuzzle() {
        PuzzleProgress firstPuzzle = new PuzzleProgress(null, null);
        PuzzleProgress secondPuzzle = new PuzzleProgress(null, null);

        firstPuzzle.applySequentialAction(correctOrder, "key");

        secondPuzzle.applySequentialAction(correctOrder, "key");
        secondPuzzle.applySequentialAction(correctOrder, "lever");

        // Λάθος ενέργεια στον πρώτο γρίφο
        firstPuzzle.applySequentialAction(correctOrder, "door");

        assertEquals(0, firstPuzzle.getCurrentStep());
        assertEquals(2, secondPuzzle.getCurrentStep());

        assertFalse(firstPuzzle.isSolved());
        assertFalse(secondPuzzle.isSolved());
    }

    @Test
    void completingPuzzleDoesNotAffectOtherPuzzle() {
        PuzzleProgress firstPuzzle = new PuzzleProgress(null, null);
        PuzzleProgress secondPuzzle = new PuzzleProgress(null, null);

        firstPuzzle.applySequentialAction(correctOrder, "key");
        firstPuzzle.applySequentialAction(correctOrder, "lever");
        firstPuzzle.applySequentialAction(correctOrder, "door");

        assertTrue(firstPuzzle.isSolved());
        assertEquals(3, firstPuzzle.getCurrentStep());

        assertFalse(secondPuzzle.isSolved());
        assertEquals(0, secondPuzzle.getCurrentStep());
    }

    @Test
    void sequentialPuzzleUsesConfiguredActions() {
        Puzzle puzzle = new Puzzle(
                null,
                "Sequential Puzzle",
                "Perform the actions in order",
                "SEQUENCE",
                Map.of("actions", List.of("key", "lever", "door"))
        );

        PuzzleProgress progress = new PuzzleProgress(null, puzzle);

        progress.applySequentialAction("key");
        assertEquals(1, progress.getCurrentStep());

        // Λάθος ενέργεια: ο γρίφος επανέρχεται στην αρχή.
        progress.applySequentialAction("door");
        assertEquals(0, progress.getCurrentStep());

        // Σωστή σειρά: ο γρίφος ολοκληρώνεται.
        progress.applySequentialAction("key");
        progress.applySequentialAction("lever");
        progress.applySequentialAction("door");

        assertEquals(3, progress.getCurrentStep());
        assertTrue(progress.isSolved());
    }

}