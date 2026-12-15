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
@Table(name = "composite_second_class_rule")
public class CompositeSecondClassRule extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "label", nullable = false, length = 64)
    private String label;

    @Column(name = "min_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal minScore;

    @Column(name = "max_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal maxScore;

    @Column(name = "moral_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal moralScore;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
