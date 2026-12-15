package com.studenteval.module.score.repository;

import com.studenteval.module.score.entity.ScoreSubject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ScoreSubjectRepository extends JpaRepository<ScoreSubject, Long> {
    Page<ScoreSubject> findByDeletedAtIsNull(Pageable pageable);
    Page<ScoreSubject> findBySubjectNameContainingIgnoreCaseAndDeletedAtIsNull(String keyword, Pageable pageable);
    Optional<ScoreSubject> findByIdAndDeletedAtIsNull(Long id);
    Optional<ScoreSubject> findBySubjectNameAndDeletedAtIsNull(String subjectName);
    boolean existsBySubjectNameAndDeletedAtIsNull(String subjectName);
    boolean existsBySubjectNameAndIdNotAndDeletedAtIsNull(String subjectName, Long id);
    List<ScoreSubject> findByIdInAndDeletedAtIsNull(Collection<Long> ids);
}
