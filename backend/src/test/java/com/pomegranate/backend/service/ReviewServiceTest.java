package com.pomegranate.backend.service;

import com.pomegranate.backend.dto.request.UpdateReviewRequest;
import com.pomegranate.backend.dto.response.ReviewCaseResponseDto;
import com.pomegranate.backend.entity.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.repository.ExpertReviewRepository;
import com.pomegranate.backend.repository.ScanRepository;
import com.pomegranate.backend.repository.SeverityResultRepository;
import com.pomegranate.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ExpertReviewRepository reviewRepository;

    @Mock
    private ScanRepository scanRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SeverityResultRepository severityResultRepository;

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(reviewRepository, scanRepository, userRepository, severityResultRepository);
    }

    @Test
    @DisplayName("Should successfully update expert review with ground truth and agronomist comments")
    void testUpdateReviewSuccess() {
        User farmer = new User("farmer1", "farmer1@example.com", "hash", "Farmer One", null, "en", Role.ROLE_FARMER);
        farmer.setId(10L);

        User expert = new User("expert_sharma", "sharma@example.com", "hash", "Dr. Sharma", null, "en", Role.ROLE_EXPERT);
        expert.setId(20L);

        Scan scan = new Scan(farmer, "/images/test.jpg", "FRUIT", "Plot-1", null, null);
        scan.setId(100L);

        ExpertReview review = new ExpertReview(scan, expert, "bacterial_blight", ReviewStatus.APPROVED, "Initial note");
        review.setId(1L);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
        when(userRepository.findByUsername("expert_sharma")).thenReturn(Optional.of(expert));
        when(reviewRepository.save(any(ExpertReview.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateReviewRequest req = new UpdateReviewRequest("CORRECTED", "anthracnose", "Confirmed anthracnose spot pattern under stereomicroscope");
        ReviewCaseResponseDto updated = reviewService.updateReview(1L, req, "expert_sharma");

        assertThat(updated).isNotNull();
        assertThat(updated.getReviewStatus()).isEqualTo("CORRECTED");
        assertThat(updated.getVerifiedDiseaseClass()).isEqualTo("anthracnose");
        assertThat(updated.getExpertComments()).contains("stereomicroscope");
    }

    @Test
    @DisplayName("Should record manual visual severity estimate without inferring disease identity from lesion area")
    void testUpdateReviewWithManualSeverityEstimation() {
        User expert = new User("expert_sharma", "sharma@example.com", "hash", "Dr. Sunita Sharma", null, "en", Role.ROLE_EXPERT);
        expert.setId(20L);

        Scan scan = new Scan();
        scan.setId(101L);

        ExpertReview review = new ExpertReview(scan, expert, "bacterial_blight", ReviewStatus.APPROVED, null);
        review.setId(2L);

        when(reviewRepository.findById(2L)).thenReturn(Optional.of(review));
        when(userRepository.findByUsername("expert_sharma")).thenReturn(Optional.of(expert));
        when(reviewRepository.save(any(ExpertReview.class))).thenAnswer(inv -> inv.getArgument(0));
        when(severityResultRepository.save(any(SeverityResult.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateReviewRequest req = new UpdateReviewRequest(
                "APPROVED",
                "bacterial_blight",
                "Visible angular water-soaked leaf spots",
                "MODERATE",
                15.5,
                "Upper Canopy, Fruit Calyx"
        );

        ReviewCaseResponseDto updated = reviewService.updateReview(2L, req, "expert_sharma");

        assertThat(updated).isNotNull();
        assertThat(updated.getSeverityGrade()).isEqualTo("MODERATE");
        assertThat(updated.getEstimatedAffectedPercentage()).isEqualTo(15.5);
        assertThat(updated.getAffectedRegions()).isEqualTo("Upper Canopy, Fruit Calyx");

        ArgumentCaptor<SeverityResult> sevCaptor = ArgumentCaptor.forClass(SeverityResult.class);
        verify(severityResultRepository).save(sevCaptor.capture());
        SeverityResult savedSev = sevCaptor.getValue();
        assertThat(savedSev.getSeverityGrade()).isEqualTo("MODERATE");
        assertThat(savedSev.getAffectedPercentage()).isEqualTo(15.5);
        assertThat(savedSev.getNotes()).contains("MANUAL_EXPERT_ESTIMATE");
        assertThat(savedSev.getNotes()).contains("Dr. Sunita Sharma");
        assertThat(savedSev.getNotes()).contains("Regions: Upper Canopy, Fruit Calyx");
    }

    @Test
    @DisplayName("Should reject invalid review status")
    void testUpdateReviewInvalidStatus() {
        User expert = new User("expert_sharma", "sharma@example.com", "hash", "Dr. Sharma", null, "en", Role.ROLE_EXPERT);
        Scan scan = new Scan();
        scan.setId(100L);
        ExpertReview review = new ExpertReview(scan, expert, "bacterial_blight", ReviewStatus.APPROVED, null);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
        when(userRepository.findByUsername("expert_sharma")).thenReturn(Optional.of(expert));

        UpdateReviewRequest req = new UpdateReviewRequest("INVALID_STATUS", "anthracnose", null);
        assertThatThrownBy(() -> reviewService.updateReview(1L, req, "expert_sharma"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid review status");
    }
}
