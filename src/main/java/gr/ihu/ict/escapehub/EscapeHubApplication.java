package gr.ihu.ict.escapehub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Κεντρικό σημείο εκκίνησης της πλατφόρμας EscapeHub.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class EscapeHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(EscapeHubApplication.class, args);
    }
}
