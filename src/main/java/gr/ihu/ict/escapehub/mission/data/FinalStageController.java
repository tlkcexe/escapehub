package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.mission.engine.FinalStageRuleViolationException;
import gr.ihu.ict.escapehub.mission.service.FinalStageService;
import gr.ihu.ict.escapehub.user.TeamAccessService;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/sessions/{sessionId}/final-stage")
public class FinalStageController {

    private final MissionSessionRepository sessionRepository;
    private final TeamAccessService teamAccessService;
    private final FinalStageService finalStageService;

    public FinalStageController(
            MissionSessionRepository sessionRepository,
            TeamAccessService teamAccessService,
            FinalStageService finalStageService) {
        this.sessionRepository = sessionRepository;
        this.teamAccessService = teamAccessService;
        this.finalStageService = finalStageService;
    }

    @GetMapping("/{finalStageId}/status")
    public Map<String, Object> getFinalStageStatus(
            @PathVariable Long sessionId,
            @PathVariable Long finalStageId,
            Principal principal) {

        verifyTeamMembership(sessionId, principal);
        return finalStageService.getFinalStageStatus(sessionId, finalStageId);
    }

    @PostMapping("/{finalStageId}/submit")
    public Map<String, Object> submitFinalStage(
            @PathVariable Long sessionId,
            @PathVariable Long finalStageId,
            @RequestBody FinalStageSubmitPayload payload,
            Principal principal) {

        verifyTeamMembership(sessionId, principal);
        if (payload == null) {
            throw new FinalStageRuleViolationException("Το σώμα του αιτήματος είναι κενό.");
        }

        String username = principal != null ? principal.getName() : "anonymous";
        return finalStageService.submitFinalStage(
                sessionId,
                finalStageId,
                username,
                payload.evidenceIds(),
                payload.answer()
        );
    }

    @ExceptionHandler(FinalStageRuleViolationException.class)
    public ResponseEntity<Map<String, Object>> handleRuleViolation(FinalStageRuleViolationException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "FINAL_STAGE_LOCKED_OR_INVALID");
        body.put("message", ex.getMessage());
        body.put("missingPrerequisites", ex.getMissingPrerequisites());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    private void verifyTeamMembership(Long sessionId, Principal principal) {
        MissionSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Mission session not found"));

        if (principal == null || principal.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        teamAccessService.requireTeamMember(
                principal.getName(),
                session.getTeam().getId()
        );
    }

    public record FinalStageSubmitPayload(
            List<Long> evidenceIds,
            String answer
    ) {
        public FinalStageSubmitPayload {
            evidenceIds = evidenceIds != null ? List.copyOf(evidenceIds) : List.of();
        }
    }
}
