package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.mission.data.EvidenceRepository;
import gr.ihu.ict.escapehub.mission.data.FinalStageRuleRepository;
import gr.ihu.ict.escapehub.mission.data.FinalStageSubmissionRepository;
import gr.ihu.ict.escapehub.mission.data.MissionSessionRepository;
import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.data.StageRepository;
import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRule;
import gr.ihu.ict.escapehub.mission.domain.FinalStageRuleRoute;
import gr.ihu.ict.escapehub.mission.domain.FinalStageSubmission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.engine.FinalStageCombinerEngine;
import gr.ihu.ict.escapehub.mission.engine.FinalStageRuleViolationException;
import gr.ihu.ict.escapehub.mission.engine.StageState;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FinalStageService {

    private final MissionSessionRepository sessionRepository;
    private final StageRepository stageRepository;
    private final StageProgressRepository stageProgressRepository;
    private final EvidenceRepository evidenceRepository;
    private final FinalStageRuleRepository ruleRepository;
    private final FinalStageSubmissionRepository submissionRepository;
    private final FinalStageCombinerEngine combinerEngine;

    public FinalStageService(
            MissionSessionRepository sessionRepository,
            StageRepository stageRepository,
            StageProgressRepository stageProgressRepository,
            EvidenceRepository evidenceRepository,
            FinalStageRuleRepository ruleRepository,
            FinalStageSubmissionRepository submissionRepository,
            FinalStageCombinerEngine combinerEngine) {
        this.sessionRepository = sessionRepository;
        this.stageRepository = stageRepository;
        this.stageProgressRepository = stageProgressRepository;
        this.evidenceRepository = evidenceRepository;
        this.ruleRepository = ruleRepository;
        this.submissionRepository = submissionRepository;
        this.combinerEngine = combinerEngine;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getFinalStageStatus(Long sessionId, Long finalStageId) {
        MissionSession session = loadSession(sessionId);
        Stage finalStage = loadFinalStage(finalStageId);
        FinalStageRule rule = loadActiveRule(finalStage.getId());

        Set<Long> completedRouteIds = resolveCompletedRouteIds(session.getId(), finalStage.getMission().getId());
        List<String> missingPrerequisites = combinerEngine.findMissingRoutePrerequisites(rule, completedRouteIds);
        boolean unlocked = missingPrerequisites.isEmpty();
        boolean completed = submissionRepository.existsBySessionIdAndFinalStageIdAndCorrectTrue(
                session.getId(), finalStage.getId());

        List<Map<String, Object>> routeStatuses = new ArrayList<>();
        for (FinalStageRuleRoute rr : rule.getRequiredRoutes()) {
            Long rId = rr.getRoute().getId();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("routeId", rId);
            item.put("routeTitle", rr.getRoute().getTitle());
            item.put("combinationOrder", rr.getCombinationOrder());
            item.put("completed", completedRouteIds.contains(rId));
            routeStatuses.add(item);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("sessionId", session.getId());
        response.put("finalStageId", finalStage.getId());
        response.put("title", finalStage.getTitle());
        response.put("unlocked", unlocked);
        response.put("completed", completed);
        response.put("completedDistinctRoutes", completedRouteIds.size());
        response.put("requiredDistinctRoutes", rule.getMinDistinctRoutes());
        response.put("routes", routeStatuses);
        response.put("missingPrerequisites", missingPrerequisites);
        return response;
    }

    @Transactional
    public Map<String, Object> submitFinalStage(
            Long sessionId,
            Long finalStageId,
            String username,
            List<Long> evidenceIds,
            String answer) {
        MissionSession session = loadSession(sessionId);
        Stage finalStage = loadFinalStage(finalStageId);
        FinalStageRule rule = loadActiveRule(finalStage.getId());

        // 1. Αποτροπή διπλής επιτυχούς ολοκλήρωσης
        if (submissionRepository.existsBySessionIdAndFinalStageIdAndCorrectTrue(
                session.getId(), finalStage.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Το τελικό στάδιο έχει ήδη ολοκληρωθεί για αυτή τη συνεδρία.");
        }

        // 2. Έλεγχος ότι όλες οι απαιτούμενες διαδρομές του κανόνα έχουν ολοκληρωθεί
        Set<Long> completedRouteIds = resolveCompletedRouteIds(session.getId(), finalStage.getMission().getId());
        List<String> missingPrerequisites = combinerEngine.findMissingRoutePrerequisites(rule, completedRouteIds);
        if (!missingPrerequisites.isEmpty()) {
            throw new FinalStageRuleViolationException(
                    "Το τελικό στάδιο είναι κλειδωμένο. Δεν πληρούνται οι προϋποθέσεις διαδρομών.",
                    missingPrerequisites);
        }

        // 3. Φόρτωση και επαλήθευση των επιλεγμένων ευρημάτων
        if (evidenceIds == null || evidenceIds.isEmpty()) {
            throw new FinalStageRuleViolationException(
                    "Απαιτείται επιλογή ευρημάτων από διαφορετικές διαδρομές.");
        }

        Set<Long> uniqueEvidenceIds = new HashSet<>(evidenceIds);
        if (uniqueEvidenceIds.size() != evidenceIds.size()) {
            throw new FinalStageRuleViolationException("Δεν επιτρέπονται διπλότυπα ευρήματα στον συνδυασμό.");
        }

        Long missionId = finalStage.getMission().getId();
        List<Evidence> selectedEvidences = new ArrayList<>();
        for (Long evId : evidenceIds) {
            Evidence ev = evidenceRepository.findById(evId)
                    .orElseThrow(() -> new FinalStageRuleViolationException(
                            "Δεν βρέθηκε εύρημα με ID: " + evId));
            if (ev.getStage() == null
                    || ev.getStage().getMission() == null
                    || !missionId.equals(ev.getStage().getMission().getId())) {
                throw new FinalStageRuleViolationException(
                        "Το εύρημα " + evId + " δεν ανήκει στην τρέχουσα αποστολή.");
            }
            selectedEvidences.add(ev);
        }

        combinerEngine.validateEvidenceSelection(rule, selectedEvidences, completedRouteIds);

        // 4. Επαλήθευση συνδυαστικής απάντησης
        boolean isCorrect = combinerEngine.evaluateCombinedAnswer(rule, selectedEvidences, answer);

        String serializedIds = evidenceIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        try {
            FinalStageSubmission submission = new FinalStageSubmission(
                    session,
                    finalStage,
                    username,
                    serializedIds,
                    answer != null ? answer : "",
                    isCorrect,
                    Instant.now()
            );
            submissionRepository.saveAndFlush(submission);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Το τελικό στάδιο ολοκληρώθηκε ταυτόχρονα από άλλο μέλος της ομάδας.");
        }

        if (isCorrect) {
            StageProgress finalStageProgress = stageProgressRepository
                    .findBySessionIdAndStageId(session.getId(), finalStage.getId())
                    .orElseGet(() -> new StageProgress(session, finalStage));
            if (finalStageProgress.getAccessState() == StageState.LOCKED) {
                finalStageProgress.unlock();
            }
            finalStageProgress.complete();
            stageProgressRepository.save(finalStageProgress);

            session.complete();
            sessionRepository.save(session);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", session.getId());
        result.put("finalStageId", finalStage.getId());
        result.put("solved", isCorrect);
        result.put("distinctRoutesCombined", completedRouteIds.size());
        result.put("message", isCorrect
                ? "Επιτυχής συνδυασμός ευρημάτων! Η αποστολή ολοκληρώθηκε."
                : "Λάθος συνδυασμός. Ελέγξτε ξανά τα στοιχεία των διαδρομών.");
        return result;
    }

    /**
     * Υπολογίζει ποιες διαδρομές (routeIds) της αποστολής έχουν ολοκληρωθεί πλήρως
     * στη συγκεκριμένη συνεδρία με βάση τον πίνακα stage_progress (access_state = COMPLETED).
     */
    private Set<Long> resolveCompletedRouteIds(Long sessionId, Long missionId) {
        List<Stage> missionStages = stageRepository.findAll().stream()
                .filter(s -> s.getMission() != null && missionId.equals(s.getMission().getId()))
                .filter(s -> !s.isFinal() && s.getRoute() != null)
                .toList();

        Map<Long, List<Stage>> stagesByRouteId = new HashMap<>();
        for (Stage stage : missionStages) {
            stagesByRouteId
                    .computeIfAbsent(stage.getRoute().getId(), k -> new ArrayList<>())
                    .add(stage);
        }

        Set<Long> completedRoutes = new HashSet<>();
        for (Map.Entry<Long, List<Stage>> entry : stagesByRouteId.entrySet()) {
            Long routeId = entry.getKey();
            List<Stage> routeStages = entry.getValue();
            boolean allStagesCompleted = !routeStages.isEmpty() && routeStages.stream().allMatch(st -> {
                Optional<StageProgress> prog = stageProgressRepository.findBySessionIdAndStageId(sessionId, st.getId());
                return prog.isPresent() && prog.get().getAccessState() == StageState.COMPLETED;
            });
            if (allStagesCompleted) {
                completedRoutes.add(routeId);
            }
        }
        return completedRoutes;
    }

    private MissionSession loadSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Mission session not found"));
    }

    private Stage loadFinalStage(Long finalStageId) {
        Stage stage = stageRepository.findById(finalStageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Final stage not found"));
        if (!stage.isFinal()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Το στάδιο " + finalStageId + " δεν είναι τελικό στάδιο.");
        }
        return stage;
    }

    private FinalStageRule loadActiveRule(Long finalStageId) {
        return ruleRepository.findByFinalStageIdAndActiveTrue(finalStageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Δεν βρέθηκε ενεργός κανόνας για το τελικό στάδιο."));
    }
}