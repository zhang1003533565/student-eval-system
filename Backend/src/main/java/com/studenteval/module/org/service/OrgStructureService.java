package com.studenteval.module.org.service;

import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.org.dto.OrgClassListItemResponse;
import com.studenteval.module.org.dto.OrgClassRequest;
import com.studenteval.module.org.dto.OrgCollegeListItemResponse;
import com.studenteval.module.org.dto.OrgCollegeRequest;
import com.studenteval.module.org.dto.OrgGradeListItemResponse;
import com.studenteval.module.org.dto.OrgGradeRequest;
import com.studenteval.module.org.dto.OrgMajorListItemResponse;
import com.studenteval.module.org.dto.OrgMajorRequest;
import com.studenteval.module.org.entity.OrgClass;
import com.studenteval.module.org.entity.OrgCollege;
import com.studenteval.module.org.entity.OrgGrade;
import com.studenteval.module.org.entity.OrgMajor;
import com.studenteval.module.org.repository.OrgClassRepository;
import com.studenteval.module.org.repository.OrgCollegeRepository;
import com.studenteval.module.org.repository.OrgGradeRepository;
import com.studenteval.module.org.repository.OrgMajorRepository;
import com.studenteval.module.org.repository.OrgStudentRepository;
import com.studenteval.module.sys.entity.SysUser;
import com.studenteval.module.sys.repository.SysUserRepository;
import com.studenteval.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class OrgStructureService {

    private final OrgCollegeRepository collegeRepository;
    private final OrgMajorRepository majorRepository;
    private final OrgGradeRepository gradeRepository;
    private final OrgClassRepository classRepository;
    private final OrgStudentRepository studentRepository;
    private final SysUserRepository sysUserRepository;

    public OrgStructureService(
            OrgCollegeRepository collegeRepository,
            OrgMajorRepository majorRepository,
            OrgGradeRepository gradeRepository,
            OrgClassRepository classRepository,
            OrgStudentRepository studentRepository,
            SysUserRepository sysUserRepository
    ) {
        this.collegeRepository = collegeRepository;
        this.majorRepository = majorRepository;
        this.gradeRepository = gradeRepository;
        this.classRepository = classRepository;
        this.studentRepository = studentRepository;
        this.sysUserRepository = sysUserRepository;
    }

    // =========================================================================
    // Colleges
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<OrgCollegeListItemResponse> listColleges(String keyword, int page, int size) {
        PageRequest pageable = toPageable(page, size);
        Page<OrgCollege> result = (keyword == null || keyword.isBlank())
                ? collegeRepository.findByDeletedAtIsNull(pageable)
                : collegeRepository.findByNameContainingIgnoreCaseAndDeletedAtIsNull(keyword.trim(), pageable);
        return PageResponse.from(result.map(this::toCollegeDto));
    }

    @Transactional
    public OrgCollegeListItemResponse createCollege(OrgCollegeRequest request) {
        String name = request.name().trim();
        if (collegeRepository.existsByNameAndDeletedAtIsNull(name)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "学院名称已存在: " + name);
        }
        OrgCollege college = new OrgCollege();
        college.setName(name);
        college.setStatus(normalizeStatus(request.status()));
        return toCollegeDto(collegeRepository.save(college));
    }

    @Transactional
    public OrgCollegeListItemResponse updateCollege(Long id, OrgCollegeRequest request) {
        OrgCollege college = collegeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学院不存在"));
        String name = request.name().trim();
        if (collegeRepository.existsByNameAndIdNotAndDeletedAtIsNull(name, id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "学院名称已存在: " + name);
        }
        college.setName(name);
        college.setStatus(normalizeStatus(request.status()));
        return toCollegeDto(collegeRepository.save(college));
    }

    @Transactional
    public void deleteCollege(Long id) {
        OrgCollege college = collegeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学院不存在"));
        if (majorRepository.existsByCollegeIdAndDeletedAtIsNull(id)
                || classRepository.existsByCollegeIdAndDeletedAtIsNull(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该学院下存在未删除的专业或班级，禁止删除");
        }
        college.markDeleted();
        collegeRepository.save(college);
    }

    // =========================================================================
    // Majors
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<OrgMajorListItemResponse> listMajors(Long collegeId, int page, int size) {
        PageRequest pageable = toPageable(page, size);
        Page<OrgMajor> result = collegeId == null
                ? majorRepository.findByDeletedAtIsNull(pageable)
                : majorRepository.findByCollegeIdAndDeletedAtIsNull(collegeId, pageable);

        Set<Long> collegeIds = result.getContent().stream().map(OrgMajor::getCollegeId).collect(Collectors.toSet());
        Map<Long, String> collegeNames = collegeIds.isEmpty() ? Map.of() :
                collegeRepository.findByIdInAndDeletedAtIsNull(collegeIds).stream()
                        .collect(Collectors.toMap(OrgCollege::getId, OrgCollege::getName));

        return PageResponse.from(result.map(m -> new OrgMajorListItemResponse(
                m.getId(),
                m.getCollegeId(),
                collegeNames.getOrDefault(m.getCollegeId(), ""),
                m.getName(),
                m.getStatus(),
                m.getCreatedAt()
        )));
    }

    @Transactional
    public OrgMajorListItemResponse createMajor(OrgMajorRequest request) {
        OrgCollege college = collegeRepository.findByIdAndDeletedAtIsNull(request.collegeId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属学院不存在"));
        String name = request.name().trim();
        if (majorRepository.existsByCollegeIdAndNameAndDeletedAtIsNull(college.getId(), name)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该学院下已存在同名专业: " + name);
        }
        OrgMajor major = new OrgMajor();
        major.setCollegeId(college.getId());
        major.setName(name);
        major.setStatus(normalizeStatus(request.status()));
        OrgMajor saved = majorRepository.save(major);
        return new OrgMajorListItemResponse(
                saved.getId(), saved.getCollegeId(), college.getName(), saved.getName(), saved.getStatus(), saved.getCreatedAt()
        );
    }

    @Transactional
    public OrgMajorListItemResponse updateMajor(Long id, OrgMajorRequest request) {
        OrgMajor major = majorRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "专业不存在"));
        OrgCollege college = collegeRepository.findByIdAndDeletedAtIsNull(request.collegeId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属学院不存在"));
        String name = request.name().trim();
        if (majorRepository.existsByCollegeIdAndNameAndIdNotAndDeletedAtIsNull(college.getId(), name, id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该学院下已存在同名专业: " + name);
        }
        major.setCollegeId(college.getId());
        major.setName(name);
        major.setStatus(normalizeStatus(request.status()));
        OrgMajor saved = majorRepository.save(major);
        return new OrgMajorListItemResponse(
                saved.getId(), saved.getCollegeId(), college.getName(), saved.getName(), saved.getStatus(), saved.getCreatedAt()
        );
    }

    @Transactional
    public void deleteMajor(Long id) {
        OrgMajor major = majorRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "专业不存在"));
        if (classRepository.existsByMajorIdAndDeletedAtIsNull(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该专业下存在未删除的班级，禁止删除");
        }
        major.markDeleted();
        majorRepository.save(major);
    }

    // =========================================================================
    // Grades
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<OrgGradeListItemResponse> listGrades(int page, int size) {
        PageRequest pageable = toPageable(page, size);
        return PageResponse.from(gradeRepository.findByDeletedAtIsNull(pageable).map(this::toGradeDto));
    }

    @Transactional
    public OrgGradeListItemResponse createGrade(OrgGradeRequest request) {
        String name = request.name().trim();
        if (gradeRepository.existsByNameAndDeletedAtIsNull(name)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "年级已存在: " + name);
        }
        OrgGrade grade = new OrgGrade();
        grade.setName(name);
        grade.setStatus(normalizeStatus(request.status()));
        return toGradeDto(gradeRepository.save(grade));
    }

    @Transactional
    public OrgGradeListItemResponse updateGrade(Long id, OrgGradeRequest request) {
        OrgGrade grade = gradeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "年级不存在"));
        String name = request.name().trim();
        if (gradeRepository.existsByNameAndIdNotAndDeletedAtIsNull(name, id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "年级已存在: " + name);
        }
        grade.setName(name);
        grade.setStatus(normalizeStatus(request.status()));
        return toGradeDto(gradeRepository.save(grade));
    }

    @Transactional
    public void deleteGrade(Long id) {
        OrgGrade grade = gradeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "年级不存在"));
        if (classRepository.existsByGradeAndDeletedAtIsNull(grade.getName())) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该年级下存在未删除的班级，禁止删除");
        }
        grade.markDeleted();
        gradeRepository.save(grade);
    }

    // =========================================================================
    // Classes (Row-level scope: TEACHER only sees managed classes)
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<OrgClassListItemResponse> listClasses(
            AuthenticatedUser currentUser,
            Long collegeId,
            Long majorId,
            String grade,
            EducationLevel educationLevel,
            String keyword,
            int page,
            int size
    ) {
        Long teacherScope = currentUser.isTeacher() ? currentUser.userId() : null;
        PageRequest pageable = toPageable(page, size);
        String safeGrade = (grade == null || grade.isBlank()) ? null : grade.trim();
        String safeKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        Page<OrgClass> result = classRepository.search(
                collegeId, majorId, safeGrade, educationLevel, teacherScope, safeKeyword, pageable
        );
        return PageResponse.from(mapClasses(result));
    }

    @Transactional
    public OrgClassListItemResponse createClass(AuthenticatedUser currentUser, OrgClassRequest request) {
        OrgCollege college = collegeRepository.findByIdAndDeletedAtIsNull(request.collegeId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属学院不存在"));
        OrgMajor major = majorRepository.findByIdAndDeletedAtIsNull(request.majorId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属专业不存在"));
        if (!Objects.equals(major.getCollegeId(), college.getId())) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "所选专业不属于该学院");
        }
        String name = request.name().trim();
        String grade = request.grade().trim();
        if (classRepository.existsByNameAndGradeAndDeletedAtIsNull(name, grade)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "同年级已存在同名班级: " + name);
        }
        Long ownerTeacherId = currentUser.userId();
        String teacherName = resolveTeacherName(ownerTeacherId);

        OrgClass entity = new OrgClass();
        entity.setCollegeId(college.getId());
        entity.setMajorId(major.getId());
        entity.setTeacherId(ownerTeacherId);
        entity.setName(name);
        entity.setGrade(grade);
        entity.setEducationLevel(request.educationLevel());
        entity.setStatus(normalizeStatus(request.status()));
        OrgClass saved = classRepository.save(entity);

        return new OrgClassListItemResponse(
                saved.getId(), college.getId(), college.getName(), major.getId(), major.getName(),
                saved.getTeacherId(), teacherName, saved.getName(), saved.getGrade(),
                saved.getEducationLevel(), saved.getStatus(), saved.getCreatedAt()
        );
    }

    @Transactional
    public OrgClassListItemResponse updateClass(AuthenticatedUser currentUser, Long id, OrgClassRequest request) {
        OrgClass entity = classRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "班级不存在"));
        if (!Objects.equals(entity.getTeacherId(), currentUser.userId())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "仅允许修改本人负责的班级");
        }
        OrgCollege college = collegeRepository.findByIdAndDeletedAtIsNull(request.collegeId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属学院不存在"));
        OrgMajor major = majorRepository.findByIdAndDeletedAtIsNull(request.majorId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属专业不存在"));
        if (!Objects.equals(major.getCollegeId(), college.getId())) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "所选专业不属于该学院");
        }
        String name = request.name().trim();
        String grade = request.grade().trim();
        if (classRepository.existsByNameAndGradeAndIdNotAndDeletedAtIsNull(name, grade, id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "同年级已存在同名班级: " + name);
        }
        Long ownerTeacherId = currentUser.userId();
        String teacherName = resolveTeacherName(ownerTeacherId);

        entity.setCollegeId(college.getId());
        entity.setMajorId(major.getId());
        entity.setTeacherId(ownerTeacherId);
        entity.setName(name);
        entity.setGrade(grade);
        entity.setEducationLevel(request.educationLevel());
        entity.setStatus(normalizeStatus(request.status()));
        OrgClass saved = classRepository.save(entity);

        return new OrgClassListItemResponse(
                saved.getId(), college.getId(), college.getName(), major.getId(), major.getName(),
                saved.getTeacherId(), teacherName, saved.getName(), saved.getGrade(),
                saved.getEducationLevel(), saved.getStatus(), saved.getCreatedAt()
        );
    }

    @Transactional
    public void deleteClass(AuthenticatedUser currentUser, Long id) {
        OrgClass entity = classRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "班级不存在"));
        if (!Objects.equals(entity.getTeacherId(), currentUser.userId())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "仅允许删除本人负责的班级");
        }
        if (studentRepository.existsByClassIdAndDeletedAtIsNull(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该班级下存在在籍学生，禁止删除");
        }
        entity.markDeleted();
        classRepository.save(entity);
    }

    private Page<OrgClassListItemResponse> mapClasses(Page<OrgClass> result) {
        List<OrgClass> content = result.getContent();
        Set<Long> collegeIds = content.stream().map(OrgClass::getCollegeId).collect(Collectors.toSet());
        Set<Long> majorIds = content.stream().map(OrgClass::getMajorId).collect(Collectors.toSet());
        List<Long> teacherIds = content.stream().map(OrgClass::getTeacherId).filter(Objects::nonNull).distinct().toList();

        Map<Long, String> collegeNames = collegeIds.isEmpty() ? Map.of() :
                collegeRepository.findByIdInAndDeletedAtIsNull(collegeIds).stream()
                        .collect(Collectors.toMap(OrgCollege::getId, OrgCollege::getName));
        Map<Long, String> majorNames = majorIds.isEmpty() ? Map.of() :
                majorRepository.findByIdInAndDeletedAtIsNull(majorIds).stream()
                        .collect(Collectors.toMap(OrgMajor::getId, OrgMajor::getName));
        Map<Long, String> teacherNames = teacherIds.isEmpty() ? Map.of() :
                sysUserRepository.findByIdInAndDeletedAtIsNull(teacherIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, u -> u.getNickname() != null ? u.getNickname() : u.getUsername()));

        return result.map(c -> new OrgClassListItemResponse(
                c.getId(),
                c.getCollegeId(),
                collegeNames.getOrDefault(c.getCollegeId(), ""),
                c.getMajorId(),
                majorNames.getOrDefault(c.getMajorId(), ""),
                c.getTeacherId(),
                c.getTeacherId() == null ? null : teacherNames.get(c.getTeacherId()),
                c.getName(),
                c.getGrade(),
                c.getEducationLevel(),
                c.getStatus(),
                c.getCreatedAt()
        ));
    }

    private String resolveTeacherName(Long teacherId) {
        if (teacherId == null) {
            return null;
        }
        SysUser user = sysUserRepository.findByIdAndDeletedAtIsNull(teacherId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "指定的辅导员账号不存在"));
        return user.getNickname() != null ? user.getNickname() : user.getUsername();
    }

    private OrgCollegeListItemResponse toCollegeDto(OrgCollege c) {
        return new OrgCollegeListItemResponse(c.getId(), c.getName(), c.getStatus(), c.getCreatedAt());
    }

    private OrgGradeListItemResponse toGradeDto(OrgGrade g) {
        return new OrgGradeListItemResponse(g.getId(), g.getName(), g.getStatus(), g.getCreatedAt());
    }

    private String normalizeStatus(String status) {
        return (status == null || status.isBlank()) ? "ACTIVE" : status.trim().toUpperCase();
    }

    private PageRequest toPageable(int page, int size) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));
    }
}
