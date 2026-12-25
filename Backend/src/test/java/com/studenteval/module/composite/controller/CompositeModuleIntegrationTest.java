package com.studenteval.module.composite.controller;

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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CompositeModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void compositeRefreshShouldIsolateUndergradAndMasterAndOnlyCountFinalApprovedExtras() throws Exception {
        mockMvc.perform(get("/api/composite/snapshots"))
                .andExpect(status().isUnauthorized());

        String adminToken = login("admin", "Admin@123456");
        Long teacherId = createUser(adminToken, "comp_teacher", "Teacher@123", "孙老师", "TEACHER");
        String teacherToken = login("comp_teacher", "Teacher@123");

        // 1. Configure weights for UNDERGRAD and MASTER (MASTER physical weights = 0)
        mockMvc.perform(put("/api/composite/weights")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "educationLevel", "MASTER",
                                "moralBaseWeight", 0.15,
                                "moralExtraWeight", 0.05,
                                "intellectualBaseWeight", 0.60,
                                "intellectualExtraWeight", 0.20,
                                "physicalBaseWeight", 0.00,
                                "physicalExtraWeight", 0.00
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/composite/weights")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "educationLevel", "MASTER",
                                "moralBaseWeight", 0.15,
                                "moralExtraWeight", 0.05,
                                "intellectualBaseWeight", 0.60,
                                "intellectualExtraWeight", 0.20,
                                "physicalBaseWeight", 0.00,
                                "physicalExtraWeight", 0.00
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.physicalBaseWeight").value(0));

        // Invalid sum != 1 -> 400
        mockMvc.perform(put("/api/composite/weights")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "educationLevel", "UNDERGRAD",
                                "moralBaseWeight", 0.50,
                                "moralExtraWeight", 0.50,
                                "intellectualBaseWeight", 0.50,
                                "intellectualExtraWeight", 0.00,
                                "physicalBaseWeight", 0.00,
                                "physicalExtraWeight", 0.00
                        ))))
                .andExpect(status().isBadRequest());

        // 2. Setup org: 2 undergrads + 1 master
        Long collegeId = createCollege(adminToken, "理学院");
        Long majorId = createMajor(adminToken, collegeId, "应用数学");
        Long ugClassId = createClass(teacherToken, collegeId, majorId, teacherId, "数学2401", "2024级", "UNDERGRAD");
        Long masterClassId = createClass(teacherToken, collegeId, majorId, teacherId, "数学研2401", "2024级", "MASTER");

        Long ug1Id = createStudent(adminToken, "2480001", "本科甲", ugClassId, teacherId, "UNDERGRAD");
        Long ug2Id = createStudent(adminToken, "2480002", "本科乙", ugClassId, teacherId, "UNDERGRAD");
        Long ms1Id = createStudent(adminToken, "2489001", "硕士丙", masterClassId, teacherId, "MASTER");

        String ug1Token = login("2480001", "2480001");
        String ug2Token = login("2480002", "2480002");
        String ms1Token = login("2489001", "2489001");

        // 3. Record subject scores
        Long subjId = createSubject(adminToken, "数学分析");
        upsertScore(teacherToken, ug1Id, subjId, "2024-2025-1", 90);
        upsertScore(teacherToken, ug2Id, subjId, "2024-2025-1", 90);
        upsertScore(teacherToken, ms1Id, subjId, "2024-2025-1", 85);

        // 4. Extra applications:
        //    - ug1: final APPROVED (+10 INTELLECTUAL)
        //    - ug2: only SUBMITTED (NOT approved -> must NOT be counted!)
        //    - ms1: final APPROVED (+6 RESEARCH -> written to dimensionScoresJson)
        LocalDateTime now = LocalDateTime.now();
        Long ugPeriodId = createPeriod(teacherToken, "2024-2025", "UNDERGRAD", now);
        Long ugWinId = createWindow(teacherToken, ugPeriodId, "数学2401", now);
        Long ugTplId = createTemplate(teacherToken, "UNDERGRAD", "本科智育加分", "INTELLECTUAL");
        long[] ugRule = createTemplateItem(teacherToken, ugTplId, "竞赛一等", 10);

        Long ug1AppId = submitExtra(ug1Token, ugWinId, ugTplId, ugRule[0], ugRule[1], "国赛一等");
        submitExtra(ug2Token, ugWinId, ugTplId, ugRule[0], ugRule[1], "未审材料");
        reviewExtra(teacherToken, ug1AppId, "APPROVE");

        Long msPeriodId = createPeriod(teacherToken, "2024-2025", "MASTER", now);
        Long msWinId = createWindow(teacherToken, msPeriodId, "数学研2401", now);
        Long msTplId = createTemplate(teacherToken, "MASTER", "研究生科研成果", "RESEARCH");
        long[] msRule = createTemplateItem(teacherToken, msTplId, "SCI一区论文", 6);

        Long msAppId = submitExtra(ms1Token, msWinId, msTplId, msRule[0], msRule[1], "SCI论文发表");
        reviewExtra(teacherToken, msAppId, "APPROVE");

        // 5. Student cannot refresh snapshots (403)
        mockMvc.perform(post("/api/composite/snapshots/refresh")
                        .header("Authorization", "Bearer " + ug1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "academicYear", "2024-2025",
                                "educationLevel", "UNDERGRAD"
                        ))))
                .andExpect(status().isForbidden());

        // 6. Refresh UNDERGRAD & MASTER separately
        mockMvc.perform(post("/api/composite/snapshots/refresh")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "academicYear", "2024-2025",
                                "educationLevel", "UNDERGRAD",
                                "classId", ugClassId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshCount").value(2));

        mockMvc.perform(post("/api/composite/snapshots/refresh")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "academicYear", "2024-2025",
                                "educationLevel", "MASTER",
                                "classId", masterClassId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshCount").value(1));

        // 7. Verify UNDERGRAD leaderboard isolation & only final-approved extra counted
        mockMvc.perform(get("/api/composite/snapshots")
                        .param("academicYear", "2024-2025")
                        .param("educationLevel", "UNDERGRAD")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.items[0].studentNo").value("2480001"))
                .andExpect(jsonPath("$.data.items[0].rankNo").value(1))
                .andExpect(jsonPath("$.data.items[0].intellectualExtraScore").value(10.0))
                .andExpect(jsonPath("$.data.items[1].studentNo").value("2480002"))
                .andExpect(jsonPath("$.data.items[1].rankNo").value(2))
                .andExpect(jsonPath("$.data.items[1].intellectualExtraScore").value(0.0));

        // 8. Verify MASTER snapshot has physical=0 and researchExtra in dimensionScoresJson
        mockMvc.perform(get("/api/composite/snapshots")
                        .param("academicYear", "2024-2025")
                        .param("educationLevel", "MASTER")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].studentNo").value("2489001"))
                .andExpect(jsonPath("$.data.items[0].physicalBaseScore").value(0.0))
                .andExpect(jsonPath("$.data.items[0].dimensionScoresJson", containsString("\"researchExtra\":6.00")));

        // 9. Student only sees self snapshot
        mockMvc.perform(get("/api/composite/snapshots")
                        .param("academicYear", "2024-2025")
                        .header("Authorization", "Bearer " + ug1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].studentNo").value("2480001"));

        // 10. Refresh logs recorded atomically
        mockMvc.perform(get("/api/composite/refresh-logs")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
    }

    private String login(String u, String p) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", u, "password", p))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private Long createUser(String t, String u, String p, String nick, String role) throws Exception {
        return extractId(mockMvc.perform(post("/api/sys/users")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", u, "password", p, "nickname", nick, "role", role))))
                .andExpect(status().isOk()).andReturn());
    }

    private Long createCollege(String t, String name) throws Exception {
        return extractId(mockMvc.perform(post("/api/org/colleges")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isOk()).andReturn());
    }

    private Long createMajor(String t, Long cId, String name) throws Exception {
        return extractId(mockMvc.perform(post("/api/org/majors")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("collegeId", cId, "name", name))))
                .andExpect(status().isOk()).andReturn());
    }

    private Long createClass(String t, Long cId, Long mId, Long teaId, String name, String grade, String lvl) throws Exception {
        return extractId(mockMvc.perform(post("/api/org/classes")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", cId, "majorId", mId, "teacherId", teaId,
                                "name", name, "grade", grade, "educationLevel", lvl))))
                .andExpect(status().isOk()).andReturn());
    }

    private Long createStudent(String t, String no, String name, Long clsId, Long teaId, String lvl) throws Exception {
        return extractId(mockMvc.perform(post("/api/org/students")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentNo", no, "name", name, "classId", clsId,
                                "teacherId", teaId, "educationLevel", lvl, "accountRole", "STUDENT"))))
                .andExpect(status().isOk()).andReturn());
    }

    private Long createSubject(String t, String name) throws Exception {
        return extractId(mockMvc.perform(post("/api/score/subjects")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("subjectName", name))))
                .andExpect(status().isOk()).andReturn());
    }

    private void upsertScore(String t, Long stuId, Long subjId, String sem, double score) throws Exception {
        mockMvc.perform(post("/api/score/subject-records")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", stuId, "subjectId", subjId, "semester", sem, "score", score))))
                .andExpect(status().isOk());
    }

    private Long createPeriod(String t, String year, String lvl, LocalDateTime now) throws Exception {
        return extractId(mockMvc.perform(post("/api/extra/periods")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "academicYear", year, "educationLevel", lvl, "displayName", year + "-" + lvl,
                                "startTime", now.minusDays(1).toString(), "endTime", now.plusDays(5).toString()))))
                .andExpect(status().isOk()).andReturn());
    }

    private Long createWindow(String t, Long periodId, String className, LocalDateTime now) throws Exception {
        return extractId(mockMvc.perform(post("/api/extra/windows")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "periodId", periodId, "className", className, "enabled", true,
                                "startTime", now.minusHours(1).toString(), "endTime", now.plusDays(3).toString()))))
                .andExpect(status().isOk()).andReturn());
    }

    private Long createTemplate(String t, String lvl, String name, String scoreType) throws Exception {
        return extractId(mockMvc.perform(post("/api/extra/templates")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "educationLevel", lvl, "name", name, "scoreType", scoreType))))
                .andExpect(status().isOk()).andReturn());
    }

    private long[] createTemplateItem(String t, Long tplId, String itemName, double score) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/extra/templates/" + tplId + "/items")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "itemName", itemName,
                                "levelRules", List.of(Map.of("levelName", "标准档", "score", score))))))
                .andExpect(status().isOk()).andReturn();
        JsonNode d = objectMapper.readTree(r.getResponse().getContentAsString()).path("data");
        return new long[]{d.path("id").asLong(), d.path("levelRules").get(0).path("id").asLong()};
    }

    private Long submitExtra(String t, Long winId, Long tplId, Long itemId, Long lvlRuleId, String cert) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/extra/applications")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "submissionWindowId", winId, "templateId", tplId, "itemId", itemId,
                                "levelRuleId", lvlRuleId, "certName", cert))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("application").path("id").asLong();
    }

    private void reviewExtra(String t, Long appId, String action) throws Exception {
        mockMvc.perform(post("/api/extra/applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("action", action))))
                .andExpect(status().isOk());
    }

    private Long extractId(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("id").asLong();
    }
}
