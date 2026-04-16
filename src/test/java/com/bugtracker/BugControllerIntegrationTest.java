package com.bugtracker;

import com.bugtracker.dto.BugDTO;
import com.bugtracker.model.Bug;
import com.bugtracker.repository.BugRepository;
import com.bugtracker.repository.DeveloperRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-test.properties")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BugControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired BugRepository bugRepository;
    @Autowired DeveloperRepository developerRepository;

    private static Long createdBugId;

    @BeforeEach
    void cleanUp() {
        bugRepository.deleteAll();
    }

    @Test
    @Order(1)
    void createBug_returns201WithJiraTicket() throws Exception {
        BugDTO dto = BugDTO.builder()
                .title("Integration Test Bug")
                .description("This is an integration test bug with a null pointer issue.")
                .priority(Bug.Priority.HIGH)
                .build();

        String response = mockMvc.perform(post("/api/bugs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("Integration Test Bug"))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.priority").value("HIGH"))
                .andExpect(jsonPath("$.data.jiraTicketId").isNotEmpty())
                .andExpect(jsonPath("$.data.aiSuggestion").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        // Save ID for subsequent tests
        createdBugId = objectMapper.readTree(response).get("data").get("id").asLong();
    }

    @Test
    @Order(2)
    void getAllBugs_returnsListWithCreatedBug() throws Exception {
        // Seed one bug first
        Bug bug = Bug.builder()
                .title("Seeded Bug")
                .description("Seeded for list test")
                .priority(Bug.Priority.MEDIUM)
                .status(Bug.Status.OPEN)
                .build();
        bugRepository.save(bug);

        mockMvc.perform(get("/api/bugs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @Order(3)
    void getBugById_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/bugs/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString("99999")));
    }

    @Test
    @Order(4)
    void createBug_validationFails_returns400() throws Exception {
        BugDTO dto = BugDTO.builder()
                .title("")          // blank — should fail validation
                .description("")
                .build();

        mockMvc.perform(post("/api/bugs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(5)
    void filterBugsByStatus_returnsMatchingBugs() throws Exception {
        Bug open = Bug.builder().title("Open Bug").description("desc")
                .priority(Bug.Priority.LOW).status(Bug.Status.OPEN).build();
        Bug closed = Bug.builder().title("Closed Bug").description("desc")
                .priority(Bug.Priority.LOW).status(Bug.Status.CLOSED).build();
        bugRepository.save(open);
        bugRepository.save(closed);

        mockMvc.perform(get("/api/bugs").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].status", everyItem(is("OPEN"))));
    }

    @Test
    @Order(6)
    void updateBugStatus_patchEndpoint() throws Exception {
        Bug bug = bugRepository.save(Bug.builder()
                .title("Status Test").description("desc")
                .priority(Bug.Priority.MEDIUM).status(Bug.Status.OPEN).build());

        mockMvc.perform(patch("/api/bugs/" + bug.getId() + "/status")
                        .param("status", "RESOLVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));
    }

    @Test
    @Order(7)
    void searchBugs_withKeyword() throws Exception {
        bugRepository.save(Bug.builder().title("Login NPE crash").description("Null pointer on login")
                .priority(Bug.Priority.CRITICAL).status(Bug.Status.OPEN).build());
        bugRepository.save(Bug.builder().title("CSS layout bug").description("Mobile layout broken")
                .priority(Bug.Priority.LOW).status(Bug.Status.OPEN).build());

        mockMvc.perform(get("/api/bugs/search").param("keyword", "login"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.content[0].title", containsStringIgnoringCase("login")));
    }

    @Test
    @Order(8)
    void deleteBug_returns200() throws Exception {
        Bug bug = bugRepository.save(Bug.builder()
                .title("To Delete").description("Will be deleted")
                .priority(Bug.Priority.LOW).status(Bug.Status.CLOSED).build());

        mockMvc.perform(delete("/api/bugs/" + bug.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/bugs/" + bug.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(9)
    void getDashboardStats_returnsAllKeys() throws Exception {
        mockMvc.perform(get("/api/bugs/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalBugs").exists())
                .andExpect(jsonPath("$.data.openBugs").exists())
                .andExpect(jsonPath("$.data.inProgressBugs").exists())
                .andExpect(jsonPath("$.data.bugsPerDeveloper").exists())
                .andExpect(jsonPath("$.data.bugsPerStatus").exists());
    }
}
