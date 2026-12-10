package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.Mission;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.service.MissionSessionService;
import gr.ihu.ict.escapehub.team.Team;
import gr.ihu.ict.escapehub.team.data.TeamRepository;
import gr.ihu.ict.escapehub.user.TeamAccessService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/teams")
public class MissionSessionController {

    private final MissionSessionService missionSessionService;
    private final TeamRepository teamRepository;
    private final MissionRepository missionRepository;
    private final TeamAccessService teamAccessService;

    public MissionSessionController(
            MissionSessionService missionSessionService,
            TeamRepository teamRepository,
            MissionRepository missionRepository,
            TeamAccessService teamAccessService) {
        this.missionSessionService = missionSessionService;
        this.teamRepository = teamRepository;
        this.missionRepository = missionRepository;
        this.teamAccessService = teamAccessService;
    }

    @PostMapping("/{teamId}/missions/{missionId}/start")
    @ResponseStatus(HttpStatus.CREATED)
    public MissionSession startMission(
            @PathVariable Long teamId,
            @PathVariable Long missionId,
            Authentication authentication) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Team not found"));

        teamAccessService.requireTeamCreator(
                authentication.getName(), teamId);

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

    @GetMapping("/{teamId}/missions/{missionId}/active")
    public Map<String, Object> getActiveSession(
            @PathVariable Long teamId,
            @PathVariable Long missionId,
            Authentication authentication
    ) {
        teamAccessService.requireTeamMember(
                authentication.getName(), teamId
        );

        MissionSession session = missionSessionService
                .getActiveSession(teamId, missionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Δεν υπάρχει ενεργή αποστολή."
                ));

        return Map.of(
                "id", session.getId(),
                "sessionId", session.getId(),
                "teamId", teamId,
                "missionId", missionId,
                "status", session.getStatus(),
                "startedAt", session.getStartedAt()
        );
    }
}
