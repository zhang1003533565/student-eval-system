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
@Table(name = "score_moral_record")
public class ScoreMoralRecord extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "academic_year", nullable = false, length = 32)
    private String academicYear;

    @Column(name = "semester", length = 32)
    private String semester;

    @Column(name = "activity_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal activityScore = BigDecimal.ZERO;

    @Column(name = "second_class_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal secondClassScore = BigDecimal.ZERO;

    @Column(name = "bonus_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal bonusScore = BigDecimal.ZERO;

    @Column(name = "total_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalScore = BigDecimal.ZERO;
}
