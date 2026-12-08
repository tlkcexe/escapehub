
package gr.ihu.ict.escapehub.external.wikidata;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class WikidataClient {

    private final RestClient restClient;
    private final WikidataRateLimiter rateLimiter;

    @Autowired
    public WikidataClient(
            RestClient.Builder builder,
            WikidataProperties properties,
            WikidataRateLimiter rateLimiter
    ) {
        this(withTimeouts(builder, properties), properties.baseUrl(),
                properties.userAgent(), rateLimiter);
    }

    WikidataClient(RestClient.Builder builder, String baseUrl, String userAgent) {
        this(builder, baseUrl, userAgent, new WikidataRateLimiter());
    }

    WikidataClient(
            RestClient.Builder builder,
            String baseUrl,
            String userAgent,
            WikidataRateLimiter rateLimiter
    ) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .build();
        this.rateLimiter = rateLimiter;
    }

    private static RestClient.Builder withTimeouts(
            RestClient.Builder builder,
            WikidataProperties properties
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));
        return builder.requestFactory(factory);
    }

    @Cacheable(cacheNames = "wikidataSearch", key = "#query + ':' + #language")
    public JsonNode searchEntities(String query, String language) {
        rateLimiter.acquire();

        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .queryParam("action", "wbsearchentities")
                            .queryParam("search", query)
                            .queryParam("language", language)
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new WikidataClientException(
                    "Σφάλμα κατά την αναζήτηση στο Wikidata για: " + query, ex);
        }
    }

    @Cacheable(cacheNames = "wikidataEntities", key = "#entityId")
    public JsonNode getEntity(String entityId) {
        rateLimiter.acquire();

        try {
            JsonNode response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .queryParam("action", "wbgetentities")
                            .queryParam("ids", entityId)
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            if (response != null && response.has("error")) {
                String info = response.path("error").path("info")
                        .asText("Unknown Wikidata error");
                throw new WikidataClientException(
                        "Wikidata API error για " + entityId + ": " + info);
            }
            return response;
        } catch (RestClientException ex) {
            throw new WikidataClientException(
                    "Σφάλμα κατά την ανάκτηση οντότητας: " + entityId, ex);
        }
    }

    @Cacheable(
            cacheNames = "wikidataClaims",
            key = "#entityId + ':' + #propertyId"
    )
    public JsonNode getClaims(String entityId, String propertyId) {
        rateLimiter.acquire();

        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .queryParam("action", "wbgetclaims")
                            .queryParam("entity", entityId)
                            .queryParam("property", propertyId)
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new WikidataClientException(
                    "Σφάλμα κατά την ανάκτηση ιδιότητας "
                            + propertyId + " για " + entityId, ex);
        }
    }
}
