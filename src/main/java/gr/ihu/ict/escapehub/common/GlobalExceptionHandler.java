package gr.ihu.ict.escapehub.common;

import gr.ihu.ict.escapehub.mission.engine.StageLockedException;
import gr.ihu.ict.escapehub.user.DuplicateTeamException;
import gr.ihu.ict.escapehub.user.DuplicateUserException;
import gr.ihu.ict.escapehub.user.InvalidCredentialsException;
import gr.ihu.ict.escapehub.user.InvalidInviteCodeException;
import gr.ihu.ict.escapehub.user.TeamAccessDeniedException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import gr.ihu.ict.escapehub.external.service.ExternalApiUnavailableException;
import gr.ihu.ict.escapehub.mission.engine.CollaborativeRuleException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("message", "Μη έγκυρα στοιχεία εισόδου.");
        body.put("errors", fieldErrors);

        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(DuplicateUserException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicate(DuplicateUserException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "status", HttpStatus.CONFLICT.value(),
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentials(
            InvalidCredentialsException ex
    ) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "status", HttpStatus.UNAUTHORIZED.value(),
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(DuplicateTeamException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateTeam(
            DuplicateTeamException ex
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "status", HttpStatus.CONFLICT.value(),
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(InvalidInviteCodeException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidInviteCode(
            InvalidInviteCodeException ex
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "status", HttpStatus.NOT_FOUND.value(),
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(TeamAccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleTeamAccessDenied(
            TeamAccessDeniedException ex
    ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "status", HttpStatus.FORBIDDEN.value(),
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(StageLockedException.class)
    public ResponseEntity<Map<String, Object>> handleStageLocked(
            StageLockedException ex
    ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "status", HttpStatus.FORBIDDEN.value(),
                "message", ex.getMessage()
        ));
    }
    @ExceptionHandler(ExternalApiUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleExternalApiUnavailable(
            ExternalApiUnavailableException ex
    ) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                "message", "Η εξωτερική υπηρεσία δεν είναι προσωρινά διαθέσιμη. "
                        + "Δοκιμάστε ξανά αργότερα."
        ));
    }

    @ExceptionHandler(CollaborativeRuleException.class)
    public ResponseEntity<Map<String, Object>> handleCollaborativeRule(
            CollaborativeRuleException ex
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "status", HttpStatus.CONFLICT.value(),
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(
            IllegalArgumentException ex
    ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", HttpStatus.BAD_REQUEST.value(),
                "message", ex.getMessage()
        ));
    }
}
