package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;
import gr.ihu.ict.escapehub.mission.domain.PuzzleProgress;
import gr.ihu.ict.escapehub.mission.engine.StageAccessService;
import gr.ihu.ict.escapehub.mission.service.StageCompletionService;
import gr.ihu.ict.escapehub.user.TeamAccessService;
import jakarta.validation.Valid;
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
public class SequentialPuzzleController {

    private final MissionSessionRepository sessionRepository;
    private final PuzzleRepository puzzleRepository;
    private final PuzzleProgressRepository progressRepository;
    private final TeamAccessService teamAccessService;
    private final StageAccessService stageAccessService;
    private final StageCompletionService stageCompletionService;

    public SequentialPuzzleController(
            MissionSessionRepository sessionRepository,
            PuzzleRepository puzzleRepository,
            PuzzleProgressRepository progressRepository,
            TeamAccessService teamAccessService,
            StageAccessService stageAccessService,
            StageCompletionService stageCompletionService
    ) {
        this.sessionRepository = sessionRepository;
        this.puzzleRepository = puzzleRepository;
        this.progressRepository = progressRepository;
        this.teamAccessService = teamAccessService;
        this.stageAccessService = stageAccessService;
        this.stageCompletionService = stageCompletionService;
    }

    @Transactional
    @PostMapping("/{sessionId}/puzzles/{puzzleId}/actions")
    public Map<String, Object> applyAction(
            @PathVariable Long sessionId,
            @PathVariable Long puzzleId,
            @Valid @RequestBody SequentialPuzzleActionRequest request,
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

        if (!"SEQUENCE".equals(puzzle.getType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Not a sequential puzzle"
            );
        }

        PuzzleProgress progress = progressRepository
                .findBySessionIdAndPuzzleId(sessionId, puzzleId)
                .orElseGet(() -> new PuzzleProgress(session, puzzle));

        progress.applySequentialAction(request.action());

        PuzzleProgress saved = progressRepository.save(progress);

        stageCompletionService.updateStageProgress(
                sessionId,
                puzzle.getStage().getId()
        );

        return Map.of(
                "puzzleId", puzzleId,
                "currentStep", saved.getCurrentStep(),
                "solved", saved.isSolved()
        );
    }
}