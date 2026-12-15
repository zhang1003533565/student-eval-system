package com.studenteval.module.score.service;

import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.org.entity.OrgClass;
import com.studenteval.module.org.entity.OrgStudent;
import com.studenteval.module.org.repository.OrgClassRepository;
import com.studenteval.module.org.repository.OrgStudentRepository;
import com.studenteval.module.score.dto.ScoreAcademicYearListItemResponse;
import com.studenteval.module.score.dto.ScoreAcademicYearRequest;
import com.studenteval.module.score.dto.ScoreSubjectListItemResponse;
import com.studenteval.module.score.dto.ScoreSubjectRecordListItemResponse;
import com.studenteval.module.score.dto.ScoreSubjectRequest;
import com.studenteval.module.score.dto.UpsertScoreSubjectRecordRequest;
import com.studenteval.module.score.entity.ScoreAcademicYear;
import com.studenteval.module.score.entity.ScoreSubject;
import com.studenteval.module.score.entity.ScoreSubjectRecord;
import com.studenteval.module.score.repository.ScoreAcademicYearRepository;
import com.studenteval.module.score.repository.ScoreSubjectRecordRepository;
import com.studenteval.module.score.repository.ScoreSubjectRepository;
import com.studenteval.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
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
public class ScoreBaseService {

    private final ScoreAcademicYearRepository academicYearRepository;
    private final ScoreSubjectRepository subjectRepository;
    private final ScoreSubjectRecordRepository subjectRecordRepository;
    private final OrgStudentRepository studentRepository;
    private final OrgClassRepository classRepository;

    public ScoreBaseService(
            ScoreAcademicYearRepository academicYearRepository,
            ScoreSubjectRepository subjectRepository,
            ScoreSubjectRecordRepository subjectRecordRepository,
            OrgStudentRepository studentRepository,
            OrgClassRepository classRepository
    ) {
        this.academicYearRepository = academicYearRepository;
        this.subjectRepository = subjectRepository;
        this.subjectRecordRepository = subjectRecordRepository;
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
    }

    // =========================================================================
    // Academic Years
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<ScoreAcademicYearListItemResponse> listAcademicYears(int page, int size) {
        PageRequest pageable = toPageable(page, size);
        return PageResponse.from(academicYearRepository.findByDeletedAtIsNull(pageable).map(this::toYearDto));
    }

