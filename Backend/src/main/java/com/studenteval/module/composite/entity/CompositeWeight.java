package com.studenteval.module.composite.entity;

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
@Table(name = "composite_weight")
public class CompositeWeight extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_level", nullable = false, unique = true, length = 20)
    private EducationLevel educationLevel = EducationLevel.UNDERGRAD;

    @Column(name = "moral_base_weight", nullable = false, precision = 6, scale = 4)
    private BigDecimal moralBaseWeight = new BigDecimal("0.1500");

    @Column(name = "moral_extra_weight", nullable = false, precision = 6, scale = 4)
    private BigDecimal moralExtraWeight = new BigDecimal("0.0500");

    @Column(name = "intellectual_base_weight", nullable = false, precision = 6, scale = 4)
    private BigDecimal intellectualBaseWeight = new BigDecimal("0.6000");

    @Column(name = "intellectual_extra_weight", nullable = false, precision = 6, scale = 4)
    private BigDecimal intellectualExtraWeight = new BigDecimal("0.1000");

    @Column(name = "physical_base_weight", nullable = false, precision = 6, scale = 4)
    private BigDecimal physicalBaseWeight = new BigDecimal("0.0800");

    @Column(name = "physical_extra_weight", nullable = false, precision = 6, scale = 4)
    private BigDecimal physicalExtraWeight = new BigDecimal("0.0200");
}
