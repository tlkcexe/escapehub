package gr.ihu.ict.escapehub.external.openlibrary;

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
public class OpenLibraryClient {

    private static final String SEARCH_FIELDS =
            "key,title,author_name,author_key,first_publish_year";

    private final RestClient restClient;
    private final OpenLibraryRateLimiter rateLimiter;

    @Autowired
    public OpenLibraryClient(
            RestClient.Builder builder,
            OpenLibraryProperties properties,
            OpenLibraryRateLimiter rateLimiter
    ) {
        this(withTimeouts(builder, properties), properties.baseUrl(),
                properties.userAgent(), rateLimiter);
    }

    OpenLibraryClient(RestClient.Builder builder, String baseUrl, String userAgent) {
        this(builder, baseUrl, userAgent, new OpenLibraryRateLimiter());
    }

    OpenLibraryClient(
            RestClient.Builder builder,
            String baseUrl,
            String userAgent,
            OpenLibraryRateLimiter rateLimiter
    ) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .build();
        this.rateLimiter = rateLimiter;
    }

    private static RestClient.Builder withTimeouts(
            RestClient.Builder builder,
            OpenLibraryProperties properties
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));
        return builder.requestFactory(factory);
    }

    @Cacheable(
            cacheNames = "openLibrarySearch",
            key = "'books:' + #title + ':' + (#author != null ? #author : '') + ':' + #limit"
    )
    public JsonNode searchBooks(String title, String author, int limit) {
        rateLimiter.acquire();

        try {
            return restClient.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path("/search.json");
                        if (title != null && !title.isBlank()) {
                            uriBuilder.queryParam("title", title);
                        }
                        if (author != null && !author.isBlank()) {
                            uriBuilder.queryParam("author", author);
                        }
                        uriBuilder.queryParam("fields", SEARCH_FIELDS);
                        uriBuilder.queryParam("limit", limit);
                        return uriBuilder.build();
                    })
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new OpenLibraryClientException(
                    "Σφάλμα κατά την αναζήτηση βιβλίου στο Open Library για: " + title, ex);
        }
    }

    @Cacheable(
            cacheNames = "openLibrarySearch",
            key = "'authors:' + #query + ':' + #limit"
    )
    public JsonNode searchAuthors(String query, int limit) {
        rateLimiter.acquire();

        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search/authors.json")
                            .queryParam("q", query)
                            .queryParam("limit", limit)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new OpenLibraryClientException(
                    "Σφάλμα κατά την αναζήτηση συγγραφέα στο Open Library για: " + query, ex);
        }
    }

    @Cacheable(cacheNames = "openLibraryWorks", key = "#workId")
    public JsonNode getWork(String workId) {
        String cleanId = normalizeId(workId, "/works/");
        rateLimiter.acquire();

        try {
            JsonNode response = restClient.get()
                    .uri("/works/{workId}.json", cleanId)
                    .retrieve()
                    .body(JsonNode.class);

            validateNoApiError(response, cleanId);
            return response;
        } catch (RestClientException ex) {
            throw new OpenLibraryClientException(
                    "Σφάλμα κατά την ανάκτηση έργου από το Open Library: " + cleanId, ex);
        }
    }

    @Cacheable(cacheNames = "openLibraryAuthors", key = "#authorId")
    public JsonNode getAuthor(String authorId) {
        String cleanId = normalizeId(authorId, "/authors/");
        rateLimiter.acquire();

        try {
            JsonNode response = restClient.get()
                    .uri("/authors/{authorId}.json", cleanId)
                    .retrieve()
                    .body(JsonNode.class);

            validateNoApiError(response, cleanId);
            return response;
        } catch (RestClientException ex) {
            throw new OpenLibraryClientException(
                    "Σφάλμα κατά την ανάκτηση συγγραφέα από το Open Library: " + cleanId, ex);
        }
    }

    private static String normalizeId(String rawId, String prefix) {
        if (rawId == null || rawId.isBlank()) {
            throw new OpenLibraryClientException("Το αναγνωριστικό Open Library δεν μπορεί να είναι κενό.");
        }
        String trimmed = rawId.trim();
        if (trimmed.startsWith(prefix)) {
            trimmed = trimmed.substring(prefix.length());
        }
        if (trimmed.endsWith(".json")) {
            trimmed = trimmed.substring(0, trimmed.length() - ".json".length());
        }
        return trimmed;
    }

    private static void validateNoApiError(JsonNode response, String id) {
        if (response != null && response.has("error")) {
            String error = response.path("error").asText("Unknown Open Library error");
            throw new OpenLibraryClientException(
                    "Open Library API error για " + id + ": " + error);
        }
    }
}
