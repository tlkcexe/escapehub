package gr.ihu.ict.escapehub.journal;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public List<JournalEntryResponse> getFindings(
            @PathVariable Long sessionId
    ) {
        return findingService.getFindings(sessionId);
    }
}
