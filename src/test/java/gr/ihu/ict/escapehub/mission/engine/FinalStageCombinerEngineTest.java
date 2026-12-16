package gr.ihu.ict.escapehub.mission.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.FinalStageCombinationMode;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRule;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRuleRoute;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.Route;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FinalStageCombinerEngineTest {

    private FinalStageCombinerEngine engine;
    private Mission mission;
    private Route routeLetter;
    private Route routePortrait;
    private Route routeBook;
    private Stage finalStage;

    @BeforeEach
    void setUp() {
        engine = new FinalStageCombinerEngine();
        mission = org.mockito.Mockito.mock(Mission.class);

        routeLetter = new Route(mission, "Η επιστολή", "Desc 1");
        ReflectionTestUtils.setField(routeLetter, "id", 10L);

        routePortrait = new Route(mission, "Το πορτρέτο", "Desc 2");
        ReflectionTestUtils.setField(routePortrait, "id", 20L);

        routeBook = new Route(mission, "Το βιβλίο", "Desc 3");
        ReflectionTestUtils.setField(routeBook, "id", 30L);

        finalStage = new Stage(mission, null, true, "Η σύνδεση των τριών αντικειμένων", "Final");
        ReflectionTestUtils.setField(finalStage, "id", 100L);
    }

    private FinalStageRule createVillaDiodatiRule() {
        FinalStageRule rule = new FinalStageRule(
                finalStage, 3, FinalStageCombinationMode.EXACT_ANSWER, "Mary Shelley", "-", false, true);
        rule.addRequiredRoute(new FinalStageRuleRoute(routeLetter, null, 1));
        rule.addRequiredRoute(new FinalStageRuleRoute(routePortrait, null, 2));
        rule.addRequiredRoute(new FinalStageRuleRoute(routeBook, null, 3));
        return rule;
    }

    private Evidence createEvidence(Long id, Route route, String title) {
        Stage stage = new Stage(mission, route, false, "Stage " + title, "Desc");
        ReflectionTestUtils.setField(stage, "id", id * 10);
        Evidence ev = new Evidence(stage, null, title, "Desc");
        ReflectionTestUtils.setField(ev, "id", id);
        return ev;
    }

    @Test
    void detectsMissingRoutePrerequisitesWhenOnlyTwoOfThreeCompleted() {
        FinalStageRule rule = createVillaDiodatiRule();
        List<String> missing = engine.findMissingRoutePrerequisites(rule, Set.of(10L, 20L));

        assertFalse(missing.isEmpty());
        assertTrue(missing.stream().anyMatch(m -> m.contains("Το βιβλίο")));
    }

    @Test
    void returnsNoMissingPrerequisitesWhenAllRequiredRoutesCompleted() {
        FinalStageRule rule = createVillaDiodatiRule();
        List<String> missing = engine.findMissingRoutePrerequisites(rule, Set.of(10L, 20L, 30L));

        assertTrue(missing.isEmpty());
    }

    @Test
    void rejectsEvidenceSelectionFromSameRouteOnly() {
        FinalStageRule rule = createVillaDiodatiRule();
        Evidence e1 = createEvidence(1L, routeLetter, "Εύρημα Α");
        Evidence e2 = createEvidence(2L, routeLetter, "Εύρημα Β");

        assertThrows(FinalStageRuleViolationException.class,
                () -> engine.validateEvidenceSelection(rule, List.of(e1, e2), Set.of(10L, 20L, 30L)));
    }

    @Test
    void evaluatesExactAnswerAndOrderedTokensAccordingToDataRule() {
        FinalStageRule exactRule = createVillaDiodatiRule();
        Evidence e1 = createEvidence(1L, routeLetter, "1816");
        Evidence e2 = createEvidence(2L, routePortrait, "Shelley");
        Evidence e3 = createEvidence(3L, routeBook, "1818");

        assertTrue(engine.evaluateCombinedAnswer(exactRule, List.of(e1, e2, e3), "  mary   shelley "));
        assertFalse(engine.evaluateCombinedAnswer(exactRule, List.of(e1, e2, e3), "Lord Byron"));

        FinalStageRule tokenRule = new FinalStageRule(
                finalStage, 3, FinalStageCombinationMode.ORDERED_TOKENS, "IGNORED", "-", false, true);
        tokenRule.addRequiredRoute(new FinalStageRuleRoute(routeLetter, null, 1));
        tokenRule.addRequiredRoute(new FinalStageRuleRoute(routePortrait, null, 2));
        tokenRule.addRequiredRoute(new FinalStageRuleRoute(routeBook, null, 3));

        assertTrue(engine.evaluateCombinedAnswer(tokenRule, List.of(e3, e1, e2), "1816-shelley-1818"));
        assertFalse(engine.evaluateCombinedAnswer(
                tokenRule, List.of(e3, e1, e2), "1818-shelley-1816"));
    }

    @Test
    void rejectsNullAndEmptyEvidenceSelection() {
        FinalStageRule rule = createVillaDiodatiRule();
        Set<Long> completedRoutes = Set.of(10L, 20L, 30L);

        String expectedMessage =
                "Πρέπει να επιλέξετε ευρήματα από διαφορετικές διαδρομές για τον συνδυασμό.";

        FinalStageRuleViolationException nullException = assertThrows(
                FinalStageRuleViolationException.class,
                () -> engine.validateEvidenceSelection(
                        rule, null, completedRoutes)
        );

        FinalStageRuleViolationException emptyException = assertThrows(
                FinalStageRuleViolationException.class,
                () -> engine.validateEvidenceSelection(
                        rule, List.of(), completedRoutes)
        );

        assertEquals(expectedMessage, nullException.getMessage());
        assertEquals(expectedMessage, emptyException.getMessage());
    }

    @Test
    void rejectsEvidenceFromIncompleteRoute() {
        FinalStageRule rule = createVillaDiodatiRule();

        Evidence evidence = createEvidence(
                1L, routeBook, "Εύρημα βιβλίου");

        FinalStageRuleViolationException exception = assertThrows(
                FinalStageRuleViolationException.class,
                () -> engine.validateEvidenceSelection(
                        rule,
                        List.of(evidence),
                        Set.of(10L, 20L))
        );

        assertTrue(exception.getMessage()
                .contains("μη ολοκληρωμένη διαδρομή"));
    }

    @Test
    void acceptsEvidenceFromAllRequiredRoutes() {
        FinalStageRule rule = createVillaDiodatiRule();

        Evidence e1 = createEvidence(1L, routeLetter, "Εύρημα Α");
        Evidence e2 = createEvidence(2L, routePortrait, "Εύρημα Β");
        Evidence e3 = createEvidence(3L, routeBook, "Εύρημα Γ");

        assertDoesNotThrow(() -> engine.validateEvidenceSelection(
                rule,
                List.of(e1, e2, e3),
                Set.of(10L, 20L, 30L)
        ));
    }

    @Test
    void rejectsNullAndBlankCombinedAnswer() {
        FinalStageRule rule = createVillaDiodatiRule();

        assertFalse(engine.evaluateCombinedAnswer(
                rule, List.of(), null));

        assertFalse(engine.evaluateCombinedAnswer(
                rule, List.of(), "   "));
    }

    @Test
    void rejectsSelectionWhenRequiredEvidenceIsMissing() {
        Evidence required = createEvidence(
                3L, routeBook, "Απαραίτητο εύρημα");

        Evidence alternative = createEvidence(
                4L, routeBook, "Άλλο εύρημα");

        FinalStageRule rule = new FinalStageRule(
                finalStage, 3,
                FinalStageCombinationMode.EXACT_ANSWER,
                "Mary Shelley", "-", false, true);

        rule.addRequiredRoute(
                new FinalStageRuleRoute(routeLetter, null, 1));
        rule.addRequiredRoute(
                new FinalStageRuleRoute(routePortrait, null, 2));
        rule.addRequiredRoute(
                new FinalStageRuleRoute(routeBook, required, 3));

        assertThrows(
                FinalStageRuleViolationException.class,
                () -> engine.validateEvidenceSelection(
                        rule,
                        List.of(
                                createEvidence(1L, routeLetter, "Εύρημα Α"),
                                createEvidence(2L, routePortrait, "Εύρημα Β"),
                                alternative
                        ),
                        Set.of(10L, 20L, 30L)
                )
        );
    }

    @Test
    void missingEvidenceDoesNotMatchCompleteOrderedAnswer() {
        FinalStageRule rule = new FinalStageRule(
                finalStage, 3,
                FinalStageCombinationMode.ORDERED_TOKENS,
                "IGNORED", "-", false, true);

        rule.addRequiredRoute(
                new FinalStageRuleRoute(routeLetter, null, 1));
        rule.addRequiredRoute(
                new FinalStageRuleRoute(routePortrait, null, 2));
        rule.addRequiredRoute(
                new FinalStageRuleRoute(routeBook, null, 3));

        Evidence e1 = createEvidence(1L, routeLetter, "1816");
        Evidence e2 = createEvidence(2L, routePortrait, "Shelley");

        assertFalse(engine.evaluateCombinedAnswer(
                rule,
                List.of(e1, e2),
                "1816-shelley-1818"
        ));
    }

    @Test
    void ruleViolationExceptionPreservesMissingPrerequisites() {
        List<String> missing = List.of(
                "Λείπει η διαδρομή Α",
                "Λείπει η διαδρομή Β"
        );

        FinalStageRuleViolationException exception =
                new FinalStageRuleViolationException(
                        "Missing prerequisites", missing);

        assertEquals("Missing prerequisites", exception.getMessage());
        assertEquals(missing, exception.getMissingPrerequisites());
    }

}
