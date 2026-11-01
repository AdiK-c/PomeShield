package com.pomegranate.backend.controller;

import com.pomegranate.backend.dto.request.UpdateReviewRequest;
import com.pomegranate.backend.dto.response.ReviewCaseResponseDto;
import com.pomegranate.backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews")
@PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<List<ReviewCaseResponseDto>> getReviews(
            @RequestParam(value = "status", required = false) String status) {
        List<ReviewCaseResponseDto> reviews = reviewService.getAllReviews(status);
        return ResponseEntity.ok(reviews);
    }

    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewCaseResponseDto> getReviewById(
            @PathVariable("reviewId") Long reviewId) {
        ReviewCaseResponseDto review = reviewService.getReviewById(reviewId);
        return ResponseEntity.ok(review);
    }

    @PatchMapping("/{reviewId}")
    public ResponseEntity<ReviewCaseResponseDto> updateReview(
            @PathVariable("reviewId") Long reviewId,
            @Valid @RequestBody UpdateReviewRequest request,
            Authentication authentication) {
        ReviewCaseResponseDto updated = reviewService.updateReview(
                reviewId, request, authentication.getName()
        );
        return ResponseEntity.ok(updated);
    }
}
