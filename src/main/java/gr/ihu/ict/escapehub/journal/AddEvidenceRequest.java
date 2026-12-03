package gr.ihu.ict.escapehub.journal;

import jakarta.validation.constraints.NotNull;

public record AddEvidenceRequest(
        @NotNull Long evidenceId
) {
}
