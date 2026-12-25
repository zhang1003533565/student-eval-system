package com.studenteval.module.org.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studenteval.module.score.entity.ScoreSubject;
import com.studenteval.module.score.entity.ScoreSubjectRecord;
import com.studenteval.module.score.repository.ScoreSubjectRecordRepository;
import com.studenteval.module.score.repository.ScoreSubjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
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
class OrgModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ScoreSubjectRepository scoreSubjectRepository;

    @Autowired
    private ScoreSubjectRecordRepository scoreSubjectRecordRepository;

    @Test
    void orgEndpointsShouldRequireAuthAndRespectRoleBoundaries() throws Exception {
        mockMvc.perform(get("/api/org/students"))
                .andExpect(status().isUnauthorized());

        String adminToken = login("admin", "Admin@123456");

        // Create two teachers (teacherA and teacherB)
        Long teacherAId = createUser(adminToken, "teacher_a", "Teacher@123", "王辅导员", "TEACHER");
        Long teacherBId = createUser(adminToken, "teacher_b", "Teacher@123", "李导师", "TEACHER");
        String teacherAToken = login("teacher_a", "Teacher@123");
        String teacherBToken = login("teacher_b", "Teacher@123");

        // Non-admin cannot create college (403)
        mockMvc.perform(post("/api/org/colleges")
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "非法学院"))))
                .andExpect(status().isForbidden());

        // Admin creates college -> major -> grade; ADMIN is read-only for classes (403 on write)
        Long collegeId = createCollege(adminToken, "计算机学院");
        Long majorId = createMajor(adminToken, collegeId, "软件工程");
        Long gradeId = createGrade(adminToken, "2024级");

        mockMvc.perform(post("/api/org/classes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId,
                                "majorId", majorId,
                                "name", "管理员越权建班",
                                "grade", "2024级",
                                "educationLevel", "UNDERGRAD"
                        ))))
                .andExpect(status().isForbidden());

        // Teachers create their own classes (always bound to self even if another teacherId is passed)
        Long classAId = createClass(teacherAToken, collegeId, majorId, teacherBId, "软工2401", "2024级", "UNDERGRAD");
        Long classBId = createClass(teacherBToken, collegeId, majorId, teacherBId, "软工研2401", "2024级", "MASTER");

        // ADMIN can view all classes (read-only), but cannot update or delete classes (403)
        mockMvc.perform(get("/api/org/classes")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
        mockMvc.perform(put("/api/org/classes/" + classAId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId,
                                "majorId", majorId,
                                "name", "管理员越权改班",
                                "grade", "2024级",
                                "educationLevel", "UNDERGRAD"
                        ))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/org/classes/" + classAId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // Cross-teacher protection: teacherA cannot update or delete teacherB's class (403)
        mockMvc.perform(put("/api/org/classes/" + classBId)
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId,
                                "majorId", majorId,
                                "name", "跨老师越权改班",
                                "grade", "2024级",
                                "educationLevel", "MASTER"
                        ))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/org/classes/" + classBId)
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isForbidden());

        // Soft delete protections: college/major/grade cannot be deleted while referenced
        mockMvc.perform(delete("/api/org/colleges/" + collegeId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/org/majors/" + majorId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/org/grades/" + gradeId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Create students:
        // 1) committee in classA (managed by teacherA)
        Long committeeStudentId = createStudent(adminToken, "20240101", "张班委", classAId, teacherAId, null, "UNDERGRAD", "COMMITTEE");
        // 2) normal student in classA (managed by teacherA)
        Long studentAId = createStudent(adminToken, "20240102", "陈同学", classAId, teacherAId, null, "UNDERGRAD", "STUDENT");
        // 3) graduate student in classB (managed by teacherB, advisor is teacherA!)
        Long gradStudentId = createStudent(adminToken, "20249001", "赵硕士", classBId, teacherBId, teacherAId, "MASTER", "STUDENT");

        // Class with active students cannot be deleted by its owner teacher (409)
        mockMvc.perform(delete("/api/org/classes/" + classAId)
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isConflict());

        // 1. ADMIN sees all 3 students
        mockMvc.perform(get("/api/org/students")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3));

        // 2. TEACHER A sees classA (2 students) + advised gradStudent (1 student) = 3 students
        mockMvc.perform(get("/api/org/students")
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3));

        // TEACHER A can view advised graduate student detail, but CANNOT modify classB student
        mockMvc.perform(get("/api/org/students/" + gradStudentId)
                        .header("Authorization", "Bearer " + teacherAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.educationLevel").value("MASTER"))
                .andExpect(jsonPath("$.data.advisorId").value(teacherAId));

        mockMvc.perform(put("/api/org/students/" + gradStudentId)
                        .header("Authorization", "Bearer " + teacherAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "越权修改",
                                "classId", classBId,
                                "educationLevel", "MASTER"
                        ))))
                .andExpect(status().isForbidden());

        // TEACHER B only sees classB (1 student), cannot view classA student
        mockMvc.perform(get("/api/org/students")
                        .header("Authorization", "Bearer " + teacherBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(get("/api/org/students/" + studentAId)
                        .header("Authorization", "Bearer " + teacherBToken))
                .andExpect(status().isForbidden());

        // 3. COMMITTEE sees only classA (2 students), cross-class query/detail returns 403
        String committeeToken = login("20240101", "20240101");
        mockMvc.perform(get("/api/org/students")
                        .header("Authorization", "Bearer " + committeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));

        mockMvc.perform(get("/api/org/students")
                        .param("classId", String.valueOf(classBId))
                        .header("Authorization", "Bearer " + committeeToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/org/students/" + gradStudentId)
                        .header("Authorization", "Bearer " + committeeToken))
                .andExpect(status().isForbidden());

        // COMMITTEE cannot create/delete students (403)
        mockMvc.perform(delete("/api/org/students/" + studentAId)
                        .header("Authorization", "Bearer " + committeeToken))
                .andExpect(status().isForbidden());

        // 4. STUDENT sees only self (1 student), viewing classmate returns 403
        String studentToken = login("20240102", "20240102");
        mockMvc.perform(get("/api/org/students")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].studentNo").value("20240102"));

        mockMvc.perform(get("/api/org/students/" + studentAId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentNo").value("20240102"));

        mockMvc.perform(get("/api/org/students/" + committeeStudentId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 5. Student with score record cannot be soft-deleted (409)
        ScoreSubject subject = new ScoreSubject();
        subject.setSubjectName("高等数学");
        subject.setCategory("REQUIRED");
        ScoreSubject savedSubject = scoreSubjectRepository.saveAndFlush(subject);

        ScoreSubjectRecord record = new ScoreSubjectRecord();
        record.setStudentId(studentAId);
        record.setSubjectId(savedSubject.getId());
        record.setSemester("2024-2025-1");
        record.setScore(new BigDecimal("92.50"));
        scoreSubjectRecordRepository.saveAndFlush(record);

        mockMvc.perform(delete("/api/org/students/" + studentAId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private Long createUser(String token, String username, String password, String nickname, String role) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/sys/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", password,
                                "nickname", nickname,
                                "role", role
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(result);
    }

    private Long createCollege(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/org/colleges")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(result);
    }

    private Long createMajor(String token, Long collegeId, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/org/majors")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("collegeId", collegeId, "name", name))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(result);
    }

    private Long createGrade(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/org/grades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(result);
    }

    private Long createClass(
            String token, Long collegeId, Long majorId, Long teacherId,
            String name, String grade, String educationLevel
    ) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("collegeId", collegeId);
        body.put("majorId", majorId);
        body.put("teacherId", teacherId);
        body.put("name", name);
        body.put("grade", grade);
        body.put("educationLevel", educationLevel);
        MvcResult result = mockMvc.perform(post("/api/org/classes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(result);
    }

    private Long createStudent(
            String token, String studentNo, String name, Long classId,
            Long teacherId, Long advisorId, String educationLevel, String accountRole
    ) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("studentNo", studentNo);
        body.put("name", name);
        body.put("classId", classId);
        body.put("teacherId", teacherId);
        if (advisorId != null) {
            body.put("advisorId", advisorId);
        }
        body.put("educationLevel", educationLevel);
        body.put("accountRole", accountRole);
        MvcResult result = mockMvc.perform(post("/api/org/students")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();
        return extractId(result);
    }

    private Long extractId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("id").asLong();
    }
}
