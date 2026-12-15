package com.studenteval.module.score.entity;

import com.studenteval.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "score_import_batch")
public class ScoreImportBatch extends BaseAuditEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "semester", nullable = false, length = 32)
    private String semester;

    @Column(name = "class_name", length = 128)
    private String className;

    @Column(name = "created_score_count", nullable = false)
    private Integer createdScoreCount = 0;

    @Column(name = "updated_score_count", nullable = false)
    private Integer updatedScoreCount = 0;

    @Column(name = "unchanged_score_count", nullable = false)
    private Integer unchangedScoreCount = 0;

    @Column(name = "error_count", nullable = false)
    private Integer errorCount = 0;

    @Column(name = "undone", nullable = false)
    private Boolean undone = Boolean.FALSE;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "created_by_name", length = 64)
    private String createdByName;

    @Column(name = "created_by_role", length = 32)
    private String createdByRole;
}
