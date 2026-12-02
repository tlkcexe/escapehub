package gr.ihu.ict.escapehub.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Το όνομα χρήστη είναι υποχρεωτικό.")
        @Size(min = 3, max = 50, message = "Το όνομα χρήστη πρέπει να έχει από 3 έως 50 χαρακτήρες.")
        @Pattern(
                regexp = "^[a-zA-Z0-9._-]+$",
                message = "Το όνομα χρήστη επιτρέπει μόνο γράμματα, αριθμούς και τα σύμβολα . _ -"
        )
        String username,

        @NotBlank(message = "Το email είναι υποχρεωτικό.")
        @Email(message = "Η μορφή του email δεν είναι έγκυρη.")
        @Size(max = 255, message = "Το email είναι πολύ μεγάλο.")
        String email,

        @NotBlank(message = "Ο κωδικός πρόσβασης είναι υποχρεωτικός.")
        @Size(min = 8, max = 100, message = "Ο κωδικός πρόσβασης πρέπει να έχει τουλάχιστον 8 χαρακτήρες.")
        String password
) {
}