package gr.ihu.ict.escapehub.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, passwordEncoder);
    }

    @Test
    void registerHashesPasswordAndNormalizesEmail() {
        when(userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.register(
                new RegisterRequest(" alice ", "Alice@Example.com ", "secret123")
        );

        assertEquals("alice", saved.getUsername());
        assertEquals("alice@example.com", saved.getEmail());
        assertNotEquals("secret123", saved.getPasswordHash());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(true);

        assertThrows(
                DuplicateUserException.class,
                () -> authService.register(new RegisterRequest("alice", "a@example.com", "secret123"))
        );
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("a@example.com")).thenReturn(true);

        assertThrows(
                DuplicateUserException.class,
                () -> authService.register(new RegisterRequest("alice", "a@example.com", "secret123"))
        );
    }

    @Test
    void authenticateAcceptsValidPassword() {
        String hash = passwordEncoder.encode("secret123");
        User existing = new User("alice", "alice@example.com", hash);
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(existing));

        User authenticated = authService.authenticate(new LoginRequest("alice", "secret123"));

        assertEquals("alice", authenticated.getUsername());
    }

    @Test
    void authenticateRejectsWrongPassword() {
        String hash = passwordEncoder.encode("secret123");
        User existing = new User("alice", "alice@example.com", hash);
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(existing));

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.authenticate(new LoginRequest("alice", "wrongpass"))
        );
    }
}