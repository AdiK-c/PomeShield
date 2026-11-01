package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.ProductLabelInstruction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductLabelInstructionRepository extends JpaRepository<ProductLabelInstruction, Long> {
    List<ProductLabelInstruction> findByProductId(Long productId);

    @Query("SELECT i FROM ProductLabelInstruction i WHERE LOWER(i.targetDiseaseOrPest) = LOWER(:targetDiseaseOrPest)")
    List<ProductLabelInstruction> findByTargetDiseaseOrPestIgnoreCase(@Param("targetDiseaseOrPest") String targetDiseaseOrPest);
}
