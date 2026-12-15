package com.studenteval.module.score.service;

import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.org.entity.OrgStudent;
import com.studenteval.module.org.repository.OrgStudentRepository;
import com.studenteval.module.score.dto.ScoreImportBatchDetailResponse;
import com.studenteval.module.score.dto.ScoreImportBatchListItemResponse;
import com.studenteval.module.score.dto.ScoreImportItemResponse;
import com.studenteval.module.score.dto.ScoreImportRequest;
import com.studenteval.module.score.dto.ScoreImportRowRequest;
import com.studenteval.module.score.dto.ScoreImportUndoResponse;
import com.studenteval.module.score.entity.ScoreImportBatch;
import com.studenteval.module.score.entity.ScoreImportItem;
import com.studenteval.module.score.entity.ScoreImportResource;
import com.studenteval.module.score.entity.ScoreSubject;
import com.studenteval.module.score.entity.ScoreSubjectRecord;
import com.studenteval.module.score.repository.ScoreImportBatchRepository;
import com.studenteval.module.score.repository.ScoreImportItemRepository;
import com.studenteval.module.score.repository.ScoreImportResourceRepository;
import com.studenteval.module.score.repository.ScoreSubjectRecordRepository;
import com.studenteval.module.score.repository.ScoreSubjectRepository;
import com.studenteval.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ScoreImportService {

    private final ScoreImportBatchRepository batchRepository;
    private final ScoreImportItemRepository itemRepository;
    private final ScoreImportResourceRepository resourceRepository;
    private final ScoreSubjectRepository subjectRepository;
    private final ScoreSubjectRecordRepository subjectRecordRepository;
    private final OrgStudentRepository studentRepository;
    private final ScoreBaseService scoreBaseService;

    public ScoreImportService(
            ScoreImportBatchRepository batchRepository,
            ScoreImportItemRepository itemRepository,
            ScoreImportResourceRepository resourceRepository,
            ScoreSubjectRepository subjectRepository,
            ScoreSubjectRecordRepository subjectRecordRepository,
            OrgStudentRepository studentRepository,
            ScoreBaseService scoreBaseService
    ) {
        this.batchRepository = batchRepository;
        this.itemRepository = itemRepository;
        this.resourceRepository = resourceRepository;
        this.subjectRepository = subjectRepository;
        this.subjectRecordRepository = subjectRecordRepository;
        this.studentRepository = studentRepository;
        this.scoreBaseService = scoreBaseService;
    }

    @Transactional
    public ScoreImportBatchDetailResponse importScores(AuthenticatedUser currentUser, ScoreImportRequest request) {
        String semester = request.semester().trim();
        String className = (request.className() == null || request.className().isBlank())
                ? null
                : request.className().trim();
        String batchId = "IMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        ScoreImportBatch batch = new ScoreImportBatch();
        batch.setId(batchId);
        batch.setSemester(semester);
        batch.setClassName(className);
        batch.setUndone(Boolean.FALSE);
        batch.setCreatedByUserId(currentUser.userId());
        batch.setCreatedByName(
                currentUser.nickname() != null && !currentUser.nickname().isBlank()
                        ? currentUser.nickname()
                        : currentUser.username()
        );
        batch.setCreatedByRole(currentUser.role().name());

        int createdCount = 0;
        int updatedCount = 0;
        int unchangedCount = 0;
        int errorCount = 0;

        List<ScoreImportItem> savedItems = new ArrayList<>();
        List<ScoreImportResource> resources = new ArrayList<>();
        Set<Long> recordedSubjectIds = new HashSet<>();
        List<String> errors = new ArrayList<>();

        batchRepository.save(batch);

        for (int i = 0; i < request.rows().size(); i++) {
            ScoreImportRowRequest row = request.rows().get(i);
            String studentNo = row.studentNo().trim();
            String subjectName = row.subjectName().trim();
            BigDecimal newScore = row.score();

            OrgStudent student = studentRepository.findByStudentNoAndDeletedAtIsNull(studentNo).orElse(null);
            if (student == null) {
                errorCount++;
                errors.add("第 " + (i + 1) + " 行学号不存在: " + studentNo);
                continue;
            }
            scoreBaseService.assertCanManageStudentScore(currentUser, student);

            ScoreSubject subject = subjectRepository.findBySubjectNameAndDeletedAtIsNull(subjectName)
                    .orElseGet(() -> {
                        ScoreSubject createdSubject = new ScoreSubject();
                        createdSubject.setSubjectName(subjectName);
                        createdSubject.setCategory("REQUIRED");
                        ScoreSubject persisted = subjectRepository.save(createdSubject);
                        ScoreImportResource res = new ScoreImportResource();
                        res.setBatchId(batchId);
                        res.setResourceType("SUBJECT_CREATED");
                        res.setResourceId(persisted.getId());
                        res.setResourceName(persisted.getSubjectName());
                        resources.add(res);
                        return persisted;
                    });

            if (recordedSubjectIds.add(subject.getId())) {
                ScoreImportResource ref = new ScoreImportResource();
                ref.setBatchId(batchId);
                ref.setResourceType("SUBJECT");
                ref.setResourceId(subject.getId());
                ref.setResourceName(subject.getSubjectName());
                resources.add(ref);
            }

            ScoreSubjectRecord existing = subjectRecordRepository
                    .findByStudentIdAndSubjectIdAndSemester(student.getId(), subject.getId(), semester)
                    .orElse(null);

            ScoreImportItem item = new ScoreImportItem();
            item.setBatchId(batchId);
            item.setStudentId(student.getId());
            item.setSubjectId(subject.getId());
            item.setSemester(semester);

            if (existing == null || existing.getDeletedAt() != null) {
                ScoreSubjectRecord record = existing == null ? new ScoreSubjectRecord() : existing;
                record.setStudentId(student.getId());
                record.setSubjectId(subject.getId());
                record.setSemester(semester);
                record.setScore(newScore);
                record.setDeletedAt(null);
                ScoreSubjectRecord savedRecord = subjectRecordRepository.save(record);

                item.setScoreId(savedRecord.getId());
                item.setActionType("CREATED");
                item.setPreviousScore(null);
                item.setCurrentScore(newScore);
                createdCount++;
            } else if (existing.getScore().compareTo(newScore) == 0) {
                item.setScoreId(existing.getId());
                item.setActionType("UNCHANGED");
                item.setPreviousScore(existing.getScore());
                item.setCurrentScore(existing.getScore());
                unchangedCount++;
            } else {
                BigDecimal previousScore = existing.getScore();
                existing.setScore(newScore);
                ScoreSubjectRecord savedRecord = subjectRecordRepository.save(existing);

                item.setScoreId(savedRecord.getId());
                item.setActionType("UPDATED");
                item.setPreviousScore(previousScore);
                item.setCurrentScore(newScore);
                updatedCount++;
            }
            savedItems.add(item);
        }

        batch.setCreatedScoreCount(createdCount);
        batch.setUpdatedScoreCount(updatedCount);
        batch.setUnchangedScoreCount(unchangedCount);
        batch.setErrorCount(errorCount);
        ScoreImportBatch finalBatch = batchRepository.save(batch);

        List<ScoreImportItem> persistedItems = itemRepository.saveAll(savedItems);
        if (!resources.isEmpty()) {
            resourceRepository.saveAll(resources);
        }

        return new ScoreImportBatchDetailResponse(
                toBatchDto(finalBatch),
                mapItems(persistedItems),
                errors
        );
    }

    @Transactional
    public ScoreImportBatchDetailResponse importCsv(
            AuthenticatedUser currentUser,
            String semester,
            String className,
            MultipartFile file
    ) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "上传的 CSV 文件不能为空");
        }
        List<ScoreImportRowRequest> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                String trimmed = line.trim();
                if (lineNo == 1 && trimmed.startsWith("\uFEFF")) {
                    trimmed = trimmed.substring(1).trim();
                }
                if (trimmed.isEmpty()) {
                    continue;
                }
                String[] cols = trimmed.split(",");
                if (cols.length < 3) {
                    throw new BusinessException(400, HttpStatus.BAD_REQUEST, "CSV 第 " + lineNo + " 行列数不足（需包含：学号,科目名,成绩）");
                }
                String col0 = cols[0].trim();
                if (lineNo == 1 && (col0.equalsIgnoreCase("studentNo") || col0.equals("学号"))) {
                    continue;
                }
                BigDecimal score;
                try {
                    score = new BigDecimal(cols[2].trim());
                } catch (NumberFormatException ex) {
                    throw new BusinessException(400, HttpStatus.BAD_REQUEST, "CSV 第 " + lineNo + " 行成绩格式非法: " + cols[2].trim());
                }
                if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(new BigDecimal("150")) > 0) {
                    throw new BusinessException(400, HttpStatus.BAD_REQUEST, "CSV 第 " + lineNo + " 行成绩超出 0~150 范围");
                }
                rows.add(new ScoreImportRowRequest(col0, cols[1].trim(), score));
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "CSV 文件解析失败: " + ex.getMessage());
        }

        if (rows.isEmpty()) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "CSV 文件未包含有效成绩行");
        }
        return importScores(currentUser, new ScoreImportRequest(semester, className, rows));
    }

    @Transactional(readOnly = true)
    public PageResponse<ScoreImportBatchListItemResponse> listBatches(
            AuthenticatedUser currentUser,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<ScoreImportBatch> batchPage = currentUser.isAdmin()
                ? batchRepository.findByDeletedAtIsNull(pageable)
                : batchRepository.findByCreatedByUserIdAndDeletedAtIsNull(currentUser.userId(), pageable);

        return PageResponse.from(batchPage.map(this::toBatchDto));
    }

    @Transactional(readOnly = true)
    public ScoreImportBatchDetailResponse getBatchDetail(AuthenticatedUser currentUser, String batchId) {
        ScoreImportBatch batch = batchRepository.findByIdAndDeletedAtIsNull(batchId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "导入批次不存在"));
        assertCanAccessBatch(currentUser, batch);

        List<ScoreImportItem> items = itemRepository.findByBatchIdAndDeletedAtIsNullOrderByIdAsc(batchId);
        return new ScoreImportBatchDetailResponse(toBatchDto(batch), mapItems(items), List.of());
    }

    @Transactional
    public ScoreImportUndoResponse undoBatch(AuthenticatedUser currentUser, String batchId) {
        ScoreImportBatch batch = batchRepository.findByIdAndDeletedAtIsNull(batchId)
                .orElseThrow(() -> new BusinessException(404, HttpStatus.NOT_FOUND, "导入批次不存在"));
        assertCanAccessBatch(currentUser, batch);

        if (Boolean.TRUE.equals(batch.getUndone())) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该导入批次已撤销，禁止重复撤销");
        }

        List<ScoreImportItem> items = itemRepository.findByBatchIdAndDeletedAtIsNullOrderByIdAsc(batchId);
        int rolledBackCount = 0;
        int deletedCount = 0;

        for (ScoreImportItem item : items) {
            if (item.getScoreId() == null) {
                continue;
            }
            ScoreSubjectRecord record = subjectRecordRepository.findById(item.getScoreId()).orElse(null);
            if (record == null) {
                continue;
            }
            if ("CREATED".equals(item.getActionType())) {
                if (record.getDeletedAt() == null) {
                    record.markDeleted();
                    subjectRecordRepository.save(record);
                    deletedCount++;
                }
            } else if ("UPDATED".equals(item.getActionType()) && item.getPreviousScore() != null) {
                record.setDeletedAt(null);
                record.setScore(item.getPreviousScore());
                subjectRecordRepository.save(record);
                rolledBackCount++;
            }
        }

        batch.setUndone(Boolean.TRUE);
        batchRepository.save(batch);

        return new ScoreImportUndoResponse(
                batchId,
                true,
                rolledBackCount,
                deletedCount,
                "撤销成功，请及时重算受影响班级的综测快照"
        );
    }

    private void assertCanAccessBatch(AuthenticatedUser currentUser, ScoreImportBatch batch) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (currentUser.isTeacher() && Objects.equals(batch.getCreatedByUserId(), currentUser.userId())) {
            return;
        }
        throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权查看或撤销其他人的成绩导入批次");
    }

    private List<ScoreImportItemResponse> mapItems(List<ScoreImportItem> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        Set<Long> studentIds = items.stream().map(ScoreImportItem::getStudentId).collect(Collectors.toSet());
        Set<Long> subjectIds = items.stream().map(ScoreImportItem::getSubjectId).collect(Collectors.toSet());

        Map<Long, OrgStudent> studentMap = studentRepository.findByIdInAndDeletedAtIsNull(studentIds).stream()
                .collect(Collectors.toMap(OrgStudent::getId, s -> s));
        Map<Long, String> subjectNames = subjectRepository.findByIdInAndDeletedAtIsNull(subjectIds).stream()
                .collect(Collectors.toMap(ScoreSubject::getId, ScoreSubject::getSubjectName));

        return items.stream().map(item -> {
            OrgStudent s = studentMap.get(item.getStudentId());
            return new ScoreImportItemResponse(
                    item.getId(),
                    item.getScoreId(),
                    item.getActionType(),
                    item.getPreviousScore(),
                    item.getCurrentScore(),
                    item.getStudentId(),
                    s == null ? "" : s.getStudentNo(),
                    s == null ? "" : s.getName(),
                    item.getSubjectId(),
                    subjectNames.getOrDefault(item.getSubjectId(), ""),
                    item.getSemester()
            );
        }).toList();
    }

    private ScoreImportBatchListItemResponse toBatchDto(ScoreImportBatch b) {
        return new ScoreImportBatchListItemResponse(
                b.getId(),
                b.getSemester(),
                b.getClassName(),
                b.getCreatedScoreCount(),
                b.getUpdatedScoreCount(),
                b.getUnchangedScoreCount(),
                b.getErrorCount(),
                Boolean.TRUE.equals(b.getUndone()),
                b.getCreatedByUserId(),
                b.getCreatedByName(),
                b.getCreatedByRole(),
                b.getCreatedAt()
        );
    }
}
