package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.data.StageRepository;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.engine.StageState;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RouteProgressService {

    private final StageRepository stageRepository;
    private final StageProgressRepository stageProgressRepository;

    public RouteProgressService(
            StageRepository stageRepository,
            StageProgressRepository stageProgressRepository) {
        this.stageRepository = stageRepository;
        this.stageProgressRepository = stageProgressRepository;
    }

    @Transactional(readOnly = true)
    public StageState getRouteState(Long sessionId, Long routeId) {

        List<Stage> stages = stageRepository.findByRouteId(routeId);

        List<StageProgress> progress =
                stageProgressRepository
                        .findBySessionIdAndStageRouteId(
                                sessionId, routeId);

        if (stages.isEmpty() || progress.isEmpty()) {
            return StageState.LOCKED;
        }

        boolean allCompleted = progress.size() == stages.size()
                && progress.stream().allMatch(
                p -> p.getAccessState() == StageState.COMPLETED
        );

        if (allCompleted) {
            return StageState.COMPLETED;
        }

        boolean anyAccessible = progress.stream().anyMatch(
                p -> p.getAccessState().isAccessible()
        );

        if (anyAccessible) {
            return StageState.AVAILABLE;
        }

        return StageState.LOCKED;
    }
}