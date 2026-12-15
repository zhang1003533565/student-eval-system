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

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "extra_template")
public class ExtraTemplate extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_level", nullable = false, length = 20)
    private EducationLevel educationLevel = EducationLevel.UNDERGRAD;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "score_type", nullable = false, length = 32)
    private String scoreType;

    @Column(name = "max_score", precision = 8, scale = 2)
    private BigDecimal maxScore;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "proof_requirement", columnDefinition = "TEXT")
    private String proofRequirement;

    @Column(name = "creator_id", nullable = false)
    private Long creatorId;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";
}
