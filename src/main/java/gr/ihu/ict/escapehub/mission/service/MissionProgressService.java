package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.journal.CollectedEvidenceRepository;
import gr.ihu.ict.escapehub.mission.data.PuzzleProgressRepository;
import gr.ihu.ict.escapehub.mission.data.RouteRepository;
import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MissionProgressService {

    private final RouteRepository routeRepository;
    private final StageProgressRepository stageProgressRepository;
    private final PuzzleProgressRepository puzzleProgressRepository;
    private final CollectedEvidenceRepository collectedEvidenceRepository;
    private final RouteProgressService routeProgressService;

    public MissionProgressService(
            RouteRepository routeRepository,
            StageProgressRepository stageProgressRepository,
            PuzzleProgressRepository puzzleProgressRepository,
            CollectedEvidenceRepository collectedEvidenceRepository,
            RouteProgressService routeProgressService
    ) {
        this.routeRepository = routeRepository;
        this.stageProgressRepository = stageProgressRepository;
        this.puzzleProgressRepository = puzzleProgressRepository;
        this.collectedEvidenceRepository = collectedEvidenceRepository;
        this.routeProgressService = routeProgressService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getProgress(MissionSession session) {

        Long sessionId = session.getId();

        List<StageProgress> stageProgress =
                stageProgressRepository.findBySessionId(sessionId);

        Set<Long> accessibleStageIds = stageProgress.stream()
                .filter(progress ->
                        progress.getAccessState().isAccessible())
                .map(progress -> progress.getStage().getId())
                .collect(Collectors.toSet());

        List<Map<String, Object>> routes = routeRepository
                .findByMissionId(session.getMission().getId())
                .stream()
                .map(route -> Map.<String, Object>of(
                        "routeId", route.getId(),
                        "state", routeProgressService
                                .getRouteState(sessionId, route.getId())
                                .name()
                ))
                .toList();

        List<Map<String, Object>> stages = stageProgress.stream()
                .filter(progress ->
                        progress.getAccessState().isAccessible())
                .map(progress -> Map.<String, Object>of(
                        "stageId", progress.getStage().getId(),
                        "state", progress.getAccessState().name(),
                        "status", progress.getStatus()
                ))
                .toList();

        List<Map<String, Object>> puzzles = puzzleProgressRepository
                .findBySessionId(sessionId)
                .stream()
                .filter(progress -> accessibleStageIds.contains(
                        progress.getPuzzle().getStage().getId()))
                .map(progress -> Map.<String, Object>of(
                        "puzzleId", progress.getPuzzle().getId(),
                        "stageId", progress.getPuzzle().getStage().getId(),
                        "solved", progress.isSolved(),
                        "currentStep", progress.getCurrentStep()
                ))
                .toList();

        List<Map<String, Object>> collectedEvidence =
                collectedEvidenceRepository.findBySessionId(sessionId)
                        .stream()
                        .map(evidence -> Map.<String, Object>of(
                                "evidenceId",
                                evidence.getEvidence().getId(),
                                "collectedAt",
                                evidence.getCollectedAt()
                        ))
                        .toList();

        return Map.of(
                "sessionId", sessionId,
                "status", session.getStatus(),
                "routes", routes,
                "stages", stages,
                "puzzles", puzzles,
                "collectedEvidence", collectedEvidence
        );
    }
}