    @Transactional
    public ScoreAcademicYearListItemResponse createAcademicYear(ScoreAcademicYearRequest request) {
        String name = request.name().trim();
        if (academicYearRepository.existsByNameAndDeletedAtIsNull(name)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "学年已存在: " + name);
        }
        boolean isCurrent = Boolean.TRUE.equals(request.isCurrent());
        if (isCurrent) {
            clearCurrentAcademicYears();
        }
        ScoreAcademicYear year = new ScoreAcademicYear();
        year.setName(name);
        year.setStatus(normalizeStatus(request.status()));
        year.setIsCurrent(isCurrent);
        return toYearDto(academicYearRepository.save(year));
    }

    @Transactional
    public ScoreAcademicYearListItemResponse updateAcademicYear(Long id, ScoreAcademicYearRequest request) {
        ScoreAcademicYear year = academicYearRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学年不存在"));
        String name = request.name().trim();
        if (academicYearRepository.existsByNameAndIdNotAndDeletedAtIsNull(name, id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "学年已存在: " + name);
        }
        if (Boolean.TRUE.equals(request.isCurrent())) {
            clearCurrentAcademicYears();
            year.setIsCurrent(Boolean.TRUE);
        } else if (request.isCurrent() != null) {
            year.setIsCurrent(Boolean.FALSE);
        }
        year.setName(name);
        year.setStatus(normalizeStatus(request.status()));
        return toYearDto(academicYearRepository.save(year));
    }

    @Transactional
    public ScoreAcademicYearListItemResponse setCurrentAcademicYear(Long id) {
        ScoreAcademicYear year = academicYearRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学年不存在"));
        clearCurrentAcademicYears();
        year.setIsCurrent(Boolean.TRUE);
        return toYearDto(academicYearRepository.save(year));
    }

    @Transactional
    public void deleteAcademicYear(Long id) {
        ScoreAcademicYear year = academicYearRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学年不存在"));
        if (Boolean.TRUE.equals(year.getIsCurrent())) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "当前启用学年禁止直接删除");
        }
        year.markDeleted();
        academicYearRepository.save(year);
    }

    // =========================================================================
    // Subjects
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<ScoreSubjectListItemResponse> listSubjects(String keyword, int page, int size) {
        PageRequest pageable = toPageable(page, size);
        Page<ScoreSubject> result = (keyword == null || keyword.isBlank())
                ? subjectRepository.findByDeletedAtIsNull(pageable)
                : subjectRepository.findBySubjectNameContainingIgnoreCaseAndDeletedAtIsNull(keyword.trim(), pageable);
        return PageResponse.from(result.map(this::toSubjectDto));
    }

    @Transactional
    public ScoreSubjectListItemResponse createSubject(ScoreSubjectRequest request) {
        String name = request.subjectName().trim();
        if (subjectRepository.existsBySubjectNameAndDeletedAtIsNull(name)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "科目已存在: " + name);
        }
        ScoreSubject subject = new ScoreSubject();
        subject.setSubjectName(name);
        subject.setCategory(normalizeCategory(request.category()));
        return toSubjectDto(subjectRepository.save(subject));
    }

    @Transactional
    public ScoreSubjectListItemResponse updateSubject(Long id, ScoreSubjectRequest request) {
        ScoreSubject subject = subjectRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "科目不存在"));
        String name = request.subjectName().trim();
        if (subjectRepository.existsBySubjectNameAndIdNotAndDeletedAtIsNull(name, id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "科目已存在: " + name);
        }
        subject.setSubjectName(name);
        subject.setCategory(normalizeCategory(request.category()));
        return toSubjectDto(subjectRepository.save(subject));
    }

    @Transactional
    public void deleteSubject(Long id) {
        ScoreSubject subject = subjectRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "科目不存在"));
        if (subjectRecordRepository.existsBySubjectIdAndDeletedAtIsNull(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该科目已有关联成绩记录，禁止删除");
        }
        subject.markDeleted();
        subjectRepository.save(subject);
    }

    // =========================================================================
    // Subject Records (4-role row-level scope)
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<ScoreSubjectRecordListItemResponse> listSubjectRecords(
            AuthenticatedUser currentUser,
            Long studentId,
            Long subjectId,
            String semester,
            int page,
            int size
    ) {
        PageRequest pageable = toPageable(page, size);
        String safeSemester = (semester == null || semester.isBlank()) ? null : semester.trim();

        Page<ScoreSubjectRecord> recordPage;
        if (currentUser.isAdmin()) {
            recordPage = subjectRecordRepository.searchAll(studentId, subjectId, safeSemester, pageable);
        } else if (currentUser.isTeacher()) {
            List<Long> managedClassIds = classRepository.findByTeacherIdAndDeletedAtIsNull(currentUser.userId())
                    .stream().map(OrgClass::getId).toList();
            List<Long> safeClassIds = managedClassIds.isEmpty() ? List.of(-1L) : managedClassIds;
            List<Long> allowedStudentIds = studentRepository.findIdsByTeacherScope(currentUser.userId(), safeClassIds);
            if (allowedStudentIds.isEmpty()) {
                recordPage = new PageImpl<>(List.of(), pageable, 0);
            } else if (studentId != null && !allowedStudentIds.contains(studentId)) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权查看非所辖学生的成绩");
            } else {
                recordPage = subjectRecordRepository.searchInStudents(
                        allowedStudentIds, studentId, subjectId, safeSemester, pageable
                );
            }
        } else if (currentUser.isCommittee()) {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId()).orElse(null);
            if (self == null) {
                recordPage = new PageImpl<>(List.of(), pageable, 0);
            } else {
                List<Long> classStudentIds = studentRepository.findByClassIdAndDeletedAtIsNull(self.getClassId())
                        .stream().map(OrgStudent::getId).toList();
                if (studentId != null && !classStudentIds.contains(studentId)) {
                    throw new BusinessException(403, HttpStatus.FORBIDDEN, "班委无权查看其他班级学生成绩");
                }
                recordPage = classStudentIds.isEmpty()
                        ? new PageImpl<>(List.of(), pageable, 0)
                        : subjectRecordRepository.searchInStudents(classStudentIds, studentId, subjectId, safeSemester, pageable);
            }
        } else {
            Long selfStudentId = currentUser.studentId();
            if (selfStudentId == null) {
                selfStudentId = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId())
                        .map(OrgStudent::getId)
                        .orElse(-1L);
            }
            if (studentId != null && !Objects.equals(studentId, selfStudentId)) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "学生仅可查看本人成绩");
            }
            recordPage = subjectRecordRepository.searchAll(selfStudentId, subjectId, safeSemester, pageable);
        }

        return PageResponse.from(mapSubjectRecords(recordPage));
    }

    @Transactional
    public ScoreSubjectRecordListItemResponse upsertSubjectRecord(
            AuthenticatedUser currentUser,
            UpsertScoreSubjectRecordRequest request
    ) {
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(request.studentId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "学生档案不存在"));
        assertCanManageStudentScore(currentUser, student);

        ScoreSubject subject = subjectRepository.findByIdAndDeletedAtIsNull(request.subjectId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "科目不存在"));
        String semester = request.semester().trim();

        ScoreSubjectRecord record = subjectRecordRepository
                .findByStudentIdAndSubjectIdAndSemester(student.getId(), subject.getId(), semester)
                .orElseGet(() -> {
                    ScoreSubjectRecord created = new ScoreSubjectRecord();
                    created.setStudentId(student.getId());
                    created.setSubjectId(subject.getId());
                    created.setSemester(semester);
                    return created;
                });

        record.setDeletedAt(null);
        record.setScore(request.score());
        ScoreSubjectRecord saved = subjectRecordRepository.save(record);

        String className = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                .map(OrgClass::getName)
                .orElse("");
        return new ScoreSubjectRecordListItemResponse(
                saved.getId(),
                student.getId(),
                student.getStudentNo(),
                student.getName(),
                student.getClassId(),
                className,
                subject.getId(),
                subject.getSubjectName(),
                saved.getSemester(),
                saved.getScore(),
                saved.getUpdatedAt()
        );
    }

    @Transactional
    public void deleteSubjectRecord(AuthenticatedUser currentUser, Long recordId) {
        ScoreSubjectRecord record = subjectRecordRepository.findByIdAndDeletedAtIsNull(recordId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "成绩记录不存在"));
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(record.getStudentId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "关联学生档案不存在"));
        assertCanManageStudentScore(currentUser, student);

        record.markDeleted();
        subjectRecordRepository.save(record);
    }

    public void assertCanManageStudentScore(AuthenticatedUser currentUser, OrgStudent student) {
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
        throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权录入或修改非所辖学生的成绩");
    }

    private Page<ScoreSubjectRecordListItemResponse> mapSubjectRecords(Page<ScoreSubjectRecord> page) {
        List<ScoreSubjectRecord> content = page.getContent();
        Set<Long> studentIds = content.stream().map(ScoreSubjectRecord::getStudentId).collect(Collectors.toSet());
        Set<Long> subjectIds = content.stream().map(ScoreSubjectRecord::getSubjectId).collect(Collectors.toSet());

        Map<Long, OrgStudent> studentMap = studentIds.isEmpty() ? Map.of() :
                studentRepository.findByIdInAndDeletedAtIsNull(studentIds).stream()
                        .collect(Collectors.toMap(OrgStudent::getId, s -> s));
        Set<Long> classIds = studentMap.values().stream().map(OrgStudent::getClassId).collect(Collectors.toSet());
        Map<Long, String> classNames = classIds.isEmpty() ? Map.of() :
                classRepository.findByIdInAndDeletedAtIsNull(classIds).stream()
                        .collect(Collectors.toMap(OrgClass::getId, OrgClass::getName));
        Map<Long, String> subjectNames = subjectIds.isEmpty() ? Map.of() :
                subjectRepository.findByIdInAndDeletedAtIsNull(subjectIds).stream()
                        .collect(Collectors.toMap(ScoreSubject::getId, ScoreSubject::getSubjectName));

        return page.map(r -> {
            OrgStudent s = studentMap.get(r.getStudentId());
            return new ScoreSubjectRecordListItemResponse(
                    r.getId(),
                    r.getStudentId(),
                    s == null ? "" : s.getStudentNo(),
                    s == null ? "" : s.getName(),
                    s == null ? null : s.getClassId(),
                    s == null ? "" : classNames.getOrDefault(s.getClassId(), ""),
                    r.getSubjectId(),
                    subjectNames.getOrDefault(r.getSubjectId(), ""),
                    r.getSemester(),
                    r.getScore(),
                    r.getUpdatedAt()
            );
        });
    }

    private void clearCurrentAcademicYears() {
        List<ScoreAcademicYear> currentYears = academicYearRepository.findByIsCurrentTrueAndDeletedAtIsNull();
        for (ScoreAcademicYear y : currentYears) {
            y.setIsCurrent(Boolean.FALSE);
        }
        if (!currentYears.isEmpty()) {
            academicYearRepository.saveAll(currentYears);
        }
    }

    private ScoreAcademicYearListItemResponse toYearDto(ScoreAcademicYear y) {
        return new ScoreAcademicYearListItemResponse(
                y.getId(), y.getName(), y.getStatus(), Boolean.TRUE.equals(y.getIsCurrent()), y.getCreatedAt()
        );
    }

    private ScoreSubjectListItemResponse toSubjectDto(ScoreSubject s) {
        return new ScoreSubjectListItemResponse(s.getId(), s.getSubjectName(), s.getCategory(), s.getCreatedAt());
    }

    private String normalizeStatus(String status) {
        return (status == null || status.isBlank()) ? "ACTIVE" : status.trim().toUpperCase();
    }

    private String normalizeCategory(String category) {
        return (category == null || category.isBlank()) ? "REQUIRED" : category.trim().toUpperCase();
    }

    private PageRequest toPageable(int page, int size) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));
    }
}
