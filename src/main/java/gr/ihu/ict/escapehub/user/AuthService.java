package gr.ihu.ict.escapehub.user;

import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(RegisterRequest request) {
        String normalizedUsername = request.username().trim();
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new DuplicateUserException("Το όνομα χρήστη χρησιμοποιείται ήδη.");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateUserException("Υπάρχει ήδη λογαριασμός με αυτό το email.");
        }

        String hash = passwordEncoder.encode(request.password());
        User user = new User(normalizedUsername, normalizedEmail, hash);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User authenticate(LoginRequest request) {
        String identifier = request.identifier().trim();

        Optional<User> candidate = identifier.contains("@")
                ? userRepository.findByEmailIgnoreCase(identifier.toLowerCase(Locale.ROOT))
                : userRepository.findByUsernameIgnoreCase(identifier);

        User user = candidate.orElseThrow(
                () -> new InvalidCredentialsException("Λάθος όνομα χρήστη/email ή κωδικός πρόσβασης.")
        );

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Λάθος όνομα χρήστη/email ή κωδικός πρόσβασης.");
        }

        return user;
    }

    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username);
    }
}