package com.studenteval.module.org.repository;

import com.studenteval.module.org.entity.OrgMajor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrgMajorRepository extends JpaRepository<OrgMajor, Long> {
    Optional<OrgMajor> findByIdAndDeletedAtIsNull(Long id);
    boolean existsByCollegeIdAndDeletedAtIsNull(Long collegeId);
    boolean existsByCollegeIdAndNameAndDeletedAtIsNull(Long collegeId, String name);
    boolean existsByCollegeIdAndNameAndIdNotAndDeletedAtIsNull(Long collegeId, String name, Long id);
    Page<OrgMajor> findByDeletedAtIsNull(Pageable pageable);
    Page<OrgMajor> findByCollegeIdAndDeletedAtIsNull(Long collegeId, Pageable pageable);
    List<OrgMajor> findByIdInAndDeletedAtIsNull(Collection<Long> ids);
}
