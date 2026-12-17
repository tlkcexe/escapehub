package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.engine.StageAccessService;
import gr.ihu.ict.escapehub.user.TeamAccessService;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/sessions")
public class StageController {

    private final MissionSessionRepository missionSessionRepository;
    private final StageRepository stageRepository;
    private final StageAccessService stageAccessService;
    private final TeamAccessService teamAccessService;
    private final PuzzleRepository puzzleRepository;

    public StageController(
            MissionSessionRepository missionSessionRepository,
            StageRepository stageRepository,
            StageAccessService stageAccessService,
            TeamAccessService teamAccessService,
            PuzzleRepository puzzleRepository
    ) {
        this.missionSessionRepository = missionSessionRepository;
        this.stageRepository = stageRepository;
        this.stageAccessService = stageAccessService;
        this.teamAccessService = teamAccessService;
        this.puzzleRepository = puzzleRepository;
    }

    @Transactional(readOnly = true)
    @GetMapping("/{sessionId}/stages/{stageId}")
    public Map<String, Object> getStage(
            @PathVariable Long sessionId,
            @PathVariable Long stageId,
            Principal principal
    ) {
        MissionSession session = missionSessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Session not found"));

        teamAccessService.requireTeamMember(
                principal.getName(),
                session.getTeam().getId()
        );

        stageAccessService.validateAccess(sessionId, stageId);

        Stage stage = stageRepository.findById(stageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Stage not found"));

        return Map.of(
                "id", stage.getId(),
                "title", stage.getTitle(),
                "description", stage.getDescription(),
                "isFinal", stage.isFinal(),
                "collaborativePuzzles",
                puzzleRepository.findByStageId(stageId)
                        .stream()
                        .filter(puzzle ->
                                "COLLABORATIVE".equals(puzzle.getType()))
                        .map(puzzle -> Map.<String, Object>of(
                                "id", puzzle.getId(),
                                "title", puzzle.getTitle(),
                                "question", puzzle.getQuestion()
                        ))
                        .toList()
        );
    }

    @Transactional(readOnly = true)
    @GetMapping("/{sessionId}/routes/{routeId}/stages")
    public java.util.List<Map<String, Object>> getRouteStages(
            @PathVariable Long sessionId,
            @PathVariable Long routeId,
            Principal principal
    ) {
        MissionSession session = missionSessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Session not found"
                ));

        teamAccessService.requireTeamMember(
                principal.getName(),
                session.getTeam().getId()
        );

        return stageRepository.findByRouteId(routeId)
                .stream()
                .filter(stage -> stage.getMission().getId()
                        .equals(session.getMission().getId()))
                .filter(stage -> {
                    try {
                        stageAccessService.validateAccess(
                                sessionId, stage.getId()
                        );
                        return true;
                    } catch (
                            gr.ihu.ict.escapehub.mission.engine.StageLockedException e
                    ) {
                        return false;
                    }
                })
                .map(stage -> Map.<String, Object>of(
                        "id", stage.getId(),
                        "title", stage.getTitle()
                ))
                .toList();
    }
}