package gr.ihu.ict.escapehub.external.openlibrary;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class OpenLibraryResponseMapper {

    private static final String WORKS_PREFIX = "/works/";
    private static final String AUTHORS_PREFIX = "/authors/";
    private static final String EMPTY = "";
    private static final String DOCS_FIELD = "docs";
    private static final String KEY_FIELD = "key";
    private static final String TITLE_FIELD = "title";
    private static final String NAME_FIELD = "name";
    private static final String BIRTH_DATE_FIELD = "birth_date";
    private static final String DEATH_DATE_FIELD = "death_date";
    private static final String ERROR_FIELD = "error";
    private static final String WIKIDATA_FIELD = "wikidata";

    public List<OpenLibraryBookSearchResult> mapBookSearchResults(JsonNode root) {
        if (root == null || !root.path(DOCS_FIELD).isArray()) {
            return List.of();
        }

        List<OpenLibraryBookSearchResult> results = new ArrayList<>();
        for (JsonNode doc : root.path(DOCS_FIELD)) {
            String workId = stripPrefix(doc.path(KEY_FIELD).asText(EMPTY), WORKS_PREFIX);
            if (workId.isBlank()) {
                continue;
            }
            String title = doc.path(TITLE_FIELD).asText(EMPTY);
            List<String> authorNames = extractStringList(doc.path("author_name"));
            List<String> authorIds = extractStringList(doc.path("author_key"));
            Integer firstPublishYear = extractInteger(doc, "first_publish_year");

            results.add(new OpenLibraryBookSearchResult(
                    workId, title, authorNames, authorIds, firstPublishYear));
        }
        return results;
    }

    public List<OpenLibraryAuthorSearchResult> mapAuthorSearchResults(JsonNode root) {
        if (root == null || !root.path(DOCS_FIELD).isArray()) {
            return List.of();
        }

        List<OpenLibraryAuthorSearchResult> results = new ArrayList<>();
        for (JsonNode doc : root.path(DOCS_FIELD)) {
            String authorId = stripPrefix(doc.path(KEY_FIELD).asText(EMPTY), AUTHORS_PREFIX);
            if (authorId.isBlank()) {
                continue;
            }
            String name = doc.path(NAME_FIELD).asText(EMPTY);
            String birthDate = doc.path(BIRTH_DATE_FIELD).asText(EMPTY);
            String deathDate = doc.path(DEATH_DATE_FIELD).asText(EMPTY);

            results.add(new OpenLibraryAuthorSearchResult(
                    authorId, name, birthDate, deathDate));
        }
        return results;
    }

    public Optional<OpenLibraryWork> mapWork(JsonNode root) {
        if (root == null || !root.isObject() || root.has(ERROR_FIELD)) {
            return Optional.empty();
        }

        String workId = stripPrefix(root.path(KEY_FIELD).asText(EMPTY), WORKS_PREFIX);
        if (workId.isBlank()) {
            return Optional.empty();
        }

        String title = root.path(TITLE_FIELD).asText(EMPTY);
        String description = extractTextOrValue(root.path("description"));
        List<String> subjects = extractStringList(root.path("subjects"));
        List<String> authorIds = extractWorkAuthorIds(root.path("authors"));
        String wikidataId = extractWikidataId(root);

        return Optional.of(new OpenLibraryWork(
                workId, title, description, subjects, authorIds, wikidataId));
    }

    public Optional<OpenLibraryAuthor> mapAuthor(JsonNode root) {
        if (root == null || !root.isObject() || root.has(ERROR_FIELD)) {
            return Optional.empty();
        }

        String authorId = stripPrefix(root.path(KEY_FIELD).asText(EMPTY), AUTHORS_PREFIX);
        if (authorId.isBlank()) {
            return Optional.empty();
        }

        String name = root.path(NAME_FIELD).asText(EMPTY);
        String birthDate = root.path(BIRTH_DATE_FIELD).asText(EMPTY);
        String deathDate = root.path(DEATH_DATE_FIELD).asText(EMPTY);
        String bio = extractTextOrValue(root.path("bio"));
        String wikidataId = extractWikidataId(root);

        return Optional.of(new OpenLibraryAuthor(
                authorId, name, birthDate, deathDate, bio, wikidataId));
    }

    private static String stripPrefix(String key, String prefix) {
        if (key == null || key.isBlank()) {
            return EMPTY;
        }
        return key.startsWith(prefix) ? key.substring(prefix.length()) : key;
    }

    private static List<String> extractStringList(JsonNode arrayNode) {
        if (!arrayNode.isArray()) {
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (JsonNode item : arrayNode) {
            String value = item.asText(EMPTY);
            if (!value.isBlank()) {
                items.add(value);
            }
        }
        return items;
    }

    private static Integer extractInteger(JsonNode parent, String fieldName) {
        JsonNode field = parent.path(fieldName);
        return field.isInt() ? field.asInt() : null;
    }

    private static String extractTextOrValue(JsonNode node) {
        if (node.isTextual()) {
            return node.asText(EMPTY);
        }
        if (node.isObject()) {
            return node.path("value").asText(EMPTY);
        }
        return EMPTY;
    }

    private static List<String> extractWorkAuthorIds(JsonNode authorsNode) {
        if (!authorsNode.isArray()) {
            return List.of();
        }
        List<String> authorIds = new ArrayList<>();
        for (JsonNode entry : authorsNode) {
            String rawKey = entry.path("author").path(KEY_FIELD).asText(EMPTY);
            String cleanId = stripPrefix(rawKey, AUTHORS_PREFIX);
            if (!cleanId.isBlank()) {
                authorIds.add(cleanId);
            }
        }
        return authorIds;
    }

    private static String extractWikidataId(JsonNode root) {
        String fromRemoteIds = root.path("remote_ids").path(WIKIDATA_FIELD).asText(EMPTY);
        if (!fromRemoteIds.isBlank()) {
            return fromRemoteIds;
        }
        JsonNode identifiersWiki = root.path("identifiers").path(WIKIDATA_FIELD);
        if (identifiersWiki.isArray() && !identifiersWiki.isEmpty()) {
            return identifiersWiki.get(0).asText(EMPTY);
        }
        return EMPTY;
    }
}
