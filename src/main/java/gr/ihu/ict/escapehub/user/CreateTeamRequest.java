package gr.ihu.ict.escapehub.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTeamRequest(
        @NotBlank(message = "Το όνομα της ομάδας είναι υποχρεωτικό.")
        @Size(min = 3, max = 100, message = "Το όνομα της ομάδας πρέπει να έχει από 3 έως 100 χαρακτήρες.")
        String name
) {
}