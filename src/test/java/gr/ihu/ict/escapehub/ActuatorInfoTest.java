package gr.ihu.ict.escapehub;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "management.endpoints.web.exposure.include=health,info",
        "management.info.git.enabled=false",
        "management.info.git.mode=full",
        "management.info.build.enabled=false"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ActuatorInfoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BuildProperties buildProperties;

    @Autowired
    private GitProperties gitProperties;

    @Test
    void infoEndpointReturnsCorrectVersionAndCommit() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version", is(buildProperties.getVersion())))
                .andExpect(jsonPath("$.commit", is(gitProperties.getCommitId())))
                .andExpect(jsonPath("$.git").doesNotExist())
                .andExpect(jsonPath("$.build").doesNotExist());
    }
}