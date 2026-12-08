package gr.ihu.ict.escapehub.external.openlibrary;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenLibraryClientTest {

    private static final String BASE_URL = "https://openlibrary.org";
    private static final String USER_AGENT = "EscapeHub-Test/1.0";

    private MockRestServiceServer server;
    private OpenLibraryClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        OpenLibraryRateLimiter fastLimiter = new OpenLibraryRateLimiter(Duration.ZERO);
        client = new OpenLibraryClient(builder, BASE_URL, USER_AGENT, fastLimiter);
    }

    @Test
    void searchBooksReturnsParsedJson() {
        String json = """
                {
                  "numFound": 1,
                  "docs": [
                    {
                      "key": "/works/OL450063W",
                      "title": "Frankenstein; or, The Modern Prometheus",
                      "author_name": ["Mary Shelley"],
                      "author_key": ["OL25342A"],
                      "first_publish_year": 1818
                    }
                  ]
                }
                """;

        server.expect(requestTo(BASE_URL
                        + "/search.json?title=Frankenstein&author=Mary%20Shelley"
                        + "&fields=key,title,author_name,author_key,first_publish_year&limit=3"))
                .andExpect(header("User-Agent", USER_AGENT))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        JsonNode result = client.searchBooks("Frankenstein", "Mary Shelley", 3);

        assertEquals(1, result.path("numFound").asInt());
        assertEquals("/works/OL450063W", result.path("docs").get(0).path("key").asText());
        server.verify();
    }

    @Test
    void searchAuthorsReturnsParsedJson() {
        String json = """
                {
                  "numFound": 1,
                  "docs": [
                    {
                      "key": "OL25342A",
                      "name": "Mary Shelley",
                      "birth_date": "30 August 1797",
                      "death_date": "1 February 1851"
                    }
                  ]
                }
                """;

        server.expect(requestTo(BASE_URL + "/search/authors.json?q=Mary%20Shelley&limit=3"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        JsonNode result = client.searchAuthors("Mary Shelley", 3);

        assertEquals("OL25342A", result.path("docs").get(0).path("key").asText());
        server.verify();
    }

    @Test
    void getWorkNormalizesPrefixAndReturnsJson() {
        String json = """
                {
                  "key": "/works/OL450063W",
                  "title": "Frankenstein; or, The Modern Prometheus"
                }
                """;

        server.expect(requestTo(BASE_URL + "/works/OL450063W.json"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        JsonNode result = client.getWork("/works/OL450063W");

        assertEquals("Frankenstein; or, The Modern Prometheus", result.path("title").asText());
        server.verify();
    }

    @Test
    void getWorkThrowsWhenApiReturnsErrorPayload() {
        String errorJson = """
                {
                  "error": "notfound",
                  "key": "/works/OL999999999999W"
                }
                """;

        server.expect(requestTo(BASE_URL + "/works/OL999999999999W.json"))
                .andRespond(withSuccess(errorJson, MediaType.APPLICATION_JSON));

        assertThrows(OpenLibraryClientException.class,
                () -> client.getWork("OL999999999999W"));
        server.verify();
    }

    @Test
    void getAuthorThrowsOnHttpError() {
        server.expect(requestTo(BASE_URL + "/authors/OL999999A.json"))
                .andRespond(withResourceNotFound());

        assertThrows(OpenLibraryClientException.class,
                () -> client.getAuthor("OL999999A"));
        server.verify();
    }
}
