package gr.ihu.ict.escapehub.mission.engine;

import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import org.springframework.stereotype.Service;

@Service
public class StageAccessService {

    private final StageProgressRepository stageProgressRepository;

    public StageAccessService(
            StageProgressRepository stageProgressRepository
    ) {
        this.stageProgressRepository = stageProgressRepository;
    }

    public void validateAccess(Long sessionId, Long stageId) {
        StageProgress progress = stageProgressRepository
                .findBySessionIdAndStageId(sessionId, stageId)
                .orElseThrow(StageLockedException::new);

        validateAccess(progress.getAccessState());
    }

    public void validateAccess(StageState state) {
        if (state == null || !state.isAccessible()) {
            throw new StageLockedException();
        }
    }
}