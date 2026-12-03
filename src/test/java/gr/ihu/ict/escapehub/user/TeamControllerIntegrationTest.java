package gr.ihu.ict.escapehub.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TeamControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession registerAndLogin(String username, String email) throws Exception {
        String registerJson = """
                {"username":"%s","email":"%s","password":"Password123!"}
                """.formatted(username, email);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated());

        String loginJson = """
                {"identifier":"%s","password":"Password123!"}
                """.formatted(username);
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn();

        return (MockHttpSession) loginResult.getRequest().getSession(false);
    }

    @Test
    void createTeamAndJoinWithValidCodeSucceeds() throws Exception {
        MockHttpSession creatorSession = registerAndLogin("alice", "alice@example.com");
        MockHttpSession memberSession = registerAndLogin("bob", "bob@example.com");

        MvcResult createResult = mockMvc.perform(post("/api/v1/teams")
                        .session(creatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Villa Explorers\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Villa Explorers"))
                .andExpect(jsonPath("$.myRole").value("CREATOR"))
                .andExpect(jsonPath("$.inviteCode").isNotEmpty())
                .andReturn();

        JsonNode createdBody = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String inviteCode = createdBody.get("inviteCode").asText();
        long teamId = createdBody.get("id").asLong();

        mockMvc.perform(post("/api/v1/teams/join")
                        .session(memberSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(teamId))
                .andExpect(jsonPath("$.myRole").value("MEMBER"))
                .andExpect(jsonPath("$.members.length()").value(2));

        mockMvc.perform(get("/api/v1/teams")
                        .session(memberSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Villa Explorers"))
                .andExpect(jsonPath("$[0].myRole").value("MEMBER"));
    }

    @Test
    void joinWithInvalidInviteCodeReturnsNotFound() throws Exception {
        MockHttpSession userSession = registerAndLogin("charlie", "charlie@example.com");

        mockMvc.perform(post("/api/v1/teams/join")
                        .session(userSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"INVALID9\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonMemberAccessingTeamDetailsReturnsForbidden() throws Exception {
        MockHttpSession creatorSession = registerAndLogin("diana", "diana@example.com");
        MockHttpSession outsiderSession = registerAndLogin("evan", "evan@example.com");

        MvcResult createResult = mockMvc.perform(post("/api/v1/teams")
                        .session(creatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Secret Squad\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        long teamId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/teams/" + teamId)
                        .session(outsiderSession))
                .andExpect(status().isForbidden());
    }
}