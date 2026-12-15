package com.studenteval.module.extra.entity;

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
@Table(name = "extra_template_item")
public class ExtraTemplateItem extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_id", nullable = false)
    private Long templateId;

    @Column(name = "group_id")
    private Long groupId;

    @Column(name = "item_name", nullable = false, length = 128)
    private String itemName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "max_authors")
    private Integer maxAuthors;

    @Column(name = "same_event_max_count")
    private Integer sameEventMaxCount;

    @Column(name = "score_direction", nullable = false, length = 16)
    private String scoreDirection = "ADD";

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";
}
