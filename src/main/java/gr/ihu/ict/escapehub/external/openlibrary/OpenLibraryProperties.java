package gr.ihu.ict.escapehub.external.openlibrary;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "escapehub.openlibrary")
public record OpenLibraryProperties(
        String baseUrl,
        String userAgent,
        int connectTimeoutMs,
        int readTimeoutMs
) {
}
