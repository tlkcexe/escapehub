package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import gr.ihu.ict.escapehub.mission.engine.ExternalDataPuzzleEngine;
import gr.ihu.ict.escapehub.mission.engine.StageAccessService;
import gr.ihu.ict.escapehub.mission.service.StageCompletionService;
import gr.ihu.ict.escapehub.user.TeamAccessService;

import java.security.Principal;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/sessions")
public class ExternalDataPuzzleController {

    private final MissionSessionRepository sessionRepository;
    private final PuzzleRepository puzzleRepository;
    private final PuzzleProgressRepository progressRepository;
    private final TeamAccessService teamAccessService;
    private final StageAccessService stageAccessService;
    private final StageCompletionService stageCompletionService;
    private final ExternalDataPuzzleEngine puzzleEngine;

    public ExternalDataPuzzleController(
            MissionSessionRepository sessionRepository,
            PuzzleRepository puzzleRepository,
            PuzzleProgressRepository progressRepository,
            TeamAccessService teamAccessService,
            StageAccessService stageAccessService,
            StageCompletionService stageCompletionService,
            ExternalDataPuzzleEngine puzzleEngine
    ) {
        this.sessionRepository = sessionRepository;
        this.puzzleRepository = puzzleRepository;
        this.progressRepository = progressRepository;
        this.teamAccessService = teamAccessService;
        this.stageAccessService = stageAccessService;
        this.stageCompletionService = stageCompletionService;
        this.puzzleEngine = puzzleEngine;
    }

    @Transactional
    @PostMapping("/{sessionId}/puzzles/{puzzleId}/answer")
    public Map<String, Object> submitAnswer(
            @PathVariable Long sessionId,
            @PathVariable Long puzzleId,
            @RequestBody Map<String, String> request,
            Principal principal
    ) {

        MissionSession session = sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mission session not found"
                ));

        teamAccessService.requireTeamMember(
                principal.getName(),
                session.getTeam().getId()
        );

        Puzzle puzzle = puzzleRepository
                .findById(puzzleId)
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
                sessionId,
                puzzle.getStage().getId()
        );

        if (!"EXTERNAL_DATA".equals(puzzle.getType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Not an external data puzzle"
            );
        }

        Map<String, Object> configuration =
                puzzle.getConfiguration();

        if (configuration == null
                || !(configuration.get("entityId")
                instanceof String entityId)
                || entityId.isBlank()
                || !(configuration.get("clue")
                instanceof String clue)
                || clue.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Invalid puzzle configuration"
            );
        }

        String answer = request.get("answer");

        if (answer == null || answer.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Answer is required"
            );
        }

        PuzzleProgress progress = progressRepository
                .findBySessionIdAndPuzzleId(sessionId, puzzleId)
                .orElseGet(() -> new PuzzleProgress(
                        session, puzzle
                ));

        if (!progress.isSolved()) {

            boolean correct = puzzleEngine.validateAnswer(
                    puzzle,
                    entityId,
                    answer
            );

            if (!correct) {
                return Map.of(
                        "puzzleId", puzzleId,
                        "correct", false,
                        "solved", false,
                        "message", "Λανθασμένη απάντηση."
                );
            }

            progress.markSolved();

            progressRepository.save(progress);

            stageCompletionService.updateStageProgress(
                    sessionId,
                    puzzle.getStage().getId()
            );
        }

        return Map.of(
                "puzzleId", puzzleId,
                "correct", true,
                "solved", true,
                "message", "Ο γρίφος λύθηκε επιτυχώς!",
                "clue", clue
        );
    }
}
