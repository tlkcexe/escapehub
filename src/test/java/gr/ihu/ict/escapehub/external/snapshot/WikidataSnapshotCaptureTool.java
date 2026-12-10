package gr.ihu.ict.escapehub.external.snapshot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

public final class WikidataSnapshotCaptureTool {

    private static final String BASE_URL =
            "https://www.wikidata.org/w/api.php";

    private static final Path OUTPUT_DIRECTORY =
            Path.of("src", "test", "resources", "fixtures", "wikidata");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private WikidataSnapshotCaptureTool() {
    }

    public static void main(String[] args) throws Exception {
        String entityId = args.length > 0 ? args[0] : "Q47152";

        if (!entityId.matches("Q[1-9][0-9]*")) {
            throw new IllegalArgumentException("Invalid Wikidata entity ID");
        }

        String url = BASE_URL
                + "?action=wbgetentities&ids="
                + URLEncoder.encode(entityId, StandardCharsets.UTF_8)
                + "&format=json";

        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent",
                            "EscapeHub/0.3.0 (IHU ICT Educational Project)")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                throw new IOException(
                        "Wikidata HTTP status: " + response.statusCode()
                );
            }

            JsonNode payload = MAPPER.readTree(response.body());

            if (payload == null
                    || !payload.path("entities").has(entityId)
                    || payload.path("entities").path(entityId)
                    .has("missing")) {
                throw new IOException("Invalid Wikidata entity response");
            }

            Files.createDirectories(OUTPUT_DIRECTORY);

            String fileName = "wikidata-entity-" + entityId + ".json";

            Path fixturePath = OUTPUT_DIRECTORY.resolve(fileName);
            Path metadataPath = OUTPUT_DIRECTORY.resolve(
                    "wikidata-entity-" + entityId + ".metadata.json"
            );

            if (Files.exists(fixturePath)
                    || Files.exists(metadataPath)) {
                throw new IOException(
                        "Fixture already exists: " + entityId
                );
            }

            String capturedAt = OffsetDateTime.now(ZoneOffset.UTC)
                    .toString();

            Map<String, String> metadata = Map.of(
                    "source", "WIKIDATA",
                    "sourceReference", "getEntity|" + entityId,
                    "capturedAt", capturedAt,
                    "fixtureFile", fileName
            );

            Files.writeString(
                    fixturePath,
                    MAPPER.writerWithDefaultPrettyPrinter()
                            .writeValueAsString(payload)
            );

            Files.writeString(
                    metadataPath,
                    MAPPER.writerWithDefaultPrettyPrinter()
                            .writeValueAsString(metadata)
            );

            System.out.println("Snapshot saved: " + fixturePath);
            System.out.println("Metadata saved: " + metadataPath);
        }
    }
}
