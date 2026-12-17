package gr.ihu.ict.escapehub.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import gr.ihu.ict.escapehub.mission.data.MissionRepository;
import gr.ihu.ict.escapehub.mission.data.PuzzleRepository;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BasicFlowEndToEndIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private PuzzleRepository puzzleRepository;

    private MockHttpSession registerAndLogin(
            String username, String email
    ) throws Exception {

        RegisterRequest register = new RegisterRequest(
                username, email, "Password123!"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        LoginRequest login = new LoginRequest(
                username, "Password123!"
        );

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        return (MockHttpSession)
                loginResult.getRequest().getSession(false);
    }

    @Test
    void registrationTeamMissionAndRouteCompletionFlowWorks() throws Exception {

        // 1. Register and log in
        MockHttpSession creatorSession = registerAndLogin(
                "e2e_creator",
                "e2e_creator@example.com"
        );

        // 2. Create a team
        MvcResult createTeamResult = mockMvc.perform(
                        post("/api/v1/teams")
                                .session(creatorSession)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"E2E Explorers\"}")
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("E2E Explorers"))
                .andExpect(jsonPath("$.myRole").value("CREATOR"))
                .andReturn();

        // Get the team's database ID
        JsonNode teamJson = objectMapper.readTree(
                createTeamResult.getResponse().getContentAsString()
        );

        long teamId = teamJson.get("id").asLong();

        // 3. Find the mission in the database
        long missionId = missionRepository
                .findByTitle("Το μυστήριο της Villa Diodati")
                .get(0)
                .getId();

        // 4. Start the mission for the team
        MvcResult startResult = mockMvc.perform(
                        post("/api/v1/teams/" + teamId
                                + "/missions/" + missionId + "/start")
                                .session(creatorSession)
                )
                .andExpect(status().isCreated())
                .andReturn();

        // Get the new mission session ID
        JsonNode sessionJson = objectMapper.readTree(
                startResult.getResponse().getContentAsString()
        );

        long sessionId = sessionJson.get("id").asLong();

        // 5. Get the available routes
        MvcResult routesResult = mockMvc.perform(
                        get("/api/v1/sessions/" + sessionId + "/routes")
                                .session(creatorSession)
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode routesJson = objectMapper.readTree(
                routesResult.getResponse().getContentAsString()
        );

        // Find the portrait route
        long routeId = 0;

        for (JsonNode route : routesJson) {
            if ("Το πορτρέτο".equals(route.path("title").asText())) {
                routeId = route.path("id").asLong();

                assertEquals("AVAILABLE", route.path("state").asText());
                break;
            }
        }

        assertTrue(routeId > 0, "Portrait route must exist");

        // 6. Get the available stages of the portrait route
        MvcResult stagesResult = mockMvc.perform(
                        get("/api/v1/sessions/" + sessionId
                                + "/routes/" + routeId + "/stages")
                                .session(creatorSession)
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode stagesJson = objectMapper.readTree(
                stagesResult.getResponse().getContentAsString()
        );

        // Verify that the route has an available stage
        assertTrue(
                stagesJson.isArray() && !stagesJson.isEmpty(),
                "Portrait route must have an available stage"
        );

        // Get the stage ID
        long stageId = stagesJson.get(0).path("id").asLong();

        assertTrue(stageId > 0, "Stage ID must be valid");

        // 7. Find the external data puzzle of the portrait stage
        Puzzle portraitPuzzle = puzzleRepository
                .findByStageId(stageId)
                .stream()
                .filter(puzzle -> "EXTERNAL_DATA".equals(puzzle.getType()))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Portrait stage must contain an external data puzzle"
                ));

        long puzzleId = portraitPuzzle.getId();

        assertTrue(puzzleId > 0, "Puzzle ID must be valid");

        // 8. Solve the portrait puzzle using the API
        mockMvc.perform(
                        post("/api/v1/sessions/" + sessionId
                                + "/puzzles/" + puzzleId + "/answer")
                                .session(creatorSession)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"answer\":\"Mary Shelley\"}")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.solved").value(true));

        // 9. Verify that the portrait route is completed
        MvcResult completedRoutesResult = mockMvc.perform(
                        get("/api/v1/sessions/" + sessionId + "/routes")
                                .session(creatorSession)
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode completedRoutesJson = objectMapper.readTree(
                completedRoutesResult.getResponse().getContentAsString()
        );

        boolean routeCompleted = false;

        for (JsonNode route : completedRoutesJson) {
            if (route.path("id").asLong() == routeId) {
                assertEquals(
                        "COMPLETED",
                        route.path("state").asText()
                );

                routeCompleted = true;
                break;
            }
        }

        assertTrue(routeCompleted, "Completed route must be found");

    }

}