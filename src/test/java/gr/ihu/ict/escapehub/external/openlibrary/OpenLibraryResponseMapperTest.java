package gr.ihu.ict.escapehub.external.openlibrary;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenLibraryResponseMapperTest {

    private static final String WORK_ID = "OL450063W";
    private static final String AUTHOR_ID = "OL25342A";
    private static final String AUTHOR_NAME = "Mary Shelley";
    private static final String BIRTH_DATE = "30 August 1797";
    private static final String DEATH_DATE = "1 February 1851";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OpenLibraryResponseMapper mapper = new OpenLibraryResponseMapper();

    @Test
    void mapsBookSearchResultsFromFixture() throws Exception {
        JsonNode root = loadFixture("fixtures/openlibrary/book-search.json");
        List<OpenLibraryBookSearchResult> results = mapper.mapBookSearchResults(root);

        assertEquals(2, results.size());
        assertEquals(WORK_ID, results.get(0).workId());
        assertEquals("Frankenstein; or, The Modern Prometheus", results.get(0).title());
        assertEquals(List.of(AUTHOR_NAME), results.get(0).authorNames());
        assertEquals(List.of(AUTHOR_ID), results.get(0).authorIds());
        assertEquals(1818, results.get(0).firstPublishYear());

        assertEquals("OL12345W", results.get(1).workId());
        assertTrue(results.get(1).authorNames().isEmpty());
        assertNull(results.get(1).firstPublishYear());
    }

    @Test
    void mapsAuthorSearchResultsFromFixture() throws Exception {
        JsonNode root = loadFixture("fixtures/openlibrary/author-search.json");
        List<OpenLibraryAuthorSearchResult> results = mapper.mapAuthorSearchResults(root);

        assertEquals(1, results.size());
        assertEquals(AUTHOR_ID, results.get(0).authorId());
        assertEquals(AUTHOR_NAME, results.get(0).name());
        assertEquals(BIRTH_DATE, results.get(0).birthDate());
        assertEquals(DEATH_DATE, results.get(0).deathDate());
    }

    @Test
    void mapsWorkFromFixture() throws Exception {
        JsonNode root = loadFixture("fixtures/openlibrary/work-detail.json");
        Optional<OpenLibraryWork> work = mapper.mapWork(root);

        assertTrue(work.isPresent());
        assertEquals(WORK_ID, work.get().workId());
        assertEquals("A gothic novel about Victor Frankenstein.", work.get().description());
        assertEquals(List.of("Monsters", "Science fiction"), work.get().subjects());
        assertEquals(List.of(AUTHOR_ID), work.get().authorIds());
        assertEquals("Q150827", work.get().wikidataId());
    }

    @Test
    void mapsAuthorFromFixture() throws Exception {
        JsonNode root = loadFixture("fixtures/openlibrary/author-detail.json");
        Optional<OpenLibraryAuthor> author = mapper.mapAuthor(root);

        assertTrue(author.isPresent());
        assertEquals(AUTHOR_ID, author.get().authorId());
        assertEquals(AUTHOR_NAME, author.get().name());
        assertEquals("English novelist who wrote Frankenstein.", author.get().bio());
        assertEquals("Q47152", author.get().wikidataId());
    }

    @Test
    void handlesMissingAndUnexpectedValuesGracefully() throws Exception {
        String unexpectedJson = """
                {
                  "docs": [
                    {
                      "key": "/works/OL999W",
                      "title": null,
                      "author_name": "not-an-array",
                      "first_publish_year": "invalid-year"
                    },
                    {
                      "title": "Missing key entry"
                    }
                  ]
                }
                """;

        JsonNode root = objectMapper.readTree(unexpectedJson);
        List<OpenLibraryBookSearchResult> results = mapper.mapBookSearchResults(root);

        assertEquals(1, results.size());
        assertEquals("OL999W", results.get(0).workId());
        assertEquals("", results.get(0).title());
        assertTrue(results.get(0).authorNames().isEmpty());
        assertNull(results.get(0).firstPublishYear());
    }

    @Test
    void returnsEmptyOnNullOrErrorResponse() throws Exception {
        assertTrue(mapper.mapWork(null).isEmpty());
        assertTrue(mapper.mapAuthor(null).isEmpty());
        assertTrue(mapper.mapBookSearchResults(null).isEmpty());
        assertTrue(mapper.mapAuthorSearchResults(null).isEmpty());

        JsonNode errorNode = objectMapper.readTree("{\"error\":\"notfound\"}");
        assertTrue(mapper.mapWork(errorNode).isEmpty());
        assertTrue(mapper.mapAuthor(errorNode).isEmpty());
    }

    private JsonNode loadFixture(String path) throws IOException {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(stream, "Missing test fixture: " + path);
            return objectMapper.readTree(stream);
        }
    }
}
