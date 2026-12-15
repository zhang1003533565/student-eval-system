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

@Getter
@Setter
@Entity
@Table(name = "composite_physical_rule")
public class CompositePhysicalRule extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_year", nullable = false, length = 32)
    private String academicYear;

    @Column(name = "class_name", nullable = false, length = 128)
    private String className;

    @Column(name = "full_score_enabled", nullable = false)
    private Boolean fullScoreEnabled = Boolean.FALSE;

    @Column(name = "updated_by_user_id")
    private Long updatedByUserId;
}
