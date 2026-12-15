package com.studenteval.module.extra.repository;

import com.studenteval.module.extra.entity.ExtraTemplateItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExtraTemplateItemRepository extends JpaRepository<ExtraTemplateItem, Long> {
    Optional<ExtraTemplateItem> findByIdAndDeletedAtIsNull(Long id);
    List<ExtraTemplateItem> findByTemplateIdAndDeletedAtIsNullOrderBySortOrderAscIdAsc(Long templateId);
    List<ExtraTemplateItem> findByIdInAndDeletedAtIsNull(Collection<Long> ids);
}
