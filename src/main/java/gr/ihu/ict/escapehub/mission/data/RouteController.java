package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.service.RouteProgressService;
import gr.ihu.ict.escapehub.user.TeamAccessService;
import java.security.Principal;
import java.util.List;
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
public class RouteController {

    private final MissionSessionRepository sessionRepository;
    private final RouteRepository routeRepository;
    private final RouteProgressService routeProgressService;
    private final TeamAccessService teamAccessService;

    public RouteController(
            MissionSessionRepository sessionRepository,
            RouteRepository routeRepository,
            RouteProgressService routeProgressService,
            TeamAccessService teamAccessService
    ) {
        this.sessionRepository = sessionRepository;
        this.routeRepository = routeRepository;
        this.routeProgressService = routeProgressService;
        this.teamAccessService = teamAccessService;
    }

    @Transactional(readOnly = true)
    @GetMapping("/{sessionId}/routes")
    public List<Map<String, Object>> getRoutes(
            @PathVariable Long sessionId,
            Principal principal
    ) {
        MissionSession session = sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mission session not found"));

        teamAccessService.requireTeamMember(
                principal.getName(),
                session.getTeam().getId()
        );

        return routeRepository
                .findByMissionId(session.getMission().getId())
                .stream()
                .map(route -> Map.<String, Object>of(
                        "id", route.getId(),
                        "title", route.getTitle(),
                        "state", routeProgressService
                                .getRouteState(
                                        sessionId, route.getId()
                                ).name()
                ))
                .toList();
    }
}