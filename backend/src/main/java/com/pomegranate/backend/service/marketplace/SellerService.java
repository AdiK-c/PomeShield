package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface SellerService {

    SellerApplicationResponse submitApplication(SellerApplicationRequest request, String username);

    SellerLicenseResponse uploadLicense(Long applicationId, SellerLicenseUploadRequest request, MultipartFile file, String username);

    SellerApplicationResponse getMyApplication(String username);

    Page<SellerApplicationResponse> getApplicationsForAdmin(ApplicationStatus status, String district, Pageable pageable);

    SellerApplicationResponse getApplicationByIdForAdmin(Long applicationId);

    SellerApplicationResponse reviewApplication(Long applicationId, AdminReviewRequest reviewRequest, String adminUsername);

    SellerProfileResponse getSellerProfile(String username);

    SellerDashboardDTO getSellerDashboard(String username);

    SellerProfileResponse updateSellerStatus(Long sellerId, boolean active, String adminUsername);
}
