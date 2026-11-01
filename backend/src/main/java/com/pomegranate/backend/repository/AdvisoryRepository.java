package com.pomegranate.backend.repository;

import com.pomegranate.backend.entity.Advisory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdvisoryRepository extends JpaRepository<Advisory, Long> {
    Optional<Advisory> findByDiseaseKeyAndLanguageCode(String diseaseKey, String languageCode);
    List<Advisory> findByLanguageCode(String languageCode);

    @Query("SELECT DISTINCT a.diseaseKey FROM Advisory a ORDER BY a.diseaseKey")
    List<String> findDistinctDiseaseKeys();
}
