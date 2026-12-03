package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.mission.data.MissionSessionRepository;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.team.Team;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MissionSessionService {

    private static final String IN_PROGRESS = "IN_PROGRESS";

    private final MissionSessionRepository missionSessionRepository;

    public MissionSessionService(
            MissionSessionRepository missionSessionRepository) {
        this.missionSessionRepository = missionSessionRepository;
    }

    @Transactional
    public MissionSession startMission(Team team, Mission mission) {

        boolean alreadyActive =
                missionSessionRepository.existsByTeam_IdAndMission_IdAndStatus(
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

        return missionSessionRepository.save(session);
    }
}