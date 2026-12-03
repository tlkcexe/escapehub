package gr.ihu.ict.escapehub.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record JoinTeamRequest(
        @NotBlank(message = "Ο κωδικός πρόσκλησης είναι υποχρεωτικός.")
        @Size(min = 4, max = 16, message = "Μη έγκυρη μορφή κωδικού πρόσκλησης.")
        String inviteCode
) {
}