package com.studenteval.module.score.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ScoreModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void scoreImportUndoAndRoleBoundariesShouldWorkEndToEnd() throws Exception {
        // 1. Unauthenticated returns 401
        mockMvc.perform(get("/api/score/subject-records"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/score/imports"))
                .andExpect(status().isUnauthorized());

        String adminToken = login("admin", "Admin@123456");

        // 2. Academic year CRUD & current year delete protection
        Long yearId = createAcademicYear(adminToken, "2024-2025", true);
        mockMvc.perform(delete("/api/score/academic-years/" + yearId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Setup teachers, classes and students
        Long teacherAId = createUser(adminToken, "score_teacher_a", "Teacher@123", "张老师", "TEACHER");
        Long teacherBId = createUser(adminToken, "score_teacher_b", "Teacher@123", "刘老师", "TEACHER");
        String teacherAToken = login("score_teacher_a", "Teacher@123");
        String teacherBToken = login("score_teacher_b", "Teacher@123");

        // Non-admin cannot create academic year (403)
        mockMvc.perform(post("/api/score/academic-years")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "2025-2026"))))
                .andExpect(status().isForbidden());

        Long collegeId = createCollege(adminToken, "信息学院");
        Long majorId = createMajor(adminToken, collegeId, "计算机科学");
        Long classAId = createClass(teacherAToken, collegeId, majorId, teacherAId, "计科2401", "2024级", "UNDERGRAD");
        Long classBId = createClass(teacherBToken, collegeId, majorId, teacherBId, "计科2402", "2024级", "UNDERGRAD");

        Long stuA1Id = createStudent(adminToken, "2401001", "王一", classAId, teacherAId, "STUDENT");
        createStudent(adminToken, "2401002", "王班委", classAId, teacherAId, "COMMITTEE");
        Long stuB1Id = createStudent(adminToken, "2402001", "赵二", classBId, teacherBId, "STUDENT");

        String studentA1Token = login("2401001", "2401001");
        String committeeToken = login("2401002", "2401002");

        // 3. Teacher A imports batch 1 via CSV (creates subject "数据结构" automatically)
        String csvContent = "\uFEFF学号,科目名,成绩\n2401001,数据结构,88.50\n2401002,数据结构,91.00\n";
        MockMultipartFile csvFile = new MockMultipartFile(
                "file", "scores.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8)
        );
        MvcResult batch1Res = mockMvc.perform(multipart("/api/score/imports/csv")
                        .file(csvFile)
                        .param("semester", "2024-2025-1")
                        .param("className", "计科2401")
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batch.createdScoreCount").value(2))
                .andExpect(jsonPath("$.data.batch.updatedScoreCount").value(0))
                .andReturn();
        String batch1Id = objectMapper.readTree(batch1Res.getResponse().getContentAsString())
                .path("data").path("batch").path("id").asText();
        Long subjectId = objectMapper.readTree(batch1Res.getResponse().getContentAsString())
                .path("data").path("items").get(0).path("subjectId").asLong();

        // Subject with score records cannot be deleted (409)
        mockMvc.perform(delete("/api/score/subjects/" + subjectId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // 4. Teacher A imports batch 2 via JSON: 2401001 updated (88.50 -> 95.00), 2401002 unchanged (91.00)
        MvcResult batch2Res = mockMvc.perform(post("/api/score/imports")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "semester", "2024-2025-1",
                                "className", "计科2401",
                                "rows", List.of(
                                        Map.of("studentNo", "2401001", "subjectName", "数据结构", "score", 95.00),
                                        Map.of("studentNo", "2401002", "subjectName", "数据结构", "score", 91.00)
                                )
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batch.createdScoreCount").value(0))
                .andExpect(jsonPath("$.data.batch.updatedScoreCount").value(1))
                .andExpect(jsonPath("$.data.batch.unchangedScoreCount").value(1))
                .andReturn();
        String batch2Id = objectMapper.readTree(batch2Res.getResponse().getContentAsString())
                .path("data").path("batch").path("id").asText();

        // 5. Cross-role / cross-scope 403 checks
        // Teacher B cannot import for classA student, cannot view/undo Teacher A's batch
        mockMvc.perform(post("/api/score/imports")
                        .header("Authorization", "Bearer " + teacherBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "semester", "2024-2025-1",
                                "rows", List.of(Map.of("studentNo", "2401001", "subjectName", "数据结构", "score", 60))
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/score/imports/" + batch2Id + "/undo")
                        .header("Authorization", "Bearer " + teacherBToken))
                .andExpect(status().isForbidden());

        // Student sees only self (score=95.00), cannot view other student's score or import (403)
        mockMvc.perform(get("/api/score/subject-records")
                        .header("Authorization", "Bearer " + studentA1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].score").value(95.0));

        mockMvc.perform(get("/api/score/subject-records")
                        .param("studentId", String.valueOf(stuB1Id))
                        .header("Authorization", "Bearer " + studentA1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/score/imports")
                        .header("Authorization", "Bearer " + studentA1Token))
                .andExpect(status().isForbidden());

        // Committee sees classA (2 records), cannot view classB student (403)
        mockMvc.perform(get("/api/score/subject-records")
                        .header("Authorization", "Bearer " + committeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));

        mockMvc.perform(get("/api/score/subject-records")
                        .param("studentId", String.valueOf(stuB1Id))
                        .header("Authorization", "Bearer " + committeeToken))
                .andExpect(status().isForbidden());

        // 6. Undo batch 2 -> rolls back 2401001 score from 95.00 to 88.50
        mockMvc.perform(post("/api/score/imports/" + batch2Id + "/undo")
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.undone").value(true))
                .andExpect(jsonPath("$.data.rolledBackCount").value(1))
                .andExpect(jsonPath("$.data.deletedCount").value(0));

        // Double undo must return 409
        mockMvc.perform(post("/api/score/imports/" + batch2Id + "/undo")
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isConflict());

        // Verify score rolled back to 88.50
        mockMvc.perform(get("/api/score/subject-records")
                        .param("studentId", String.valueOf(stuA1Id))
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].score").value(88.5));

        // 7. Undo batch 1 -> soft-deletes both newly created records
        mockMvc.perform(post("/api/score/imports/" + batch1Id + "/undo")
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deletedCount").value(2));

        mockMvc.perform(get("/api/score/subject-records")
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
    }

    private String login(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private Long createAcademicYear(String token, String name, boolean isCurrent) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/score/academic-years")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name, "isCurrent", isCurrent))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(res);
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
                                "collegeId", collegeId,
                                "majorId", majorId,
                                "teacherId", teacherId,
                                "name", name,
                                "grade", grade,
                                "educationLevel", educationLevel
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(res);
    }

    private Long createStudent(
            String token, String studentNo, String name, Long classId, Long teacherId, String accountRole
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/org/students")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentNo", studentNo,
                                "name", name,
                                "classId", classId,
                                "teacherId", teacherId,
                                "educationLevel", "UNDERGRAD",
                                "accountRole", accountRole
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
