package gr.ihu.ict.escapehub.mission.data;

import jakarta.validation.constraints.NotBlank;

public record SequentialPuzzleActionRequest(
        @NotBlank(message = "Η ενέργεια είναι υποχρεωτική.")
        String action
) {
}