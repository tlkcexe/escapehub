package gr.ihu.ict.escapehub.mission.engine;

import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.FinalStageCombinationMode;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRule;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRuleRoute;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;


@Component
public class FinalStageCombinerEngine {

    public List<String> findMissingRoutePrerequisites(
            FinalStageRule rule,
            Set<Long> completedRouteIds) {

        List<String> missing = new ArrayList<>();
        Set<Long> safeCompleted = completedRouteIds != null ? completedRouteIds : Set.of();

        for (FinalStageRuleRoute reqRoute : rule.getRequiredRoutes()) {
            Long routeId = reqRoute.getRoute().getId();
            if (!safeCompleted.contains(routeId)) {
                missing.add("Λείπει η ολοκλήρωση της διαδρομής: " + reqRoute.getRoute().getTitle());
            }
        }

        if (safeCompleted.size() < rule.getMinDistinctRoutes()) {
            missing.add("Απαιτούνται τουλάχιστον " + rule.getMinDistinctRoutes()
                    + " διαφορετικές ολοκληρωμένες διαδρομές (τρέχουσες: " + safeCompleted.size() + ").");
        }

        return List.copyOf(missing);
    }

    public void validateEvidenceSelection(
            FinalStageRule rule,
            List<Evidence> selectedEvidences,
            Set<Long> completedRouteIds) {

        if (selectedEvidences == null || selectedEvidences.isEmpty()) {
            throw new FinalStageRuleViolationException(
                    "Πρέπει να επιλέξετε ευρήματα από διαφορετικές διαδρομές για τον συνδυασμό.");
        }

        Set<Long> coveredRouteIds = new HashSet<>();
        Set<Long> selectedEvidenceIds = new HashSet<>();

        for (Evidence evidence : selectedEvidences) {
            selectedEvidenceIds.add(evidence.getId());
            if (evidence.getStage() == null || evidence.getStage().getRoute() == null) {
                throw new FinalStageRuleViolationException(
                        "Το εύρημα '" + evidence.getTitle() + "' δεν ανήκει σε έγκυρη διαδρομή αποστολής.");
            }
            Long routeId = evidence.getStage().getRoute().getId();
            if (!completedRouteIds.contains(routeId)) {
                throw new FinalStageRuleViolationException(
                        "Δεν επιτρέπεται χρήση ευρήματος από μη ολοκληρωμένη διαδρομή: "
                                + evidence.getStage().getRoute().getTitle());
            }
            coveredRouteIds.add(routeId);
        }

        if (coveredRouteIds.size() < rule.getMinDistinctRoutes()) {
            throw new FinalStageRuleViolationException(
                    "Ο συνδυασμός απαιτεί ευρήματα από τουλάχιστον "
                            + rule.getMinDistinctRoutes() + " διαφορετικές διαδρομές.");
        }

        List<String> missingFromSelection = new ArrayList<>();
        for (FinalStageRuleRoute reqRoute : rule.getRequiredRoutes()) {
            Long requiredRouteId = reqRoute.getRoute().getId();
            if (!coveredRouteIds.contains(requiredRouteId)) {
                missingFromSelection.add(
                        "Δεν επιλέχθηκε εύρημα από τη διαδρομή: " + reqRoute.getRoute().getTitle());
            }
            if (reqRoute.getRequiredEvidence() != null
                    && !selectedEvidenceIds.contains(reqRoute.getRequiredEvidence().getId())) {
                missingFromSelection.add(
                        "Λείπει το απαιτούμενο εύρημα: " + reqRoute.getRequiredEvidence().getTitle());
            }
        }

        if (!missingFromSelection.isEmpty()) {
            throw new FinalStageRuleViolationException(
                    "Λείπουν απαιτούμενα ευρήματα διαδρομών για το τελικό στάδιο.",
                    missingFromSelection);
        }
    }

    /**
     * Αξιολογεί αν η απάντηση των παικτών ικανοποιεί τον κανόνα συνδυασμού.
     */
    public boolean evaluateCombinedAnswer(
            FinalStageRule rule,
            List<Evidence> selectedEvidences,
            String submittedAnswer) {

        if (submittedAnswer == null || submittedAnswer.isBlank()) {
            return false;
        }

        String normalizedSubmitted = normalize(submittedAnswer, rule.isCaseSensitive());

        if (rule.getCombinationMode() == FinalStageCombinationMode.EXACT_ANSWER) {
            String normalizedExpected = normalize(rule.getExpectedAnswer(), rule.isCaseSensitive());
            return normalizedExpected.equals(normalizedSubmitted);
        }

        // ORDERED_TOKENS: ενώνει τους τίτλους των επιλεγμένων ευρημάτων με τη σειρά combinationOrder του κανόνα
        Map<Long, Evidence> evidenceByRouteId = new HashMap<>();
        for (Evidence ev : selectedEvidences) {
            if (ev.getStage() != null && ev.getStage().getRoute() != null) {
                evidenceByRouteId.putIfAbsent(ev.getStage().getRoute().getId(), ev);
            }
        }

        String computedCipher = rule.getRequiredRoutes().stream()
                .sorted(Comparator.comparingInt(FinalStageRuleRoute::getCombinationOrder))
                .map(rr -> evidenceByRouteId.get(rr.getRoute().getId()))
                .filter(ev -> ev != null)
                .map(ev -> normalize(ev.getTitle(), rule.isCaseSensitive()))
                .collect(Collectors.joining(rule.getTokenSeparator()));

        return computedCipher.equals(normalizedSubmitted);
    }

    private String normalize(String value, boolean caseSensitive) {
        String trimmed = value.trim().replaceAll("\\s+", " ");
        return caseSensitive ? trimmed : trimmed.toLowerCase(Locale.ROOT);
    }
}
