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

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "extra_template_author_rule")
public class ExtraTemplateAuthorRule extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "level_rule_id")
    private Long levelRuleId;

    @Column(name = "author_label", nullable = false, length = 64)
    private String authorLabel;

    @Column(name = "mode", nullable = false, length = 32)
    private String mode = "RATIO";

    @Column(name = "ratio", precision = 6, scale = 4)
    private BigDecimal ratio;

    @Column(name = "fixed_score", precision = 8, scale = 2)
    private BigDecimal fixedScore;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
