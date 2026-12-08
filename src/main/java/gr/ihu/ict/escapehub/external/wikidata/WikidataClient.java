package gr.ihu.ict.escapehub.external.wikidata;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class WikidataClient {

    private final RestClient restClient;

    @Autowired
    public WikidataClient(RestClient.Builder builder, WikidataProperties properties) {
        this(withTimeouts(builder, properties), properties.baseUrl(), properties.userAgent());
    }

    WikidataClient(RestClient.Builder builder, String baseUrl, String userAgent) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .build();
    }

    private static RestClient.Builder withTimeouts(RestClient.Builder builder, WikidataProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));
        return builder.requestFactory(factory);
    }

    public JsonNode searchEntities(String query, String language) {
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
            throw new WikidataClientException("Σφάλμα κατά την αναζήτηση στο Wikidata για: " + query, ex);
        }
    }

    public JsonNode getEntity(String entityId) {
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
                String info = response.path("error").path("info").asText("Unknown Wikidata error");
                throw new WikidataClientException("Wikidata API error για " + entityId + ": " + info);
            }
            return response;
        } catch (RestClientException ex) {
            throw new WikidataClientException("Σφάλμα κατά την ανάκτηση οντότητας: " + entityId, ex);
        }
    }

    public JsonNode getClaims(String entityId, String propertyId) {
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
                    "Σφάλμα κατά την ανάκτηση ιδιότητας " + propertyId + " για " + entityId, ex);
        }
    }
}