
package gr.ihu.ict.escapehub.journal;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

@RestController
@RequestMapping("/api/v1/sessions/{sessionId}/journal")
public class SharedJournalController {

    private final SharedJournalService sharedJournalService;


    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP2",
            justification = "Spring-managed service injected through constructor"
    )
    public SharedJournalController(SharedJournalService sharedJournalService) {
        this.sharedJournalService = sharedJournalService;
    }


    @PostMapping
    public ResponseEntity<JournalEntryResponse> addEvidence(
            @PathVariable Long sessionId,
            @Valid @RequestBody AddEvidenceRequest request
    ) {
        JournalEntryResponse response = sharedJournalService.addEvidence(
                sessionId, request.evidenceId()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<JournalEntryResponse> getJournal(
            @PathVariable Long sessionId
    ) {
        return sharedJournalService.getCollectedEvidence(sessionId);
    }
}
