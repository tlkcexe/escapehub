package gr.ihu.ict.escapehub.mission.data;

import jakarta.validation.constraints.NotBlank;

public record CollaborativePuzzleSubmissionRequest(
        @NotBlank(message = "Το μέρος του γρίφου είναι υποχρεωτικό.")
        String partKey,
        @NotBlank(message = "Η απάντηση είναι υποχρεωτική.")
        String answer
) {
}