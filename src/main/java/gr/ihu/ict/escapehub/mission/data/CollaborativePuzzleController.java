package gr.ihu.ict.escapehub.mission.data;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import gr.ihu.ict.escapehub.mission.service.CollaborativePuzzleService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sessions")
public class CollaborativePuzzleController {

    private final CollaborativePuzzleService collaborativePuzzleService;

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public CollaborativePuzzleController(
            CollaborativePuzzleService collaborativePuzzleService
    ) {
        this.collaborativePuzzleService = collaborativePuzzleService;
    }

    @PostMapping("/{sessionId}/puzzles/{puzzleId}/contributions")
    public Map<String, Object> submitContribution(
            @PathVariable Long sessionId,
            @PathVariable Long puzzleId,
            @Valid @RequestBody CollaborativePuzzleSubmissionRequest request,
            Principal principal
    ) {
        return collaborativePuzzleService.submitContribution(
                sessionId,
                puzzleId,
                principal.getName(),
                request.partKey(),
                request.answer()
        );
    }

    @GetMapping("/{sessionId}/puzzles/{puzzleId}/contributions")
    public Map<String, Object> getContributions(
            @PathVariable Long sessionId,
            @PathVariable Long puzzleId,
            Principal principal
    ) {
        return collaborativePuzzleService.getStatus(
                sessionId,
                puzzleId,
                principal.getName()
        );
    }
}