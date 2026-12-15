package com.studenteval.module.extra.repository;

import com.studenteval.module.extra.entity.ExtraTemplateAuthorRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExtraTemplateAuthorRuleRepository extends JpaRepository<ExtraTemplateAuthorRule, Long> {
    Optional<ExtraTemplateAuthorRule> findByIdAndDeletedAtIsNull(Long id);
    List<ExtraTemplateAuthorRule> findByItemIdInAndDeletedAtIsNullOrderBySortOrderAscIdAsc(Collection<Long> itemIds);
}
