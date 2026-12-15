package com.studenteval.module.org.repository;

import com.studenteval.module.org.entity.OrgCollege;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrgCollegeRepository extends JpaRepository<OrgCollege, Long> {
    Optional<OrgCollege> findByIdAndDeletedAtIsNull(Long id);
    boolean existsByNameAndDeletedAtIsNull(String name);
    boolean existsByNameAndIdNotAndDeletedAtIsNull(String name, Long id);
    Page<OrgCollege> findByDeletedAtIsNull(Pageable pageable);
    Page<OrgCollege> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String keyword, Pageable pageable);
    List<OrgCollege> findByIdInAndDeletedAtIsNull(Collection<Long> ids);
}
