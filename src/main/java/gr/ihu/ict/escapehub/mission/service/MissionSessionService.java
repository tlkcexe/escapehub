package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.mission.data.MissionSessionRepository;
import gr.ihu.ict.escapehub.mission.data.StageRepository;
import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.domain.Stage;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.team.Team;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MissionSessionService {

    private static final String IN_PROGRESS = "IN_PROGRESS";

    private final MissionSessionRepository missionSessionRepository;
    private final StageRepository stageRepository;
    private final StageProgressRepository stageProgressRepository;

    public MissionSessionService(
            MissionSessionRepository missionSessionRepository,
            StageRepository stageRepository,
            StageProgressRepository stageProgressRepository) {
        this.missionSessionRepository = missionSessionRepository;
        this.stageRepository = stageRepository;
        this.stageProgressRepository = stageProgressRepository;
    }

    @Transactional
    public MissionSession startMission(Team team, Mission mission) {

        boolean alreadyActive =
                missionSessionRepository.existsByTeamIdAndMissionIdAndStatus(
                        team.getId(),
                        mission.getId(),
                        IN_PROGRESS
                );

        if (alreadyActive) {
            throw new IllegalStateException(
                    "An active session already exists for this team and mission."
            );
        }

        MissionSession session = new MissionSession(team, mission);
        MissionSession savedSession = missionSessionRepository.save(session);

        for (Stage stage : stageRepository.findByMissionId(mission.getId())) {

            StageProgress progress = new StageProgress(savedSession, stage);

            if (!stage.isFinal()) {
                progress.unlock();
            }

            stageProgressRepository.save(progress);
        }

        return savedSession;
    }
    @Transactional(readOnly = true)
    public java.util.Optional<MissionSession> getActiveSession(
            Long teamId,
            Long missionId
    ) {
        return missionSessionRepository
                .findByTeamIdAndMissionIdAndStatus(
                        teamId,
                        missionId,
                        IN_PROGRESS
                );
    }
}