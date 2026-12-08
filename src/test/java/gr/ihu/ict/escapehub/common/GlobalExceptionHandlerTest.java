
package gr.ihu.ict.escapehub.common;

import gr.ihu.ict.escapehub.external.service.ExternalApiUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    @Test
    void shouldReturnServiceUnavailableWhenExternalApiFails() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ExternalApiUnavailableException exception =
                new ExternalApiUnavailableException(
                        "External API failed",
                        new RuntimeException("Connection timeout")
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleExternalApiUnavailable(exception);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(503, response.getBody().get("status"));
        assertEquals(
                "Η εξωτερική υπηρεσία δεν είναι προσωρινά διαθέσιμη. "
                        + "Δοκιμάστε ξανά αργότερα.",
                response.getBody().get("message")
        );
    }
}
