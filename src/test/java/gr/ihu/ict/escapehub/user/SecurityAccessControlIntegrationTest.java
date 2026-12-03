package gr.ihu.ict.escapehub.user;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gr.ihu.ict.escapehub.mission.data.MissionRepository;
import gr.ihu.ict.escapehub.mission.domain.Mission;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class SecurityAccessControlIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void passwordIsStoredAsBcryptHashNotPlaintext() throws Exception {
        RegisterRequest register = new RegisterRequest("eleni", "eleni@example.com", "mySecret99");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        User stored = userRepository.findByUsernameIgnoreCase("eleni").orElseThrow();
        assertNotEquals("mySecret99", stored.getPasswordHash());
        assertTrue(stored.getPasswordHash().startsWith("$2"));
        assertTrue(passwordEncoder.matches("mySecret99", stored.getPasswordHash()));
    }

    @Test
    void unauthenticatedRequestsToProtectedResourcesReturn401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        mockMvc.perform(get("/api/v1/teams"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        mockMvc.perform(post("/api/v1/teams/1/missions/1/start"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    void nonMemberAndNonCreatorGet403OnTeamResources() throws Exception {
        MockHttpSession creatorSession = registerAndLogin("creator1", "creator1@example.com");
        MockHttpSession memberSession = registerAndLogin("member1", "member1@example.com");
        MockHttpSession outsiderSession = registerAndLogin("outsider1", "outsider1@example.com");

        MvcResult createResult = mockMvc.perform(post("/api/v1/teams")
                        .session(creatorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Security Squad\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode teamJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long teamId = teamJson.get("id").asLong();
        String inviteCode = teamJson.get("inviteCode").asText();

        mockMvc.perform(post("/api/v1/teams/join")
                        .session(memberSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(status().isOk());

        Mission mission = missionRepository.saveAndFlush(
                new Mission("Villa Test", "Security test mission")
        );

        mockMvc.perform(get("/api/v1/teams/" + teamId).session(outsiderSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        mockMvc.perform(post("/api/v1/teams/" + teamId + "/missions/" + mission.getId() + "/start")
                        .session(outsiderSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        mockMvc.perform(post("/api/v1/teams/" + teamId + "/missions/" + mission.getId() + "/start")
                        .session(memberSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        mockMvc.perform(post("/api/v1/teams/" + teamId + "/missions/" + mission.getId() + "/start")
                        .session(creatorSession))
                .andExpect(status().isCreated());
    }

    private MockHttpSession registerAndLogin(String username, String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(username, email, "Password123!")
                        )))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(username, "Password123!")
                        )))
                .andExpect(status().isOk())
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession(false);
    }
}