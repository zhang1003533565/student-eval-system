package com.studenteval.module.extra.entity;

import com.studenteval.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "extra_application")
public class ExtraApplication extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    @Column(name = "academic_year", nullable = false, length = 32)
    private String academicYear;

    @Column(name = "submission_period_id", nullable = false)
    private Long submissionPeriodId;

    @Column(name = "submission_window_id", nullable = false)
    private Long submissionWindowId;

    @Column(name = "score_type", nullable = false, length = 32)
    private String scoreType;

    @Column(name = "template_id", nullable = false)
    private Long templateId;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "level_rule_id")
    private Long levelRuleId;

    @Column(name = "author_rule_id")
    private Long authorRuleId;

    @Column(name = "score_direction", nullable = false, length = 16)
    private String scoreDirection = "ADD";

    @Column(name = "base_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal baseScore = BigDecimal.ZERO;

    @Column(name = "author_ratio", nullable = false, precision = 6, scale = 4)
    private BigDecimal authorRatio = BigDecimal.ONE;

    @Column(name = "expected_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal expectedScore = BigDecimal.ZERO;

    @Column(name = "cert_name", nullable = false, length = 255)
    private String certName;

    @Column(name = "achievement_code", length = 128)
    private String achievementCode;

    @Column(name = "detail_desc", columnDefinition = "TEXT")
    private String detailDesc;

    @Column(name = "award_time")
    private LocalDateTime awardTime;

    @Column(name = "proof_text", columnDefinition = "TEXT")
    private String proofText;

    @Column(name = "proof_files_json", columnDefinition = "TEXT")
    private String proofFilesJson;

    @Column(name = "submission_type", nullable = false, length = 32)
    private String submissionType = "STUDENT";

    @Column(name = "status", nullable = false, length = 32)
    private String status = "SUBMITTED";

    @Column(name = "review_stage", nullable = false, length = 32)
    private String reviewStage = "COMMITTEE";

    @Column(name = "committee_status", nullable = false, length = 32)
    private String committeeStatus = "PENDING";

    @Column(name = "committee_reviewer_id")
    private Long committeeReviewerId;

    @Column(name = "teacher_status", nullable = false, length = 32)
    private String teacherStatus = "PENDING";

    @Column(name = "teacher_reviewer_id")
    private Long teacherReviewerId;

    @Column(name = "withdrawal_status", nullable = false, length = 32)
    private String withdrawalStatus = "NONE";

    @Column(name = "return_reason", length = 512)
    private String returnReason;

    @Column(name = "current_revision_no", nullable = false)
    private Integer currentRevisionNo = 1;
}
