package com.studenteval.module.extra.controller;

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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExtraModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void extraApplicationWindowDeduplicationAndImmutableWorkflowShouldWork() throws Exception {
        mockMvc.perform(get("/api/extra/applications"))
                .andExpect(status().isUnauthorized());

        String adminToken = login("admin", "Admin@123456");
        Long teacherAId = createUser(adminToken, "extra_teacher_a", "Teacher@123", "陈辅导员", "TEACHER");
        Long teacherBId = createUser(adminToken, "extra_teacher_b", "Teacher@123", "周辅导员", "TEACHER");
        String teacherAToken = login("extra_teacher_a", "Teacher@123");
        String teacherBToken = login("extra_teacher_b", "Teacher@123");

        Long collegeId = createCollege(adminToken, "人工智能学院");
        Long majorId = createMajor(adminToken, collegeId, "人工智能");
        Long classAId = createClass(teacherAToken, collegeId, majorId, teacherAId, "智科2401", "2024级", "UNDERGRAD");
        Long classBId = createClass(teacherBToken, collegeId, majorId, teacherBId, "智科2402", "2024级", "UNDERGRAD");

        createStudent(adminToken, "2490001", "林同学", classAId, teacherAId, "UNDERGRAD", "STUDENT");
        createStudent(adminToken, "2490002", "林班委", classAId, teacherAId, "UNDERGRAD", "COMMITTEE");
        createStudent(adminToken, "2490003", "外班班委", classBId, teacherBId, "UNDERGRAD", "COMMITTEE");

        String studentToken = login("2490001", "2490001");
        String committeeAToken = login("2490002", "2490002");
        String committeeBToken = login("2490003", "2490003");

        // 1. Create template & item with levelRule (8.00) & authorRule (0.80) & maxAuthors = 1
        MvcResult tplRes = mockMvc.perform(post("/api/extra/templates")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "educationLevel", "UNDERGRAD",
                                "name", "学科竞赛与科研加分",
                                "scoreType", "INTELLECTUAL",
                                "maxScore", 20
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long templateId = extractId(tplRes);

        MvcResult itemRes = mockMvc.perform(post("/api/extra/templates/" + templateId + "/items")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "itemName", "国家级竞赛获奖",
                                "maxAuthors", 1,
                                "scoreDirection", "ADD",
                                "levelRules", List.of(Map.of("levelName", "国家级一等奖", "score", 8.00)),
                                "authorRules", List.of(Map.of("authorLabel", "第一作者", "mode", "RATIO", "ratio", 0.80))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode itemData = objectMapper.readTree(itemRes.getResponse().getContentAsString()).path("data");
        Long itemId = itemData.path("id").asLong();
        Long levelRuleId = itemData.path("levelRules").get(0).path("id").asLong();
        Long authorRuleId = itemData.path("authorRules").get(0).path("id").asLong();

        // 2. Create period & closed window first -> submission rejected (409)
        LocalDateTime now = LocalDateTime.now();
        MvcResult periodRes = mockMvc.perform(post("/api/extra/periods")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "academicYear", "2024-2025",
                                "educationLevel", "UNDERGRAD",
                                "displayName", "2024-2025 第一批次申报",
                                "startTime", now.minusDays(1).toString(),
                                "endTime", now.plusDays(7).toString()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long periodId = extractId(periodRes);

        MvcResult windowRes = mockMvc.perform(post("/api/extra/windows")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "periodId", periodId,
                                "className", "智科2401",
                                "enabled", false,
                                "startTime", now.minusHours(1).toString(),
                                "endTime", now.plusDays(3).toString()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long windowId = extractId(windowRes);

        Map<String, Object> submitBody = Map.of(
                "submissionWindowId", windowId,
                "templateId", templateId,
                "itemId", itemId,
                "levelRuleId", levelRuleId,
                "authorRuleId", authorRuleId,
                "certName", "蓝桥杯全国总决赛一等奖",
                "achievementCode", "LQ-2025-0001",
                "proofText", "证书编号 LQ-2025-0001"
        );

        // Window disabled -> 409
        mockMvc.perform(post("/api/extra/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitBody)))
                .andExpect(status().isConflict());

        // Enable window -> submit succeeds with expectedScore = 6.40
        mockMvc.perform(post("/api/extra/windows/" + windowId + "/toggle")
                        .param("enabled", "true")
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk());

        MvcResult appRes = mockMvc.perform(post("/api/extra/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.expectedScore").value(6.4))
                .andExpect(jsonPath("$.data.application.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.events.length()").value(1))
                .andReturn();
        Long appId = objectMapper.readTree(appRes.getResponse().getContentAsString())
                .path("data").path("application").path("id").asLong();

        // Duplicate achievementCode by same student -> 409
        mockMvc.perform(post("/api/extra/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitBody)))
                .andExpect(status().isConflict());

        // Duplicate achievementCode exceeding maxAuthors=1 by classmate -> 409
        mockMvc.perform(post("/api/extra/applications")
                        .header("Authorization", "Bearer " + committeeAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitBody)))
                .andExpect(status().isConflict());

        // Template referenced by application cannot be deleted -> 409
        mockMvc.perform(delete("/api/extra/templates/" + templateId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Cross-class committee cannot review -> 403
        mockMvc.perform(post("/api/extra/applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + committeeBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("action", "APPROVE"))))
                .andExpect(status().isForbidden());

        // 3. Committee A returns -> Student resubmits (revisionNo=2) -> Committee A approves -> Teacher A approves
        mockMvc.perform(post("/api/extra/applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + committeeAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("action", "RETURN", "comment", "请补充证明材料"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.status").value("RETURNED"));

        mockMvc.perform(put("/api/extra/applications/" + appId + "/resubmit")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.currentRevisionNo").value(2))
                .andExpect(jsonPath("$.data.application.status").value("SUBMITTED"));

        mockMvc.perform(post("/api/extra/applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + committeeAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("action", "APPROVE", "comment", "初审通过"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.status").value("COMMITTEE_APPROVED"));

        // Committee cannot perform final approval -> 409
        mockMvc.perform(post("/api/extra/applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + committeeAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("action", "APPROVE"))))
                .andExpect(status().isConflict());

        // Teacher B (not managing classA) cannot final approve -> 403
        mockMvc.perform(post("/api/extra/applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + teacherBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("action", "APPROVE"))))
                .andExpect(status().isForbidden());

        // Teacher A final approves -> status=APPROVED, 5 immutable events recorded
        mockMvc.perform(post("/api/extra/applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("action", "APPROVE", "comment", "终审通过"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.events.length()").value(5));
    }

    private String login(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private Long createUser(String token, String username, String password, String nickname, String role) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/sys/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username, "password", password, "nickname", nickname, "role", role
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(res);
    }

    private Long createCollege(String token, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/org/colleges")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(res);
    }

    private Long createMajor(String token, Long collegeId, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/org/majors")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("collegeId", collegeId, "name", name))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(res);
    }

    private Long createClass(
            String token, Long collegeId, Long majorId, Long teacherId,
            String name, String grade, String educationLevel
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/org/classes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "majorId", majorId, "teacherId", teacherId,
                                "name", name, "grade", grade, "educationLevel", educationLevel
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(res);
    }

    private Long createStudent(
            String token, String studentNo, String name, Long classId,
            Long teacherId, String educationLevel, String accountRole
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/org/students")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentNo", studentNo, "name", name, "classId", classId,
                                "teacherId", teacherId, "educationLevel", educationLevel, "accountRole", accountRole
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(res);
    }

    private Long extractId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("id").asLong();
    }
}
