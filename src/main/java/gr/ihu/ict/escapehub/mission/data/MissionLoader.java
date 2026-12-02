
package gr.ihu.ict.escapehub.mission.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;

public class MissionLoader {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public JsonNode loadMission(String fileName) throws IOException {
        String path = "/missions/" + fileName;

        try (InputStream input = MissionLoader.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IOException("Mission file not found: " + path);
            }

            JsonNode mission = objectMapper.readTree(input);

            if (mission == null
                    || !mission.isObject()
                    || !mission.path("id").isTextual()
                    || !mission.path("title").isTextual()
                    || !mission.path("description").isTextual()
                    || !mission.path("sources").isArray()
                    || !mission.path("routes").isArray()
                    || !mission.path("finalStage").isObject()) {
                throw new IOException("Invalid mission structure: " + fileName);
            }

            for (JsonNode route : mission.path("routes")) {
                if (!route.isObject()
                        || !route.path("id").isTextual()
                        || route.path("id").asText().isBlank()
                        || !route.path("title").isTextual()
                        || route.path("title").asText().isBlank()
                        || !route.path("stages").isArray()
                        || route.path("stages").isEmpty()) {
                    throw new IOException("Invalid route structure: " + fileName);
                }
                for (JsonNode stage : route.path("stages")) {
                    if (!stage.isObject()
                            || !stage.path("id").isTextual()
                            || stage.path("id").asText().isBlank()
                            || !stage.path("title").isTextual()
                            || stage.path("title").asText().isBlank()
                            || !stage.path("puzzles").isArray()
                            || stage.path("puzzles").isEmpty()) {
                        throw new IOException("Invalid stage structure: " + fileName);
                    }
                    for (JsonNode puzzle : stage.path("puzzles")) {
                        if (!puzzle.isObject()
                                || !puzzle.path("id").isTextual()
                                || puzzle.path("id").asText().isBlank()
                                || !puzzle.path("type").isTextual()
                                || puzzle.path("type").asText().isBlank()
                                || !puzzle.path("question").isTextual()
                                || puzzle.path("question").asText().isBlank()
                                || !puzzle.path("sourceIds").isArray()
                                || puzzle.path("sourceIds").isEmpty()
                                || !puzzle.path("rules").isArray()
                                || puzzle.path("rules").isEmpty()) {
                            throw new IOException("Invalid puzzle structure: " + fileName);
                        }
                        for (JsonNode rule : puzzle.path("rules")) {
                            if (!rule.isObject()
                                    || !rule.path("type").isTextual()
                                    || rule.path("type").asText().isBlank()) {
                                throw new IOException("Invalid rule structure: " + fileName);
                            }

                            if ("exact_answer".equals(rule.path("type").asText())
                                    && (!rule.path("expectedAnswer").isTextual()
                                    || rule.path("expectedAnswer").asText().isBlank())) {
                                throw new IOException("Invalid exact answer rule: " + fileName);
                            }
                        }
                    }
                }
            }

            JsonNode finalStage = mission.path("finalStage");

            if (!finalStage.path("id").isTextual()
                    || finalStage.path("id").asText().isBlank()
                    || !finalStage.path("title").isTextual()
                    || finalStage.path("title").asText().isBlank()
                    || !finalStage.path("requiresCompletedRoutes").isArray()
                    || finalStage.path("requiresCompletedRoutes").isEmpty()
                    || !finalStage.path("puzzles").isArray()
                    || finalStage.path("puzzles").isEmpty()) {
                throw new IOException("Invalid final stage structure: " + fileName);
            }

            for (JsonNode puzzle : finalStage.path("puzzles")) {
                if (!puzzle.isObject()
                        || !puzzle.path("id").isTextual()
                        || puzzle.path("id").asText().isBlank()
                        || !puzzle.path("type").isTextual()
                        || puzzle.path("type").asText().isBlank()
                        || !puzzle.path("question").isTextual()
                        || puzzle.path("question").asText().isBlank()
                        || !puzzle.path("sourceIds").isArray()
                        || puzzle.path("sourceIds").isEmpty()
                        || !puzzle.path("rules").isArray()
                        || puzzle.path("rules").isEmpty()) {
                    throw new IOException("Invalid final puzzle structure: " + fileName);
                }

                for (JsonNode rule : puzzle.path("rules")) {
                    if (!rule.isObject()
                            || !rule.path("type").isTextual()
                            || rule.path("type").asText().isBlank()) {
                        throw new IOException("Invalid final puzzle rule: " + fileName);
                    }

                    if ("exact_answer".equals(rule.path("type").asText())
                            && (!rule.path("expectedAnswer").isTextual()
                            || rule.path("expectedAnswer").asText().isBlank())) {
                        throw new IOException("Invalid final exact answer rule: " + fileName);
                    }
                }
            }

            for (JsonNode requiredRoute : finalStage.path("requiresCompletedRoutes")) {
                if (!requiredRoute.isTextual() || requiredRoute.asText().isBlank()) {
                    throw new IOException("Invalid required route: " + fileName);
                }

                boolean routeExists = false;

                for (JsonNode route : mission.path("routes")) {
                    if (requiredRoute.asText().equals(route.path("id").asText())) {
                        routeExists = true;
                        break;
                    }
                }

                if (!routeExists) {
                    throw new IOException("Required route not found: "
                            + requiredRoute.asText());
                }
            }

            return mission;

        }
    }
}
