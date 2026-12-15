package com.studenteval.module.composite.entity;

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
@Table(name = "composite_snapshot")
public class CompositeSnapshot extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_year", nullable = false, length = 32)
    private String academicYear;

    @Column(name = "scope_type", nullable = false, length = 32)
    private String scopeType;

    @Column(name = "scope_owner_id")
    private Long scopeOwnerId;

    @Column(name = "class_name", length = 128)
    private String className;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "major_id")
    private Long majorId;

    @Column(name = "grade", length = 32)
    private String grade;

    @Column(name = "rank_no")
    private Integer rankNo;

    @Column(name = "moral_base_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal moralBaseScore = BigDecimal.ZERO;

    @Column(name = "moral_extra_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal moralExtraScore = BigDecimal.ZERO;

    @Column(name = "intellectual_base_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal intellectualBaseScore = BigDecimal.ZERO;

    @Column(name = "intellectual_extra_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal intellectualExtraScore = BigDecimal.ZERO;

    @Column(name = "physical_base_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal physicalBaseScore = BigDecimal.ZERO;

    @Column(name = "physical_extra_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal physicalExtraScore = BigDecimal.ZERO;

    @Column(name = "weighted_moral_base_score", nullable = false, precision = 8, scale = 4)
    private BigDecimal weightedMoralBaseScore = BigDecimal.ZERO;

    @Column(name = "weighted_moral_extra_score", nullable = false, precision = 8, scale = 4)
    private BigDecimal weightedMoralExtraScore = BigDecimal.ZERO;

    @Column(name = "weighted_intellectual_base_score", nullable = false, precision = 8, scale = 4)
    private BigDecimal weightedIntellectualBaseScore = BigDecimal.ZERO;

    @Column(name = "weighted_intellectual_extra_score", nullable = false, precision = 8, scale = 4)
    private BigDecimal weightedIntellectualExtraScore = BigDecimal.ZERO;

    @Column(name = "weighted_physical_base_score", nullable = false, precision = 8, scale = 4)
    private BigDecimal weightedPhysicalBaseScore = BigDecimal.ZERO;

    @Column(name = "weighted_physical_extra_score", nullable = false, precision = 8, scale = 4)
    private BigDecimal weightedPhysicalExtraScore = BigDecimal.ZERO;

    @Column(name = "total_score", nullable = false, precision = 8, scale = 4)
    private BigDecimal totalScore = BigDecimal.ZERO;

    @Column(name = "dimension_scores_json", columnDefinition = "TEXT")
    private String dimensionScoresJson;

    @Column(name = "updated_by_user_id")
    private Long updatedByUserId;
}
