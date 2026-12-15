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
@Table(name = "org_student")
public class OrgStudent extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "student_no", nullable = false, unique = true, length = 64)
    private String studentNo;

    @Column(name = "name", nullable = false, length = 64)
    private String name;

    @Column(name = "class_id", nullable = false)
    private Long classId;

    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(name = "advisor_id")
    private Long advisorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_level", nullable = false, length = 20)
    private EducationLevel educationLevel = EducationLevel.UNDERGRAD;

    @Column(name = "phone", length = 30)
    private String phone;
}
