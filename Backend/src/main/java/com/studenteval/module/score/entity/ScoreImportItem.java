package com.studenteval.module.score.entity;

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

@Getter
@Setter
@Entity
@Table(name = "score_import_item")
public class ScoreImportItem extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", nullable = false, length = 64)
    private String batchId;

    @Column(name = "score_id")
    private Long scoreId;

    @Column(name = "action_type", nullable = false, length = 32)
    private String actionType;

    @Column(name = "previous_score", precision = 8, scale = 2)
    private BigDecimal previousScore;

    @Column(name = "current_score", precision = 8, scale = 2)
    private BigDecimal currentScore;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "semester", nullable = false, length = 32)
    private String semester;
}
