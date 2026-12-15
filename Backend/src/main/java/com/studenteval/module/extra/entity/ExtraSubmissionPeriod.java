package com.studenteval.module.extra.entity;

import com.studenteval.common.entity.BaseAuditEntity;
import com.studenteval.common.enums.EducationLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "extra_submission_period")
public class ExtraSubmissionPeriod extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_code", nullable = false, unique = true, length = 64)
    private String batchCode;

    @Column(name = "academic_year", nullable = false, length = 32)
    private String academicYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_level", nullable = false, length = 20)
    private EducationLevel educationLevel = EducationLevel.UNDERGRAD;

    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    @Column(name = "period_type", nullable = false, length = 32)
    private String periodType = "REGULAR";

    @Column(name = "period_no", nullable = false)
    private Integer periodNo = 1;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "OPEN";

    @Column(name = "settled_at")
    private LocalDateTime settledAt;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;
}
