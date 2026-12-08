package gr.ihu.ict.escapehub.external.wikidata;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class WikidataResponseMapper {

    private static final String BIRTH_DATE_PROPERTY = "P569";
    private static final String SPOUSE_PROPERTY = "P26";
    private static final String FATHER_PROPERTY = "P22";
    private static final String MOTHER_PROPERTY = "P25";

    public List<WikidataSearchResult> mapSearchResults(JsonNode root) {
        if (root == null || !root.path("search").isArray()) {
            return List.of();
        }

        List<WikidataSearchResult> results = new ArrayList<>();
        for (JsonNode item : root.path("search")) {
            String id = item.path("id").asText("");
            if (id.isBlank()) {
                continue;
            }
            String label = item.path("label").asText("");
            String description = item.path("description").asText("");
            results.add(new WikidataSearchResult(id, label, description));
        }
        return results;
    }

    public Optional<WikidataPerson> mapPerson(JsonNode root, String entityId) {
        if (root == null || entityId == null || entityId.isBlank() || root.has("error")) {
            return Optional.empty();
        }

        JsonNode entity = root.path("entities").path(entityId);
        if (entity.isMissingNode() || !entity.isObject() || entity.has("missing")) {
            return Optional.empty();
        }

        String id = entity.path("id").asText(entityId);
        String name = entity.path("labels").path("en").path("value").asText("");
        String description = entity.path("descriptions").path("en").path("value").asText("");

        JsonNode claims = entity.path("claims");
        String birthDate = extractDate(claims, BIRTH_DATE_PROPERTY);
        List<String> spouses = extractEntityIds(claims, SPOUSE_PROPERTY);
        List<String> fathers = extractEntityIds(claims, FATHER_PROPERTY);
        List<String> mothers = extractEntityIds(claims, MOTHER_PROPERTY);

        return Optional.of(new WikidataPerson(id, name, description, birthDate, spouses, fathers, mothers));
    }

    private String extractDate(JsonNode claims, String propertyId) {
        JsonNode propertyClaims = claims.path(propertyId);
        if (!propertyClaims.isArray() || propertyClaims.isEmpty()) {
            return "";
        }

        String rawTime = propertyClaims.get(0)
                .path("mainsnak")
                .path("datavalue")
                .path("value")
                .path("time")
                .asText("");

        if (rawTime.isBlank()) {
            return "";
        }
        String cleaned = rawTime.startsWith("+") ? rawTime.substring(1) : rawTime;
        int tIndex = cleaned.indexOf('T');
        return tIndex > 0 ? cleaned.substring(0, tIndex) : cleaned;
    }

    private List<String> extractEntityIds(JsonNode claims, String propertyId) {
        JsonNode propertyClaims = claims.path(propertyId);
        if (!propertyClaims.isArray()) {
            return List.of();
        }

        List<String> ids = new ArrayList<>();
        for (JsonNode claim : propertyClaims) {
            String targetId = claim.path("mainsnak")
                    .path("datavalue")
                    .path("value")
                    .path("id")
                    .asText("");
            if (!targetId.isBlank()) {
                ids.add(targetId);
            }
        }
        return ids;
    }
}