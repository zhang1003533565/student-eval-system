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
@Table(name = "composite_subject_config")
public class CompositeSubjectConfig extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_year", nullable = false, length = 32)
    private String academicYear;

    @Column(name = "major_id")
    private Long majorId;

    @Column(name = "grade", length = 32)
    private String grade;

    @Column(name = "class_name", length = 128)
    private String className;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "composite_category", nullable = false, length = 32)
    private String compositeCategory;
}
