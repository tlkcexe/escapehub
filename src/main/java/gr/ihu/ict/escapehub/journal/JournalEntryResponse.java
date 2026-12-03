package gr.ihu.ict.escapehub.journal;

import java.time.Instant;

public record JournalEntryResponse(
        Long id,
        Long evidenceId,
        String title,
        String description,
        Instant collectedAt
) {
    public static JournalEntryResponse from(CollectedEvidence collected) {
        return new JournalEntryResponse(
                collected.getId(),
                collected.getEvidence().getId(),
                collected.getEvidence().getTitle(),
                collected.getEvidence().getDescription(),
                collected.getCollectedAt()
        );
    }
}
