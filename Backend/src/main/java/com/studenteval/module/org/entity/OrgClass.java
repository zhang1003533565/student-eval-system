package com.studenteval.module.org.entity;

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

@Getter
@Setter
@Entity
@Table(name = "org_class")
public class OrgClass extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "major_id", nullable = false)
    private Long majorId;

    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "grade", nullable = false, length = 32)
    private String grade;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_level", nullable = false, length = 20)
    private EducationLevel educationLevel = EducationLevel.UNDERGRAD;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";
}
