package com.studenteval.module.extra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.extra.dto.CreateExtraApplicationRequest;
import com.studenteval.module.extra.dto.ExtraApplicationDetailResponse;
import com.studenteval.module.extra.dto.ExtraApplicationListItemResponse;
import com.studenteval.module.extra.dto.ReviewExtraApplicationRequest;
import com.studenteval.module.extra.entity.ExtraApplication;
import com.studenteval.module.extra.entity.ExtraApplicationEvent;
import com.studenteval.module.extra.entity.ExtraSubmissionPeriod;
import com.studenteval.module.extra.entity.ExtraSubmissionWindow;
import com.studenteval.module.extra.entity.ExtraTemplate;
import com.studenteval.module.extra.entity.ExtraTemplateAuthorRule;
import com.studenteval.module.extra.entity.ExtraTemplateItem;
import com.studenteval.module.extra.entity.ExtraTemplateLevelRule;
import com.studenteval.module.extra.repository.ExtraApplicationEventRepository;
import com.studenteval.module.extra.repository.ExtraApplicationRepository;
import com.studenteval.module.extra.repository.ExtraSubmissionPeriodRepository;
import com.studenteval.module.extra.repository.ExtraSubmissionWindowRepository;
import com.studenteval.module.extra.repository.ExtraTemplateAuthorRuleRepository;
import com.studenteval.module.extra.repository.ExtraTemplateItemRepository;
import com.studenteval.module.extra.repository.ExtraTemplateLevelRuleRepository;
import com.studenteval.module.extra.repository.ExtraTemplateRepository;
import com.studenteval.module.org.entity.OrgClass;
import com.studenteval.module.org.entity.OrgStudent;
import com.studenteval.module.org.repository.OrgClassRepository;
import com.studenteval.module.org.repository.OrgStudentRepository;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExtraApplicationService {

    private final ExtraApplicationRepository applicationRepository;
    private final ExtraApplicationEventRepository eventRepository;
    private final ExtraSubmissionPeriodRepository periodRepository;
    private final ExtraSubmissionWindowRepository windowRepository;
    private final ExtraTemplateRepository templateRepository;
    private final ExtraTemplateItemRepository itemRepository;
    private final ExtraTemplateLevelRuleRepository levelRuleRepository;
    private final ExtraTemplateAuthorRuleRepository authorRuleRepository;
    private final OrgStudentRepository studentRepository;
    private final OrgClassRepository classRepository;
    private final ObjectMapper objectMapper;

    public ExtraApplicationService(
            ExtraApplicationRepository applicationRepository,
            ExtraApplicationEventRepository eventRepository,
            ExtraSubmissionPeriodRepository periodRepository,
            ExtraSubmissionWindowRepository windowRepository,
            ExtraTemplateRepository templateRepository,
            ExtraTemplateItemRepository itemRepository,
            ExtraTemplateLevelRuleRepository levelRuleRepository,
            ExtraTemplateAuthorRuleRepository authorRuleRepository,
            OrgStudentRepository studentRepository,
            OrgClassRepository classRepository,
            ObjectMapper objectMapper
    ) {
        this.applicationRepository = applicationRepository;
        this.eventRepository = eventRepository;
        this.periodRepository = periodRepository;
        this.windowRepository = windowRepository;
        this.templateRepository = templateRepository;
        this.itemRepository = itemRepository;
        this.levelRuleRepository = levelRuleRepository;
        this.authorRuleRepository = authorRuleRepository;
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<ExtraApplicationListItemResponse> listApplications(
            AuthenticatedUser currentUser,
            String academicYear,
            String status,
            String scoreType,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));
        String safeYear = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
        String safeStatus = (status == null || status.isBlank()) ? null : status.trim().toUpperCase();
        String safeType = (scoreType == null || scoreType.isBlank()) ? null : scoreType.trim().toUpperCase();

        Page<ExtraApplication> appPage;
        if (currentUser.isAdmin()) {
            appPage = applicationRepository.searchAll(safeYear, safeStatus, safeType, pageable);
        } else if (currentUser.isTeacher()) {
            List<Long> managedClassIds = classRepository.findByTeacherIdAndDeletedAtIsNull(currentUser.userId())
                    .stream().map(OrgClass::getId).toList();
            List<Long> safeClassIds = managedClassIds.isEmpty() ? List.of(-1L) : managedClassIds;
            List<Long> studentIds = studentRepository.findIdsByTeacherScope(currentUser.userId(), safeClassIds);
            appPage = studentIds.isEmpty()
                    ? new PageImpl<>(List.of(), pageable, 0)
                    : applicationRepository.searchInStudents(studentIds, safeYear, safeStatus, safeType, pageable);
        } else if (currentUser.isCommittee()) {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId()).orElse(null);
            if (self == null) {
                appPage = new PageImpl<>(List.of(), pageable, 0);
            } else {
                List<Long> classStudentIds = studentRepository.findByClassIdAndDeletedAtIsNull(self.getClassId())
                        .stream().map(OrgStudent::getId).toList();
                appPage = classStudentIds.isEmpty()
                        ? new PageImpl<>(List.of(), pageable, 0)
                        : applicationRepository.searchInStudents(classStudentIds, safeYear, safeStatus, safeType, pageable);
            }
        } else {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId()).orElse(null);
            appPage = self == null
                    ? new PageImpl<>(List.of(), pageable, 0)
                    : applicationRepository.searchInStudents(List.of(self.getId()), safeYear, safeStatus, safeType, pageable);
        }

        return PageResponse.from(mapList(appPage));
    }

    @Transactional(readOnly = true)
    public ExtraApplicationDetailResponse getApplicationDetail(AuthenticatedUser currentUser, Long id) {
        ExtraApplication app = applicationRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分申报单不存在"));
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(app.getStudentId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "关联学生不存在"));
        assertCanView(currentUser, student);

        List<ExtraApplicationDetailResponse.EventNode> events = eventRepository
                .findByApplicationIdAndDeletedAtIsNullOrderByOccurredAtAscIdAsc(id).stream()
                .map(e -> new ExtraApplicationDetailResponse.EventNode(
                        e.getId(), e.getRevisionNo(), e.getEventType(), e.getFromStatus(),
                        e.getToStatus(), e.getReviewStage(), e.getOperatorId(), e.getOperatorName(),
                        e.getOperatorRole(), e.getComment(), e.getOccurredAt()
                ))
                .toList();

        ExtraApplicationListItemResponse summary = mapList(new PageImpl<>(List.of(app))).getContent().get(0);
        return new ExtraApplicationDetailResponse(
                summary, app.getDetailDesc(), app.getAwardTime(), app.getProofText(), app.getProofFilesJson(), events
        );
    }

    @Transactional
    public ExtraApplicationDetailResponse submitApplication(
            AuthenticatedUser currentUser,
            CreateExtraApplicationRequest request
    ) {
        OrgStudent student = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId())
                .orElseThrow(() -> new BusinessException(403, HttpStatus.FORBIDDEN, "当前账号未绑定学生学籍，无法申报"));
        OrgClass orgClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属班级不存在"));

        ExtraSubmissionWindow window = validateActiveWindow(request.submissionWindowId(), orgClass.getName());
        ExtraSubmissionPeriod period = periodRepository.findByIdAndDeletedAtIsNull(window.getPeriodId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "申报周期不存在"));
        if (period.getEducationLevel() != student.getEducationLevel()) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "申报周期与学生培养层次不匹配（本研隔离）");
        }

        ExtraTemplate template = templateRepository.findByIdAndDeletedAtIsNull(request.templateId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分模板不存在"));
        if (template.getEducationLevel() != student.getEducationLevel()) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "加分模板与学生培养层次不匹配（本研隔离）");
        }

        ExtraTemplateItem item = itemRepository.findByIdAndDeletedAtIsNull(request.itemId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "模板细项不存在"));
        if (!Objects.equals(item.getTemplateId(), template.getId())) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "所选细项不属于该加分模板");
        }

        ExtraTemplateLevelRule levelRule = levelRuleRepository.findByIdAndDeletedAtIsNull(request.levelRuleId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "级别规则不存在"));
        if (!Objects.equals(levelRule.getItemId(), item.getId())) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "所选级别规则不属于该细项");
        }

        ExtraTemplateAuthorRule authorRule = null;
        if (request.authorRuleId() != null) {
            authorRule = authorRuleRepository.findByIdAndDeletedAtIsNull(request.authorRuleId())
                    .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "作者顺位规则不存在"));
            if (!Objects.equals(authorRule.getItemId(), item.getId())) {
                throw new BusinessException(400, HttpStatus.BAD_REQUEST, "所选作者规则不属于该细项");
            }
        }

        String normalizedCode = normalizeAchievementCode(request.achievementCode());
        validateAchievementDeduplication(student.getId(), item, normalizedCode, null);

        ScoreCalcResult calc = calculateScore(item.getScoreDirection(), levelRule, authorRule);

        ExtraApplication app = new ExtraApplication();
        app.setStudentId(student.getId());
        app.setTeacherId(student.getTeacherId() != null ? student.getTeacherId() : window.getTeacherId());
        app.setAcademicYear(period.getAcademicYear());
        app.setSubmissionPeriodId(period.getId());
        app.setSubmissionWindowId(window.getId());
        app.setScoreType(template.getScoreType());
        app.setTemplateId(template.getId());
        app.setItemId(item.getId());
        app.setLevelRuleId(levelRule.getId());
        app.setAuthorRuleId(authorRule == null ? null : authorRule.getId());
        app.setScoreDirection(item.getScoreDirection());
        app.setBaseScore(calc.baseScore());
        app.setAuthorRatio(calc.authorRatio());
        app.setExpectedScore(calc.expectedScore());
        app.setCertName(request.certName().trim());
        app.setAchievementCode(normalizedCode);
        app.setDetailDesc(request.detailDesc());
        app.setAwardTime(request.awardTime());
        app.setProofText(request.proofText());
        app.setProofFilesJson(request.proofFilesJson());
        app.setSubmissionType("STUDENT");
        app.setStatus("SUBMITTED");
        app.setReviewStage("COMMITTEE");
        app.setCommitteeStatus("PENDING");
        app.setTeacherStatus("PENDING");
        app.setWithdrawalStatus("NONE");
        app.setCurrentRevisionNo(1);

        ExtraApplication saved = applicationRepository.save(app);
        appendEvent(saved, "SUBMIT", null, "SUBMITTED", "COMMITTEE", currentUser, "学生提交申报");
        return getApplicationDetail(currentUser, saved.getId());
    }

    @Transactional
    public ExtraApplicationDetailResponse resubmitApplication(
            AuthenticatedUser currentUser,
            Long id,
            CreateExtraApplicationRequest request
    ) {
        ExtraApplication app = applicationRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分申报单不存在"));
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(app.getStudentId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "关联学生不存在"));
        if (!Objects.equals(student.getUserId(), currentUser.userId())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "仅允许申报人本人修改重提");
        }
        if (!"RETURNED".equals(app.getStatus())) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "仅已退回状态的申报单允许修改重提");
        }
        OrgClass orgClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属班级不存在"));
        validateActiveWindow(app.getSubmissionWindowId(), orgClass.getName());

        ExtraTemplateItem item = itemRepository.findByIdAndDeletedAtIsNull(request.itemId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "模板细项不存在"));
        ExtraTemplateLevelRule levelRule = levelRuleRepository.findByIdAndDeletedAtIsNull(request.levelRuleId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "级别规则不存在"));
        ExtraTemplateAuthorRule authorRule = request.authorRuleId() == null ? null :
                authorRuleRepository.findByIdAndDeletedAtIsNull(request.authorRuleId())
                        .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "作者顺位规则不存在"));

        String normalizedCode = normalizeAchievementCode(request.achievementCode());
        validateAchievementDeduplication(student.getId(), item, normalizedCode, app.getId());

        ScoreCalcResult calc = calculateScore(item.getScoreDirection(), levelRule, authorRule);
        String fromStatus = app.getStatus();

        app.setItemId(item.getId());
        app.setLevelRuleId(levelRule.getId());
        app.setAuthorRuleId(authorRule == null ? null : authorRule.getId());
        app.setBaseScore(calc.baseScore());
        app.setAuthorRatio(calc.authorRatio());
        app.setExpectedScore(calc.expectedScore());
        app.setCertName(request.certName().trim());
        app.setAchievementCode(normalizedCode);
        app.setDetailDesc(request.detailDesc());
        app.setAwardTime(request.awardTime());
        app.setProofText(request.proofText());
        app.setProofFilesJson(request.proofFilesJson());
        app.setCurrentRevisionNo(app.getCurrentRevisionNo() + 1);
        app.setStatus("SUBMITTED");
        app.setReviewStage("COMMITTEE");
        app.setCommitteeStatus("PENDING");
        app.setTeacherStatus("PENDING");
        app.setReturnReason(null);

        ExtraApplication saved = applicationRepository.save(app);
        appendEvent(saved, "RESUBMIT", fromStatus, "SUBMITTED", "COMMITTEE", currentUser, "学生修改后重新提交");
        return getApplicationDetail(currentUser, saved.getId());
    }

    @Transactional
    public ExtraApplicationDetailResponse reviewApplication(
            AuthenticatedUser currentUser,
            Long id,
            ReviewExtraApplicationRequest request
    ) {
        ExtraApplication app = applicationRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分申报单不存在"));
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(app.getStudentId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "关联学生不存在"));

        String action = request.action().trim().toUpperCase();
        String comment = request.comment() == null ? "" : request.comment().trim();
        String fromStatus = app.getStatus();

        if (currentUser.isCommittee()) {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId())
                    .orElseThrow(() -> new BusinessException(403, HttpStatus.FORBIDDEN, "班委未绑定学生档案"));
            if (!Objects.equals(self.getClassId(), student.getClassId())) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "班委无权跨班审批其他班级学生申报");
            }
            if (!"SUBMITTED".equals(app.getStatus()) || !"COMMITTEE".equals(app.getReviewStage())) {
                throw new BusinessException(409, HttpStatus.CONFLICT, "当前申报单不在班委初审阶段（班委不得终审）");
            }
            if ("APPROVE".equals(action)) {
                app.setCommitteeStatus("APPROVED");
                app.setCommitteeReviewerId(currentUser.userId());
                app.setStatus("COMMITTEE_APPROVED");
                app.setReviewStage("TEACHER");
                app.setReturnReason(null);
                ExtraApplication saved = applicationRepository.save(app);
                appendEvent(saved, "COMMITTEE_APPROVE", fromStatus, "COMMITTEE_APPROVED", "TEACHER", currentUser, comment);
                return getApplicationDetail(currentUser, saved.getId());
            } else if ("RETURN".equals(action)) {
                app.setCommitteeStatus("RETURNED");
                app.setCommitteeReviewerId(currentUser.userId());
                app.setStatus("RETURNED");
                app.setReviewStage("STUDENT");
                app.setReturnReason(comment.isEmpty() ? "班委初审退回" : comment);
                ExtraApplication saved = applicationRepository.save(app);
                appendEvent(saved, "COMMITTEE_RETURN", fromStatus, "RETURNED", "STUDENT", currentUser, app.getReturnReason());
                return getApplicationDetail(currentUser, saved.getId());
            } else {
                throw new BusinessException(400, HttpStatus.BAD_REQUEST, "班委初审仅支持 APPROVE 或 RETURN");
            }
        }

        if (currentUser.isTeacher() || currentUser.isAdmin()) {
            if (currentUser.isTeacher()) {
                assertTeacherManagesStudent(currentUser, student);
            }
            if (!"SUBMITTED".equals(app.getStatus()) && !"COMMITTEE_APPROVED".equals(app.getStatus())) {
                throw new BusinessException(409, HttpStatus.CONFLICT, "当前状态不允许终审操作: " + app.getStatus());
            }
            if ("APPROVE".equals(action)) {
                app.setTeacherStatus("APPROVED");
                app.setTeacherReviewerId(currentUser.userId());
                app.setStatus("APPROVED");
                app.setReviewStage("DONE");
                app.setReturnReason(null);
                ExtraApplication saved = applicationRepository.save(app);
                appendEvent(saved, "TEACHER_APPROVE", fromStatus, "APPROVED", "DONE", currentUser, comment);
                return getApplicationDetail(currentUser, saved.getId());
            } else if ("RETURN".equals(action)) {
                app.setTeacherStatus("RETURNED");
                app.setTeacherReviewerId(currentUser.userId());
                app.setStatus("RETURNED");
                app.setReviewStage("STUDENT");
                app.setReturnReason(comment.isEmpty() ? "教师退回修改" : comment);
                ExtraApplication saved = applicationRepository.save(app);
                appendEvent(saved, "TEACHER_RETURN", fromStatus, "RETURNED", "STUDENT", currentUser, app.getReturnReason());
                return getApplicationDetail(currentUser, saved.getId());
            } else if ("REJECT".equals(action)) {
                app.setTeacherStatus("REJECTED");
                app.setTeacherReviewerId(currentUser.userId());
                app.setStatus("REJECTED");
                app.setReviewStage("DONE");
                app.setReturnReason(comment.isEmpty() ? "教师终审驳回" : comment);
                ExtraApplication saved = applicationRepository.save(app);
                appendEvent(saved, "TEACHER_REJECT", fromStatus, "REJECTED", "DONE", currentUser, app.getReturnReason());
                return getApplicationDetail(currentUser, saved.getId());
            } else {
                throw new BusinessException(400, HttpStatus.BAD_REQUEST, "终审仅支持 APPROVE / RETURN / REJECT");
            }
        }

        throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权执行审批操作");
    }

    @Transactional
    public ExtraApplicationDetailResponse withdrawApplication(AuthenticatedUser currentUser, Long id, String reason) {
        ExtraApplication app = applicationRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分申报单不存在"));
        OrgStudent student = studentRepository.findByIdAndDeletedAtIsNull(app.getStudentId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "关联学生不存在"));
        if (!Objects.equals(student.getUserId(), currentUser.userId())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "仅允许申报人本人撤回申报");
        }
        OrgClass orgClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "所属班级不存在"));
        validateActiveWindow(app.getSubmissionWindowId(), orgClass.getName());

        if ("WITHDRAWN".equals(app.getStatus())) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该申报单已撤回");
        }

        String fromStatus = app.getStatus();
        String comment = (reason == null || reason.isBlank()) ? "学生申请撤回" : reason.trim();
        if ("APPROVED".equals(app.getStatus())) {
            app.setWithdrawalStatus("REQUESTED");
            ExtraApplication saved = applicationRepository.save(app);
            appendEvent(saved, "WITHDRAW_REQUEST", fromStatus, fromStatus, "TEACHER", currentUser, comment);
            return getApplicationDetail(currentUser, saved.getId());
        } else {
            app.setStatus("WITHDRAWN");
            app.setWithdrawalStatus("WITHDRAWN");
            app.setReviewStage("DONE");
            ExtraApplication saved = applicationRepository.save(app);
            appendEvent(saved, "WITHDRAW", fromStatus, "WITHDRAWN", "DONE", currentUser, comment);
            return getApplicationDetail(currentUser, saved.getId());
        }
    }

    private ExtraSubmissionWindow validateActiveWindow(Long windowId, String studentClassName) {
        ExtraSubmissionWindow window = windowRepository.findByIdAndDeletedAtIsNull(windowId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "申报窗口不存在"));
        if (!Objects.equals(window.getClassName(), studentClassName)) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "当前申报窗口不属于本班");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!Boolean.TRUE.equals(window.getEnabled())
                || now.isBefore(window.getStartTime())
                || now.isAfter(window.getEndTime())) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "当前不在开放申报时间窗口内，禁止提交、修改或撤回");
        }
        return window;
    }

    private void validateAchievementDeduplication(
            Long studentId,
            ExtraTemplateItem item,
            String achievementCode,
            Long excludeApplicationId
    ) {
        if (achievementCode == null) {
            return;
        }
        if (applicationRepository.existsActiveAchievementForStudent(studentId, achievementCode, excludeApplicationId)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "成果编号已申报过（跨学年不可重复加分）: " + achievementCode);
        }
        Integer limit = item.getMaxAuthors();
        if (item.getSameEventMaxCount() != null) {
            limit = (limit == null) ? item.getSameEventMaxCount() : Math.min(limit, item.getSameEventMaxCount());
        }
        if (limit != null && limit > 0) {
            long existingCount = applicationRepository.countActiveByAchievementCode(achievementCode, excludeApplicationId);
            if (existingCount >= limit) {
                throw new BusinessException(409, HttpStatus.CONFLICT, "同一成果申报人数已达细项上限（" + limit + " 人）");
            }
        }
    }

    private ScoreCalcResult calculateScore(
            String direction,
            ExtraTemplateLevelRule levelRule,
            ExtraTemplateAuthorRule authorRule
    ) {
        BigDecimal base = levelRule.getScore();
        BigDecimal ratio = BigDecimal.ONE;
        BigDecimal expected;
        if (authorRule == null) {
            expected = base;
        } else if ("FIXED".equalsIgnoreCase(authorRule.getMode()) && authorRule.getFixedScore() != null) {
            expected = authorRule.getFixedScore();
        } else {
            ratio = authorRule.getRatio() != null ? authorRule.getRatio() : BigDecimal.ONE;
            expected = base.multiply(ratio).setScale(2, RoundingMode.HALF_UP);
        }
        if ("SUB".equalsIgnoreCase(direction)) {
            expected = expected.abs().negate();
        }
        return new ScoreCalcResult(base, ratio, expected);
    }

    private void appendEvent(
            ExtraApplication app,
            String eventType,
            String fromStatus,
            String toStatus,
            String reviewStage,
            AuthenticatedUser operator,
            String comment
    ) {
        ExtraApplicationEvent event = new ExtraApplicationEvent();
        event.setApplicationId(app.getId());
        event.setRevisionNo(app.getCurrentRevisionNo());
        event.setEventType(eventType);
        event.setFromStatus(fromStatus);
        event.setToStatus(toStatus);
        event.setReviewStage(reviewStage);
        event.setOperatorId(operator.userId());
        event.setOperatorName(
                operator.nickname() != null && !operator.nickname().isBlank() ? operator.nickname() : operator.username()
        );
        event.setOperatorRole(operator.role().name());
        event.setComment(comment);
        event.setOccurredAt(LocalDateTime.now());
        event.setSnapshotJson(buildSnapshotJson(app));
        eventRepository.save(event);
    }

    private String buildSnapshotJson(ExtraApplication app) {
        try {
            Map<String, Object> snap = new LinkedHashMap<>();
            snap.put("certName", app.getCertName());
            snap.put("achievementCode", app.getAchievementCode());
            snap.put("expectedScore", app.getExpectedScore());
            snap.put("status", app.getStatus());
            snap.put("revisionNo", app.getCurrentRevisionNo());
            return objectMapper.writeValueAsString(snap);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private void assertCanView(AuthenticatedUser currentUser, OrgStudent student) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (currentUser.isTeacher()) {
            if (Objects.equals(student.getTeacherId(), currentUser.userId())
                    || Objects.equals(student.getAdvisorId(), currentUser.userId())) {
                return;
            }
            boolean viaClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                    .map(c -> Objects.equals(c.getTeacherId(), currentUser.userId()))
                    .orElse(false);
            if (!viaClass) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权查看非所辖学生的加分申报");
            }
            return;
        }
        if (currentUser.isCommittee()) {
            OrgStudent self = studentRepository.findByUserIdAndDeletedAtIsNull(currentUser.userId())
                    .orElseThrow(() -> new BusinessException(403, HttpStatus.FORBIDDEN, "班委未绑定学生档案"));
            if (!Objects.equals(self.getClassId(), student.getClassId())) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "班委无权查看其他班级学生申报");
            }
            return;
        }
        if (!Objects.equals(student.getUserId(), currentUser.userId())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "学生仅可查看本人申报记录");
        }
    }

    private void assertTeacherManagesStudent(AuthenticatedUser currentUser, OrgStudent student) {
        if (Objects.equals(student.getTeacherId(), currentUser.userId())) {
            return;
        }
        boolean viaClass = classRepository.findByIdAndDeletedAtIsNull(student.getClassId())
                .map(c -> Objects.equals(c.getTeacherId(), currentUser.userId()))
                .orElse(false);
        if (!viaClass) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权终审非所辖学生的加分申报");
        }
    }

    private Page<ExtraApplicationListItemResponse> mapList(Page<ExtraApplication> page) {
        List<ExtraApplication> content = page.getContent();
        Set<Long> studentIds = content.stream().map(ExtraApplication::getStudentId).collect(Collectors.toSet());
        Set<Long> templateIds = content.stream().map(ExtraApplication::getTemplateId).collect(Collectors.toSet());
        Set<Long> itemIds = content.stream().map(ExtraApplication::getItemId).collect(Collectors.toSet());

        Map<Long, OrgStudent> studentMap = studentIds.isEmpty() ? Map.of() :
                studentRepository.findByIdInAndDeletedAtIsNull(studentIds).stream()
                        .collect(Collectors.toMap(OrgStudent::getId, s -> s));
        Set<Long> classIds = studentMap.values().stream().map(OrgStudent::getClassId).collect(Collectors.toSet());
        Map<Long, String> classNames = classIds.isEmpty() ? Map.of() :
                classRepository.findByIdInAndDeletedAtIsNull(classIds).stream()
                        .collect(Collectors.toMap(OrgClass::getId, OrgClass::getName));
        Map<Long, String> templateNames = templateIds.isEmpty() ? Map.of() :
                templateRepository.findByIdInAndDeletedAtIsNull(templateIds).stream()
                        .collect(Collectors.toMap(ExtraTemplate::getId, ExtraTemplate::getName));
        Map<Long, String> itemNames = itemIds.isEmpty() ? Map.of() :
                itemRepository.findByIdInAndDeletedAtIsNull(itemIds).stream()
                        .collect(Collectors.toMap(ExtraTemplateItem::getId, ExtraTemplateItem::getItemName));

        return page.map(a -> {
            OrgStudent s = studentMap.get(a.getStudentId());
            return new ExtraApplicationListItemResponse(
                    a.getId(),
                    a.getStudentId(),
                    s == null ? "" : s.getStudentNo(),
                    s == null ? "" : s.getName(),
                    s == null ? "" : classNames.getOrDefault(s.getClassId(), ""),
                    a.getAcademicYear(),
                    a.getScoreType(),
                    a.getTemplateId(),
                    templateNames.getOrDefault(a.getTemplateId(), ""),
                    a.getItemId(),
                    itemNames.getOrDefault(a.getItemId(), ""),
                    a.getCertName(),
                    a.getAchievementCode(),
                    a.getExpectedScore(),
                    a.getStatus(),
                    a.getReviewStage(),
                    a.getCommitteeStatus(),
                    a.getTeacherStatus(),
                    a.getWithdrawalStatus(),
                    a.getReturnReason(),
                    a.getCurrentRevisionNo(),
                    a.getUpdatedAt()
            );
        });
    }

    private String normalizeAchievementCode(String code) {
        return (code == null || code.isBlank()) ? null : code.trim().toUpperCase();
    }

    private record ScoreCalcResult(BigDecimal baseScore, BigDecimal authorRatio, BigDecimal expectedScore) {}
}
