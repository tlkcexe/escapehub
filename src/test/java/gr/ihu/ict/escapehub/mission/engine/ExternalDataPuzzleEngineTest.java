package gr.ihu.ict.escapehub.mission.engine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.external.service.ExternalApiExecutor;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import org.junit.jupiter.api.Test;

class ExternalDataPuzzleEngineTest {

    @Test
    void blankAnswerReturnsFalseWithoutApiCall() {
        ExternalApiExecutor executor =
                mock(ExternalApiExecutor.class);

        ExternalDataPuzzleEngine engine =
                new ExternalDataPuzzleEngine(
                        executor, new ObjectMapper());

        Puzzle puzzle = mock(Puzzle.class);

        assertFalse(engine.validateAnswer(
                puzzle, "Q42", "   "));

        assertFalse(engine.validateAnswer(
                puzzle, "Q42", null));

        verifyNoInteractions(executor);
    }

    @Test
    void missingEntityIdIsRejectedWithoutApiCall() {
        ExternalApiExecutor executor =
                mock(ExternalApiExecutor.class);

        ExternalDataPuzzleEngine engine =
                new ExternalDataPuzzleEngine(
                        executor, new ObjectMapper());

        Puzzle puzzle = mock(Puzzle.class);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.validateAnswer(
                        puzzle, null, "Douglas Adams")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.validateAnswer(
                        puzzle, "   ", "Douglas Adams")
        );

        verifyNoInteractions(executor);
    }

    @Test
    void validSnapshotAcceptsCorrectAnswerAndRejectsWrongAnswer() {
        ExternalApiExecutor executor = mock(ExternalApiExecutor.class);
        ExternalDataPuzzleEngine engine =
                new ExternalDataPuzzleEngine(executor, new ObjectMapper());

        Puzzle puzzle = mock(Puzzle.class);

        when(executor.executeForValidation(
                puzzle, "WIKIDATA", "getEntity|Q42"))
                .thenReturn("""
                    {
                      "entities": {
                        "Q42": {
                          "labels": {
                            "en": {
                              "value": "Douglas Adams"
                            }
                          }
                        }
                      }
                    }
                    """);

        assertTrue(engine.validateAnswer(
                puzzle, "Q42", "Douglas Adams"));

        assertFalse(engine.validateAnswer(
                puzzle, "Q42", "Isaac Newton"));
    }

}