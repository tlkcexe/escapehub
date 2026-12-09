package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.service.MissionProgressService;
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
public class MissionProgressController {

    private final MissionSessionRepository sessionRepository;
    private final MissionProgressService missionProgressService;
    private final TeamAccessService teamAccessService;

    public MissionProgressController(
            MissionSessionRepository sessionRepository,
            MissionProgressService missionProgressService,
            TeamAccessService teamAccessService
    ) {
        this.sessionRepository = sessionRepository;
        this.missionProgressService = missionProgressService;
        this.teamAccessService = teamAccessService;
    }

    @Transactional(readOnly = true)
    @GetMapping("/{sessionId}/progress")
    public Map<String, Object> getProgress(
            @PathVariable Long sessionId,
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

        return missionProgressService.getProgress(session);
    }
}