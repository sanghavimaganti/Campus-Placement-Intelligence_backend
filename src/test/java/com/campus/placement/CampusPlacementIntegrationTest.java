package com.campus.placement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
})
@AutoConfigureMockMvc
class CampusPlacementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthAndSeededAnalyticsWork() throws Exception {
        mockMvc.perform(get("/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("healthy"));

        mockMvc.perform(get("/api/analytics/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total_students", greaterThanOrEqualTo(55)))
            .andExpect(jsonPath("$.department_stats", not(empty())))
            .andExpect(jsonPath("$.readiness_leaderboard", not(empty())))
            .andExpect(jsonPath("$.company_stats.total_companies", greaterThanOrEqualTo(9)));
    }

    @Test
    void registerLoginAndStudentInsightsFlow() throws Exception {
        String registerJson = """
            {
              "name": "Java Fullstack Student",
              "roll_number": "26JV001",
              "email": "java.student@campus.edu",
              "password": "StrongPass123",
              "department": "CSE",
              "gender": "Female",
              "cgpa": 8.9,
              "tenth_percentage": 90.0,
              "twelfth_percentage": 89.0,
              "active_backlogs": 0,
              "history_of_backlogs": 0,
              "skills": "Java, Spring Boot, React, SQL, Data Structures, Algorithms, Python",
              "projects_count": 3,
              "internships_count": 1,
              "certifications_count": 2
            }
            """;

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.roll_number").value("26JV001"))
            .andExpect(jsonPath("$.token", not(emptyString())))
            .andReturn();

        JsonNode regNode = objectMapper.readTree(regResult.getResponse().getContentAsString());
        long studentId = regNode.get("student_id").asLong();

        // Login with roll number
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"login_id": "26JV001", "password": "StrongPass123", "role": "student"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("java.student@campus.edu"));

        // Student insights endpoint
        mockMvc.perform(get("/api/analytics/student-insights/" + studentId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.readiness_score", greaterThan(70.0)))
            .andExpect(jsonPath("$.pillars", hasSize(5)))
            .andExpect(jsonPath("$.recommended_drives", not(empty())));

        // Apply to first company drive and update application status as Admin
        MvcResult companiesRes = mockMvc.perform(get("/api/companies")).andReturn();
        long companyId = objectMapper.readTree(companiesRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        MvcResult applyRes = mockMvc.perform(post("/api/applications/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"student_id\":" + studentId + ",\"company_drive_id\":" + companyId + "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("Applied"))
            .andReturn();

        long appId = objectMapper.readTree(applyRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"Shortlisted\", \"notes\": \"Cleared coding test\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("Shortlisted"));
    }

    @Test
    void eligibilityEvaluationWhatIfAndExportsWork() throws Exception {
        mockMvc.perform(post("/api/eligibility/evaluate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"min_cgpa": 7.5, "max_active_backlogs": 0, "eligible_branches": ["CSE", "IT"]}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total_students", greaterThan(0)))
            .andExpect(jsonPath("$.candidates", not(empty())));

        mockMvc.perform(post("/api/eligibility/what-if-simulator")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"student_id": 1, "simulated_cgpa": 9.8, "simulated_active_backlogs": 0, "additional_skills": ["AWS", "Docker"]}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.simulated_score", greaterThan(0.0)));

        mockMvc.perform(post("/api/eligibility/export-excel?only_eligible=true")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", containsString("spreadsheetml.sheet")));
    }
}
