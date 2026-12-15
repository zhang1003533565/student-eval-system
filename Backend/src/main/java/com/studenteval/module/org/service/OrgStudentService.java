package com.studenteval.module.org.service;

import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.common.enums.RoleCode;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.extra.repository.ExtraApplicationRepository;
import com.studenteval.module.org.dto.CreateOrgStudentRequest;
import com.studenteval.module.org.dto.OrgStudentDetailResponse;
import com.studenteval.module.org.dto.OrgStudentListItemResponse;
import com.studenteval.module.org.dto.UpdateOrgStudentRequest;
import com.studenteval.module.org.entity.OrgClass;
import com.studenteval.module.org.entity.OrgCollege;
import com.studenteval.module.org.entity.OrgMajor;
import com.studenteval.module.org.entity.OrgStudent;
import com.studenteval.module.org.repository.OrgClassRepository;
import com.studenteval.module.org.repository.OrgCollegeRepository;
import com.studenteval.module.org.repository.OrgMajorRepository;
import com.studenteval.module.org.repository.OrgStudentRepository;
import com.studenteval.module.score.repository.ScoreSubjectRecordRepository;
import com.studenteval.module.sys.entity.SysRole;
import com.studenteval.module.sys.entity.SysUser;
import com.studenteval.module.sys.repository.SysRoleRepository;
import com.studenteval.module.sys.repository.SysUserRepository;
import com.studenteval.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class OrgStudentService {

    private final OrgStudentRepository studentRepository;
    private final OrgClassRepository classRepository;
    private final OrgCollegeRepository collegeRepository;
    private final OrgMajorRepository majorRepository;
    private final SysUserRepository sysUserRepository;
    private final SysRoleRepository sysRoleRepository;
    private final ScoreSubjectRecordRepository scoreSubjectRecordRepository;
    private final ExtraApplicationRepository extraApplicationRepository;
    private final PasswordEncoder passwordEncoder;

    public OrgStudentService(
            OrgStudentRepository studentRepository,
            OrgClassRepository classRepository,
            OrgCollegeRepository collegeRepository,
            OrgMajorRepository majorRepository,
            SysUserRepository sysUserRepository,
            SysRoleRepository sysRoleRepository,
            ScoreSubjectRecordRepository scoreSubjectRecordRepository,
            ExtraApplicationRepository extraApplicationRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.collegeRepository = collegeRepository;
        this.majorRepository = majorRepository;
        this.sysUserRepository = sysUserRepository;
        this.sysRoleRepository = sysRoleRepository;
        this.scoreSubjectRecordRepository = scoreSubjectRecordRepository;
        this.extraApplicationRepository = extraApplicationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResponse<OrgStudentListItemResponse> listStudents(
            AuthenticatedUser currentUser,
            Long classId,
            EducationLevel educationLevel,
            String keyword,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));
        String safeKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        Page<OrgStudent> studentPage;
        if (currentUser.isAdmin()) {
            studentPage = studentRepository.searchAll(classId, educationLevel, safeKeyword, pageable);
        } else if (currentUser.isTeacher()) {
            List<Long> managedClassIds = classRepository.findByTeacherIdAndDeletedAtIsNull(currentUser.userId())
                    .stream().map(OrgClass::getId).toList();
            List<Long> safeManagedClassIds = managedClassIds.isEmpty() ? List.of(-1L) : managedClassIds;
            studentPage = studentRepository.searchByTeacherScope(
                    currentUser.userId(), safeManagedClassIds, classId, educationLevel, safeKeyword, pageable
            );
        } else if (currentUser.isCommittee()) {
            OrgStudent committeeSelf = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId())
                    .orElse(null);
            if (committeeSelf == null) {
                studentPage = new PageImpl<>(List.of(), pageable, 0);
            } else if (classId != null && !Objects.equals(classId, committeeSelf.getClassId())) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "班委无权查看其他班级学生");
            } else {
                studentPage = studentRepository.searchAll(
                        committeeSelf.getClassId(), educationLevel, safeKeyword, pageable
                );
            }
        } else {
            Long selfStudentId = currentUser.studentId();
            if (selfStudentId == null) {
                selfStudentId = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId())
                        .map(OrgStudent::getId)
                        .orElse(-1L);
            }
            studentPage = studentRepository.searchSelf(selfStudentId, educationLevel, safeKeyword, pageable);
        }

        return PageResponse.from(mapStudentList(studentPage));
    }

    @Transactional(readOnly = true)
    public OrgStudentDetailResponse getStudentDetail(AuthenticatedUser currentUser, Long studentId) {
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学生档案不存在"));
        assertCanViewStudent(currentUser, student);

        OrgClass orgClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId()).orElse(null);
        OrgCollege college = orgClass == null ? null : collegeRepository.findByIdAndDeletedAtIsNull(orgClass.getCollegeId()).orElse(null);
        OrgMajor major = orgClass == null ? null : majorRepository.findByIdAndDeletedAtIsNull(orgClass.getMajorId()).orElse(null);

        List<Long> userIds = Stream.of(student.getUserId(), student.getTeacherId(), student.getAdvisorId())
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, SysUser> userMap = sysUserRepository.findByIdInAndDeletedAtIsNull(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u));

        SysUser studentUser = userMap.get(student.getUserId());
        SysUser teacherUser = student.getTeacherId() == null ? null : userMap.get(student.getTeacherId());
        SysUser advisorUser = student.getAdvisorId() == null ? null : userMap.get(student.getAdvisorId());

        return new OrgStudentDetailResponse(
                student.getId(),
                student.getUserId(),
                studentUser == null ? "" : studentUser.getUsername(),
                student.getStudentNo(),
                student.getName(),
                college == null ? null : college.getId(),
                college == null ? null : college.getName(),
                major == null ? null : major.getId(),
                major == null ? null : major.getName(),
                student.getClassId(),
                orgClass == null ? "" : orgClass.getName(),
                orgClass == null ? "" : orgClass.getGrade(),
                student.getTeacherId(),
                formatDisplayName(teacherUser),
                student.getAdvisorId(),
                formatDisplayName(advisorUser),
                student.getEducationLevel(),
                student.getPhone(),
                student.getCreatedAt(),
                student.getUpdatedAt()
        );
    }

    @Transactional
    public OrgStudentListItemResponse createStudent(AuthenticatedUser currentUser, CreateOrgStudentRequest request) {
        OrgClass orgClass = classRepository.findByIdAndDeletedAtIsNull(request.classId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属班级不存在"));
        assertCanManageClass(currentUser, orgClass);

        String studentNo = request.studentNo().trim();
        if (studentRepository.existsByStudentNoAndDeletedAtIsNull(studentNo)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "学号已存在: " + studentNo);
        }
        if (sysUserRepository.existsByUsernameAndDeletedAtIsNull(studentNo)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "对应登录账号已存在: " + studentNo);
        }

        RoleCode accountRole = request.accountRole() == null ? RoleCode.STUDENT : request.accountRole();
        if (accountRole != RoleCode.STUDENT && accountRole != RoleCode.COMMITTEE) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "学生账号角色仅支持 STUDENT 或 COMMITTEE");
        }
        SysRole role = sysRoleRepository.findByNameAndDeletedAtIsNull(accountRole.name())
                .orElseThrow(() -> new BusinessException(500, HttpStatus.INTERNAL_SERVER_ERROR, "角色未初始化"));

        Long teacherId = request.teacherId() != null ? request.teacherId() : orgClass.getTeacherId();
        validateUserIfPresent(teacherId, "指定的辅导员账号不存在");
        validateUserIfPresent(request.advisorId(), "指定的导师账号不存在");

        EducationLevel educationLevel = request.educationLevel() != null
                ? request.educationLevel()
                : orgClass.getEducationLevel();

        String rawPassword = (request.initialPassword() == null || request.initialPassword().isBlank())
                ? studentNo
                : request.initialPassword();

        SysUser user = new SysUser();
        user.setUsername(studentNo);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setNickname(request.name().trim());
        user.setRoleId(role.getId());
        user.setPasswordResetRequired(Boolean.TRUE);
        SysUser savedUser = sysUserRepository.save(user);

        OrgStudent student = new OrgStudent();
        student.setUserId(savedUser.getId());
        student.setStudentNo(studentNo);
        student.setName(request.name().trim());
        student.setClassId(orgClass.getId());
        student.setTeacherId(teacherId);
        student.setAdvisorId(request.advisorId());
        student.setEducationLevel(educationLevel);
        student.setPhone(request.phone() == null ? null : request.phone().trim());
        OrgStudent savedStudent = studentRepository.save(student);

        return toSingleListItem(savedStudent, orgClass);
    }

    @Transactional
    public OrgStudentListItemResponse updateStudent(
            AuthenticatedUser currentUser,
            Long studentId,
            UpdateOrgStudentRequest request
    ) {
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学生档案不存在"));
        assertCanManageStudent(currentUser, student);

        OrgClass targetClass = classRepository.findByIdAndDeletedAtIsNull(request.classId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "目标班级不存在"));
        assertCanManageClass(currentUser, targetClass);

        validateUserIfPresent(request.teacherId(), "指定的辅导员账号不存在");
        validateUserIfPresent(request.advisorId(), "指定的导师账号不存在");

        student.setName(request.name().trim());
        student.setClassId(targetClass.getId());
        student.setTeacherId(request.teacherId() != null ? request.teacherId() : targetClass.getTeacherId());
        student.setAdvisorId(request.advisorId());
        student.setEducationLevel(request.educationLevel());
        student.setPhone(request.phone() == null ? null : request.phone().trim());
        OrgStudent saved = studentRepository.save(student);

        sysUserRepository.findByIdAndDeletedAtIsNull(student.getUserId()).ifPresent(u -> {
            u.setNickname(saved.getName());
            sysUserRepository.save(u);
        });

        return toSingleListItem(saved, targetClass);
    }

    @Transactional
    public void deleteStudent(AuthenticatedUser currentUser, Long studentId) {
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学生档案不存在"));
        assertCanManageStudent(currentUser, student);

        if (scoreSubjectRecordRepository.existsByStudentIdAndDeletedAtIsNull(studentId)
                || extraApplicationRepository.existsByStudentIdAndDeletedAtIsNull(studentId)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该学生已存在成绩或加分申报记录，禁止删除");
        }

        student.markDeleted();
        studentRepository.save(student);

        sysUserRepository.findByIdAndDeletedAtIsNull(student.getUserId()).ifPresent(u -> {
            u.markDeleted();
            sysUserRepository.save(u);
        });
    }

    private void assertCanViewStudent(AuthenticatedUser currentUser, OrgStudent student) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (currentUser.isTeacher()) {
            boolean direct = Objects.equals(student.getTeacherId(), currentUser.userId())
                    || Objects.equals(student.getAdvisorId(), currentUser.userId());
            if (direct) {
                return;
            }
            boolean viaClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                    .map(c -> Objects.equals(c.getTeacherId(), currentUser.userId()))
                    .orElse(false);
            if (!viaClass) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权查看非所辖或非指导学生的档案");
            }
            return;
        }
        if (currentUser.isCommittee()) {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId())
                    .orElseThrow(() -> new BusinessException(403, HttpStatus.FORBIDDEN, "班委未绑定学生档案"));
            if (!Objects.equals(self.getClassId(), student.getClassId())) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "班委无权查看其他班级学生档案");
            }
            return;
        }
        if (!Objects.equals(student.getUserId(), currentUser.userId())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "学生仅可查看本人学籍档案");
        }
    }

    private void assertCanManageClass(AuthenticatedUser currentUser, OrgClass orgClass) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (currentUser.isTeacher() && Objects.equals(orgClass.getTeacherId(), currentUser.userId())) {
            return;
        }
        throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权管理该班级学生");
    }

    private void assertCanManageStudent(AuthenticatedUser currentUser, OrgStudent student) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (currentUser.isTeacher()) {
            if (Objects.equals(student.getTeacherId(), currentUser.userId())) {
                return;
            }
            boolean viaClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                    .map(c -> Objects.equals(c.getTeacherId(), currentUser.userId()))
                    .orElse(false);
            if (viaClass) {
                return;
            }
        }
        throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权修改或删除非所辖学生档案");
    }

    private void validateUserIfPresent(Long userId, String notFoundMessage) {
        if (userId != null && sysUserRepository.findByIdAndDeletedAtIsNull(userId).isEmpty()) {
            throw new BusinessException(404, HttpStatus.NOT_FOUND, notFoundMessage);
        }
    }

    private Page<OrgStudentListItemResponse> mapStudentList(Page<OrgStudent> studentPage) {
        List<OrgStudent> content = studentPage.getContent();
        Set<Long> classIds = content.stream().map(OrgStudent::getClassId).collect(Collectors.toSet());
        List<Long> userIds = content.stream()
                .flatMap(s -> Stream.of(s.getTeacherId(), s.getAdvisorId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Long, OrgClass> classMap = classIds.isEmpty() ? Map.of() :
                classRepository.findByIdInAndDeletedAtIsNull(classIds).stream()
                        .collect(Collectors.toMap(OrgClass::getId, c -> c));
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() :
                sysUserRepository.findByIdInAndDeletedAtIsNull(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, u -> u));

        return studentPage.map(s -> {
            OrgClass c = classMap.get(s.getClassId());
            return new OrgStudentListItemResponse(
                    s.getId(),
                    s.getUserId(),
                    s.getStudentNo(),
                    s.getName(),
                    s.getClassId(),
                    c == null ? "" : c.getName(),
                    c == null ? "" : c.getGrade(),
                    s.getTeacherId(),
                    formatDisplayName(s.getTeacherId() == null ? null : userMap.get(s.getTeacherId())),
                    s.getAdvisorId(),
                    formatDisplayName(s.getAdvisorId() == null ? null : userMap.get(s.getAdvisorId())),
                    s.getEducationLevel(),
                    s.getPhone(),
                    s.getCreatedAt()
            );
        });
    }

    private OrgStudentListItemResponse toSingleListItem(OrgStudent s, OrgClass orgClass) {
        List<Long> userIds = Stream.of(s.getTeacherId(), s.getAdvisorId()).filter(Objects::nonNull).distinct().toList();
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() :
                sysUserRepository.findByIdInAndDeletedAtIsNull(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, u -> u));
        return new OrgStudentListItemResponse(
                s.getId(),
                s.getUserId(),
                s.getStudentNo(),
                s.getName(),
                s.getClassId(),
                orgClass.getName(),
                orgClass.getGrade(),
                s.getTeacherId(),
                formatDisplayName(s.getTeacherId() == null ? null : userMap.get(s.getTeacherId())),
                s.getAdvisorId(),
                formatDisplayName(s.getAdvisorId() == null ? null : userMap.get(s.getAdvisorId())),
                s.getEducationLevel(),
                s.getPhone(),
                s.getCreatedAt()
        );
    }

    private String formatDisplayName(SysUser user) {
        if (user == null) {
            return null;
        }
        return (user.getNickname() != null && !user.getNickname().isBlank()) ? user.getNickname() : user.getUsername();
    }
}
