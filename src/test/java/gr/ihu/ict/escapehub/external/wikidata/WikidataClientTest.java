package gr.ihu.ict.escapehub.external.wikidata;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WikidataClientTest {

    private static final String BASE_URL = "https://www.wikidata.org/w/api.php";
    private static final String USER_AGENT = "EscapeHub/0.3.0 (Test)";

    private MockRestServiceServer server;
    private WikidataClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new WikidataClient(builder, BASE_URL, USER_AGENT);
    }

    @Test
    void searchEntitiesSendsUserAgentAndReturnsResults() {
        String json = """
                {
                  "search": [
                    { "id": "Q47152", "label": "Mary Shelley" }
                  ]
                }
                """;

        server.expect(requestTo(BASE_URL
                        + "?action=wbsearchentities&search=Mary%20Shelley&language=en&format=json"))
                .andExpect(header(HttpHeaders.USER_AGENT, USER_AGENT))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        JsonNode result = client.searchEntities("Mary Shelley", "en");

        assertThat(result.path("search").get(0).path("id").asText()).isEqualTo("Q47152");
        server.verify();
    }

    @Test
    void getEntityReturnsEntityData() {
        String json = """
                {
                  "entities": {
                    "Q47152": {
                      "id": "Q47152",
                      "labels": { "en": { "value": "Mary Shelley" } }
                    }
                  }
                }
                """;

        server.expect(requestTo(BASE_URL + "?action=wbgetentities&ids=Q47152&format=json"))
                .andExpect(header(HttpHeaders.USER_AGENT, USER_AGENT))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        JsonNode result = client.getEntity("Q47152");

        assertThat(result.path("entities").path("Q47152").path("id").asText()).isEqualTo("Q47152");
        server.verify();
    }

    @Test
    void getEntityThrowsExceptionWhenWikidataReturnsError() {
        String json = """
                {
                  "error": {
                    "code": "no-such-entity",
                    "info": "Could not find an entity with the ID Q999999999."
                  }
                }
                """;

        server.expect(requestTo(BASE_URL + "?action=wbgetentities&ids=Q999999999&format=json"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.getEntity("Q999999999"))
                .isInstanceOf(WikidataClientException.class)
                .hasMessageContaining("Could not find an entity");
    }

    @Test
    void getClaimsReturnsFamilyRelationProperty() {
        String json = """
                {
                  "claims": {
                    "P26": [
                      { "mainsnak": { "datavalue": { "value": { "id": "Q93343" } } } }
                    ]
                  }
                }
                """;

        server.expect(requestTo(BASE_URL + "?action=wbgetclaims&entity=Q47152&property=P26&format=json"))
                .andExpect(header(HttpHeaders.USER_AGENT, USER_AGENT))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        JsonNode result = client.getClaims("Q47152", "P26");

        assertThat(result.path("claims").path("P26").get(0)
                .path("mainsnak").path("datavalue").path("value").path("id").asText())
                .isEqualTo("Q93343");
        server.verify();
    }

    @Test
    void throwsWikidataClientExceptionOnServerError() {
        server.expect(requestTo(BASE_URL + "?action=wbgetentities&ids=Q47152&format=json"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.getEntity("Q47152"))
                .isInstanceOf(WikidataClientException.class);
    }
}