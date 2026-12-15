package com.studenteval.module.extra.repository;

import com.studenteval.module.extra.entity.ExtraTemplateLevelRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExtraTemplateLevelRuleRepository extends JpaRepository<ExtraTemplateLevelRule, Long> {
    Optional<ExtraTemplateLevelRule> findByIdAndDeletedAtIsNull(Long id);
    List<ExtraTemplateLevelRule> findByItemIdInAndDeletedAtIsNullOrderBySortOrderAscIdAsc(Collection<Long> itemIds);
}
