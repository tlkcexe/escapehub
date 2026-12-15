package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.mission.data.MissionSessionRepository;
import gr.ihu.ict.escapehub.mission.data.PuzzleProgressRepository;
import gr.ihu.ict.escapehub.mission.data.PuzzleRepository;
import gr.ihu.ict.escapehub.mission.data.PuzzleSubmissionRepository;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import gr.ihu.ict.escapehub.mission.domain.PuzzleSubmission;
import gr.ihu.ict.escapehub.mission.engine.CollaborativePuzzleEngine;
import gr.ihu.ict.escapehub.mission.engine.StageAccessService;
import gr.ihu.ict.escapehub.user.TeamAccessService;
import gr.ihu.ict.escapehub.user.User;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CollaborativePuzzleService {

    private final MissionSessionRepository sessionRepository;
    private final PuzzleRepository puzzleRepository;
    private final PuzzleProgressRepository progressRepository;
    private final PuzzleSubmissionRepository submissionRepository;
    private final TeamAccessService teamAccessService;
    private final StageAccessService stageAccessService;
    private final StageCompletionService stageCompletionService;
    private final CollaborativePuzzleEngine engine = new CollaborativePuzzleEngine();

    public CollaborativePuzzleService(
            MissionSessionRepository sessionRepository,
            PuzzleRepository puzzleRepository,
            PuzzleProgressRepository progressRepository,
            PuzzleSubmissionRepository submissionRepository,
            TeamAccessService teamAccessService,
            StageAccessService stageAccessService,
            StageCompletionService stageCompletionService
    ) {
        this.sessionRepository = sessionRepository;
        this.puzzleRepository = puzzleRepository;
        this.progressRepository = progressRepository;
        this.submissionRepository = submissionRepository;
        this.teamAccessService = teamAccessService;
        this.stageAccessService = stageAccessService;
        this.stageCompletionService = stageCompletionService;
    }

    @Transactional
    public Map<String, Object> submitContribution(
            Long sessionId,
            Long puzzleId,
            String username,
            String partKey,
            String answer
    ) {
        MissionSession session = findSessionOrThrow(sessionId);
        User user = teamAccessService.requireTeamMember(
                username,
                session.getTeam().getId()
        );
        Puzzle puzzle = findCollaborativePuzzleOrThrow(session, puzzleId);

        Map<String, String> expectedParts = puzzle.getCollaborativeParts();
        PuzzleProgress progress = progressRepository
                .findBySessionIdAndPuzzleId(sessionId, puzzleId)
                .orElseGet(() -> new PuzzleProgress(session, puzzle));

        List<PuzzleSubmission> correctSubmissions = submissionRepository
                .findBySessionIdAndPuzzleIdAndCorrectTrueOrderBySubmittedAtAsc(
                        sessionId,
                        puzzleId
                );

        if (progress.isSolved()) {
            return buildStatusResponse(
                    puzzle,
                    true,
                    true,
                    correctSubmissions,
                    "Ο συνεργατικός γρίφος έχει ήδη ολοκληρωθεί."
            );
        }

        Map<String, Long> completedOwners = extractCompletedOwners(correctSubmissions);
        boolean isCorrect = engine.evaluateContribution(
                expectedParts,
                completedOwners,
                user.getId(),
                partKey,
                answer
        );

        PuzzleSubmission savedSubmission = submissionRepository.saveAndFlush(
                new PuzzleSubmission(
                        session,
                        puzzle,
                        user,
                        partKey,
                        answer.trim(),
                        isCorrect
                )
        );

        if (!isCorrect) {
            return buildStatusResponse(
                    puzzle,
                    false,
                    false,
                    correctSubmissions,
                    "Λανθασμένη απάντηση για το επιλεγμένο μέρος. Ο γρίφος παραμένει ανοιχτός."
            );
        }

        List<PuzzleSubmission> updatedCorrect = new java.util.ArrayList<>(correctSubmissions);
        updatedCorrect.add(savedSubmission);

        Map<String, Long> updatedOwners = extractCompletedOwners(updatedCorrect);
        boolean completed = engine.isCompleted(expectedParts, updatedOwners);

        if (completed) {
            progress.markSolved();
            progressRepository.save(progress);
            stageCompletionService.updateStageProgress(
                    sessionId,
                    puzzle.getStage().getId()
            );
            return buildStatusResponse(
                    puzzle,
                    true,
                    true,
                    updatedCorrect,
                    "Ο συνεργατικός γρίφος λύθηκε επιτυχώς από δύο μέλη της ομάδας!"
            );
        }

        progressRepository.save(progress);
        return buildStatusResponse(
                puzzle,
                true,
                false,
                updatedCorrect,
                "Η συμβολή καταχωρίστηκε. Εκκρεμεί συμβολή από διαφορετικό μέλος της ομάδας."
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStatus(
            Long sessionId,
            Long puzzleId,
            String username
    ) {
        MissionSession session = findSessionOrThrow(sessionId);
        teamAccessService.requireTeamMember(
                username,
                session.getTeam().getId()
        );
        Puzzle puzzle = findCollaborativePuzzleOrThrow(session, puzzleId);

        PuzzleProgress progress = progressRepository
                .findBySessionIdAndPuzzleId(sessionId, puzzleId)
                .orElse(null);

        boolean solved = progress != null && progress.isSolved();
        List<PuzzleSubmission> correctSubmissions = submissionRepository
                .findBySessionIdAndPuzzleIdAndCorrectTrueOrderBySubmittedAtAsc(
                        sessionId,
                        puzzleId
                );

        String message = solved
                ? "Ο συνεργατικός γρίφος έχει ολοκληρωθεί."
                : "Αναμένεται ολοκλήρωση από δύο διαφορετικά μέλη της ομάδας.";

        return buildStatusResponse(puzzle, solved, solved, correctSubmissions, message);
    }

    private MissionSession findSessionOrThrow(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mission session not found"
                ));
    }

    private Puzzle findCollaborativePuzzleOrThrow(MissionSession session, Long puzzleId) {
        Puzzle puzzle = puzzleRepository.findById(puzzleId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Puzzle not found"
                ));

        if (!session.getMission().getId().equals(
                puzzle.getStage().getMission().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Puzzle not in mission"
            );
        }

        stageAccessService.validateAccess(
                session.getId(),
                puzzle.getStage().getId()
        );

        if (!"COLLABORATIVE".equals(puzzle.getType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Not a collaborative puzzle"
            );
        }

        return puzzle;
    }

    private Map<String, Long> extractCompletedOwners(List<PuzzleSubmission> submissions) {
        Map<String, Long> owners = new LinkedHashMap<>();
        for (PuzzleSubmission sub : submissions) {
            owners.put(sub.getStepKey(), sub.getUser().getId());
        }
        return owners;
    }

    private Map<String, Object> buildStatusResponse(
            Puzzle puzzle,
            boolean correct,
            boolean solved,
            List<PuzzleSubmission> correctSubmissions,
            String message
    ) {
        Map<String, String> expectedParts = puzzle.getCollaborativeParts();
        Map<String, Long> completedOwners = extractCompletedOwners(correctSubmissions);
        List<String> pendingParts = engine.getPendingParts(expectedParts, completedOwners);
        List<String> submittedParts = List.copyOf(completedOwners.keySet());

        List<Map<String, Object>> contributions = correctSubmissions.stream()
                .map(sub -> Map.<String, Object>of(
                        "partKey", sub.getStepKey(),
                        "userId", sub.getUser().getId(),
                        "username", sub.getUser().getUsername(),
                        "submittedAt", sub.getSubmittedAt()
                ))
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("puzzleId", puzzle.getId());
        response.put("correct", correct);
        response.put("solved", solved);
        response.put("submittedParts", submittedParts);
        response.put("pendingParts", pendingParts);
        response.put("contributions", contributions);
        response.put("message", message);

        String clue = puzzle.getCollaborativeClue();
        if (solved && clue != null) {
            response.put("clue", clue);
        }

        return response;
    }
}