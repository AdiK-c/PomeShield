package com.pomegranate.backend.repository;

import com.pomegranate.backend.entity.Scan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ScanRepository extends JpaRepository<Scan, Long> {
    Page<Scan> findByUserIdOrderByScannedAtDesc(Long userId, Pageable pageable);
    List<Scan> findByUserIdOrderByScannedAtDesc(Long userId);

    @Query("SELECT s FROM Scan s LEFT JOIN FETCH s.prediction LEFT JOIN FETCH s.severityResult WHERE s.id = :id")
    Optional<Scan> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT s FROM Scan s LEFT JOIN FETCH s.prediction p WHERE p.isUncertain = true ORDER BY s.scannedAt DESC")
    List<Scan> findUncertainScans();
}
