package gr.ihu.ict.escapehub.user;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Εισάγετε όνομα χρήστη ή email.")
        String identifier,

        @NotBlank(message = "Εισάγετε κωδικό πρόσβασης.")
        String password
) {
}