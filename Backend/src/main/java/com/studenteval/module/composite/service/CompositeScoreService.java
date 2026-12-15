package com.studenteval.module.composite.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.composite.dto.CompositeRefreshLogResponse;
import com.studenteval.module.composite.dto.CompositeSnapshotListItemResponse;
import com.studenteval.module.composite.dto.CompositeWeightResponse;
import com.studenteval.module.composite.dto.RefreshCompositeSnapshotRequest;
import com.studenteval.module.composite.dto.RefreshCompositeSnapshotResponse;
import com.studenteval.module.composite.dto.UpsertCompositePhysicalRuleRequest;
import com.studenteval.module.composite.dto.UpsertCompositeWeightRequest;
import com.studenteval.module.composite.entity.CompositePhysicalRule;
import com.studenteval.module.composite.entity.CompositeRefreshLog;
import com.studenteval.module.composite.entity.CompositeSnapshot;
import com.studenteval.module.composite.entity.CompositeWeight;
import com.studenteval.module.composite.repository.CompositePhysicalRuleRepository;
import com.studenteval.module.composite.repository.CompositeRefreshLogRepository;
import com.studenteval.module.composite.repository.CompositeSnapshotRepository;
import com.studenteval.module.composite.repository.CompositeWeightRepository;
import com.studenteval.module.extra.entity.ExtraApplication;
import com.studenteval.module.extra.repository.ExtraApplicationRepository;
import com.studenteval.module.org.entity.OrgClass;
import com.studenteval.module.org.entity.OrgStudent;
import com.studenteval.module.org.repository.OrgClassRepository;
import com.studenteval.module.org.repository.OrgStudentRepository;
import com.studenteval.module.score.entity.ScoreSubjectRecord;
import com.studenteval.module.score.repository.ScoreSubjectRecordRepository;
import com.studenteval.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CompositeScoreService {

    private static final BigDecimal DEFAULT_MORAL_BASE = new BigDecimal("80.00");
    private static final BigDecimal FULL_PHYSICAL_SCORE = new BigDecimal("100.00");

    private final CompositeWeightRepository weightRepository;
    private final CompositePhysicalRuleRepository physicalRuleRepository;
    private final CompositeSnapshotRepository snapshotRepository;
    private final CompositeRefreshLogRepository refreshLogRepository;
    private final OrgStudentRepository studentRepository;
    private final OrgClassRepository classRepository;
    private final ScoreSubjectRecordRepository subjectRecordRepository;
    private final ExtraApplicationRepository extraApplicationRepository;
    private final ObjectMapper objectMapper;

    public CompositeScoreService(
            CompositeWeightRepository weightRepository,
            CompositePhysicalRuleRepository physicalRuleRepository,
            CompositeSnapshotRepository snapshotRepository,
            CompositeRefreshLogRepository refreshLogRepository,
            OrgStudentRepository studentRepository,
            OrgClassRepository classRepository,
            ScoreSubjectRecordRepository subjectRecordRepository,
            ExtraApplicationRepository extraApplicationRepository,
            ObjectMapper objectMapper
    ) {
        this.weightRepository = weightRepository;
        this.physicalRuleRepository = physicalRuleRepository;
        this.snapshotRepository = snapshotRepository;
        this.refreshLogRepository = refreshLogRepository;
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.subjectRecordRepository = subjectRecordRepository;
        this.extraApplicationRepository = extraApplicationRepository;
        this.objectMapper = objectMapper;
    }

    // =========================================================================
    // Weights & Rules (isolated by educationLevel)
    // =========================================================================

    @Transactional(readOnly = true)
    public List<CompositeWeightResponse> listWeights() {
        return weightRepository.findByDeletedAtIsNullOrderByIdAsc().stream()
                .map(this::toWeightDto)
                .toList();
    }

    @Transactional
    public CompositeWeightResponse upsertWeight(UpsertCompositeWeightRequest request) {
        BigDecimal sum = request.moralBaseWeight()
                .add(request.moralExtraWeight())
                .add(request.intellectualBaseWeight())
                .add(request.intellectualExtraWeight())
                .add(request.physicalBaseWeight())
                .add(request.physicalExtraWeight());
        if (sum.subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("0.001")) > 0) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "六项权重之和必须等于 1.0000，当前之和: " + sum);
        }

        CompositeWeight entity = weightRepository.findByEducationLevelAndDeletedAtIsNull(request.educationLevel())
                .orElseGet(() -> {
                    CompositeWeight w = new CompositeWeight();
                    w.setEducationLevel(request.educationLevel());
                    return w;
                });
        entity.setMoralBaseWeight(request.moralBaseWeight());
        entity.setMoralExtraWeight(request.moralExtraWeight());
        entity.setIntellectualBaseWeight(request.intellectualBaseWeight());
        entity.setIntellectualExtraWeight(request.intellectualExtraWeight());
        entity.setPhysicalBaseWeight(request.physicalBaseWeight());
        entity.setPhysicalExtraWeight(request.physicalExtraWeight());
        return toWeightDto(weightRepository.save(entity));
    }

    @Transactional
    public CompositePhysicalRule upsertPhysicalRule(
            AuthenticatedUser currentUser,
            UpsertCompositePhysicalRuleRequest request
    ) {
        String year = request.academicYear().trim();
        String className = request.className().trim();
        CompositePhysicalRule rule = physicalRuleRepository
                .findByAcademicYearAndClassNameAndDeletedAtIsNull(year, className)
                .orElseGet(() -> {
                    CompositePhysicalRule created = new CompositePhysicalRule();
                    created.setAcademicYear(year);
                    created.setClassName(className);
                    return created;
                });
        rule.setFullScoreEnabled(request.fullScoreEnabled());
        rule.setUpdatedByUserId(currentUser.userId());
        return physicalRuleRepository.save(rule);
    }

    // =========================================================================
    // Write-Refresh Snapshots (isolated by educationLevel, logged atomically)
    // =========================================================================

    @Transactional
    public RefreshCompositeSnapshotResponse refreshSnapshots(
            AuthenticatedUser currentUser,
            RefreshCompositeSnapshotRequest request
    ) {
        String academicYear = request.academicYear().trim();
        EducationLevel level = request.educationLevel();
        String scopeType = level.name();

        List<OrgStudent> targetStudents = resolveTargetStudents(currentUser, level, request.classId());
        CompositeWeight weight = resolveWeightForLevel(level);

        List<Long> studentIds = targetStudents.stream().map(OrgStudent::getId).toList();
        Set<Long> classIds = targetStudents.stream().map(OrgStudent::getClassId).collect(Collectors.toSet());

        Map<Long, OrgClass> classMap = classIds.isEmpty() ? Map.of() :
                classRepository.findByIdInAndDeletedAtIsNull(classIds).stream()
                        .collect(Collectors.toMap(OrgClass::getId, c -> c));

        Map<String, Boolean> physicalFullRules = physicalRuleRepository
                .findByAcademicYearAndDeletedAtIsNull(academicYear).stream()
                .collect(Collectors.toMap(
                        CompositePhysicalRule::getClassName,
                        r -> Boolean.TRUE.equals(r.getFullScoreEnabled()),
                        (a, b) -> b
                ));

        // 1. Batch load subject scores for the academic year
        Map<Long, List<ScoreSubjectRecord>> scoreMap = studentIds.isEmpty() ? Map.of() :
                subjectRecordRepository.findByStudentIdInAndSemesterStartingWithAndDeletedAtIsNull(studentIds, academicYear)
                        .stream()
                        .collect(Collectors.groupingBy(ScoreSubjectRecord::getStudentId));

        // 2. Batch load ONLY final-approved, non-withdrawn extra applications
        Map<Long, List<ExtraApplication>> approvedExtraMap = studentIds.isEmpty() ? Map.of() :
                extraApplicationRepository
                        .findByStudentIdInAndAcademicYearAndStatusAndWithdrawalStatusAndDeletedAtIsNull(
                                studentIds, academicYear, "APPROVED", "NONE"
                        )
                        .stream()
                        .collect(Collectors.groupingBy(ExtraApplication::getStudentId));

        // 3. Load existing snapshots to upsert
        Map<Long, CompositeSnapshot> existingMap = studentIds.isEmpty() ? Map.of() :
                snapshotRepository.findByAcademicYearAndScopeTypeAndStudentIdInAndDeletedAtIsNull(
                                academicYear, scopeType, studentIds
                        ).stream()
                        .collect(Collectors.toMap(CompositeSnapshot::getStudentId, s -> s, (a, b) -> a));

        List<CompositeSnapshot> snapshotsToSave = new ArrayList<>();
        for (OrgStudent student : targetStudents) {
            OrgClass orgClass = classMap.get(student.getClassId());
            String className = orgClass == null ? "" : orgClass.getName();

            BigDecimal moralBase = DEFAULT_MORAL_BASE;
            BigDecimal intellectualBase = computeAverageScore(scoreMap.getOrDefault(student.getId(), List.of()));
            BigDecimal physicalBase = (level == EducationLevel.UNDERGRAD && Boolean.TRUE.equals(physicalFullRules.get(className)))
                    ? FULL_PHYSICAL_SCORE
                    : BigDecimal.ZERO;

            List<ExtraApplication> extras = approvedExtraMap.getOrDefault(student.getId(), List.of());
            BigDecimal moralExtra = sumByType(extras, "MORAL");
            BigDecimal intellectualExtra = sumByType(extras, "INTELLECTUAL");
            BigDecimal physicalExtra = sumByType(extras, "PHYSICAL");
            BigDecimal researchExtra = sumByType(extras, "RESEARCH");

            BigDecimal wMoralBase = moralBase.multiply(weight.getMoralBaseWeight()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal wMoralExtra = moralExtra.multiply(weight.getMoralExtraWeight()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal wIntelBase = intellectualBase.multiply(weight.getIntellectualBaseWeight()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal wIntelExtra = intellectualExtra.multiply(weight.getIntellectualExtraWeight()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal wPhysBase = physicalBase.multiply(weight.getPhysicalBaseWeight()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal wPhysExtra = physicalExtra.multiply(weight.getPhysicalExtraWeight()).setScale(4, RoundingMode.HALF_UP);

            BigDecimal totalScore = wMoralBase.add(wMoralExtra)
                    .add(wIntelBase).add(wIntelExtra)
                    .add(wPhysBase).add(wPhysExtra)
                    .add(researchExtra)
                    .setScale(4, RoundingMode.HALF_UP);

            CompositeSnapshot snap = existingMap.getOrDefault(student.getId(), new CompositeSnapshot());
            snap.setAcademicYear(academicYear);
            snap.setScopeType(scopeType);
            snap.setScopeOwnerId(currentUser.userId());
            snap.setClassName(className);
            snap.setStudentId(student.getId());
            snap.setMajorId(orgClass == null ? null : orgClass.getMajorId());
            snap.setGrade(orgClass == null ? null : orgClass.getGrade());
            snap.setMoralBaseScore(moralBase);
            snap.setMoralExtraScore(moralExtra);
            snap.setIntellectualBaseScore(intellectualBase);
            snap.setIntellectualExtraScore(intellectualExtra);
            snap.setPhysicalBaseScore(physicalBase);
            snap.setPhysicalExtraScore(physicalExtra);
            snap.setWeightedMoralBaseScore(wMoralBase);
            snap.setWeightedMoralExtraScore(wMoralExtra);
            snap.setWeightedIntellectualBaseScore(wIntelBase);
            snap.setWeightedIntellectualExtraScore(wIntelExtra);
            snap.setWeightedPhysicalBaseScore(wPhysBase);
            snap.setWeightedPhysicalExtraScore(wPhysExtra);
            snap.setTotalScore(totalScore);
            snap.setDimensionScoresJson(buildDimensionJson(level, moralExtra, intellectualExtra, physicalExtra, researchExtra));
            snap.setUpdatedByUserId(currentUser.userId());
            snapshotsToSave.add(snap);
        }

        // Compute rank within the education-level isolated set
        snapshotsToSave.sort(Comparator.comparing(CompositeSnapshot::getTotalScore).reversed()
                .thenComparing(CompositeSnapshot::getStudentId));
        BigDecimal prevScore = null;
        int currentRank = 0;
        for (int i = 0; i < snapshotsToSave.size(); i++) {
            CompositeSnapshot s = snapshotsToSave.get(i);
            if (prevScore == null || s.getTotalScore().compareTo(prevScore) != 0) {
                currentRank = i + 1;
                prevScore = s.getTotalScore();
            }
            s.setRankNo(currentRank);
        }

        if (!snapshotsToSave.isEmpty()) {
            snapshotRepository.saveAll(snapshotsToSave);
        }

        // Mandatory audit log in the same transaction
        CompositeRefreshLog log = new CompositeRefreshLog();
        log.setAcademicYear(academicYear);
        log.setScopeType(scopeType);
        log.setScopeOwnerId(currentUser.userId());
        log.setUpdatedByUserId(currentUser.userId());
        log.setUpdatedByName(
                currentUser.nickname() != null && !currentUser.nickname().isBlank()
                        ? currentUser.nickname()
                        : currentUser.username()
        );
        log.setUpdatedByRole(currentUser.role().name());
        log.setRefreshCount(snapshotsToSave.size());
        CompositeRefreshLog savedLog = refreshLogRepository.save(log);

        return new RefreshCompositeSnapshotResponse(
                savedLog.getId(), academicYear, level, snapshotsToSave.size(), LocalDateTime.now()
        );
    }

    // =========================================================================
    // Read-Only Snapshots & Refresh Logs (never recomputes on read)
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<CompositeSnapshotListItemResponse> listSnapshots(
            AuthenticatedUser currentUser,
            String academicYear,
            EducationLevel educationLevel,
            String className,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        String safeYear = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
        String safeScope = educationLevel == null ? null : educationLevel.name();
        String safeClass = (className == null || className.isBlank()) ? null : className.trim();

        Page<CompositeSnapshot> result;
        if (currentUser.isAdmin()) {
            result = snapshotRepository.searchAll(safeYear, safeScope, safeClass, pageable);
        } else if (currentUser.isTeacher()) {
            List<Long> managedClassIds = classRepository.findByTeacherIdAndDeletedAtIsNull(currentUser.userId())
                    .stream().map(OrgClass::getId).toList();
            List<Long> safeClassIds = managedClassIds.isEmpty() ? List.of(-1L) : managedClassIds;
            List<Long> studentIds = studentRepository.findIdsByTeacherScope(currentUser.userId(), safeClassIds);
            result = studentIds.isEmpty()
                    ? new PageImpl<>(List.of(), pageable, 0)
                    : snapshotRepository.searchInStudents(studentIds, safeYear, safeScope, safeClass, pageable);
        } else if (currentUser.isCommittee()) {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId()).orElse(null);
            if (self == null) {
                result = new PageImpl<>(List.of(), pageable, 0);
            } else {
                List<Long> classStudentIds = studentRepository.findByClassIdAndDeletedAtIsNull(self.getClassId())
                        .stream().map(OrgStudent::getId).toList();
                result = classStudentIds.isEmpty()
                        ? new PageImpl<>(List.of(), pageable, 0)
                        : snapshotRepository.searchInStudents(classStudentIds, safeYear, safeScope, safeClass, pageable);
            }
        } else {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId()).orElse(null);
            result = self == null
                    ? new PageImpl<>(List.of(), pageable, 0)
                    : snapshotRepository.searchInStudents(List.of(self.getId()), safeYear, safeScope, safeClass, pageable);
        }

        return PageResponse.from(mapSnapshots(result));
    }

    @Transactional(readOnly = true)
    public PageResponse<CompositeRefreshLogResponse> listRefreshLogs(int page, int size) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.from(refreshLogRepository.findByDeletedAtIsNull(pageable).map(l ->
                new CompositeRefreshLogResponse(
                        l.getId(), l.getAcademicYear(), l.getScopeType(), l.getScopeOwnerId(),
                        l.getUpdatedByUserId(), l.getUpdatedByName(), l.getUpdatedByRole(),
                        l.getRefreshCount(), l.getCreatedAt()
                )
        ));
    }

    private List<OrgStudent> resolveTargetStudents(AuthenticatedUser currentUser, EducationLevel level, Long classId) {
        if (currentUser.isAdmin()) {
            return classId == null
                    ? studentRepository.findByEducationLevelAndDeletedAtIsNull(level)
                    : studentRepository.findByEducationLevelAndClassIdAndDeletedAtIsNull(level, classId);
        }
        if (currentUser.isTeacher()) {
            if (classId != null) {
                OrgClass orgClass = classRepository.findByIdAndDeletedAtIsNull(classId)
                        .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "班级不存在"));
                if (!Objects.equals(orgClass.getTeacherId(), currentUser.userId())) {
                    throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权重算非所辖班级的综测快照");
                }
                return studentRepository.findByEducationLevelAndClassIdAndDeletedAtIsNull(level, classId);
            }
            List<Long> managedClassIds = classRepository.findByTeacherIdAndDeletedAtIsNull(currentUser.userId())
                    .stream().map(OrgClass::getId).toList();
            List<Long> safeClassIds = managedClassIds.isEmpty() ? List.of(-1L) : managedClassIds;
            List<Long> studentIds = studentRepository.findIdsByTeacherScope(currentUser.userId(), safeClassIds);
            return studentIds.isEmpty() ? List.of() :
                    studentRepository.findByIdInAndDeletedAtIsNull(studentIds).stream()
                            .filter(s -> s.getEducationLevel() == level)
                            .toList();
        }
        throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权触发综测快照重算");
    }

    private CompositeWeight resolveWeightForLevel(EducationLevel level) {
        return weightRepository.findByEducationLevelAndDeletedAtIsNull(level)
                .orElseGet(() -> {
                    CompositeWeight w = new CompositeWeight();
                    w.setEducationLevel(level);
                    if (level != EducationLevel.UNDERGRAD) {
                        w.setMoralBaseWeight(new BigDecimal("0.1500"));
                        w.setMoralExtraWeight(new BigDecimal("0.0500"));
                        w.setIntellectualBaseWeight(new BigDecimal("0.6000"));
                        w.setIntellectualExtraWeight(new BigDecimal("0.2000"));
                        w.setPhysicalBaseWeight(BigDecimal.ZERO);
                        w.setPhysicalExtraWeight(BigDecimal.ZERO);
                    }
                    return w;
                });
    }

    private BigDecimal computeAverageScore(List<ScoreSubjectRecord> records) {
        if (records.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = records.stream()
                .map(ScoreSubjectRecord::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(records.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal sumByType(List<ExtraApplication> apps, String scoreType) {
        return apps.stream()
                .filter(a -> scoreType.equalsIgnoreCase(a.getScoreType()))
                .map(ExtraApplication::getExpectedScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private String buildDimensionJson(
            EducationLevel level,
            BigDecimal moralExtra,
            BigDecimal intellectualExtra,
            BigDecimal physicalExtra,
            BigDecimal researchExtra
    ) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("educationLevel", level.name());
            map.put("moralExtra", moralExtra);
            map.put("intellectualExtra", intellectualExtra);
            map.put("physicalExtra", physicalExtra);
            map.put("researchExtra", researchExtra);
            return objectMapper.writeValueAsString(map);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private Page<CompositeSnapshotListItemResponse> mapSnapshots(Page<CompositeSnapshot> page) {
        Set<Long> studentIds = page.getContent().stream().map(CompositeSnapshot::getStudentId).collect(Collectors.toSet());
        Map<Long, OrgStudent> studentMap = studentIds.isEmpty() ? Map.of() :
                studentRepository.findByIdInAndDeletedAtIsNull(studentIds).stream()
                        .collect(Collectors.toMap(OrgStudent::getId, s -> s));

        return page.map(s -> {
            OrgStudent stu = studentMap.get(s.getStudentId());
            return new CompositeSnapshotListItemResponse(
                    s.getId(),
                    s.getAcademicYear(),
                    s.getScopeType(),
                    s.getClassName(),
                    s.getStudentId(),
                    stu == null ? "" : stu.getStudentNo(),
                    stu == null ? "" : stu.getName(),
                    s.getGrade(),
                    s.getRankNo(),
                    s.getMoralBaseScore(),
                    s.getMoralExtraScore(),
                    s.getIntellectualBaseScore(),
                    s.getIntellectualExtraScore(),
                    s.getPhysicalBaseScore(),
                    s.getPhysicalExtraScore(),
                    s.getTotalScore(),
                    s.getDimensionScoresJson(),
                    s.getUpdatedAt()
            );
        });
    }

    private CompositeWeightResponse toWeightDto(CompositeWeight w) {
        return new CompositeWeightResponse(
                w.getId(),
                w.getEducationLevel(),
                w.getMoralBaseWeight(),
                w.getMoralExtraWeight(),
                w.getIntellectualBaseWeight(),
                w.getIntellectualExtraWeight(),
                w.getPhysicalBaseWeight(),
                w.getPhysicalExtraWeight(),
                w.getUpdatedAt()
        );
    }
}
