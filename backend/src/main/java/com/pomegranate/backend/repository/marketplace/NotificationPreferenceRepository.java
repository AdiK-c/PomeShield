package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.NotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long> {

    Optional<NotificationPreference> findByUserId(Long userId);

    void deleteByUserId(Long userId);
}
