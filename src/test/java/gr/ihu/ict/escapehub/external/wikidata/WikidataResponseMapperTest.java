package gr.ihu.ict.escapehub.external.wikidata;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class WikidataResponseMapperTest {

    private ObjectMapper objectMapper;
    private WikidataResponseMapper mapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mapper = new WikidataResponseMapper();
    }

    @Test
    void mapsSearchResultsFromFixture() throws IOException {
        JsonNode root = loadFixture("mary-shelley-search.json");

        List<WikidataSearchResult> results = mapper.mapSearchResults(root);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).id()).isEqualTo("Q47152");
        assertThat(results.get(0).label()).isEqualTo("Mary Shelley");
        assertThat(results.get(0).description()).isEqualTo("English novelist (1797–1851)");
    }

    @Test
    void mapsPersonAndFamilyRelationsFromFixture() throws IOException {
        JsonNode root = loadFixture("mary-shelley-entity.json");

        Optional<WikidataPerson> personOpt = mapper.mapPerson(root, "Q47152");

        assertThat(personOpt).isPresent();
        WikidataPerson person = personOpt.get();
        assertThat(person.id()).isEqualTo("Q47152");
        assertThat(person.name()).isEqualTo("Mary Shelley");
        assertThat(person.description()).isEqualTo("English novelist");
        assertThat(person.birthDate()).isEqualTo("1797-08-30");
        assertThat(person.spouseIds()).containsExactly("Q93343");
        assertThat(person.fatherIds()).containsExactly("Q184697");
        assertThat(person.motherIds()).containsExactly("Q101638");
    }

    @Test
    void handlesMissingAndUnexpectedValuesWithoutException() throws IOException {
        JsonNode root = loadFixture("incomplete-entity.json");

        Optional<WikidataPerson> personOpt = mapper.mapPerson(root, "Q12345");

        assertThat(personOpt).isPresent();
        WikidataPerson person = personOpt.get();
        assertThat(person.id()).isEqualTo("Q12345");
        assertThat(person.name()).isEmpty();
        assertThat(person.description()).isEmpty();
        assertThat(person.birthDate()).isEmpty();
        assertThat(person.spouseIds()).isEmpty();
        assertThat(person.fatherIds()).isEmpty();
        assertThat(person.motherIds()).isEmpty();
    }

    @Test
    void returnsEmptyWhenInputIsNullOrEntityNotFound() {
        assertThat(mapper.mapSearchResults(null)).isEmpty();
        assertThat(mapper.mapPerson(null, "Q47152")).isEmpty();
        assertThat(mapper.mapPerson(objectMapper.createObjectNode(), "Q47152")).isEmpty();
    }

    private JsonNode loadFixture(String filename) throws IOException {
        String path = "/fixtures/wikidata/" + filename;
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            assertThat(stream).as("Fixture %s must exist", path).isNotNull();
            return objectMapper.readTree(stream);
        }
    }
}