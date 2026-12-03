package gr.ihu.ict.escapehub.mission.data;

import org.springframework.web.bind.annotation.ResponseStatus;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/teams")
public class MissionSessionController {

    private final MissionSessionService missionSessionService;
    private final TeamRepository teamRepository;
    private final MissionRepository missionRepository;

    public MissionSessionController(
            MissionSessionService missionSessionService,
            TeamRepository teamRepository,
            MissionRepository missionRepository) {
        this.missionSessionService = missionSessionService;
        this.teamRepository = teamRepository;
        this.missionRepository = missionRepository;
    }

    @PostMapping("/{teamId}/missions/{missionId}/start")
    @ResponseStatus(HttpStatus.CREATED)
    public MissionSession startMission(
            @PathVariable Long teamId,
            @PathVariable Long missionId) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Team not found"));

        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Mission not found"));

        try {
            return missionSessionService.startMission(team, mission);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, exception.getMessage());
        }
    }
}