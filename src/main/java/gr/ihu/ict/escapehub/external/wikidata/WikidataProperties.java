package gr.ihu.ict.escapehub.external.wikidata;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "escapehub.wikidata")
public record WikidataProperties(
        String baseUrl,
        String userAgent,
        int connectTimeoutMs,
        int readTimeoutMs
) {
}