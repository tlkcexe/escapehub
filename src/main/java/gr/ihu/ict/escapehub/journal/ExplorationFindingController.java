package gr.ihu.ict.escapehub.journal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sessions/{sessionId}/journal/findings")
public class ExplorationFindingController {

    private final ExplorationFindingService findingService;

    public ExplorationFindingController(
            ExplorationFindingService findingService
    ) {
        this.findingService = findingService;
    }

    public record FindingRequest(
            String sourceId,
            String title,
            String description
    ) {}

    @PostMapping
    public ResponseEntity<JournalEntryResponse> saveFinding(
            @PathVariable Long sessionId,
            @RequestBody FindingRequest request
    ) {
        JournalEntryResponse response =
                findingService.saveFinding(
                        sessionId,
                        request.sourceId(),
                        request.title(),
                        request.description()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    @GetMapping
    public java.util.List<JournalEntryResponse> getFindings(
            @PathVariable Long sessionId
    ) {
        return findingService.getFindings(sessionId);
    }
}