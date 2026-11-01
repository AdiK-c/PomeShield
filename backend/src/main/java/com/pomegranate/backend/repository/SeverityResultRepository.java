package com.pomegranate.backend.repository;

import com.pomegranate.backend.entity.SeverityResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SeverityResultRepository extends JpaRepository<SeverityResult, Long> {
    Optional<SeverityResult> findByScanId(Long scanId);
}
