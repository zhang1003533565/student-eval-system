package com.studenteval.module.extra.service;

import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.extra.dto.CreateExtraPeriodRequest;
import com.studenteval.module.extra.dto.CreateExtraTemplateItemRequest;
import com.studenteval.module.extra.dto.CreateExtraWindowRequest;
import com.studenteval.module.extra.dto.ExtraPeriodListItemResponse;
import com.studenteval.module.extra.dto.ExtraTemplateDetailResponse;
import com.studenteval.module.extra.dto.ExtraTemplateListItemResponse;
import com.studenteval.module.extra.dto.ExtraTemplateRequest;
import com.studenteval.module.extra.dto.ExtraWindowResponse;
import com.studenteval.module.extra.entity.ExtraSubmissionPeriod;
import com.studenteval.module.extra.entity.ExtraSubmissionWindow;
import com.studenteval.module.extra.entity.ExtraTemplate;
import com.studenteval.module.extra.entity.ExtraTemplateAuthorRule;
import com.studenteval.module.extra.entity.ExtraTemplateItem;
import com.studenteval.module.extra.entity.ExtraTemplateLevelRule;
import com.studenteval.module.extra.repository.ExtraApplicationRepository;
import com.studenteval.module.extra.repository.ExtraSubmissionPeriodRepository;
import com.studenteval.module.extra.repository.ExtraSubmissionWindowRepository;
import com.studenteval.module.extra.repository.ExtraTemplateAuthorRuleRepository;
import com.studenteval.module.extra.repository.ExtraTemplateItemRepository;
import com.studenteval.module.extra.repository.ExtraTemplateLevelRuleRepository;
import com.studenteval.module.extra.repository.ExtraTemplateRepository;
import com.studenteval.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ExtraConfigService {

    private final ExtraTemplateRepository templateRepository;
    private final ExtraTemplateItemRepository itemRepository;
    private final ExtraTemplateLevelRuleRepository levelRuleRepository;
    private final ExtraTemplateAuthorRuleRepository authorRuleRepository;
    private final ExtraSubmissionPeriodRepository periodRepository;
    private final ExtraSubmissionWindowRepository windowRepository;
    private final ExtraApplicationRepository applicationRepository;

    public ExtraConfigService(
            ExtraTemplateRepository templateRepository,
            ExtraTemplateItemRepository itemRepository,
            ExtraTemplateLevelRuleRepository levelRuleRepository,
            ExtraTemplateAuthorRuleRepository authorRuleRepository,
            ExtraSubmissionPeriodRepository periodRepository,
            ExtraSubmissionWindowRepository windowRepository,
            ExtraApplicationRepository applicationRepository
    ) {
        this.templateRepository = templateRepository;
        this.itemRepository = itemRepository;
        this.levelRuleRepository = levelRuleRepository;
        this.authorRuleRepository = authorRuleRepository;
        this.periodRepository = periodRepository;
        this.windowRepository = windowRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ExtraTemplateListItemResponse> listTemplates(
            EducationLevel educationLevel,
            String scoreType,
            int page,
            int size
    ) {
        String safeType = (scoreType == null || scoreType.isBlank()) ? null : scoreType.trim().toUpperCase();
        PageRequest pageable = toPageable(page, size);
        return PageResponse.from(templateRepository.search(educationLevel, safeType, pageable).map(this::toTemplateDto));
    }

    @Transactional(readOnly = true)
    public ExtraTemplateDetailResponse getTemplateDetail(Long templateId) {
        ExtraTemplate template = templateRepository.findByIdAndDeletedAtIsNull(templateId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分模板不存在"));
        List<ExtraTemplateItem> items = itemRepository.findByTemplateIdAndDeletedAtIsNullOrderBySortOrderAscIdAsc(templateId);
        List<Long> itemIds = items.stream().map(ExtraTemplateItem::getId).toList();

        Map<Long, List<ExtraTemplateDetailResponse.LevelRuleNode>> levelMap = itemIds.isEmpty() ? Map.of() :
                levelRuleRepository.findByItemIdInAndDeletedAtIsNullOrderBySortOrderAscIdAsc(itemIds).stream()
                        .collect(Collectors.groupingBy(
                                ExtraTemplateLevelRule::getItemId,
                                Collectors.mapping(
                                        r -> new ExtraTemplateDetailResponse.LevelRuleNode(r.getId(), r.getLevelName(), r.getScore()),
                                        Collectors.toList()
                                )
                        ));

        Map<Long, List<ExtraTemplateDetailResponse.AuthorRuleNode>> authorMap = itemIds.isEmpty() ? Map.of() :
                authorRuleRepository.findByItemIdInAndDeletedAtIsNullOrderBySortOrderAscIdAsc(itemIds).stream()
                        .collect(Collectors.groupingBy(
                                ExtraTemplateAuthorRule::getItemId,
                                Collectors.mapping(
                                        r -> new ExtraTemplateDetailResponse.AuthorRuleNode(
                                                r.getId(), r.getLevelRuleId(), r.getAuthorLabel(),
                                                r.getMode(), r.getRatio(), r.getFixedScore()
                                        ),
                                        Collectors.toList()
                                )
                        ));

        List<ExtraTemplateDetailResponse.ItemNode> itemNodes = items.stream()
                .map(i -> new ExtraTemplateDetailResponse.ItemNode(
                        i.getId(),
                        i.getItemName(),
                        i.getDescription(),
                        i.getMaxAuthors(),
                        i.getSameEventMaxCount(),
                        i.getScoreDirection(),
                        levelMap.getOrDefault(i.getId(), List.of()),
                        authorMap.getOrDefault(i.getId(), List.of())
                ))
                .toList();

        return new ExtraTemplateDetailResponse(toTemplateDto(template), itemNodes);
    }

    @Transactional
    public ExtraTemplateListItemResponse createTemplate(AuthenticatedUser currentUser, ExtraTemplateRequest request) {
        ExtraTemplate template = new ExtraTemplate();
        template.setEducationLevel(request.educationLevel());
        template.setName(request.name().trim());
        template.setScoreType(request.scoreType().trim().toUpperCase());
        template.setMaxScore(request.maxScore());
        template.setDescription(request.description());
        template.setProofRequirement(request.proofRequirement());
        template.setCreatorId(currentUser.userId());
        template.setStatus((request.status() == null || request.status().isBlank()) ? "ACTIVE" : request.status().trim().toUpperCase());
        return toTemplateDto(templateRepository.save(template));
    }

    @Transactional
    public ExtraTemplateDetailResponse.ItemNode addTemplateItem(Long templateId, CreateExtraTemplateItemRequest request) {
        ExtraTemplate template = templateRepository.findByIdAndDeletedAtIsNull(templateId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分模板不存在"));

        ExtraTemplateItem item = new ExtraTemplateItem();
        item.setTemplateId(template.getId());
        item.setItemName(request.itemName().trim());
        item.setDescription(request.description());
        item.setMaxAuthors(request.maxAuthors());
        item.setSameEventMaxCount(request.sameEventMaxCount());
        item.setScoreDirection(
                (request.scoreDirection() == null || request.scoreDirection().isBlank())
                        ? "ADD" : request.scoreDirection().trim().toUpperCase()
        );
        ExtraTemplateItem savedItem = itemRepository.save(item);

        List<ExtraTemplateDetailResponse.LevelRuleNode> levelNodes = List.of();
        if (request.levelRules() != null && !request.levelRules().isEmpty()) {
            int order = 0;
            List<ExtraTemplateLevelRule> toSave = new java.util.ArrayList<>();
            for (CreateExtraTemplateItemRequest.LevelRuleInput input : request.levelRules()) {
                ExtraTemplateLevelRule rule = new ExtraTemplateLevelRule();
                rule.setItemId(savedItem.getId());
                rule.setLevelName(input.levelName().trim());
                rule.setScore(input.score());
                rule.setSortOrder(order++);
                toSave.add(rule);
            }
            levelNodes = levelRuleRepository.saveAll(toSave).stream()
                    .map(r -> new ExtraTemplateDetailResponse.LevelRuleNode(r.getId(), r.getLevelName(), r.getScore()))
                    .toList();
        }

        List<ExtraTemplateDetailResponse.AuthorRuleNode> authorNodes = List.of();
        if (request.authorRules() != null && !request.authorRules().isEmpty()) {
            int order = 0;
            List<ExtraTemplateAuthorRule> toSave = new java.util.ArrayList<>();
            for (CreateExtraTemplateItemRequest.AuthorRuleInput input : request.authorRules()) {
                ExtraTemplateAuthorRule rule = new ExtraTemplateAuthorRule();
                rule.setItemId(savedItem.getId());
                rule.setAuthorLabel(input.authorLabel().trim());
                rule.setMode((input.mode() == null || input.mode().isBlank()) ? "RATIO" : input.mode().trim().toUpperCase());
                rule.setRatio(input.ratio() != null ? input.ratio() : BigDecimal.ONE);
                rule.setFixedScore(input.fixedScore());
                rule.setSortOrder(order++);
                toSave.add(rule);
            }
            authorNodes = authorRuleRepository.saveAll(toSave).stream()
                    .map(r -> new ExtraTemplateDetailResponse.AuthorRuleNode(
                            r.getId(), r.getLevelRuleId(), r.getAuthorLabel(), r.getMode(), r.getRatio(), r.getFixedScore()
                    ))
                    .toList();
        }

        return new ExtraTemplateDetailResponse.ItemNode(
                savedItem.getId(),
                savedItem.getItemName(),
                savedItem.getDescription(),
                savedItem.getMaxAuthors(),
                savedItem.getSameEventMaxCount(),
                savedItem.getScoreDirection(),
                levelNodes,
                authorNodes
        );
    }

    @Transactional
    public void deleteTemplate(Long templateId) {
        ExtraTemplate template = templateRepository.findByIdAndDeletedAtIsNull(templateId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "加分模板不存在"));
        if (applicationRepository.existsByTemplateIdAndDeletedAtIsNull(templateId)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该加分模板已有关联申报记录，禁止删除");
        }
        template.markDeleted();
        templateRepository.save(template);
    }

    // =========================================================================
    // Submission Periods & Windows
    // =========================================================================

    @Transactional(readOnly = true)
    public PageResponse<ExtraPeriodListItemResponse> listPeriods(
            AuthenticatedUser currentUser,
            String academicYear,
            EducationLevel educationLevel,
            int page,
            int size
    ) {
        String safeYear = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
        Long teacherScope = currentUser.isTeacher() ? currentUser.userId() : null;
        return PageResponse.from(
                periodRepository.search(safeYear, educationLevel, teacherScope, toPageable(page, size))
                        .map(this::toPeriodDto)
        );
    }

    @Transactional
    public ExtraPeriodListItemResponse createPeriod(AuthenticatedUser currentUser, CreateExtraPeriodRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "申报结束时间必须晚于开始时间");
        }
        ExtraSubmissionPeriod period = new ExtraSubmissionPeriod();
        period.setBatchCode("PER-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase());
        period.setAcademicYear(request.academicYear().trim());
        period.setEducationLevel(request.educationLevel());
        period.setTeacherId(currentUser.userId());
        period.setPeriodType((request.periodType() == null || request.periodType().isBlank()) ? "REGULAR" : request.periodType().trim().toUpperCase());
        period.setPeriodNo(request.periodNo() == null ? 1 : request.periodNo());
        period.setDisplayName(request.displayName().trim());
        period.setStartTime(request.startTime());
        period.setEndTime(request.endTime());
        period.setStatus("OPEN");
        period.setCreatedBy(currentUser.userId());
        return toPeriodDto(periodRepository.save(period));
    }

    @Transactional(readOnly = true)
    public List<ExtraWindowResponse> listWindows(Long periodId) {
        return windowRepository.findByPeriodIdAndDeletedAtIsNullOrderByIdAsc(periodId).stream()
                .map(this::toWindowDto)
                .toList();
    }

    @Transactional
    public ExtraWindowResponse createWindow(AuthenticatedUser currentUser, CreateExtraWindowRequest request) {
        ExtraSubmissionPeriod period = periodRepository.findByIdAndDeletedAtIsNull(request.periodId())
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "申报周期不存在"));
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "窗口结束时间必须晚于开始时间");
        }
        ExtraSubmissionWindow window = new ExtraSubmissionWindow();
        window.setPeriodId(period.getId());
        window.setClassName(request.className().trim());
        window.setTeacherId(currentUser.userId());
        window.setEnabled(request.enabled() == null ? Boolean.TRUE : request.enabled());
        window.setStartTime(request.startTime());
        window.setEndTime(request.endTime());
        return toWindowDto(windowRepository.save(window));
    }

    @Transactional
    public ExtraWindowResponse toggleWindow(Long windowId, boolean enabled) {
        ExtraSubmissionWindow window = windowRepository.findByIdAndDeletedAtIsNull(windowId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "申报窗口不存在"));
        window.setEnabled(enabled);
        return toWindowDto(windowRepository.save(window));
    }

    private ExtraTemplateListItemResponse toTemplateDto(ExtraTemplate t) {
        return new ExtraTemplateListItemResponse(
                t.getId(), t.getEducationLevel(), t.getName(), t.getScoreType(),
                t.getMaxScore(), t.getDescription(), t.getProofRequirement(), t.getStatus(), t.getCreatedAt()
        );
    }

    private ExtraPeriodListItemResponse toPeriodDto(ExtraSubmissionPeriod p) {
        return new ExtraPeriodListItemResponse(
                p.getId(), p.getBatchCode(), p.getAcademicYear(), p.getEducationLevel(),
                p.getTeacherId(), p.getPeriodType(), p.getPeriodNo(), p.getDisplayName(),
                p.getStartTime(), p.getEndTime(), p.getStatus(), p.getCreatedAt()
        );
    }

    private ExtraWindowResponse toWindowDto(ExtraSubmissionWindow w) {
        return new ExtraWindowResponse(
                w.getId(), w.getPeriodId(), w.getClassName(), w.getTeacherId(),
                Boolean.TRUE.equals(w.getEnabled()), w.getStartTime(), w.getEndTime()
        );
    }

    private PageRequest toPageable(int page, int size) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));
    }
}
